package com.dnshunter.app

import android.content.Context
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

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
 * تست‌های تونل (NXDOMAIN و EDNS و نام بلند) در فاز ۲ اضافه می‌شوند.
 */
object DnsScanner {

    private const val CONCURRENCY = 80
    private const val TIMEOUT_MS = 2500
    private const val TEST_DOMAIN = "example.com"

    fun loadResolvers(context: Context): List<String> {
        return try {
            context.assets.open("resolvers.txt").bufferedReader().useLines { lines ->
                lines.map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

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
        onProgress(0, total, 0)

        val results = coroutineScope {
            resolvers.map { ip ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        coroutineContext.ensureActive()
                        val result = testResolver(ip)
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
        return results.filterNotNull().sortedBy { it.pingMs }
    }

    private fun testResolver(ip: String): ResolverResult? {
        val id = Random.nextInt(0, 65536)
        val query = buildQuery(id, TEST_DOMAIN)
        var socket: DatagramSocket? = null
        return try {
            socket = DatagramSocket()
            socket.soTimeout = TIMEOUT_MS
            val address = InetAddress.getByName(ip)
            val sendPacket = DatagramPacket(query, query.size, address, 53)
            val startedAt = System.nanoTime()
            socket.send(sendPacket)
            val buffer = ByteArray(2048)
            val receivePacket = DatagramPacket(buffer, buffer.size)
            socket.receive(receivePacket)
            val pingMs = (System.nanoTime() - startedAt) / 1_000_000
            if (!isValidAnswer(buffer, receivePacket.length, id)) {
                null
            } else {
                val score = (100 - (pingMs / 5).toInt()).coerceIn(10, 100)
                ResolverResult(ip = ip, pingMs = pingMs, score = score)
            }
        } catch (e: Exception) {
            null
        } finally {
            socket?.close()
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

    private fun isValidAnswer(data: ByteArray, length: Int, expectedId: Int): Boolean {
        if (length < 12) return false
        val id = ((data[0].toInt() and 0xFF) shl 8) or (data[1].toInt() and 0xFF)
        if (id != expectedId) return false
        val flags = ((data[2].toInt() and 0xFF) shl 8) or (data[3].toInt() and 0xFF)
        val isResponse = (flags and 0x8000) != 0
        val rcode = flags and 0x000F
        val answerCount = ((data[6].toInt() and 0xFF) shl 8) or (data[7].toInt() and 0xFF)
        return isResponse && rcode == 0 && answerCount > 0
    }
}
