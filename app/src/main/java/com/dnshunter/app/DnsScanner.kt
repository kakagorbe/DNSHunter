package com.dnshunter.app

import android.content.Context
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.coroutineContext
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class ResolverResult(
    val ip: String,
    val pingMs: Long,
    val score: Int
) {
    val quality: String
        get() = when {
            pingMs <= 60 -> "عالی"
            pingMs <= 150 -> "خوب"
            else -> "متوسط"
        }
}

/**
 * اسکن پایه فاز ۱: برای هر ریزالور یک کوئری DNS واقعی روی UDP پورت ۵۳
 * فرستاده می‌شود؛ زنده بودن، درستی جواب و پینگ اندازه گرفته می‌شود.
 * جواب فقط وقتی قبول است که از خود همان ریزالور آمده باشد، سؤالش همان
 * سؤال ما باشد و دست‌کم یک رکورد A معتبر داشته باشد.
 * تست‌های تونل (NXDOMAIN و EDNS و نام بلند) در فاز ۲ اضافه می‌شوند.
 */
object DnsScanner {

    private const val CONCURRENCY = 160
    private const val TIMEOUT_MS = 2000
    private const val ATTEMPTS = 1
    private const val TEST_DOMAIN = "example.com"

    fun loadResolvers(context: Context): List<String> {
        return try {
            context.assets.open("resolvers.txt").bufferedReader().useLines { lines ->
                lines.map { it.trim() }
                    .filter { isValidIpv4(it) }
                    .distinct()
                    .toList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun isValidIpv4(value: String): Boolean {
        val parts = value.split(".")
        if (parts.size != 4) return false
        return parts.all { part ->
            part.isNotEmpty() && part.length <= 3 && part.all { it.isDigit() } &&
                (part.toIntOrNull() ?: 256) in 0..255
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val scanDispatcher = Dispatchers.IO.limitedParallelism(CONCURRENCY)

    suspend fun scan(
        context: Context,
        onProgress: (checked: Int, total: Int, healthy: Int) -> Unit,
        onFound: (ResolverResult) -> Unit
    ): List<ResolverResult> {
        val resolvers = withContext(Dispatchers.IO) { loadResolvers(context) }
        val total = resolvers.size
        val checked = AtomicInteger(0)
        val healthy = AtomicInteger(0)
        val semaphore = Semaphore(CONCURRENCY)
        // سوکت‌های باز نگه داشته می‌شوند تا موقع توقف، همه فوراً بسته شوند
        // و اسکن واقعاً بایستد، نه اینکه تا تایم‌اوت ادامه پیدا کند.
        val activeSockets = ConcurrentHashMap.newKeySet<DatagramSocket>()
        val cancelled = AtomicBoolean(false)
        val cancelHandle = coroutineContext[Job]?.invokeOnCancellation {
            cancelled.set(true)
            activeSockets.forEach { socket ->
                try {
                    socket.close()
                } catch (e: Exception) {
                    // سوکت قبلاً بسته شده است
                }
            }
        }
        onProgress(0, total, 0)
        try {
            val results = coroutineScope {
                resolvers.map { ip ->
                    async(scanDispatcher) {
                        semaphore.withPermit {
                            coroutineContext.ensureActive()
                            val result = testResolver(ip, activeSockets, cancelled)
                            val doneCount = checked.incrementAndGet()
                            if (result != null) {
                                healthy.incrementAndGet()
                                onFound(result)
                            }
                            onProgress(doneCount, total, healthy.get())
                            result
                        }
                    }
                }.awaitAll()
            }
            val found = results.filterNotNull()
            // بازبینی سالم‌ها: یک اندازه‌گیری دوم برای رتبه‌بندی دقیق‌تر پینگ.
            val verified = coroutineScope {
                found.map { first ->
                    async(scanDispatcher) {
                        semaphore.withPermit {
                            val second = testResolver(first.ip, activeSockets, cancelled)
                            if (second == null) {
                                first
                            } else {
                                val bestPing = minOf(first.pingMs, second.pingMs)
                                first.copy(
                                    pingMs = bestPing,
                                    score = (100 - (bestPing / 5).toInt()).coerceIn(10, 100)
                                )
                            }
                        }
                    }
                }.awaitAll()
            }
            return verified.sortedBy { it.pingMs }
        } finally {
            cancelHandle?.dispose()
        }
    }

    private fun testResolver(
        ip: String,
        activeSockets: MutableSet<DatagramSocket>,
        cancelled: AtomicBoolean
    ): ResolverResult? {
        repeat(ATTEMPTS) {
            if (cancelled.get()) return null
            val result = testOnce(ip, activeSockets, cancelled)
            if (result != null) return result
        }
        return null
    }

    private fun testOnce(
        ip: String,
        activeSockets: MutableSet<DatagramSocket>,
        cancelled: AtomicBoolean
    ): ResolverResult? {
        val id = Random.nextInt(0, 65536)
        val query = buildQuery(id, TEST_DOMAIN)
        var socket: DatagramSocket? = null
        return try {
            val address = InetAddress.getByName(ip)
            socket = DatagramSocket()
            activeSockets.add(socket)
            if (cancelled.get()) return null
            socket.soTimeout = TIMEOUT_MS
            // سوکت متصل فقط پکت از خود همین ریزالور و پورت ۵۳ را قبول می‌کند.
            socket.connect(address, 53)
            val startedAt = System.nanoTime()
            socket.send(DatagramPacket(query, query.size, address, 53))
            val deadlineMs = System.currentTimeMillis() + TIMEOUT_MS
            while (true) {
                val remaining = (deadlineMs - System.currentTimeMillis()).toInt()
                if (remaining <= 0) return null
                socket.soTimeout = remaining
                val buffer = ByteArray(2048)
                val receivePacket = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(receivePacket)
                } catch (e: SocketTimeoutException) {
                    return null
                }
                val pingMs = (System.nanoTime() - startedAt) / 1_000_000
                if (isValidAnswer(buffer, receivePacket.length, id)) {
                    val score = (100 - (pingMs / 5).toInt()).coerceIn(10, 100)
                    return ResolverResult(ip = ip, pingMs = pingMs, score = score)
                }
                // پکت نامربوط یا جعلی بود؛ تا پایان مهلت منتظر جواب واقعی می‌مانیم.
            }
        } catch (e: Exception) {
            null
        } finally {
            socket?.let {
                activeSockets.remove(it)
                it.close()
            }
        }
    }

    private fun buildQuery(id: Int, domain: String): ByteArray {
        val out = ByteArrayOutputStream()
        // سربرگ DNS: شناسه، فلگ‌ها (درخواست بازگشتی)، یک سؤال
        out.write((id shr 8) and 0xFF)
        out.write(id and 0xFF)
        out.write(0x01) // RD
        out.write(0x00)
        out.write(0x00); out.write(0x01) // QDCOUNT = 1
        out.write(0x00); out.write(0x00) // ANCOUNT
        out.write(0x00); out.write(0x00) // NSCOUNT
        out.write(0x00); out.write(0x00) // ARCOUNT
        // نام دامنه به صورت برچسب‌های طول‌دار
        domain.split(".").forEach { label ->
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0x00)
        out.write(0x00); out.write(0x01) // QTYPE = A
        out.write(0x00); out.write(0x01) // QCLASS = IN
        return out.toByteArray()
    }

    private fun u16(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)

    /** نام DNS را می‌خواند؛ اشاره‌گر فشرده‌سازی هم پشتیبانی می‌شود. */
    private fun readName(data: ByteArray, length: Int, start: Int): Pair<String, Int>? {
        val labels = mutableListOf<String>()
        var offset = start
        var nextOffset = -1
        var jumps = 0
        while (true) {
            if (offset >= length) return null
            val labelLength = data[offset].toInt() and 0xFF
            when {
                labelLength == 0 -> {
                    if (nextOffset < 0) nextOffset = offset + 1
                    return labels.joinToString(".") to nextOffset
                }
                labelLength and 0xC0 == 0xC0 -> {
                    if (offset + 1 >= length) return null
                    if (nextOffset < 0) nextOffset = offset + 2
                    offset = ((labelLength and 0x3F) shl 8) or (data[offset + 1].toInt() and 0xFF)
                    if (++jumps > 10) return null
                }
                labelLength and 0xC0 != 0 -> return null
                else -> {
                    val end = offset + 1 + labelLength
                    if (end > length) return null
                    labels.add(String(data, offset + 1, labelLength, Charsets.US_ASCII))
                    offset = end
                }
            }
        }
    }

    private fun isValidAnswer(data: ByteArray, length: Int, expectedId: Int): Boolean {
        if (length < 12) return false
        if (u16(data, 0) != expectedId) return false
        val flags = u16(data, 2)
        val isResponse = (flags and 0x8000) != 0
        val opcode = (flags shr 11) and 0x0F
        val truncated = (flags and 0x0200) != 0
        val rcode = flags and 0x000F
        if (!isResponse || opcode != 0 || truncated || rcode != 0) return false

        val questionCount = u16(data, 4)
        val answerCount = u16(data, 6)
        if (questionCount < 1 || answerCount < 1) return false

        // سؤال داخل جواب باید همان سؤال ما باشد.
        var offset = 12
        repeat(questionCount) { index ->
            val (name, next) = readName(data, length, offset) ?: return false
            if (next + 4 > length) return false
            if (index == 0) {
                if (!name.equals(TEST_DOMAIN, ignoreCase = true)) return false
                if (u16(data, next) != 1 || u16(data, next + 2) != 1) return false
            }
            offset = next + 4
        }

        // دست‌کم یک رکورد A معتبر در جواب لازم است.
        repeat(answerCount) {
            val (_, next) = readName(data, length, offset) ?: return false
            if (next + 10 > length) return false
            val type = u16(data, next)
            val recordClass = u16(data, next + 2)
            val rdLength = u16(data, next + 8)
            val rdataStart = next + 10
            if (rdataStart + rdLength > length) return false
            if (type == 1 && recordClass == 1 && rdLength == 4) return true
            offset = rdataStart + rdLength
        }
        return false
    }
}
