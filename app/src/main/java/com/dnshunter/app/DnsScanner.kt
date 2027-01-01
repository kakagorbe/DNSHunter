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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class ResolverResult(
    val ip: String,
    val pingMs: Long,
    val score: Int,
    val nxdomainOk: Boolean = false,
    val ednsOk: Boolean = false,
    val longNameOk: Boolean = false,
    val txtOk: Boolean = false,
    /** به دامنه تونل کاربر می‌رسد (فقط وقتی دامنه داده شده). */
    val domainOk: Boolean = false,
    /** مرحله ۱ پیدا شده ولی هنوز تست عمیق و امتیاز ندارد. */
    val pending: Boolean = false
) {
    val quality: String
        get() = when {
            score >= 80 -> "عالی"
            score >= 60 -> "خوب"
            else -> "متوسط"
        }
}

data class ScanOutcome(
    val results: List<ResolverResult>,
    val hijackedCount: Int,
    /** کاربر زودتر پایان داده و فقط پیدا‌شده‌های تا همان لحظه آمده‌اند. */
    val partial: Boolean = false
)

/**
 * اسکن دومرحله‌ای:
 * مرحله ۱ روی کل لیست: زنده بودن، درستی جواب و پینگ.
 * مرحله ۲ فقط روی سالم‌ها: NXDOMAIN و تشخیص هایجک، EDNS با بافر ۱۲۳۲،
 * نام بلند شبیه ترافیک تونل و عبور TXT؛ بعد امتیاز ۰ تا ۱۰۰.
 * ایده تست‌ها از findns و StormDNS (مجوز MIT) گرفته شده است.
 * ریزالوری که برای دامنه ناموجود آی‌پی جعلی بدهد هایجک‌کننده است و
 * هرگز وارد لیست خوب نمی‌شود.
 */
object DnsScanner {

    private const val CONCURRENCY = 160
    private const val DEEP_CONCURRENCY = 100
    private const val TIMEOUT_MS = 2000
    private const val DEEP_TIMEOUT_MS = 1800
    private const val TEST_DOMAIN = "example.com"
    private const val EDNS_SIZE = 1232

    private const val TYPE_A = 1
    private const val TYPE_TXT = 16
    private const val TYPE_OPT = 41
    private const val CLASS_IN = 1
    private const val RCODE_NOERROR = 0
    private const val RCODE_NXDOMAIN = 3

    /** فایل لیست به‌روزشده از اینترنت؛ اگر باشد جای لیست داخلی را می‌گیرد. */
    fun updatedListFile(context: Context): java.io.File =
        java.io.File(context.filesDir, "resolvers_updated.txt")

