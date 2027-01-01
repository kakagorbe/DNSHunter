package com.dnshunter.app

import android.content.Context
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.coroutineContext
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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
    /**
     * برای دامنه تونل کاربر تأیید شده: جواب واقعی از مسیر همان دامنه
     * برگشته است (فقط وقتی دامنه داده شده). دست‌دادن کامل تونل نیست.
     */
    val domainOk: Boolean = false,
    /** چند تست دامنه‌ای قبول شده از چند تست (۰ یعنی دامنه‌ای داده نشده). */
    val domainProbesPassed: Int = 0,
    val domainProbesTotal: Int = 0,
    /** پینگ واقعی تا دامنه تونل؛ منفی یعنی اندازه گرفته نشده. */
    val domainPingMs: Long = -1,
    /** مرحله ۱ پیدا شده ولی هنوز تست عمیق و امتیاز ندارد. */
    val pending: Boolean = false,
    /** فقط در مرحله سخت‌گیرانه دامنه‌ای اندازه گرفته می‌شود. */
    val stableOk: Boolean = false,
    /** درصد پاسخ‌های گم‌شده در تست سخت؛ منفی یعنی اندازه گرفته نشده. */
    val lossPercent: Int = -1,
    /** نوسان زمان پاسخ در تست سخت؛ منفی یعنی اندازه گرفته نشده. */
    val jitterMs: Long = -1,
    val strictPassed: Int = 0,
    val strictTotal: Int = 0
) {
    /** بدون دامنه تونل، مرحله سخت‌گیرانه اصلاً اجرا نشده است. */
    val strictSkipped: Boolean
        get() = !pending && domainProbesTotal == 0 && strictTotal == 0

    val quality: String
        get() = when {
            strictSkipped -> "پاسخ‌دهنده"
            domainOk && score >= 85 && nxdomainOk && ednsOk && longNameOk && txtOk && stableOk -> "عالی"
            domainOk && score >= 65 -> "خوب"
            else -> "متوسط"
        }
}

data class ScanOutcome(
    val results: List<ResolverResult>,
    val hijackedCount: Int,
    /** کاربر زودتر پایان داده و فقط پیدا‌شده‌های تا همان لحظه آمده‌اند. */
    val partial: Boolean = false,
    /** دامنه تونل وارد نشده، پس مرحله سخت‌گیرانه رد شده است. */
    val strictSkipped: Boolean = false,
    /** تعداد سالم عادی خواسته‌شده کامل شده و بقیه لیست تست نشده است. */
    val targetReached: Boolean = false
)

/** وضعیت ساده شبکه قبل از اسکن؛ جزئیات تخصصی فقط داخل تریگر اختیاری می‌آید. */
data class NetworkCheck(
    val udp53Ok: Boolean,
    val tcp53Ok: Boolean,
    val currentDns: List<String>,
    /** clean = هایجک دیده نشد، suspicious = جواب جعلی، unknown = معلوم نشد. */
    val hijackState: String,
    val pingMs: Long = -1
)

/** یک DNS معروف برای تست سریع جدا از اسکن کامل. */
data class FamousDns(val name: String, val ip: String, val result: ResolverResult?)

/** جواب واقعی یک ریزالور برای بخش تخصصی اختیاری نتیجه. */
data class ResolverAnswerDetail(val lines: List<String>)

/**
 * اسکن:
 * مرحله ۱ روی کل لیست: زنده بودن، درستی جواب و پینگ.
 * مرحله ۲ سخت‌گیرانه فقط وقتی دامنه تونل وارد شده باشد: NXDOMAIN و
 * تشخیص هایجک، EDNS، نام‌های بلند، عبور TXT/NULL، پایداری و افت پاسخ،
 * و پروب‌های رمزگذاری‌شده زیر همان دامنه. بدون دامنه این مرحله رد
 * می‌شود و نتیجه فقط «پاسخ‌دهنده» است، نه تأییدشده برای تونل.
 * ایده سخت‌گیری و رتبه‌بندی از findns و StormDNS (MIT) و در حد ایده از
 * Unbar (GPL؛ بدون کپی کد) گرفته شده است.
 * ریزالوری که برای دامنه ناموجود آی‌پی جعلی بدهد هایجک‌کننده است و
 * هرگز وارد لیست خوب نمی‌شود.
 */
object DnsScanner {

    private const val CONCURRENCY = 160
    private const val DEEP_CONCURRENCY = 40
    // پرسش‌های دامنه هم‌زمان کمترند؛ صد ریزالور هم‌زمان روی دیتای گوشی
    // باعث گم‌شدن پکت و محدودیت نرخ ریزالور می‌شود و همه ۰ از ۱۰ می‌شوند.
    private val domainProbeSemaphore = java.util.concurrent.Semaphore(10)
    private const val TIMEOUT_MS = 2000
    private const val DEEP_TIMEOUT_MS = 1800
    private const val TEST_DOMAIN = "example.com"
    private const val EDNS_SIZE = 1232

    private const val TYPE_A = 1
    private const val TYPE_NS = 2
    private const val TYPE_SOA = 6
    private const val TYPE_NULL = 10
    private const val TYPE_TXT = 16
    private const val TYPE_CNAME = 5
    private const val TYPE_OPT = 41
    private const val CLASS_IN = 1
    private const val RCODE_NOERROR = 0
    private const val RCODE_NXDOMAIN = 3
    private const val RCODE_FORMERR = 1
    private const val RCODE_SERVFAIL = 2
    private const val RCODE_REFUSED = 5

    /** فایل لیست به‌روزشده از اینترنت؛ اگر باشد جای لیست داخلی را می‌گیرد. */
    fun updatedListFile(context: Context): java.io.File =
        java.io.File(context.filesDir, "resolvers_updated.txt")