    fun loadResolvers(context: Context): List<String> {
        // اول لیست به‌روزشده از اینترنت، وگرنه لیست داخلی برنامه.
        try {
            val updated = updatedListFile(context)
            if (updated.exists()) {
                val ips = parseIps(updated.readText())
                if (ips.size >= 100) return ips
            }
        } catch (e: Exception) {
            // لیست داخلی استفاده می‌شود.
        }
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

    /** آی‌پی‌های معتبر را از هر متنی بیرون می‌کشد؛ تکراری‌ها حذف می‌شوند. */
    fun parseIps(text: String): List<String> =
        Regex("""\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b""").findAll(text)
            .map { it.value }
            .filter { isValidIpv4(it) }
            .distinct()
            .toList()

    fun isValidDomain(value: String): Boolean {
        val domain = value.trim().lowercase().removePrefix("https://")
            .removePrefix("http://").substringBefore("/").trimEnd('.')
        if (domain.isEmpty() || domain.length > 253 || !domain.contains('.')) return false
        return domain.split(".").all { label ->
            label.isNotEmpty() && label.length <= 63 &&
                label.all { it.isLetterOrDigit() || it == '-' } &&
                !label.startsWith("-") && !label.endsWith("-")
        }
    }

    fun cleanDomain(value: String): String =
        value.trim().lowercase().removePrefix("https://")
            .removePrefix("http://").substringBefore("/").trimEnd('.')

    /** دامنه‌های عمومی معروف؛ برای تست تونل فایده‌ای ندارند. */
    fun isPublicDomain(value: String): Boolean {
        val domain = cleanDomain(value).removePrefix("www.")
        val known = setOf(
            "google.com", "youtube.com", "instagram.com", "telegram.org",
            "whatsapp.com", "facebook.com", "twitter.com", "x.com",
            "github.com", "microsoft.com", "apple.com", "amazon.com",
            "cloudflare.com", "wikipedia.org", "yahoo.com", "bing.com",
            "aparat.com", "digikala.com", "varzesh3.com"
        )
        return known.any { domain == it || domain.endsWith(".$it") }
    }

    /** دامنه مؤثر تونل: فقط دامنه معتبرِ غیرعمومی؛ وگرنه اسکن بدون دامنه. */
    fun effectiveTunnelDomain(value: String): String? =
        cleanDomain(value).takeIf { isValidDomain(it) && !isPublicDomain(it) }

    fun isValidIpv4(value: String): Boolean {
        val parts = value.split(".")
        if (parts.size != 4) return false
        return parts.all { part ->
            part.isNotEmpty() && part.length <= 3 && part.all { it.isDigit() } &&
                (part.toIntOrNull() ?: 256) in 0..255
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val scanDispatcher = Dispatchers.IO.limitedParallelism(CONCURRENCY)

    /**
     * @param onProgress مرحله (۱ یا ۲)، بررسی‌شده، کل همان مرحله، سالم تا اینجا
     */
    suspend fun scan(
        context: Context,
        onProgress: (stage: Int, checked: Int, total: Int, healthy: Int) -> Unit,
        onFound: (ResolverResult) -> Unit,
        onAlive: (ResolverResult) -> Unit = {},
        /** اگر داده شود فقط همین آی‌پی‌ها اسکن می‌شوند (اسکن دوباره تاریخچه یا لیست واردشده). */
        onlyIps: List<String>? = null,
        /** دامنه تونل کاربر؛ اگر داده شود رسیدن به آن هم تست می‌شود. */
        tunnelDomain: String? = null,
        /** اسکن سریع: زیرمجموعه کوچک‌تر و تست عمیق فقط روی بهترین‌ها. */
        quick: Boolean = false,
        /** ادامه اسکن متوقف‌شده: این آی‌پی‌ها قبلاً بررسی شده‌اند. */
        skipIps: Set<String> = emptySet(),
        /** سالم‌های پیدا‌شده قبل از توقف، برای ادامه از همان‌جا. */
        seedAlive: List<ResolverResult> = emptyList(),
        onCheckedIp: (String) -> Unit = {},
        /**
         * پایان زودهنگام به انتخاب کاربر: ۱ یعنی بقیه مرحله ۱ رد شود و
         * سالم‌های پیدا‌شده تست عمیق شوند؛ ۲ یعنی بقیه تست عمیق هم رد
         * شود و فقط نتیجه‌های کامل‌شده نهایی شوند.
         */
        finishAtStage: AtomicInteger = AtomicInteger(0)
    ): ScanOutcome {
        val allResolvers = onlyIps?.filter { isValidIpv4(it) }?.distinct()
            ?: withContext(Dispatchers.IO) { loadResolvers(context) }
        // اسکن سریع روی یک‌سوم لیست می‌چرخد تا زودتر تمام شود.
        val scoped = if (quick && onlyIps == null) {
            allResolvers.filterIndexed { index, _ -> index % 3 == 0 }
        } else {
            allResolvers
        }
        val resolvers = scoped.filterNot { it in skipIps }
        val total = resolvers.size
        val checked = AtomicInteger(0)
        val healthy = AtomicInteger(0)
        val skippedStageOne = AtomicInteger(0)
        val skippedStageTwo = AtomicInteger(0)
        val semaphore = Semaphore(CONCURRENCY)
        // سوکت‌های باز نگه داشته می‌شوند تا موقع توقف، همه فوراً بسته شوند
        // و اسکن واقعاً بایستد، نه اینکه تا تایم‌اوت ادامه پیدا کند.
        val activeSockets = ConcurrentHashMap.newKeySet<DatagramSocket>()
        val cancelled = AtomicBoolean(false)
        val cancelHandle = coroutineContext[Job]?.invokeOnCompletion { cause ->
            if (cause == null) return@invokeOnCompletion
            cancelled.set(true)
            activeSockets.forEach { socket ->
                try {
                    socket.close()
                } catch (e: Exception) {
                    // سوکت قبلاً بسته شده است
                }
            }
        }
        // نام‌های تصادفی هر اسکن تا کش ریزالور نتیجه را خراب نکند.
        val nonce = buildString {
            repeat(12) { append("abcdefghijklmnopqrstuvwxyz0123456789".random()) }
        }
        onProgress(1, 0, total, 0)
        try {
            // مرحله ۱: زنده بودن و درستی جواب روی کل لیست
            val alive = coroutineScope {
                resolvers.map { ip ->
                    async(scanDispatcher) {
                        semaphore.withPermit {
                            coroutineContext.ensureActive()
                            if (finishAtStage.get() == 1) {
                                skippedStageOne.incrementAndGet()
                                return@withPermit null
                            }
                            val ping = query(ip, TEST_DOMAIN, TYPE_A, null, TIMEOUT_MS, activeSockets, cancelled)
                                ?.takeIf { it.rcode == RCODE_NOERROR && it.hasA && !it.truncated }
                                ?.pingMs
                            onCheckedIp(ip)
                            val doneCount = checked.incrementAndGet()
                            if (ping != null) {
                                healthy.incrementAndGet()
                                // نمایش زنده وسط اسکن؛ امتیاز در مرحله ۲ می‌آید.
                                onAlive(ResolverResult(ip = ip, pingMs = ping, score = 0, pending = true))
                            }
                            onProgress(1, doneCount, total, healthy.get())
                            if (ping != null) ip to ping else null
                        }
                    }
                }.awaitAll()
            }.filterNotNull()
            // ادامه اسکن: سالم‌های قبل از توقف هم وارد تست عمیق می‌شوند.
            val aliveAll = (seedAlive.map { it.ip to it.pingMs } + alive)
                .distinctBy { it.first }
            val aliveScoped = if (quick) {
                aliveAll.sortedBy { it.second }.take(400)
            } else {
                aliveAll
            }

            // مرحله ۲: تست‌های سازگاری با تونل فقط روی سالم‌ها
            val deepTotal = aliveScoped.size
            val deepChecked = AtomicInteger(0)
            val goodCount = AtomicInteger(0)
            val hijackedCount = AtomicInteger(0)
            val deepSemaphore = Semaphore(DEEP_CONCURRENCY)
            onProgress(2, 0, deepTotal, 0)
            val results = coroutineScope {
                aliveScoped.map { (ip, ping) ->
                    async(scanDispatcher) {
                        deepSemaphore.withPermit {
                            coroutineContext.ensureActive()
                            if (finishAtStage.get() == 2) {
                                skippedStageTwo.incrementAndGet()
                                onProgress(
                                    2, deepChecked.incrementAndGet(),
                                    deepTotal, goodCount.get()
                                )
                                return@withPermit null
                            }
                            val result = deepTest(ip, ping, nonce, activeSockets, cancelled, tunnelDomain)
                            if (result == null) hijackedCount.incrementAndGet()
                            val doneCount = deepChecked.incrementAndGet()
                            if (result != null) {
                                goodCount.incrementAndGet()
                                onFound(result)
                            }
                            onProgress(2, doneCount, deepTotal, goodCount.get())
                            result
                        }
                    }
                }.awaitAll()
            }.filterNotNull()

            val sorted = results.sortedWith(
                compareByDescending<ResolverResult> { it.score }.thenBy { it.pingMs }
            )
            return ScanOutcome(
                results = sorted,
                hijackedCount = hijackedCount.get(),
                partial = skippedStageOne.get() > 0 || skippedStageTwo.get() > 0
            )
        } finally {
            cancelHandle?.dispose()
        }
    }

    /**
     * تست عمیق یک ریزالور سالم. خروجی null یعنی هایجک‌کننده است و حذف می‌شود.
     */
    private fun deepTest(
        ip: String,
        stageOnePingMs: Long,
        nonce: String,
        activeSockets: MutableSet<DatagramSocket>,
        cancelled: AtomicBoolean,
        tunnelDomain: String? = null
    ): ResolverResult? {
        // ۱) NXDOMAIN سالم: دامنه ناموجود باید NXDOMAIN بدهد، نه آی‌پی جعلی.
        val nx = query(
            ip, "nx-$nonce.$TEST_DOMAIN", TYPE_A, null,
            DEEP_TIMEOUT_MS, activeSockets, cancelled
        )
        if (cancelled.get()) return null
        val hijacked = nx != null && nx.rcode == RCODE_NOERROR && nx.hasA
        if (hijacked) return null
        val nxdomainOk = nx != null && nx.rcode == RCODE_NXDOMAIN && !nx.hasA

        // ۲) EDNS: جواب باید رکورد OPT با بافر بزرگ داشته باشد.
        val edns = query(
            ip, TEST_DOMAIN, TYPE_A, EDNS_SIZE,
            DEEP_TIMEOUT_MS, activeSockets, cancelled
        )
        if (cancelled.get()) return null
        val ednsOk = edns != null && edns.rcode == RCODE_NOERROR &&
            edns.hasA && edns.hasOpt && !edns.truncated

        // ۳) نام بلند شبیه ترافیک تونل: دو برچسب بلند تصادفی.
        val longLabel = (nonce + nonce + nonce + nonce).take(45)
        val longName = query(
            ip, "$longLabel.$longLabel.$TEST_DOMAIN", TYPE_A, null,
            DEEP_TIMEOUT_MS, activeSockets, cancelled
        )
        if (cancelled.get()) return null
        // قبول نام بلند یعنی جواب معتبر DNS برگردد (NXDOMAIN یا جواب عادی)،
        // نه تایم‌اوت و نه خطای فرمت.
        val longNameOk = longName != null &&
            (longName.rcode == RCODE_NXDOMAIN || longName.rcode == RCODE_NOERROR)

        // ۴) عبور TXT: برای تونل‌هایی که با رکورد TXT کار می‌کنند.
        val txt = query(
            ip, TEST_DOMAIN, TYPE_TXT, EDNS_SIZE,
            DEEP_TIMEOUT_MS, activeSockets, cancelled
        )
        if (cancelled.get()) return null
        val txtOk = txt != null && txt.rcode == RCODE_NOERROR && txt.hasTxt

        // ۵) دامنه تونل کاربر: کوئری زیردامنه تصادفی باید از ریزالور رد شود و
        // جواب معتبر برگردد؛ این رسیدن به دامنه است، نه تضمین اتصال تونل.
        var domainOk = false
        val cleanDomain = tunnelDomain?.let { cleanDomain(it) }
        if (!cleanDomain.isNullOrEmpty() && isValidDomain(cleanDomain) && !isPublicDomain(cleanDomain)) {
            val domainResponse = query(
                ip, "t-$nonce.$cleanDomain", TYPE_A, null,
                DEEP_TIMEOUT_MS, activeSockets, cancelled
            )
            if (cancelled.get()) return null
            domainOk = domainResponse != null && !domainResponse.truncated &&
                (domainResponse.rcode == RCODE_NXDOMAIN ||
                    domainResponse.rcode == RCODE_NOERROR)
        }

        val bestPing = listOfNotNull(stageOnePingMs, edns?.pingMs).min()
        val score = scoreOf(bestPing, nxdomainOk, ednsOk, longNameOk, txtOk)
        return ResolverResult(
            ip = ip,
            pingMs = bestPing,
            score = score,
            nxdomainOk = nxdomainOk,
            ednsOk = ednsOk,
            longNameOk = longNameOk,
            txtOk = txtOk,
            domainOk = domainOk
        )
    }

    /**
     * امتیاز ۰ تا ۱۰۰: پینگ ۳۰، درستی جواب ۲۰، NXDOMAIN سالم ۲۰،
     * EDNS دوازده، نام بلند ۱۰، TXT هشت.
     */
    private fun scoreOf(
        pingMs: Long,
        nxdomainOk: Boolean,
        ednsOk: Boolean,
        longNameOk: Boolean,
        txtOk: Boolean
    ): Int {
        val pingScore = when {
            pingMs <= 50 -> 30
            pingMs <= 100 -> 26
            pingMs <= 200 -> 20
            pingMs <= 400 -> 14
            pingMs <= 800 -> 8
            else -> 4
        }
        var score = pingScore + 20
        if (nxdomainOk) score += 20
        if (ednsOk) score += 12
        if (longNameOk) score += 10
        if (txtOk) score += 8
        return score.coerceIn(0, 100)
    }

    private data class DnsResponse(
        val pingMs: Long,
        val rcode: Int,
        val truncated: Boolean,
        val hasA: Boolean,
        val hasTxt: Boolean,
        val hasOpt: Boolean
    )

    /**
     * یک کوئری DNS روی UDP 53. جواب فقط وقتی قبول است که از خود همان
     * ریزالور آمده باشد و سؤالش همان سؤال ما باشد؛ پکت جعلی رد می‌شود و
     * تا پایان مهلت منتظر جواب واقعی می‌مانیم.
     */
    private fun query(
        ip: String,
        domain: String,
        qtype: Int,
        ednsSize: Int?,
        timeoutMs: Int,
        activeSockets: MutableSet<DatagramSocket>,
        cancelled: AtomicBoolean
    ): DnsResponse? {
        if (cancelled.get()) return null
        val id = Random.nextInt(0, 65536)
        val queryBytes = buildQuery(id, domain, qtype, ednsSize)
        var socket: DatagramSocket? = null
        return try {
            val address = InetAddress.getByName(ip)
            socket = DatagramSocket()
            activeSockets.add(socket)
            if (cancelled.get()) return null
            // سوکت متصل فقط پکت از خود همین ریزالور و پورت ۵۳ را قبول می‌کند.
            socket.connect(address, 53)
            val startedAt = System.nanoTime()
            socket.send(DatagramPacket(queryBytes, queryBytes.size, address, 53))
            val deadlineMs = System.currentTimeMillis() + timeoutMs
            while (true) {
                val remaining = (deadlineMs - System.currentTimeMillis()).toInt()
                if (remaining <= 0) return null
                socket.soTimeout = remaining
                val buffer = ByteArray(4096)
                val receivePacket = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(receivePacket)
                } catch (e: SocketTimeoutException) {
                    return null
                }
                val pingMs = (System.nanoTime() - startedAt) / 1_000_000
                val parsed = parseResponse(buffer, receivePacket.length, id, domain, qtype)
                if (parsed != null) return parsed.copy(pingMs = pingMs)
            }
            @Suppress("UNREACHABLE_CODE")
            null
        } catch (e: Exception) {
            null
        } finally {
            socket?.let {
                activeSockets.remove(it)
                it.close()
            }
        }
    }

    private fun buildQuery(id: Int, domain: String, qtype: Int, ednsSize: Int?): ByteArray {
        val out = ByteArrayOutputStream()
        // سربرگ DNS: شناسه، فلگ‌ها (درخواست بازگشتی)، یک سؤال
        out.write((id shr 8) and 0xFF)
        out.write(id and 0xFF)
        out.write(0x01) // RD
        out.write(0x00)
        out.write(0x00); out.write(0x01) // QDCOUNT = 1
        out.write(0x00); out.write(0x00) // ANCOUNT
        out.write(0x00); out.write(0x00) // NSCOUNT
        if (ednsSize != null) {
            out.write(0x00); out.write(0x01) // ARCOUNT = 1 (OPT)
        } else {
            out.write(0x00); out.write(0x00) // ARCOUNT
        }
        // نام دامنه به صورت برچسب‌های طول‌دار
        domain.split(".").forEach { label ->
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0x00)
        out.write((qtype shr 8) and 0xFF); out.write(qtype and 0xFF)
        out.write(0x00); out.write(0x01) // QCLASS = IN
        if (ednsSize != null) {
            // رکورد OPT: نام ریشه، نوع ۴۱، اندازه بافر در فیلد کلاس
            out.write(0x00)
            out.write(0x00); out.write(TYPE_OPT)
            out.write((ednsSize shr 8) and 0xFF); out.write(ednsSize and 0xFF)
            out.write(0x00); out.write(0x00); out.write(0x00); out.write(0x00) // TTL
            out.write(0x00); out.write(0x00) // RDLEN = 0
        }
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

    private fun parseResponse(
        data: ByteArray,
        length: Int,
        expectedId: Int,
        expectedDomain: String,
        expectedQtype: Int
    ): DnsResponse? {
        if (length < 12) return null
        if (u16(data, 0) != expectedId) return null
        val flags = u16(data, 2)
        val isResponse = (flags and 0x8000) != 0
        val opcode = (flags shr 11) and 0x0F
        val truncated = (flags and 0x0200) != 0
        val rcode = flags and 0x000F
        if (!isResponse || opcode != 0) return null

        val questionCount = u16(data, 4)
        val answerCount = u16(data, 6)
        val authorityCount = u16(data, 8)
        val additionalCount = u16(data, 10)
        if (questionCount < 1) return null

        // سؤال داخل جواب باید همان سؤال ما باشد.
        var offset = 12
        repeat(questionCount) { index ->
            val (name, next) = readName(data, length, offset) ?: return null
            if (next + 4 > length) return null
            if (index == 0) {
                if (!name.equals(expectedDomain, ignoreCase = true)) return null
                if (u16(data, next) != expectedQtype || u16(data, next + 2) != CLASS_IN) {
                    return null
                }
            }
            offset = next + 4
        }

        var hasA = false
        var hasTxt = false
        var hasOpt = false

        // هر سه بخش جواب، مرجع و اضافی خوانده می‌شوند تا OPT هم پیدا شود.
        val sections = listOf(answerCount, authorityCount, additionalCount)
        sections.forEachIndexed { sectionIndex, count ->
            repeat(count) {
                val (_, next) = readName(data, length, offset) ?: return null
                if (next + 10 > length) return null
                val type = u16(data, next)
                val recordClass = u16(data, next + 2)
                val rdLength = u16(data, next + 8)
                val rdataStart = next + 10
                if (rdataStart + rdLength > length) return null
                if (sectionIndex == 0) {
                    if (type == TYPE_A && recordClass == CLASS_IN && rdLength == 4) hasA = true
                    if (type == TYPE_TXT && recordClass == CLASS_IN && rdLength > 0) hasTxt = true
                }
                if (type == TYPE_OPT) hasOpt = true
                offset = rdataStart + rdLength
            }
        }

        return DnsResponse(
            pingMs = 0,
            rcode = rcode,
            truncated = truncated,
            hasA = hasA,
            hasTxt = hasTxt,
            hasOpt = hasOpt
        )
    }
}