    fun loadResolvers(context: Context): List<String> {
        // اول لیست به‌روزشده از اینترنت، وگرنه لیست داخلی برنامه.
        try {
            val updated = updatedListFile(context)
            if (updated.exists()) {
                val ips = parseIps(updated.readText().take(2_000_000))
                if (ips.size >= 100) return ips
            }
        } catch (e: Exception) {
            // لیست داخلی استفاده می‌شود.
        }
        return try {
            context.assets.open("resolvers.txt").bufferedReader().useLines { lines ->
                lines.map { it.trim() }
                    .filter { isValidIpv4(it) && !isPrivateOrReserved(ipToLong(it) ?: 0L) }
                    .distinct()
                    .toList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** بسته آماده آفلاین؛ از همان لیست داخلی برنامه ساخته می‌شود و اینترنت نمی‌خواهد. */
    data class ResolverPack(
        val id: String,
        val title: String,
        val detail: String,
        val ips: List<String>
    )

    /**
     * بسته‌های رنج آفلاین از لیست داخلی (۸٬۶۸۰ ریزالور شناخته‌شده):
     * همه، سبک (یکی از هر رنج /24)، رنج‌های پرتراکم به‌صورت کامل
     * (هر /24 که دست‌کم ۱۰ ریزالور شناخته‌شده دارد، هر ۲۵۴ نشانی‌اش)
     * و پرجمعیت‌ترین رنج‌های /16. نام اپراتور روی رنج‌ها نمی‌گذاریم،
     * چون انتساب مطمئن و آزاد برایشان نداریم؛ فقط خود رنج گفته می‌شود.
     */
    fun loadEmbeddedResolvers(context: Context): List<String> = try {
        context.assets.open("resolvers.txt").bufferedReader().useLines { lines ->
            lines.map { it.trim() }.filter { isValidIpv4(it) && !isPrivateOrReserved(ipToLong(it) ?: 0L) }.distinct().toList()
        }
    } catch (_: Exception) { emptyList() }

    fun offlinePacks(context: Context): List<ResolverPack> {
        // بسته آفلاین همیشه از لیست داخلی است، نه فایل به‌روزشده اینترنتی.
        val all = loadEmbeddedResolvers(context)
        if (all.isEmpty()) return emptyList()
        fun prefix(ip: String, parts: Int) = ip.split('.').take(parts).joinToString(".")
        val by24 = all.groupBy { prefix(it, 3) }
        val dense = by24.filterValues { it.size >= 10 }
        val denseIps = dense.keys.sorted().take(78).flatMap { net ->
            (1..254).map { host -> "$net.$host" }
        }
        val packs = mutableListOf(
            ResolverPack("all", "همه رنج‌ها", "همه ریزالورهای شناخته‌شده داخل برنامه", all),
            ResolverPack(
                "light", "بسته سبک",
                "از هر رنج /24 یک ریزالور؛ اسکن سریع‌تر",
                by24.values.map { ips -> ips[(System.currentTimeMillis() / 86400000L).toInt().mod(ips.size)] }
            ),
            ResolverPack(
                "dense", "رنج‌های پرتراکم کامل",
                "${dense.size} رنج /24 پرجمعیت، هر ۲۵۴ نشانی هر رنج؛ اسکن طولانی‌تر",
                denseIps
            )
        )
        all.groupBy { prefix(it, 2) }.entries
            .sortedByDescending { it.value.size }
            .take(8)
            .forEach { (net, ips) ->
                packs.add(
                    ResolverPack(
                        "net-$net", "رنج $net.*",
                        "ریزالورهای شناخته‌شده همین رنج", ips
                    )
                )
            }
        return packs
    }

    /** نتیجه خواندن لیست واردشده؛ برای پیش‌نمایش و هشدار ساده به کاربر. */
    data class ImportResult(
        val ips: List<String>,
        val rangeCount: Int = 0,
        val skippedPrivate: Int = 0,
        val skippedPort: Int = 0,
        val truncated: Boolean = false
    )

    /** سقف امن گوشی؛ رنج بزرگ‌تر بریده و به کاربر گفته می‌شود. */
    const val MAX_IMPORTED = 50000

    /**
     * کد کوتاه پیامکی لیست ریزالورها برای اینترنت ملی و وقتی فقط پیامک
     * کار می‌کند. قالب خودمان است: DH1:<تعداد>:<base64url آی‌پی‌ها+CRC>.
     * هر آی‌پی چهار بایت است؛ ۱۰ تای بهترین در یک پیامک جا می‌شود و
     * گیرنده همان کد را در «وارد کردن» می‌چسباند. ایده از Network Checker
     * است، بدون کپی کد (آن پروژه GPL است).
     */
    fun encodeSmsList(ips: List<String>): String {
        val clean = ips.filter { isValidIpv4(it) && !isPrivateOrReserved(ipToLong(it) ?: 0L) }
            .distinct().take(100)
        if (clean.isEmpty()) return ""
        val bytes = ByteArray(clean.size * 4 + 2)
        clean.forEachIndexed { index, ip ->
            val value = ipToLong(ip) ?: 0L
            for (shiftIndex in 0..3) {
                bytes[index * 4 + shiftIndex] = ((value shr (24 - shiftIndex * 8)) and 0xFF).toByte()
            }
        }
        val crc = crc16(bytes, clean.size * 4)
        bytes[clean.size * 4] = ((crc shr 8) and 0xFF).toByte()
        bytes[clean.size * 4 + 1] = (crc and 0xFF).toByte()
        val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        return "DH1:${clean.size}:$encoded"
    }

    fun decodeSmsList(text: String): List<String> {
        val match = Regex("""DH1:(\d{1,3}):([A-Za-z0-9_-]+)""").find(text) ?: return emptyList()
        val count = match.groupValues[1].toIntOrNull() ?: return emptyList()
        if (count !in 1..100) return emptyList()
        return try {
            val bytes = Base64.getUrlDecoder().decode(match.groupValues[2])
            if (bytes.size != count * 4 + 2) return emptyList()
            val expectedCrc = ((bytes[count * 4].toInt() and 0xFF) shl 8) or
                (bytes[count * 4 + 1].toInt() and 0xFF)
            if (crc16(bytes, count * 4) != expectedCrc) return emptyList()
            (0 until count).map { index ->
                var value = 0L
                for (offset in 0..3) {
                    value = (value shl 8) or (bytes[index * 4 + offset].toLong() and 0xFF)
                }
                longToIp(value)
            }.filter { !isPrivateOrReserved(ipToLong(it) ?: 0L) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * متن چسبانده‌شده در کادر وارد کردن را تمیز می‌کند تا متن اضافه پیامک
     * یا گزارش داخل کادر نماند و فارسی/انگلیسی جابه‌جا دیده نشود:
     * کد پیامکی معتبر DH1 فقط خودش می‌ماند، نشانی https فقط خودش، و در
     * متن‌های دیگر فقط آی‌پی و رنج‌ها خط‌به‌خط می‌مانند. اگر هنوز چیزی
     * کامل نشده باشد (مثلاً کاربر وسط تایپ است) متن دست نمی‌خورد.
     */
    fun cleanImportText(raw: String): String {
        if (raw.isBlank()) return raw
        val normalized = raw.map { ch ->
            when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                '٫', '۔' -> '.'
                else -> ch
            }
        }.joinToString("")
        val sms = Regex("""DH1:\d{1,3}:[A-Za-z0-9_-]+""").find(normalized)
        if (sms != null && decodeSmsList(sms.value).isNotEmpty()) return sms.value
        val url = Regex("""https://[^\s"'<>]+""").find(normalized)
        if (url != null && normalized.trim() != url.value) return url.value.trimEnd('.', ',', ';', ')', ']')
        val ip = """(?:\d{1,3}\.){3}\d{1,3}"""
        val token = Regex(
            """(?<![\d.])$ip\s*/\s*\d{1,2}(?![\d.])|(?<![\d.])$ip\s*-\s*$ip(?![\d.])|(?<![\d.])$ip\s*-\s*\d{1,3}(?!\d|\.)|(?<![\d.])$ip\s*:\s*\d{1,5}(?!\d)|(?<![\d.])$ip(?![\d.])"""
        )
        val tokens = token.findAll(normalized).map { it.value.replace(Regex("""\s+"""), "") }.toList()
        if (tokens.isEmpty()) return raw
        val withoutTokens = token.replace(normalized, " ")
        val hasExtraWords = withoutTokens.any { it.isLetter() }
        return if (hasExtraWords) tokens.joinToString("\n") else raw
    }

    private fun crc16(bytes: ByteArray, length: Int): Int {
        var crc = 0xFFFF
        for (index in 0 until length) {
            crc = crc xor ((bytes[index].toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if (crc and 0x8000 != 0) ((crc shl 1) xor 0x1021) and 0xFFFF
                else (crc shl 1) and 0xFFFF
            }
        }
        return crc
    }

    /**
     * لیست واردشده را از هر قالبی می‌خواند: آی‌پی تکی، رنج CIDR مثل
     * 185.51.200.0/24، رنج خط تیره 1.2.3.1-1.2.3.50 یا کوتاه 1.2.3.1-50،
     * آی‌پی:53، جداکننده کاما/نقطه‌ویرگول/فاصله/خط، کامنت # و //،
     * متن CSV و JSON، ارقام فارسی و عربی. ایده قالب‌ها از findns و
     * StormDNS و Unbar و dnscan؛ کد از خودمان است. آی‌پی خصوصی و
     * رزروشده و پورت غیر ۵۳ رد می‌شود و تکراری‌ها حذف می‌شوند.
     */
    fun parseImport(raw: String): ImportResult {
        val inputTruncated = raw.length > 2_000_000
        var text = raw.take(2_000_000).map { ch ->
            when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                '٫', '۔' -> '.'
                '،' -> ','
                '؛' -> ';'
                else -> ch
            }
        }.joinToString("")
        text = text.lineSequence().joinToString("\n") { line ->
            var out = line.substringBefore('#')
            val idx = out.indexOf("//")
            if (idx == 0 || (idx > 0 && out[idx - 1].isWhitespace())) {
                out = out.substring(0, idx)
            }
            out
        }
        val ip = """(?:\d{1,3}\.){3}\d{1,3}"""
        val token = Regex(
            """(?<![\d.])($ip)\s*/\s*(\d{1,2})(?![\d.])|(?<![\d.])($ip)\s*-\s*($ip)(?![\d.])|(?<![\d.])($ip)\s*-\s*(\d{1,3})(?!\d|\.)|(?<![\d.])($ip)\s*:\s*(\d{1,5})(?!\d)|(?<![\d.])($ip)(?![\d.])"""
        )
        val found = LinkedHashSet<String>()
        var ranges = 0
        var skippedPrivate = 0
        var skippedPort = 0
        var truncated = inputTruncated

        fun addOne(value: Long) {
            if (found.size >= MAX_IMPORTED) { truncated = true; return }
            if (isPrivateOrReserved(value)) { skippedPrivate++; return }
            found.add(longToIp(value))
        }
        var workBudget = 250_000L
        fun addRange(start: Long, end: Long) {
            if (end < start) return
            ranges++
            var v = start
            while (v <= end) {
                if (found.size >= MAX_IMPORTED || workBudget <= 0) {
                    truncated = true; return
                }
                workBudget--
                addOne(v)
                v++
            }
        }

        // کد پیامکی DNS Hunter هم مثل لیست عادی وارد می‌شود.
        decodeSmsList(text).forEach { ip -> ipToLong(ip)?.let { addOne(it) } }

        for (m in token.findAll(text)) {
            val g = m.groupValues
            when {
                g[1].isNotEmpty() -> {
                    val base = ipToLong(g[1]) ?: continue
                    val prefix = g[2].toIntOrNull() ?: continue
                    if (prefix !in 0..32) continue
                    val size = 1L shl (32 - prefix)
                    val network = base and (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
                    if (prefix <= 30) addRange(network + 1, network + size - 2)
                    else addRange(network, network + size - 1)
                }
                g[3].isNotEmpty() -> {
                    val a = ipToLong(g[3]) ?: continue
                    val b = ipToLong(g[4]) ?: continue
                    addRange(minOf(a, b), maxOf(a, b))
                }
                g[5].isNotEmpty() -> {
                    val a = ipToLong(g[5]) ?: continue
                    val last = g[6].toIntOrNull() ?: continue
                    if (last !in 0..255) continue
                    val b = (a and 0xFFFFFF00L) or last.toLong()
                    addRange(minOf(a, b), maxOf(a, b))
                }
                g[7].isNotEmpty() -> {
                    val a = ipToLong(g[7]) ?: continue
                    if (g[8].toIntOrNull() == 53) addOne(a) else skippedPort++
                }
                g[9].isNotEmpty() -> {
                    val a = ipToLong(g[9]) ?: continue
                    addOne(a)
                }
            }
            if (truncated && found.size >= MAX_IMPORTED) break
        }
        return ImportResult(found.toList(), ranges, skippedPrivate, skippedPort, truncated)
    }

    private fun ipToLong(value: String): Long? {
        if (!isValidIpv4(value)) return null
        return value.split(".").fold(0L) { acc, part -> (acc shl 8) or part.toLong() }
    }

    private fun longToIp(value: Long): String =
        listOf(24, 16, 8, 0).joinToString(".") { ((value shr it) and 0xFF).toString() }

    fun isPrivateOrReserved(value: Long): Boolean {
        val a = (value shr 24) and 0xFF
        val b = (value shr 16) and 0xFF
        val c = (value shr 8) and 0xFF
        return a == 0L || a == 10L || a == 127L || a >= 224L ||
            (a == 169L && b == 254L) || (a == 172L && b in 16L..31L) ||
            (a == 192L && b == 168L) || (a == 100L && b in 64L..127L) ||
            (a == 192L && b == 0L) || (a == 198L && (b == 18L || b == 19L)) ||
            (a == 192L && b == 88L && c == 99L) ||
            (a == 192L && b == 0L && c == 2L) ||
            (a == 198L && b == 51L && c == 100L) ||
            (a == 203L && b == 0L && c == 113L)
    }

    /** آی‌پی‌های معتبر را از هر متنی بیرون می‌کشد؛ تکراری‌ها حذف می‌شوند. */
    fun parseIps(text: String): List<String> = parseImport(text).ips

    private fun cleanPlainDomain(value: String): String {
        var domain = value.trim().trim('"', '\'', ',', ';').lowercase()
        domain = domain.removePrefix("https://").removePrefix("http://")
        domain = domain.substringBefore("/").substringBefore("?").substringBefore("#")
        if ('@' in domain) domain = domain.substringAfterLast('@')
        // پورت احتمالی کانفیگ جزو دامنه نیست.
        if (domain.count { it == ':' } == 1) domain = domain.substringBefore(':')
        return domain.trim().trim('"', '\'', ',', ';').trimEnd('.')
    }

    /** طرح‌های لینک کانفیگ تونل‌های DNS شناخته‌شده. */
    private val tunnelConfigSchemes = listOf(
        "soar", "unbar", "slipnet", "dnst", "dnstt", "vaydns", "noizdns",
        "slipstream", "masterdns", "stormdns", "cottendns", "whitedns",
        "netmod", "iodine", "dns2tcp", "thefeed"
    )

    private val tunnelDomainKeys = listOf(
        "domain", "domains", "zone", "zones", "tunnelDomain", "tunnel_domain",
        "tunnelZone", "tunnel_zone", "serverDomain", "server_domain",
        "dnsDomain", "dns_domain", "tunnelHost", "tunnel_host"
    )

    /** ورودی شبیه کانفیگ کامل است، نه یک دامنه ساده که کاربر تایپ می‌کند. */
    fun looksLikeConfig(value: String): Boolean {
        val text = value.trim()
        val lower = text.lowercase()
        if (tunnelConfigSchemes.any { lower.contains("$it://") }) return true
        if (text.contains('{') || text.length > 253) return true
        return tunnelDomainKeys.any { key ->
            Regex("""(?i)(?:^|[\s,{?&#\-])"?$key"?\s*[:=]""").containsMatchIn(text)
        }
    }

    private fun decodeConfigPayload(payload: String): String? {
        val compact = payload.filterNot { it.isWhitespace() }
            .replace('-', '+').replace('_', '/')
        if (compact.length < 16 || !compact.all {
                it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == '+' || it == '/' || it == '='
            }
        ) return null
        val padded = compact + "=".repeat((4 - compact.length % 4) % 4)
        return try {
            String(Base64.getDecoder().decode(padded), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun percentDecode(value: String): String {
        if ('%' !in value) return value
        return try {
            java.net.URLDecoder.decode(value.replace("+", "%2B"), Charsets.UTF_8.name())
        } catch (_: Exception) {
            value
        }
    }

    private fun firstDomainValue(value: String): String? {
        val first = percentDecode(value.replace("\\/", "/"))
            .split(Regex("""[\s,;]+""")).firstOrNull().orEmpty()
        val domain = cleanPlainDomain(first)
        return domain.takeIf { isValidPlainDomain(it) }
    }

    /**
     * دامنه تونل را از دامنه ساده یا کانفیگ همه تونل‌های DNS بیرون می‌کشد:
     * لینک‌های soar/unbar/slipnet/dnst/dnstt/vaydns/noizdns/slipstream/
     * masterdns/stormdns/cottendns و مانند آن‌ها، چه دامنه در خود لینک باشد،
     * چه در بخش Base64، JSON، TOML یا پارامترهای لینک. فقط دامنه برگردانده
     * می‌شود؛ خود کانفیگ و کلیدش هیچ‌جا ذخیره نمی‌شود.
     */
    fun extractTunnelDomain(value: String): String? {
        val text = value.trim().take(200_000)
        if (text.isEmpty()) return null

        val candidates = linkedSetOf(text, text.replace("\\\"", "\""))
        val hostDomains = mutableListOf<String>()

        // لینک‌ها ممکن است داخل متن یا داخل بخش رمزگذاری‌شده کانفیگ دیگری باشند؛
        // چند دور بازشان می‌کنیم تا کانفیگ تو در تو هم دامنه‌اش پیدا شود.
        repeat(3) {
            val snapshot = candidates.toList()
            for (candidate in snapshot) {
                val compact = candidate.filterNot { it.isWhitespace() }
                Regex("""(?i)\b([a-z][a-z0-9+.-]*)://([A-Za-z0-9\-._~:/?#\[\]@!$&'()*+,;=%]+)""")
                    .findAll(compact)
                    .forEach { match ->
                        val scheme = match.groupValues[1].lowercase()
                        val rest = match.groupValues[2].trimEnd(')', ']', '}', ',', ';')
                        val beforeFragment = rest.substringBefore('#')
                        val query = beforeFragment.substringAfter('?', "")
                        val authorityAndPath = beforeFragment.substringBefore('?')
                        val authority = authorityAndPath.substringBefore('/')

                        // پارامتر دامنه در لینک، مثل masterdns://...?domains=t.example.com
                        if (query.isNotEmpty()) candidates.add("?$query")

                        // فرم میزبان‌دار، مثل dnst://t.example.com/dnstt/socks?...
                        // یا masterdns://key@t.example.com?...؛ بخش Base64 نقطه ندارد
                        // و به‌اشتباه دامنه گرفته نمی‌شود.
                        if (scheme in tunnelConfigSchemes) {
                            firstDomainValue(authority.substringAfterLast('@'))
                                ?.let(hostDomains::add)
                        }

                        // فرم Base64-JSON و JSON درصدی، مثل soar/unbar/slipnet/
                        // masterdns/stormdns/cottendns و dnst.
                        val payload = percentDecode(authorityAndPath)
                        decodeConfigPayload(payload)?.let(candidates::add)
                        if (payload.contains('{')) candidates.add(payload)
                    }

                // گاهی فقط بخش رمزگذاری‌شده کانفیگ کپی می‌شود، بدون پیشوند لینک.
                Regex("""[A-Za-z0-9+/=_-]{40,}""").findAll(candidate).forEach { match ->
                    decodeConfigPayload(match.value)?.let { decoded ->
                        if (decoded.contains('{') || decoded.contains("://") ||
                            tunnelDomainKeys.any { decoded.contains(it, ignoreCase = true) }
                        ) {
                            candidates.add(decoded)
                        }
                    }
                }
            }
        }

        for (key in tunnelDomainKeys) {
            val patterns = listOf(
                // JSON/TOML رشته‌ای: "domain": "t.example.com" یا DOMAINS = "t.example.com"
                Regex(""""$key"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE),
                // JSON/TOML آرایه‌ای: "domains": ["t.example.com", ...]
                Regex(""""$key"\s*:\s*\[\s*"([^"]+)"""", RegexOption.IGNORE_CASE),
                Regex("""(?i)(?:^|[\s,{])$key\s*=\s*\[\s*"?([A-Za-z0-9.-]+)"""),
                // متن، TOML، پارامتر لینک و دستور: domain=t... / --domain t... / zone: t...
                Regex("""(?i)(?:^|[\s,{?&#])--?$key\s*(?:[:=]\s*|\s+)"?([A-Za-z0-9.-]+)"""),
                Regex("""(?i)(?:^|[\s,{?&#])$key\s*[:=]\s*"?([A-Za-z0-9.-]+)""")
            )
            for (candidate in candidates) {
                for (pattern in patterns) {
                    for (match in pattern.findAll(candidate)) {
                        firstDomainValue(match.groupValues[1])?.let { return it }
                    }
                }
            }
        }

        hostDomains.firstOrNull()?.let { return it }

        // دستور آماده کلاینت، مثل dnstt-client ... t.example.com 8.8.8.8
        val lower = text.lowercase()
        val protocolWords = listOf(
            "dnstt", "vaydns", "noizdns", "slipstream", "masterdns",
            "stormdns", "cottendns", "soar", "unbar", "slipnet", "whitedns"
        )
        if (protocolWords.any { lower.contains(it) }) {
            Regex("""(?i)\b(?:[a-z0-9-]+\.)+[a-z]{2,}\b""").findAll(text).forEach { match ->
                val domain = cleanPlainDomain(match.value)
                val fileLike = listOf(".toml", ".json", ".txt", ".exe", ".apk", ".sh")
                    .any { domain.endsWith(it) }
                if (!fileLike && isValidPlainDomain(domain) && !isPublicPlainDomain(domain)) {
                    return domain
                }
            }
        }

        // لینک اشتراک/صفحه وب دامنه تونل نیست؛ فقط دامنه ساده یا نشانی بدون مسیر قبول است.
        if (Regex("""(?i)^https?://[^/\s]+/.+""").containsMatchIn(text)) return null
        val plain = cleanPlainDomain(text)
        return plain.takeIf { !looksLikeConfig(text) && isValidPlainDomain(it) }
    }

    fun cleanDomain(value: String): String =
        extractTunnelDomain(value) ?: cleanPlainDomain(value)

    fun isValidDomain(value: String): Boolean = isValidPlainDomain(cleanDomain(value))

    private fun isValidPlainDomain(value: String): Boolean {
        val domain = cleanPlainDomain(value)
        if (domain.isEmpty() || domain.length > 253 || !domain.contains('.')) return false
        if (isValidIpv4(domain)) return false
        val labels = domain.split(".")
        if (labels.last().all { it.isDigit() }) return false
        return labels.all { label ->
            label.isNotEmpty() && label.length <= 63 &&
                label.all { it in 'a'..'z' || it in '0'..'9' || it == '-' } &&
                !label.startsWith("-") && !label.endsWith("-")
        }
    }

    fun isPublicDomain(value: String): Boolean =
        isPublicPlainDomain(cleanDomain(value))

    private fun isPublicPlainDomain(value: String): Boolean {
        val domain = cleanPlainDomain(value).removePrefix("www.")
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

    /**
     * بررسی ساده قبل از اسکن، با ایده از Network Checker و کد خودمان:
     * UDP و TCP پورت ۵۳، DNS فعلی گوشی و نشانه هایجک. خروجی برای کاربر
     * ساده یک‌خطی است؛ عدد و جزئیاتش در تریگر تخصصی اختیاری نشان داده می‌شود.
     */
    suspend fun checkNetwork(currentDns: List<String>): NetworkCheck = coroutineScope {
        val sockets = ConcurrentHashMap.newKeySet<DatagramSocket>()
        val cancelled = AtomicBoolean(false)
        val nonce = Random.nextInt(1_000_000_000).toString(36)
        val udpDeferred = listOf("1.1.1.1", "8.8.8.8").map { ip ->
            async(Dispatchers.IO) {
                query(ip, TEST_DOMAIN, TYPE_A, EDNS_SIZE, 1800, sockets, cancelled)
                    ?.takeIf { it.rcode == RCODE_NOERROR && it.hasA && !it.truncated }
            }
        }
        val tcpDeferred = async(Dispatchers.IO) {
            tcpDnsWorks("8.8.8.8") || tcpDnsWorks("1.1.1.1")
        }
        val hijackTarget = currentDns.firstOrNull { isValidIpv4(it) } ?: "8.8.8.8"
        val hijackDeferred = async(Dispatchers.IO) {
            query(
                hijackTarget, "nx-$nonce.$TEST_DOMAIN", TYPE_A, null,
                1800, sockets, cancelled
            )
        }
        val udpAnswers = udpDeferred.awaitAll().filterNotNull()
        val nx = hijackDeferred.await()
        val hijackState = when {
            nx == null || nx.truncated -> "unknown"
            nx.rcode == RCODE_NOERROR && (nx.hasA || nx.hasCname) -> "suspicious"
            nx.rcode == RCODE_NXDOMAIN && !nx.hasA -> "clean"
            else -> "unknown"
        }
        NetworkCheck(
            udp53Ok = udpAnswers.isNotEmpty(),
            tcp53Ok = tcpDeferred.await(),
            currentDns = currentDns.distinct().take(4),
            hijackState = hijackState,
            pingMs = udpAnswers.minOfOrNull { it.pingMs } ?: -1L
        )
    }

    private fun tcpDnsWorks(ip: String): Boolean {
        val id = java.security.SecureRandom().nextInt(65536)
        val queryBytes = buildQuery(id, TEST_DOMAIN, TYPE_A, EDNS_SIZE)
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, 53), 2200)
                socket.soTimeout = 2200
                val output = socket.getOutputStream()
                output.write((queryBytes.size shr 8) and 0xFF)
                output.write(queryBytes.size and 0xFF)
                output.write(queryBytes)
                output.flush()
                val input = socket.getInputStream()
                val hi = input.read()
                val lo = input.read()
                if (hi < 0 || lo < 0) return false
                val length = (hi shl 8) or lo
                if (length !in 12..8192) return false
                val buffer = ByteArray(length)
                var read = 0
                while (read < length) {
                    val count = input.read(buffer, read, length - read)
                    if (count < 0) return false
                    read += count
                }
                val parsed = parseResponse(buffer, length, id, TEST_DOMAIN, TYPE_A, EDNS_SIZE)
                parsed != null && parsed.rcode == RCODE_NOERROR && parsed.hasA
            }
        } catch (_: Exception) {
            false
        }
    }

    /** DNSهای معروف برای انتخاب سریع؛ همان تست عمیق و امتیاز اسکن اصلی را می‌گیرند. */
    val famousDns: List<Pair<String, String>> = listOf(
        "شکن" to "178.22.122.100",
        "شکن ۲" to "185.51.200.2",
        "الکترو" to "78.157.42.100",
        "Cloudflare" to "1.1.1.1",
        "Google" to "8.8.8.8",
        "Quad9" to "9.9.9.9",
        "OpenDNS" to "208.67.222.222",
        "AdGuard" to "94.140.14.14"
    )

    suspend fun quickFamousDns(tunnelDomain: String? = null): List<FamousDns> = coroutineScope {
        val sockets = ConcurrentHashMap.newKeySet<DatagramSocket>()
        val cancelled = AtomicBoolean(false)
        val nonce = Random.nextInt(1_000_000_000).toString(36)
        famousDns.map { (name, ip) ->
            async(Dispatchers.IO) {
                val first = query(ip, TEST_DOMAIN, TYPE_A, EDNS_SIZE, 1800, sockets, cancelled)
                val result = if (first != null && first.rcode == RCODE_NOERROR && first.hasA && !first.truncated) {
                    if (tunnelDomain == null) {
                        // بدون دامنه، مرحله سخت‌گیرانه رد می‌شود.
                        ResolverResult(ip = ip, pingMs = first.pingMs, score = basicScore(first.pingMs))
                    } else {
                        deepTest(ip, first.pingMs, nonce, sockets, cancelled, tunnelDomain)
                    }
                } else {
                    null
                }
                FamousDns(name, ip, result)
            }
        }.awaitAll().sortedWith(
            compareByDescending<FamousDns> { it.result?.domainOk == true }
                .thenByDescending { it.result?.domainProbesPassed ?: -1 }
                .thenByDescending { it.result?.score ?: -1 }
                .thenBy { it.result?.lossPercent?.takeIf { loss -> loss >= 0 } ?: Int.MAX_VALUE }
                .thenBy { it.result?.jitterMs?.takeIf { jitter -> jitter >= 0 } ?: Long.MAX_VALUE }
                .thenBy { it.result?.pingMs ?: Long.MAX_VALUE }
        )
    }

    /**
     * جواب واقعی ریزالور برای کاربر کمی تخصصی؛ پیش‌فرض پنهان است و فقط
     * با باز کردن تریگر اختیاری در جزئیات نتیجه صدا زده می‌شود.
     */
    suspend fun inspectResolver(ip: String, tunnelDomain: String?): ResolverAnswerDetail =
        withContext(Dispatchers.IO) {
            val sockets = ConcurrentHashMap.newKeySet<DatagramSocket>()
            val cancelled = AtomicBoolean(false)
            val domain = tunnelDomain?.let { effectiveTunnelDomain(it) }
            val target = domain ?: TEST_DOMAIN
            val nonce = Random.nextInt(1_000_000_000).toString(36)
            fun line(label: String, name: String, type: Int): String {
                val response = query(ip, name, type, EDNS_SIZE, 2000, sockets, cancelled)
                if (response == null) return "$label: پاسخی نیامد"
                val rcode = when (response.rcode) {
                    RCODE_NOERROR -> "NOERROR"
                    RCODE_NXDOMAIN -> "NXDOMAIN"
                    2 -> "SERVFAIL"
                    5 -> "REFUSED"
                    else -> "RCODE ${response.rcode}"
                }
                val records = response.records.take(4).joinToString(" · ")
                return buildString {
                    append("$label: $rcode · ${response.pingMs}ms")
                    if (response.truncated) append(" · truncated")
                    if (records.isNotBlank()) append("\n  $records")
                }
            }
            val lines = mutableListOf<String>()
            lines.add("Resolver: $ip")
            lines.add(line("A $target", target, TYPE_A))
            lines.add(line("TXT $target", target, TYPE_TXT))
            if (domain != null) {
                lines.add(line("NS $domain", domain, TYPE_NS))
                lines.add(line("SOA $domain", domain, TYPE_SOA))
            }
            lines.add(line("NXDOMAIN test", "nx-$nonce.$TEST_DOMAIN", TYPE_A))
            ResolverAnswerDetail(lines)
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
        finishAtStage: AtomicInteger = AtomicInteger(0),
        /**
         * تعداد سالم عادی خواسته‌شده؛ صفر یعنی همه لیست. مرحله
         * سخت‌گیرانه، اگر دامنه باشد، فقط همین سالم‌ها را تست می‌کند.
         */
        targetHealthy: Int = 0
    ): ScanOutcome {
        val allResolvers = onlyIps?.filter { isValidIpv4(it) && !isPrivateOrReserved(ipToLong(it) ?: 0L) }?.distinct()
            ?: withContext(Dispatchers.IO) { loadResolvers(context) }
        // اسکن سریع روی یک‌سوم لیست می‌چرخد تا زودتر تمام شود.
        val quickOffset = (System.currentTimeMillis() / 3600000L).toInt().mod(3)
        val scoped = if (quick && allResolvers.size > 3000) {
            allResolvers.filterIndexed { index, _ -> index % 3 == quickOffset }
        } else {
            allResolvers
        }
        val resolvers = scoped.filterNot { it in skipIps }
        val total = resolvers.size
        val checked = AtomicInteger(0)
        val seedDistinct = seedAlive
            .filter { isValidIpv4(it.ip) && !isPrivateOrReserved(ipToLong(it.ip) ?: 0L) }
            .distinctBy { it.ip }
        val healthy = AtomicInteger(seedDistinct.size)
        val target = targetHealthy.coerceIn(0, MAX_IMPORTED)
        val skippedStageOne = AtomicInteger(0)
        val skippedStageTwo = AtomicInteger(0)
        val semaphore = Semaphore(CONCURRENCY)
        // سوکت‌های باز نگه داشته می‌شوند تا موقع توقف، همه فوراً بسته شوند
        // و اسکن واقعاً بایستد، نه اینکه تا تایم‌اوت ادامه پیدا کند.
        val activeSockets = ConcurrentHashMap.newKeySet<DatagramSocket>()
        val cancelled = AtomicBoolean(false)
        fun closeActiveSockets() {
            activeSockets.forEach { socket ->
                try {
                    socket.close()
                } catch (e: Exception) {
                    // سوکت قبلاً بسته شده است
                }
            }
        }
        val cancelHandle = coroutineContext[Job]?.invokeOnCompletion { cause ->
            if (cause == null) return@invokeOnCompletion
            cancelled.set(true)
            closeActiveSockets()
        }
        // پایان فوری نباید منتظر تایم‌اوت پرسش‌های در حال انجام بماند:
        // به محض زدن پایان در هر مرحله، سوکت‌های همان مرحله بسته می‌شوند
        // تا فقط نتیجه‌های کامل‌شده نهایی شوند و برنامه سریع به نتیجه برود.
        val currentStage = AtomicInteger(1)
        val finishWatcher = CoroutineScope(coroutineContext).launch {
            var seenFinishStage = finishAtStage.get()
            while (isActive) {
                delay(20)
                val nowFinishStage = finishAtStage.get()
                if (nowFinishStage != seenFinishStage) {
                    seenFinishStage = nowFinishStage
                    // اگر ضربه پایان درست لب مرز مرحله‌ها خورده باشد،
                    // همان یک ضربه در مرحله ۲ هم فوری حساب می‌شود.
                    if (nowFinishStage == 1 && currentStage.get() == 2) {
                        finishAtStage.set(2)
                        seenFinishStage = 2
                        closeActiveSockets()
                    } else if (nowFinishStage != 0 && nowFinishStage == currentStage.get()) {
                        closeActiveSockets()
                    }
                }
            }
        }
        // نام‌های تصادفی هر اسکن تا کش ریزالور نتیجه را خراب نکند.
        val nonce = buildString {
            repeat(12) { append("abcdefghijklmnopqrstuvwxyz0123456789".random()) }
        }
        onProgress(1, 0, total, healthy.get())
        try {
            // مرحله ۱: زنده بودن و درستی جواب. وقتی کاربر تعداد سالم
            // مشخصی خواسته، لیست دسته‌دسته جلو می‌رود و به محض کامل
            // شدن همان تعداد، بقیه لیست اصلاً تست نمی‌شود.
            suspend fun probeBatch(batch: List<String>): List<Pair<String, Long>> = coroutineScope {
                batch.map { ip ->
                    async(scanDispatcher) {
                        semaphore.withPermit {
                            coroutineContext.ensureActive()
                            if (finishAtStage.get() == 1) {
                                skippedStageOne.incrementAndGet()
                                return@withPermit null
                            }
                            var ping = query(ip, TEST_DOMAIN, TYPE_A, null, TIMEOUT_MS, activeSockets, cancelled)
                                ?.takeIf { it.rcode == RCODE_NOERROR && it.hasA && !it.truncated }
                                ?.pingMs
                            // یک تلاش دوم کوتاه برای گم‌شدن پکت روی دیتا؛
                            // ریزالور سالم الکی حذف نمی‌شود.
                            if (ping == null && !cancelled.get() && finishAtStage.get() != 1) {
                                ping = query(ip, TEST_DOMAIN, TYPE_A, null, 900, activeSockets, cancelled)
                                    ?.takeIf { it.rcode == RCODE_NOERROR && it.hasA && !it.truncated }
                                    ?.pingMs
                            }
                            // قطع شبکه/توقف وسط پرسش یعنی این آی‌پی هنوز
                            // بررسی نشده؛ در ادامه از همان‌جا دوباره تست می‌شود.
                            if (cancelled.get()) return@withPermit null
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

            val alive: List<Pair<String, Long>> = if (target > 0) {
                val found = mutableListOf<Pair<String, Long>>()
                var index = 0
                while (seedDistinct.size + found.size < target &&
                    index < resolvers.size && finishAtStage.get() != 1
                ) {
                    val needed = target - seedDistinct.size - found.size
                    val batchSize = (needed * 3).coerceIn(CONCURRENCY, CONCURRENCY * 4)
                    val batch = resolvers.subList(index, minOf(index + batchSize, resolvers.size))
                    index += batch.size
                    found += probeBatch(batch)
                }
                found
            } else {
                probeBatch(resolvers)
            }
            // ادامه اسکن: سالم‌های قبل از توقف هم وارد تست عمیق می‌شوند.
            val aliveAll = (seedDistinct.map { it.ip to it.pingMs } + alive)
                .distinctBy { it.first }
            val targetReached = target > 0 && aliveAll.size >= target && finishAtStage.get() == 0
            // پایان تک‌ضربه‌ای در مرحله ۱: فقط ۱۰۰ سالمِ سریع‌تر تست
            // عمیق می‌شوند تا نتیجه همان یک بار زدن آماده شود و کاربر
            // مجبور نشود در مرحله ۲ دوباره «پایان» بزند.
            val aliveScoped = when {
                target > 0 -> aliveAll.sortedBy { it.second }
                    .take(if (finishAtStage.get() == 1) minOf(target, 100) else target)
                finishAtStage.get() == 1 -> aliveAll.sortedBy { it.second }.take(100)
                quick -> aliveAll.sortedBy { it.second }.take(400)
                else -> aliveAll
            }

            val strictDomain = tunnelDomain?.let { effectiveTunnelDomain(it) }
            // نتیجه‌های کامل‌شده قبل از قطع شبکه/توقف دوباره تست نمی‌شوند.
            val aliveScopedIps = aliveScoped.map { it.first }.toSet()
            val seedCompleted = seedDistinct.filter { result ->
                !result.pending && result.ip in aliveScopedIps &&
                    if (strictDomain == null) result.strictSkipped else result.domainProbesTotal > 0
            }
            val seedCompletedIps = seedCompleted.map { it.ip }.toSet()
            val deepCandidates = aliveScoped.filterNot { it.first in seedCompletedIps }
            if (strictDomain == null) {
                // دامنه تونل وارد نشده؛ مرحله سخت‌گیرانه رد می‌شود و
                // نتیجه‌ها فقط پاسخ‌دهنده‌اند، نه تأییدشده برای تونل.
                val basic = (seedCompleted + deepCandidates.map { (ip, ping) ->
                        ResolverResult(ip = ip, pingMs = ping, score = basicScore(ping))
                    })
                    .distinctBy { it.ip }
                    .sortedWith(compareBy<ResolverResult> { it.pingMs }.thenByDescending { it.score })
                basic.filterNot { it.ip in seedCompletedIps }.forEach(onFound)
                onProgress(2, basic.size, basic.size, basic.size)
                return ScanOutcome(
                    results = basic,
                    hijackedCount = 0,
                    partial = finishAtStage.get() != 0 || skippedStageOne.get() > 0,
                    strictSkipped = true,
                    targetReached = targetReached
                )
            }

            // مرحله ۲ سخت‌گیرانه: فقط با دامنه تونل و فقط روی سالم‌ها.
            val deepTotal = aliveScoped.size
            val deepChecked = AtomicInteger(seedCompleted.size)
            val goodCount = AtomicInteger(seedCompleted.size)
            val hijackedCount = AtomicInteger(0)
            val deepSemaphore = Semaphore(DEEP_CONCURRENCY)
            currentStage.set(2)
            onProgress(2, deepChecked.get(), deepTotal, goodCount.get())
            val results = coroutineScope {
                deepCandidates.map { (ip, ping) ->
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
                            val result = deepTest(ip, ping, nonce, activeSockets, cancelled, strictDomain, finishAtStage)
                            if (result == null && finishAtStage.get() != 2 && !cancelled.get()) hijackedCount.incrementAndGet()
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

            // با دامنه تونل، تأییدشده‌های همان دامنه اول می‌آیند.
            val sorted = (seedCompleted + results).distinctBy { it.ip }.sortedWith(
                compareByDescending<ResolverResult> { it.domainOk }
                    .thenByDescending { it.domainProbesPassed }
                    .thenByDescending { it.strictPassed }
                    .thenByDescending { it.score }
                    .thenBy { it.lossPercent.takeIf { loss -> loss >= 0 } ?: Int.MAX_VALUE }
                    .thenBy { it.jitterMs.takeIf { jitter -> jitter >= 0 } ?: Long.MAX_VALUE }
                    .thenBy { if (it.domainPingMs >= 0) it.domainPingMs else it.pingMs }
            )
            return ScanOutcome(
                results = sorted,
                hijackedCount = hijackedCount.get(),
                partial = finishAtStage.get() != 0 || skippedStageOne.get() > 0 || skippedStageTwo.get() > 0,
                targetReached = targetReached
            )
        } finally {
            finishWatcher.cancel()
            cancelHandle?.dispose()
        }
    }

    /**
     * تست عمیق یک ریزالور سالم. خروجی null یعنی هایجک‌کننده است و حذف می‌شود.
     */
    private fun retryQuery(
        ip: String,
        name: String,
        type: Int,
        edns: Int?,
        sockets: MutableSet<DatagramSocket>,
        cancelled: AtomicBoolean,
        finishAtStage: AtomicInteger
    ): DnsResponse? {
        fun shouldStop() = cancelled.get() || finishAtStage.get() == 2
        if (shouldStop()) return null
        // بعد از زدن پایان (هر مرحله) تلاش دوم و تایم‌اوت بلند نداریم؛
        // همان یک ضربه باید نتیجه را آماده کند.
        val finishing = finishAtStage.get() != 0
        val first = query(ip, name, type, edns, if (finishing) 900 else DEEP_TIMEOUT_MS, sockets, cancelled)
        return first ?: if (shouldStop() || finishing) null else query(ip, name, type, edns, 900, sockets, cancelled)
    }

    private fun deepTest(
        ip: String,
        stageOnePingMs: Long,
        nonce: String,
        activeSockets: MutableSet<DatagramSocket>,
        cancelled: AtomicBoolean,
        tunnelDomain: String? = null,
        finishAtStage: AtomicInteger = AtomicInteger(0)
    ): ResolverResult? {
        fun shouldStop() = cancelled.get() || finishAtStage.get() == 2
        val domain = tunnelDomain?.let { effectiveTunnelDomain(it) } ?: return ResolverResult(
            ip = ip,
            pingMs = stageOnePingMs,
            score = basicScore(stageOnePingMs)
        )

        val probePings = mutableListOf<Long>()
        var answered = 0
        var attempted = 0
        fun record(response: DnsResponse?, valid: Boolean): Boolean {
            attempted++
            if (response != null && !response.truncated) {
                answered++
                probePings.add(response.pingMs)
            }
            return valid
        }

        // ۱) NXDOMAIN سالم: دامنه ناموجود باید NXDOMAIN بدهد، نه آی‌پی جعلی.
        val nx = retryQuery(
            ip, "nx-$nonce.$TEST_DOMAIN", TYPE_A, null,
            activeSockets, cancelled, finishAtStage
        )
        if (shouldStop()) return null
        val hijacked = nx != null && nx.rcode == RCODE_NOERROR && (nx.hasA || nx.hasCname)
        if (hijacked) return null
        // NXDOMAIN یا جواب خالی (NODATA) هر دو یعنی جواب جعلی نداده؛
        // بعضی ریزالورهای سالم برای نام ناموجود خالی برمی‌گردانند.
        val nxdomainOk = record(
            nx,
            nx != null && !nx.truncated && !nx.hasA && !nx.hasCname &&
                (nx.rcode == RCODE_NXDOMAIN || nx.rcode == RCODE_NOERROR)
        )

        // ۲) EDNS در دو اندازه؛ پاسخ بزرگ برای تونل لازم است.
        val edns = retryQuery(
            ip, TEST_DOMAIN, TYPE_A, EDNS_SIZE,
            activeSockets, cancelled, finishAtStage
        )
        if (shouldStop()) return null
        val edns1232Ok = record(
            edns,
            edns != null && edns.rcode == RCODE_NOERROR && edns.hasA && edns.optSize >= 512 && !edns.truncated
        )
        val ednsLarge = retryQuery(
            ip, TEST_DOMAIN, TYPE_TXT, 2048,
            activeSockets, cancelled, finishAtStage
        )
        if (shouldStop()) return null
        val edns2048Ok = record(
            ednsLarge,
            ednsLarge != null && ednsLarge.rcode == RCODE_NOERROR && ednsLarge.optSize >= 512 && !ednsLarge.truncated
        )
        val ednsOk = edns1232Ok || edns2048Ok

        // ۳) دو نام بسیار بلند شبیه ترافیک رمزگذاری‌شده تونل، با TXT و NULL.
        val longLabel = encodedLabel("$nonce-$ip", 45)
        val longNameTxt = retryQuery(
            ip, "$longLabel.$longLabel.$longLabel.$TEST_DOMAIN", TYPE_TXT, EDNS_SIZE,
            activeSockets, cancelled, finishAtStage
        )
        if (shouldStop()) return null
        if (longNameTxt != null && longNameTxt.rcode == RCODE_NOERROR && (longNameTxt.hasA || longNameTxt.hasCname)) return null
        val longTxtOk = record(
            longNameTxt,
            longNameTxt != null && !longNameTxt.truncated &&
                (longNameTxt.rcode == RCODE_NXDOMAIN || longNameTxt.rcode == RCODE_NOERROR)
        )
        val longLabel2 = encodedLabel("$nonce-long-$ip", 45)
        val longNameNull = retryQuery(
            ip, "$longLabel2.$longLabel2.$longLabel2.$TEST_DOMAIN", TYPE_NULL, EDNS_SIZE,
            activeSockets, cancelled, finishAtStage
        )
        if (shouldStop()) return null
        if (longNameNull != null && longNameNull.rcode == RCODE_NOERROR && (longNameNull.hasA || longNameNull.hasCname)) return null
        val longNullOk = record(
            longNameNull,
            longNameNull != null && !longNameNull.truncated &&
                (longNameNull.rcode == RCODE_NXDOMAIN || longNameNull.rcode == RCODE_NOERROR)
        )
        val longNameOk = longTxtOk || longNullOk

        // ۴) عبور TXT واقعی و تکرارش؛ یک جواب اتفاقی کافی نیست.
        val txt = retryQuery(
            ip, TEST_DOMAIN, TYPE_TXT, EDNS_SIZE,
            activeSockets, cancelled, finishAtStage
        )
        if (shouldStop()) return null
        val txtFirstOk = record(
            txt,
            txt != null && txt.rcode == RCODE_NOERROR && txt.hasTxt && !txt.truncated
        )
        val txtRepeat = retryQuery(
            ip, TEST_DOMAIN, TYPE_TXT, 512,
            activeSockets, cancelled, finishAtStage
        )
        if (shouldStop()) return null
        val txtRepeatOk = record(
            txtRepeat,
            txtRepeat != null && txtRepeat.rcode == RCODE_NOERROR && txtRepeat.hasTxt && !txtRepeat.truncated
        )
        val txtOk = txtFirstOk || txtRepeatOk

        // ۵) تکرار A برای پایداری؛ رتبه با میانه و نوسان است، نه بهترین اتفاقی.
        val repeatA = retryQuery(
            ip, TEST_DOMAIN, TYPE_A, 512,
            activeSockets, cancelled, finishAtStage
        )
        if (shouldStop()) return null
        val repeatAOk = record(
            repeatA,
            repeatA != null && repeatA.rcode == RCODE_NOERROR && repeatA.hasA && !repeatA.truncated
        )

        val sortedPings = probePings.sorted()
        val medianPing = if (sortedPings.isEmpty()) stageOnePingMs else sortedPings[sortedPings.size / 2]
        val jitterMs = if (sortedPings.size < 2) -1L else sortedPings.last() - sortedPings.first()
        val lossPercent = if (attempted == 0) 100 else ((attempted - answered) * 100 / attempted)
        val stableOk = repeatAOk && answered >= attempted - 2 && lossPercent <= 25 &&
            (jitterMs < 0 || jitterMs <= maxOf(120L, medianPing))
        val strictChecks = listOf(nxdomainOk, ednsOk, longNameOk, txtOk, stableOk)
        val strictPassed = strictChecks.count { it }
        val strictTotal = strictChecks.size

        // ۶) تست وابسته به دامنه تونل؛ پینگ عمومی برای DNSTT/Soar کافی نیست.
        val probe = domainProbe(ip, domain, nonce, activeSockets, cancelled, finishAtStage, nxdomainOk)
        if (shouldStop()) return null

        val genericScore = scoreOf(medianPing, nxdomainOk, ednsOk, longNameOk, txtOk, stableOk, lossPercent, jitterMs)
        // بعضی سرورهای تونل به نام تصادفیِ بدون دست‌دادن اصلاً جواب
        // نمی‌دهند؛ سکوت دامنه تقصیر ریزالور نیست. در این حالت رتبه با
        // کیفیت عمومی ریزالور است، ولی تأییدشده حساب نمی‌شود.
        var score = if (probe.passed == 0) {
            minOf(genericScore, 74)
        } else {
            (genericScore * 0.40 + probe.score * 0.60).toInt().coerceIn(0, 100)
        }
        if (!nxdomainOk) score = minOf(score, 49)
        if (!stableOk) score = minOf(score, 64)
        if (!longNameOk || !txtOk) score = minOf(score, 74)
        if (!probe.confirmed && probe.passed > 0) score = minOf(score, 69)
        return ResolverResult(
            ip = ip,
            pingMs = medianPing,
            score = score,
            nxdomainOk = nxdomainOk,
            ednsOk = ednsOk,
            longNameOk = longNameOk,
            txtOk = txtOk,
            domainOk = probe.confirmed,
            domainProbesPassed = probe.passed,
            domainProbesTotal = probe.total,
            domainPingMs = probe.medianPingMs,
            stableOk = stableOk,
            lossPercent = lossPercent,
            jitterMs = jitterMs,
            strictPassed = strictPassed,
            strictTotal = strictTotal
        )
    }

    private data class DomainProbe(
        val confirmed: Boolean,
        val passed: Int,
        val total: Int,
        val medianPingMs: Long,
        val score: Int
    )

    /** برچسب رمزگذاری‌شده شبیه ترافیک DNSTT: حروف کوچک و رقم‌های ۲ تا ۷. */
    private fun encodedLabel(seed: String, length: Int): String {
        val alphabet = "abcdefghijklmnopqrstuvwxyz234567"
        var state = seed.hashCode().toLong() and 0x7fffffffL
        return buildString {
            repeat(length) {
                state = (state * 1103515245L + 12345L) and 0x7fffffffL
                append(alphabet[(state % alphabet.length).toInt()])
            }
        }
    }

    private fun encodedName(domain: String, seed: String, wanted: Int = 84): String {
        // سه برچسب؛ نام خیلی بلند را خیلی از ریزالورها و فیلترهای مسیر
        // بی‌صدا می‌اندازند، پس طول‌ها از کوتاه تا حدود ۸۴ حرف می‌روند.
        val room = minOf(wanted, 250 - domain.length).coerceIn(12, 84)
        val first = room / 3
        val second = room / 3
        val third = room - first - second
        return "${encodedLabel(seed, first)}.${encodedLabel(seed + "x", second)}.${encodedLabel(seed + "y", third)}.$domain"
    }

    /**
     * تست مسیر دامنه تونل از یک ریزالور، هم‌سبک اسکنرهای واقعی:
     * اول رسیدن پاسخ معتبر از مسیر دامنه سنجیده می‌شود و شواهد قوی
     * (رکورد واقعی یا SOA خود دامنه) رتبه را بالا می‌برد. تأیید کامل
     * فقط با دست‌دادن واقعی تونل ممکن است و بدون کلید انجام نمی‌شود.
     */
    private fun ownerCoversDomain(owner: String?, domain: String): Boolean {
        val cleanOwner = owner?.lowercase()?.trimEnd('.') ?: return false
        val cleanDomain = domain.lowercase().trimEnd('.')
        return cleanOwner == cleanDomain || cleanDomain.endsWith(".$cleanOwner")
    }

    private fun domainProbe(
        ip: String,
        domain: String,
        nonce: String,
        activeSockets: MutableSet<DatagramSocket>,
        cancelled: AtomicBoolean,
        finishAtStage: AtomicInteger = AtomicInteger(0),
        cleanResolver: Boolean = false
    ): DomainProbe {
        domainProbeSemaphore.acquire()
        try {
            return domainProbeInner(ip, domain, nonce, activeSockets, cancelled, finishAtStage, cleanResolver)
        } finally {
            domainProbeSemaphore.release()
        }
    }

    private fun domainProbeInner(
        ip: String,
        domain: String,
        nonce: String,
        activeSockets: MutableSet<DatagramSocket>,
        cancelled: AtomicBoolean,
        finishAtStage: AtomicInteger = AtomicInteger(0),
        cleanResolver: Boolean = false
    ): DomainProbe {
        fun shouldStop() = cancelled.get() || finishAtStage.get() == 2
        val pings = mutableListOf<Long>()
        val total = 10

        fun ask(name: String, type: Int, edns: Int?): DnsResponse? {
            if (shouldStop()) return null
            val finishing = finishAtStage.get() != 0
            var response = query(
                ip, name, type, edns,
                if (finishing) 900 else 3000,
                activeSockets, cancelled,
                nxdomainGraceMs = if (finishing) 0 else 700
            )
            // ریزالوری که EDNS را نمی‌فهمد FORMERR می‌دهد؛ بدون EDNS
            // دوباره می‌پرسیم، مثل خود کلاینت‌های تونل.
            if (response?.rcode == RCODE_FORMERR && edns != null && !shouldStop()) {
                response = query(
                    ip, name, type, null,
                    if (finishing) 900 else 2500,
                    activeSockets, cancelled,
                    nxdomainGraceMs = if (finishing) 0 else 700
                ) ?: response
            }
            // یک تلاش دوم برای گم‌شدن اتفاقی پکت؛ بقیه اسکنرها هم دوباره
            // تلاش می‌کنند و یک تایم‌اوت نباید ریزالور سالم را رد کند.
            if (response == null && !shouldStop() && !finishing) {
                Thread.sleep(120)
                response = query(
                    ip, name, type, edns, 1800, activeSockets, cancelled,
                    nxdomainGraceMs = 700
                )
            }
            if (response != null && !response.truncated) pings.add(response.pingMs)
            return response
        }

        // شواهد سه سطح دارد:
        // قوی: رکورد واقعی NS/SOA خود دامنه یا TXT/NULL روی نام رمزگذاری‌شده.
        // زونی: NXDOMAIN/خالی همراه SOA خود دامنه در بخش مرجع.
        // رسیدن: هر پاسخ معتبر و غیرجعلی از مسیر دامنه؛ سرورهای تونل به
        // نام تصادفیِ بدون دست‌دادن معمولاً NXDOMAIN می‌دهند و رکورد واقعی
        // نمی‌فرستند، پس رسیدنِ بیشتر پرسش‌ها هم تأیید مسیر است، ولی
        // رتبه‌اش از شواهد قوی پایین‌تر می‌ماند. این دست‌دادن کامل نیست.
        var strong = 0
        var zone = 0
        var reachable = 0
        var partial = 0
        var forged = 0

        fun judge(response: DnsResponse?, type: Int, apex: Boolean) {
            if (response == null) return
            // جواب بریده‌شده (TC) هم یعنی مسیر دامنه رسیده و جواب بزرگ بوده؛
            // قبلاً همین‌ها دور ریخته می‌شدند و شمارش صفر می‌ماند.
            if (response.truncated) { reachable++; return }
            // SERVFAIL/REFUSED یعنی ریزالور تا زون رفته ولی سرور تونل به
            // نام بدون دست‌دادن جواب نداده یا رد کرده؛ تأیید نیست، ولی
            // نشانه تلاش واقعی است و در رتبه اثر کوچک دارد.
            if (response.rcode == RCODE_SERVFAIL || response.rcode == RCODE_REFUSED) {
                partial++; return
            }
            if (response.rcode != RCODE_NOERROR && response.rcode != RCODE_NXDOMAIN) return
            val fromZone = ownerCoversDomain(response.soaOwner, domain) ||
                ownerCoversDomain(response.nsOwner, domain)
            // جواب A/CNAME به پرسش TXT/NULL تزریق/جعل است. ولی جواب A به
            // پرسش A و CNAME به پرسش CNAME برای MasterDNS/StormDNS/
            // CottenDNS رکورد واقعی تونل است، اگر ریزالور در تست عمومی
            // هایجک‌کننده شناخته نشده باشد.
            val mismatched = response.rcode == RCODE_NOERROR && !fromZone &&
                ((type != TYPE_A && type != TYPE_CNAME && (response.hasA || response.hasCname)) ||
                    (!cleanResolver && (response.hasA || response.hasCname)))
            if (mismatched) { forged++; return }
            reachable++
            val realRecord = when {
                apex && type == TYPE_NS -> response.hasNs && ownerCoversDomain(response.nsOwner, domain)
                type == TYPE_TXT -> response.hasTxt
                type == TYPE_NULL -> response.hasNull
                type == TYPE_A -> response.hasA && cleanResolver
                type == TYPE_CNAME -> response.hasCname && cleanResolver
                else -> false
            }
            if (realRecord) strong++
            else if (fromZone) zone++
        }

        // ترکیب همه پروتکل‌ها، نه فقط یک شکل: TXT هسته DNSTT/VayDNS/
        // Soar/Slipstream/NetMod و MasterDNS است، NULL برای DNSTT و
        // MasterDNS، و A/CNAME برای StormDNS/CottenDNS/WhiteDNS.
        // روی خود دامنه (apex) فقط یک NS می‌پرسیم؛ بیشتر سرورهای تونل
        // به apex جواب نمی‌دهند و قبلاً همین سه پرسش apex سقف شمارش را
        // آن‌قدر پایین می‌آورد که همه ۰ از ۱۰ می‌شدند.
        judge(ask(domain, TYPE_NS, EDNS_SIZE), TYPE_NS, apex = true)
        listOf(
            Triple("$nonce-a-$ip", TYPE_TXT, EDNS_SIZE) to 48,
            Triple("$nonce-b-$ip", TYPE_TXT, 512) to 24,
            Triple("$nonce-c-$ip", TYPE_NULL, EDNS_SIZE) to 48,
            Triple("$nonce-d-$ip", TYPE_A, EDNS_SIZE) to 48,
            Triple("$nonce-e-$ip", TYPE_TXT, EDNS_SIZE) to 84,
            Triple("$nonce-f-$ip", TYPE_CNAME, EDNS_SIZE) to 48,
            Triple("$nonce-g-$ip", TYPE_NULL, 512) to 24,
            Triple("$nonce-h-$ip", TYPE_A, 512) to 24,
            Triple("$nonce-i-$ip", TYPE_TXT, null) to 36
        ).forEach { (probeSpec, length) ->
            val (seed, type, edns) = probeSpec
            judge(ask(encodedName(domain, seed, length), type, edns), type, apex = false)
        }

        val passed = reachable
        // تأیید مسیر، نه دست‌دادن: رسیدن بیشتر پرسش‌ها، یا رسیدن کمتر
        // همراه شاهد واقعی. سرور تونل به نام تصادفی بدون کلید معمولاً
        // NXDOMAIN/خالی می‌دهد، پس حد قبلی (۶ از ۱۰ با سه پرسش apex)
        // ریزالورهای واقعاً وصل‌شونده را هم رد می‌کرد.
        val confirmed = forged < reachable && forged <= 2 &&
            (reachable >= 5 || strong >= 3 ||
                (reachable >= 4 && (strong >= 1 || zone >= 1)))
        val medianPing = if (pings.isEmpty()) -1L else pings.sorted()[pings.size / 2]
        var score = reachable * 4 + minOf(strong, 4) * 8 + minOf(zone, 4) * 4 + minOf(partial, 4)
        score += when {
            medianPing in 0..80 -> 12
            medianPing in 81..200 -> 9
            medianPing in 201..450 -> 6
            medianPing in 451..900 -> 3
            medianPing > 900 -> 1
            else -> 0
        }
        if (!confirmed) score = minOf(score, 49)
        // تأیید فقط با رسیدن، بدون شاهد قوی/زونی، سقف پایین‌تری دارد تا
        // همیشه زیر ریزالورهای واقعاً اثبات‌شده بماند.
        if (confirmed && strong == 0 && zone < 2) score = minOf(score, 68)
        return DomainProbe(
            confirmed = confirmed,
            passed = passed,
            total = total,
            medianPingMs = medianPing,
            score = score.coerceIn(0, 100)
        )
    }

    /** امتیاز پایه بدون دامنه؛ سقفش پایین است چون تست سخت رد شده. */
    private fun basicScore(pingMs: Long): Int = when {
        pingMs <= 50 -> 59
        pingMs <= 100 -> 55
        pingMs <= 200 -> 50
        pingMs <= 400 -> 44
        pingMs <= 800 -> 38
        else -> 32
    }

    /**
     * امتیاز سخت‌گیرانه ۰ تا ۱۰۰: سرعت میانه ۱۸، درستی ۸، NXDOMAIN
     * هجده، EDNS دوازده، نام بلند ۱۴، TXT دوازده، پایداری/افت/نوسان ۱۸.
     */
    private fun scoreOf(
        pingMs: Long,
        nxdomainOk: Boolean,
        ednsOk: Boolean,
        longNameOk: Boolean,
        txtOk: Boolean,
        stableOk: Boolean,
        lossPercent: Int,
        jitterMs: Long
    ): Int {
        val pingScore = when {
            pingMs <= 50 -> 18
            pingMs <= 100 -> 15
            pingMs <= 200 -> 12
            pingMs <= 400 -> 8
            pingMs <= 800 -> 5
            else -> 2
        }
        var score = pingScore + 8
        if (nxdomainOk) score += 18
        if (ednsOk) score += 12
        if (longNameOk) score += 14
        if (txtOk) score += 12
        if (stableOk) score += 10
        score += when {
            lossPercent <= 0 -> 5
            lossPercent <= 15 -> 3
            lossPercent <= 30 -> 1
            else -> 0
        }
        score += when {
            jitterMs in 0..60 -> 3
            jitterMs in 61..150 -> 2
            jitterMs in 151..300 -> 1
            else -> 0
        }
        return score.coerceIn(0, 100)
    }

    private data class DnsResponse(
        val pingMs: Long,
        val rcode: Int,
        val truncated: Boolean,
        val hasA: Boolean,
        val hasTxt: Boolean,
        val hasOpt: Boolean,
        val optSize: Int = 0,
        val hasNs: Boolean = false,
        val hasSoa: Boolean = false,
        val hasNull: Boolean = false,
        val hasCname: Boolean = false,
        val recursionAvailable: Boolean = false,
        /** مالک رکورد SOA در بخش مرجع؛ نشانه جواب از زون خود دامنه. */
        val soaOwner: String? = null,
        val nsOwner: String? = null,
        /** متن کوتاه رکوردهای واقعی، فقط برای جزئیات تخصصی اختیاری. */
        val records: List<String> = emptyList()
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
        cancelled: AtomicBoolean,
        nxdomainGraceMs: Int = 0
    ): DnsResponse? {
        if (cancelled.get()) return null
        val id = java.security.SecureRandom().nextInt(65536)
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
            var deadlineMs = System.nanoTime() / 1_000_000 + timeoutMs
            var nxdomainAnswer: DnsResponse? = null
            while (true) {
                val remaining = (deadlineMs - System.nanoTime() / 1_000_000).toInt()
                if (remaining <= 0) return nxdomainAnswer
                socket.soTimeout = remaining
                val buffer = ByteArray(8192)
                val receivePacket = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(receivePacket)
                } catch (e: SocketTimeoutException) {
                    return nxdomainAnswer
                }
                val pingMs = (System.nanoTime() - startedAt) / 1_000_000
                val parsed = parseResponse(buffer, receivePacket.length, id, domain, qtype, ednsSize)
                if (parsed != null) {
                    // NXDOMAIN تزریقی وسط مسیر شناخته‌شده است؛ کلاینت‌های
                    // واقعی نادیده‌اش می‌گیرند و منتظر جواب اصلی می‌مانند.
                    // کمی صبر می‌کنیم؛ اگر جواب دیگری نیامد همان NXDOMAIN
                    // جواب سرور حساب می‌شود.
                    if (parsed.rcode == RCODE_NXDOMAIN && nxdomainGraceMs > 0 &&
                        nxdomainAnswer == null
                    ) {
                        nxdomainAnswer = parsed.copy(pingMs = pingMs)
                        deadlineMs = minOf(
                            deadlineMs,
                            System.nanoTime() / 1_000_000 + nxdomainGraceMs
                        )
                    } else {
                        return parsed.copy(pingMs = pingMs)
                    }
                }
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
                    val labelBytes = data.copyOfRange(offset + 1, end)
                    if (labelBytes.any { it.toInt() !in 33..126 || it.toInt() == 46 }) return null
                    labels.add(String(labelBytes, Charsets.US_ASCII))
                    if (labels.sumOf { it.length + 1 } > 255) return null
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
        expectedQtype: Int,
        expectedEdnsSize: Int? = null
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
        // جواب خطا (SERVFAIL/REFUSED/FORMERR) گاهی بدون سؤال برمی‌گردد؛
        // شناسه و سوکت متصل هنوز آن را به همین پرسش وصل می‌کند.
        if (questionCount > 1 || (questionCount == 0 && rcode == RCODE_NOERROR)) return null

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
        var optSize = 0
        var hasNs = false
        var hasSoa = false
        var hasNull = false
        var hasCname = false
        val cnameTargets = mutableSetOf<String>()
        var soaOwner: String? = null
        var nsOwner: String? = null
        val records = mutableListOf<String>()

        // هر سه بخش جواب، مرجع و اضافی خوانده می‌شوند تا OPT هم پیدا شود.
        val sections = listOf(answerCount, authorityCount, additionalCount)
        sections.forEachIndexed { sectionIndex, count ->
            repeat(count) {
                val (owner, next) = readName(data, length, offset) ?: return null
                if (next + 10 > length) return null
                val type = u16(data, next)
                val recordClass = u16(data, next + 2)
                val rdLength = u16(data, next + 8)
                val rdataStart = next + 10
                if (rdataStart + rdLength > length) return null
                if (records.size < 12 && recordClass == CLASS_IN) {
                    val recordText = when {
                        type == TYPE_A && rdLength == 4 ->
                            "A " + (0..3).joinToString(".") {
                                (data[rdataStart + it].toInt() and 0xFF).toString()
                            }
                        type == TYPE_NS -> readName(data, length, rdataStart)?.first?.let { "NS $it" }
                        type == TYPE_SOA -> readName(data, length, rdataStart)?.first?.let { "SOA $it" }
                        type == 5 -> readName(data, length, rdataStart)?.first?.let { "CNAME $it" }
                        type == TYPE_TXT && rdLength > 1 -> {
                            val parts = mutableListOf<String>()
                            var pos = rdataStart
                            while (pos < rdataStart + rdLength) {
                                val len = data[pos].toInt() and 0xFF
                                pos++
                                if (pos + len > rdataStart + rdLength) break
                                parts.add(
                                    String(data, pos, len, Charsets.UTF_8)
                                        .filter { !it.isISOControl() }
                                        .take(80)
                                )
                                pos += len
                            }
                            if (parts.isEmpty()) null else "TXT " + parts.joinToString(" ")
                        }
                        type == TYPE_NULL && rdLength > 0 -> "NULL ${rdLength}B"
                        else -> null
                    }
                    if (!recordText.isNullOrBlank()) {
                        records.add(if (owner.isBlank()) recordText else "$owner $recordText")
                    }
                }
                if (sectionIndex == 0 && recordClass == CLASS_IN) {
                    val ownerMatches = owner.equals(expectedDomain, true) || cnameTargets.any { it.equals(owner, true) }
                    if (type == 5) {
                        val target = readName(data, length, rdataStart)
                        if (target != null && target.second <= rdataStart + rdLength) {
                            hasCname = true; cnameTargets.add(target.first)
                        }
                    }
                    if (ownerMatches && type == TYPE_A && rdLength == 4) hasA = true
                    if (ownerMatches && type == TYPE_TXT && rdLength > 1) {
                        var pos = rdataStart; var valid = true
                        while (pos < rdataStart + rdLength) {
                            val len = data[pos].toInt() and 0xFF; pos++
                            if (pos + len > rdataStart + rdLength) { valid = false; break }
                            pos += len
                        }
                        if (valid && pos == rdataStart + rdLength) hasTxt = true
                    }
                    if (ownerMatches && type == TYPE_NULL && rdLength > 0) hasNull = true
                }
                if (type == TYPE_NS && recordClass == CLASS_IN && rdLength > 0 && readName(data, length, rdataStart) != null) { hasNs = true; if (nsOwner == null) nsOwner = owner }
                if (type == TYPE_SOA && recordClass == CLASS_IN && rdLength > 0 && readName(data, length, rdataStart) != null) {
                    hasSoa = true
                    if (soaOwner == null) soaOwner = owner
                }
                if (type == TYPE_OPT && owner.isEmpty()) {
                    optSize = maxOf(optSize, recordClass)
                    if (recordClass >= (expectedEdnsSize ?: 512)) hasOpt = true
                }
                offset = rdataStart + rdLength
            }
        }

        if (offset > length) return null
        return DnsResponse(
            pingMs = 0,
            rcode = rcode,
            truncated = truncated,
            hasA = hasA,
            hasTxt = hasTxt,
            hasOpt = hasOpt,
            optSize = optSize,
            hasNs = hasNs,
            hasSoa = hasSoa,
            hasNull = hasNull,
            hasCname = hasCname,
            recursionAvailable = (flags and 0x0080) != 0,
            soaOwner = soaOwner,
            nsOwner = nsOwner,
            records = records
        )
    }
}
