package com.dnshunter.app

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val NavyDeep = Color(0xFF141233)
private val Navy = Color(0xFF2B2A6B)
private val NavyLight = Color(0xFF5A4FCF)
private val Gold = Color(0xFFFFD166)
private val SuccessBg = Color(0xFF22C55E)
private val SuccessLip = Color(0xFF15803D)
private val PrimaryBg = Color(0xFF4F46E5)
private val PrimaryLip = Color(0xFF3730A3)
private val WarningBg = Color(0xFFF59E0B)
private val WarningLip = Color(0xFFB45309)

/** رنگ‌های روشن و تیره؛ دکمه‌های رنگی در هر دو حالت یکسان‌اند. */
private data class Palette(
    val bgTop: Color,
    val bgBottom: Color,
    val card: Color,
    val cardBorder: Color,
    val ink: Color,
    val muted: Color,
    val softBg: Color,
    val softBorder: Color,
    val softText: Color,
    val pinkCard: Color,
    val blueCard: Color,
    val track: Color,
    val successText: Color,
    val warningText: Color,
    val dangerText: Color,
    val chipExcellentBg: Color,
    val chipExcellentText: Color,
    val chipMediumBg: Color,
    val chipMediumText: Color
)

private val LightPalette = Palette(
    bgTop = Color(0xFFFFFDF7),
    bgBottom = Color.White,
    card = Color.White,
    cardBorder = Color(0xFF17142B),
    ink = Color(0xFF17142B),
    muted = Color(0xFF776B9E),
    softBg = Color(0xFFEEF2FF),
    softBorder = Color(0xFFC7D2FE),
    softText = Color(0xFF3730A3),
    pinkCard = Color(0xFFFFE3EC),
    blueCard = Color(0xFFDDEEFF),
    track = Color(0xFFF4F2FF),
    successText = SuccessLip,
    warningText = WarningLip,
    dangerText = Color(0xFFDC2626),
    chipExcellentBg = Color(0xFFDCFCE7),
    chipExcellentText = SuccessLip,
    chipMediumBg = Color(0xFFFEF3C7),
    chipMediumText = WarningLip
)

private val DarkPalette = Palette(
    bgTop = Color(0xFF0B1026),
    bgBottom = Color(0xFF0B1026),
    card = Color(0xFF151B3D),
    cardBorder = Color(0xFF2A3266),
    ink = Color(0xFFE8ECFF),
    muted = Color(0xFFA5B4FC),
    softBg = Color(0xFF1B2247),
    softBorder = Color(0xFF4F46E5),
    softText = Color(0xFFC7D2FE),
    pinkCard = Color(0xFF2A1836),
    blueCard = Color(0xFF12263F),
    track = Color(0xFF0B1026),
    successText = Color(0xFF4ADE80),
    warningText = Color(0xFFFBBF24),
    dangerText = Color(0xFFF87171),
    chipExcellentBg = Color(0xFF14532D),
    chipExcellentText = Color(0xFF86EFAC),
    chipMediumBg = Color(0xFF451A03),
    chipMediumText = Color(0xFFFCD34D)
)

private val LocalPalette = staticCompositionLocalOf { LightPalette }

private val VazirFamily = FontFamily(
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold)
)
private val LalezarFamily = FontFamily(
    Font(R.font.lalezar_regular, FontWeight.Normal)
)

private fun appTypography(): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = VazirFamily),
        displayMedium = base.displayMedium.copy(fontFamily = VazirFamily),
        displaySmall = base.displaySmall.copy(fontFamily = VazirFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = VazirFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = VazirFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = VazirFamily),
        titleLarge = base.titleLarge.copy(fontFamily = VazirFamily),
        titleMedium = base.titleMedium.copy(fontFamily = VazirFamily),
        titleSmall = base.titleSmall.copy(fontFamily = VazirFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = VazirFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = VazirFamily),
        bodySmall = base.bodySmall.copy(fontFamily = VazirFamily),
        labelLarge = base.labelLarge.copy(fontFamily = VazirFamily),
        labelMedium = base.labelMedium.copy(fontFamily = VazirFamily),
        labelSmall = base.labelSmall.copy(fontFamily = VazirFamily)
    )
}

/** یک اسکن ذخیره‌شده در تاریخچه، با شبکه و زمان خودش. */
private data class ScanRecord(
    val id: Long,
    val network: String,
    val timestamp: Long,
    val hijackedCount: Int,
    val results: List<ResolverResult>
)

/** ذخیره دائمی تاریخچه و حالت تم روی خود گوشی؛ هیچ داده‌ای بیرون نمی‌رود. */
private object Store {
    private const val PREFS = "dnshunter"
    private const val KEY_HISTORY = "history"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_CUSTOM = "custom_resolvers"
    private const val MAX_RECORDS = 30

    fun loadThemeMode(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_THEME, 0)

    fun saveThemeMode(context: Context, mode: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_THEME, mode).apply()
    }

    fun loadCustomResolvers(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM, null) ?: return emptyList()
        return raw.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    fun saveCustomResolvers(context: Context, ips: List<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_CUSTOM, ips.joinToString("\n")).apply()
    }

    fun loadHistory(context: Context): List<ScanRecord> {
        return try {
            val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_HISTORY, null) ?: return emptyList()
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                val resultsArray = obj.getJSONArray("results")
                val results = (0 until resultsArray.length()).map { j ->
                    val r = resultsArray.getJSONObject(j)
                    ResolverResult(
                        ip = r.getString("ip"),
                        pingMs = r.getLong("ping"),
                        score = r.getInt("score"),
                        nxdomainOk = r.optBoolean("nx"),
                        ednsOk = r.optBoolean("edns"),
                        longNameOk = r.optBoolean("long"),
                        txtOk = r.optBoolean("txt")
                    )
                }
                ScanRecord(
                    id = obj.getLong("id"),
                    network = obj.getString("network"),
                    timestamp = obj.getLong("time"),
                    hijackedCount = obj.optInt("hijacked"),
                    results = results
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveHistory(context: Context, records: List<ScanRecord>) {
        try {
            val array = JSONArray()
            records.take(MAX_RECORDS).forEach { record ->
                val resultsArray = JSONArray()
                record.results.forEach { r ->
                    resultsArray.put(
                        JSONObject()
                            .put("ip", r.ip)
                            .put("ping", r.pingMs)
                            .put("score", r.score)
                            .put("nx", r.nxdomainOk)
                            .put("edns", r.ednsOk)
                            .put("long", r.longNameOk)
                            .put("txt", r.txtOk)
                    )
                }
                array.put(
                    JSONObject()
                        .put("id", record.id)
                        .put("network", record.network)
                        .put("time", record.timestamp)
                        .put("hijacked", record.hijackedCount)
                        .put("results", resultsArray)
                )
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_HISTORY, array.toString()).apply()
        } catch (e: Exception) {
            // ذخیره تاریخچه نباید برنامه را خراب کند.
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // حالت تم: ۰ خودکار، ۱ روشن، ۲ تیره
            var themeMode by remember { mutableIntStateOf(Store.loadThemeMode(this)) }
            val dark = when (themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            val palette = if (dark) DarkPalette else LightPalette
            MaterialTheme(
                colorScheme = if (dark) {
                    darkColorScheme(
                        primary = PrimaryBg,
                        background = palette.bgTop,
                        surface = palette.card,
                        onBackground = palette.ink,
                        onSurface = palette.ink
                    )
                } else {
                    lightColorScheme(
                        primary = PrimaryBg,
                        background = palette.bgTop,
                        surface = palette.card,
                        onBackground = palette.ink,
                        onSurface = palette.ink
                    )
                },
                typography = appTypography()
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalPalette provides palette
                ) {
                    DnsHunterApp(
                        themeMode = themeMode,
                        onThemeModeChange = { mode ->
                            themeMode = mode
                            Store.saveThemeMode(this, mode)
                        }
                    )
                }
            }
        }
    }
}

private fun fa(value: Number): String {
    val persian = "۰۱۲۳۴۵۶۷۸۹"
    return value.toString().map { ch ->
        if (ch.isDigit()) persian[ch - '0'] else ch
    }.joinToString("")
}

private fun faDate(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(timestamp))
    val dayMs = 24L * 60 * 60 * 1000
    val label = when {
        now - timestamp < dayMs &&
            SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(now)) ==
            SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(timestamp)) -> "امروز"
        now - timestamp < 2 * dayMs -> "دیروز"
        else -> SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(timestamp))
    }
    return "$label ساعت ${fa(time)}"
}

private fun detectNetwork(context: Context): String {
    return try {
        val manager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return "بدون شبکه"
        val caps = manager.getNetworkCapabilities(network) ?: return "بدون شبکه"
        when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN روشن است"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "وای‌فای"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "دیتای گوشی"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "شبکه سیمی"
            else -> "شبکه فعلی"
        }
    } catch (e: Exception) {
        "شبکه فعلی"
    }
}

/**
 * دکمه Tactile 3D / Playful Flow طبق مشخصات امین:
 * لبه پایین تیره‌تر، سایه ۵dp، موقع فشار ۴dp پایین می‌رود و سایه ۱dp می‌شود.
 */
@Composable
private fun TactileButton(
    text: String,
    background: Color,
    lip: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    height: Dp = 52.dp,
    radius: Dp = 16.dp,
    fontSize: Float = 15.5f,
    shadowDepth: Dp = 5.dp,
    pressDepth: Dp = 4.dp,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .height(height + shadowDepth)
            .alpha(if (enabled) 1f else 0.55f)
    ) {
        // لبه پایینی تیره‌تر
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(height)
                .background(lip, shape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = if (pressed && enabled) pressDepth else 0.dp)
                .fillMaxWidth()
                .height(height)
                .background(background, shape)
                .border(2.dp, lip, shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled
                ) { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(17.dp),
                        color = Color.White,
                        strokeWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = textColor,
                    fontSize = fontSize.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PanelCard(
    modifier: Modifier = Modifier,
    background: Color? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .shadow(4.dp, shape)
            .background(background ?: palette.card, shape)
            .border(1.5.dp, palette.cardBorder, shape)
            .padding(10.dp)
    ) {
        content()
    }
}

@Composable
private fun Header() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.radialGradient(
                    colors = listOf(NavyLight, Navy, NavyDeep),
                    center = Offset(900f, 0f),
                    radius = 1100f
                )
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 34f
            var x = step / 2
            while (x < size.width) {
                var y = step / 2
                while (y < size.height) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.16f),
                        radius = 3.5f,
                        center = Offset(x, y)
                    )
                    y += step
                }
                x += step
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White)) { append("DNS ") }
                        withStyle(SpanStyle(color = Gold)) { append("Hunter") }
                    },
                    fontFamily = LalezarFamily,
                    fontSize = 36.sp
                )
                Text(
                    text = "اسکنر ریزالور DNS",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            // کره شبکه DNS با حلقه طلایی
            Canvas(modifier = Modifier.size(56.dp)) {
                val center = Offset(size.width / 2, size.height / 2)
                val radius = size.minDimension / 2 - 4f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFBDEFFF), Color(0xFF4361EE), Navy),
                        center = Offset(center.x - radius * 0.35f, center.y - radius * 0.4f),
                        radius = radius * 1.6f
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(color = Gold, radius = radius, center = center, style = Stroke(4f))
                drawOval(
                    color = Color(0xFFCAF0F8).copy(alpha = 0.75f),
                    topLeft = Offset(center.x - radius, center.y - radius * 0.45f),
                    size = Size(radius * 2, radius * 0.9f),
                    style = Stroke(2.5f)
                )
                drawOval(
                    color = Color(0xFFCAF0F8).copy(alpha = 0.75f),
                    topLeft = Offset(center.x - radius * 0.45f, center.y - radius),
                    size = Size(radius * 0.9f, radius * 2),
                    style = Stroke(2.5f)
                )
            }
        }
    }
}

/** ردیف یک ریزالور: آی‌پی، پینگ و برچسب کیفیت یا «در حال تست». */
@Composable
private fun ResolverRow(result: ResolverResult, compact: Boolean = false, onClick: (() -> Unit)? = null) {
    val palette = LocalPalette.current
    PanelCard(
        modifier = Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    result.ip,
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (compact) 13.sp else 14.sp,
                    fontWeight = FontWeight.Black,
                    color = palette.ink
                )
            }
            Text(
                "${fa(result.pingMs)}ms",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.muted
            )
            val (chipBg, chipText, chipLabel) = when {
                result.pending -> Triple(palette.softBg, palette.softText, "در حال تست")
                result.quality == "عالی" -> Triple(
                    palette.chipExcellentBg, palette.chipExcellentText,
                    "عالی ${fa(result.score)}"
                )
                result.quality == "خوب" -> Triple(
                    palette.softBg, palette.softText, "خوب ${fa(result.score)}"
                )
                else -> Triple(
                    palette.chipMediumBg, palette.chipMediumText,
                    "متوسط ${fa(result.score)}"
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(chipBg)
                    .padding(horizontal = 9.dp, vertical = 2.dp)
            ) {
                Text(
                    chipLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = chipText
                )
            }
        }
    }
}

@Composable
private fun TipsCard() {
    val palette = LocalPalette.current
    PanelCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("راهنمای سریع", fontSize = 13.sp, fontWeight = FontWeight.Black, color = palette.ink)
            Text(
                "• قبل از اسکن، VPN را خاموش کن.",
                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.muted
            )
            Text(
                "• برای وای‌فای و دیتای گوشی جدا اسکن بزن؛ سالم هر شبکه فرق می‌کند.",
                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.muted
            )
            Text(
                "• بهترین‌ها را کپی کن و در SlipNet یا WhiteDNS بگذار.",
                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.muted
            )
        }
    }
}

@Composable
private fun DnsHunterApp(
    themeMode: Int,
    onThemeModeChange: (Int) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val palette = LocalPalette.current

    var tab by remember { mutableIntStateOf(0) }
    var scanning by remember { mutableStateOf(false) }
    var scanStage by remember { mutableIntStateOf(1) }
    var hijackedCount by remember { mutableIntStateOf(0) }
    var checked by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var healthyCount by remember { mutableIntStateOf(0) }
    var results by remember { mutableStateOf<List<ResolverResult>>(emptyList()) }
    var liveResults by remember { mutableStateOf<List<ResolverResult>>(emptyList()) }
    var history by remember { mutableStateOf(Store.loadHistory(context)) }
    var viewingRecord by remember { mutableStateOf<ScanRecord?>(null) }
    var tunnelDomain by remember { mutableStateOf("") }
    var networkLabel by remember { mutableStateOf(detectNetwork(context)) }
    var scanJob by remember { mutableStateOf<Job?>(null) }
    var generation by remember { mutableIntStateOf(0) }
    val defaultResolverCount = remember { DnsScanner.loadResolvers(context).size }
    var customResolvers by remember { mutableStateOf(Store.loadCustomResolvers(context)) }
    val resolverCount = if (customResolvers.isNotEmpty()) customResolvers.size else defaultResolverCount
    var pendingExport by remember { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pendingExport.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "فایل txt ذخیره شد", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "ذخیره فایل نشد", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // بافر زنده وسط اسکن؛ هر ۳۰۰ میلی‌ثانیه یکجا روی صفحه می‌نشیند تا رابط گیر نکند.
    val liveBuffer = remember { LinkedHashMap<String, ResolverResult>() }
    val liveLock = remember { Any() }
    var liveDirty by remember { mutableStateOf(false) }

    fun publishLive() {
        val snapshot = synchronized(liveLock) { liveBuffer.values.toList() }
        liveResults = snapshot.sortedWith(
            compareBy<ResolverResult> { it.pending }
                .thenByDescending { it.score }
                .thenBy { it.pingMs }
        )
        results = liveResults.filter { !it.pending }
        liveDirty = false
    }

    LaunchedEffect(tab) {
        networkLabel = detectNetwork(context)
    }

    fun copyText(text: String, message: String) {
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun stopScan() {
        generation++
        scanJob?.cancel()
        scanJob = null
        scanning = false
    }

    fun startScan(onlyIps: List<String>? = null) {
        networkLabel = detectNetwork(context)
        if (networkLabel == "بدون شبکه") {
            Toast.makeText(context, "شبکه‌ای وصل نیست؛ اول اینترنت را وصل کن", Toast.LENGTH_SHORT)
                .show()
            return
        }
        if (resolverCount == 0 && onlyIps.isNullOrEmpty()) {
            Toast.makeText(context, "فهرست ریزالورها خوانده نشد", Toast.LENGTH_SHORT).show()
            return
        }
        val scanNetwork = networkLabel
        val myGeneration = ++generation
        scanning = true
        scanStage = 1
        hijackedCount = 0
        checked = 0
        total = 0
        healthyCount = 0
        results = emptyList()
        liveResults = emptyList()
        viewingRecord = null
        synchronized(liveLock) { liveBuffer.clear() }
        // انتشار دسته‌ای لیست زنده
        val flushJob = scope.launch {
            while (myGeneration == generation) {
                delay(300)
                if (liveDirty && myGeneration == generation) publishLive()
            }
        }
        scanJob = scope.launch {
            try {
                val outcome = DnsScanner.scan(
                    context = context,
                    onProgress = { stage, doneCount, totalCount, healthy ->
                        if (myGeneration == generation) {
                            scanStage = stage
                            checked = doneCount
                            total = totalCount
                            healthyCount = healthy
                        }
                    },
                    onFound = { result ->
                        if (myGeneration == generation) {
                            synchronized(liveLock) { liveBuffer[result.ip] = result }
                            liveDirty = true
                        }
                    },
                    onlyIps = onlyIps ?: customResolvers.takeIf { it.isNotEmpty() },
                    onAlive = { result ->
                        if (myGeneration == generation) {
                            synchronized(liveLock) {
                                if (!liveBuffer.containsKey(result.ip)) {
                                    liveBuffer[result.ip] = result
                                }
                            }
                            liveDirty = true
                        }
                    }
                )
                if (myGeneration == generation) {
                    publishLive()
                    results = outcome.results
                    liveResults = outcome.results
                    hijackedCount = outcome.hijackedCount
                    // ذخیره دائمی در تاریخچه، با شبکه و زمان همین اسکن
                    val record = ScanRecord(
                        id = System.currentTimeMillis(),
                        network = scanNetwork,
                        timestamp = System.currentTimeMillis(),
                        hijackedCount = outcome.hijackedCount,
                        results = outcome.results
                    )
                    history = (listOf(record) + history).take(30)
                    Store.saveHistory(context, history)
                    tab = 1
                }
            } catch (e: CancellationException) {
                // توقف توسط کاربر؛ اسکن نصفه در تاریخچه ذخیره نمی‌شود.
            } finally {
                flushJob.cancel()
                if (myGeneration == generation) {
                    scanning = false
                }
            }
        }
    }

    val shownResults = viewingRecord?.results ?: results
    val shownHijacked = viewingRecord?.hijackedCount ?: hijackedCount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
    ) {
        Header()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(11.dp)
        ) {
            when (tab) {
                0 -> ScanScreen(
                    networkLabel = networkLabel,
                    resolverCount = resolverCount,
                    scanning = scanning,
                    scanStage = scanStage,
                    checked = checked,
                    total = total,
                    healthyCount = healthyCount,
                    liveResults = liveResults,
                    lastRecord = history.firstOrNull(),
                    customCount = customResolvers.size,
                    onToggleScan = { if (scanning) stopScan() else startScan() },
                    onCopyIp = { ip -> copyText(ip, "کپی شد: $ip") },
                    onQuickRescan = {
                        history.firstOrNull()?.let { record ->
                            startScan(record.results.take(100).map { it.ip })
                        }
                    }
                )
                1 -> ResultsScreen(
                    results = shownResults,
                    scanning = scanning,
                    hijackedCount = shownHijacked,
                    viewingTitle = viewingRecord?.let {
                        "اسکن ${it.network} · ${faDate(it.timestamp)}"
                    },
                    onBackToHistory = {
                        viewingRecord = null
                        tab = 2
                    },
                    onCopyIps = { ips, message ->
                        copyText(ips.joinToString("\n"), message)
                    },
                    onExportTxt = { ips ->
                        pendingExport = ips.joinToString("\n")
                        exportLauncher.launch("dnshunter-resolvers.txt")
                    },
                    onShareText = { ips ->
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, ips.joinToString("\n"))
                        }
                        context.startActivity(
                            Intent.createChooser(intent, "اشتراک لیست ریزالورها")
                        )
                    }
                )
                2 -> HistoryScreen(
                    history = history,
                    onOpen = { record ->
                        viewingRecord = record
                        tab = 1
                    },
                    onDelete = { record ->
                        history = history.filterNot { it.id == record.id }
                        if (viewingRecord?.id == record.id) viewingRecord = null
                        Store.saveHistory(context, history)
                        Toast.makeText(context, "اسکن حذف شد", Toast.LENGTH_SHORT).show()
                    },
                    onRescan = { record ->
                        startScan(record.results.map { it.ip })
                        tab = 0
                    },
                    onClearAll = {
                        history = emptyList()
                        viewingRecord = null
                        Store.saveHistory(context, history)
                        Toast.makeText(context, "تاریخچه پاک شد", Toast.LENGTH_SHORT).show()
                    }
                )
                else -> SettingsScreen(
                    tunnelDomain = tunnelDomain,
                    onDomainChange = { tunnelDomain = it },
                    onPaste = {
                        val pasted = clipboard.getText()?.text?.trim().orEmpty()
                        if (pasted.isNotEmpty()) {
                            tunnelDomain = pasted
                            Toast.makeText(context, "دامنه چسبانده شد", Toast.LENGTH_SHORT)
                                .show()
                        } else {
                            Toast.makeText(context, "چیزی برای چسباندن نیست", Toast.LENGTH_SHORT)
                                .show()
                        }
                    },
                    resolverCount = resolverCount,
                    customCount = customResolvers.size,
                    onImportCustom = { text ->
                        val ips = text.split(Regex("[\\s,;]+"))
                            .map { it.trim() }
                            .filter { ip ->
                                val parts = ip.split(".")
                                parts.size == 4 && parts.all { part ->
                                    part.isNotEmpty() && part.all { it.isDigit() } &&
                                        (part.toIntOrNull() ?: 256) in 0..255
                                }
                            }
                            .distinct()
                        if (ips.isEmpty()) {
                            Toast.makeText(context, "آی‌پی درستی پیدا نشد", Toast.LENGTH_SHORT).show()
                        } else {
                            customResolvers = ips
                            Store.saveCustomResolvers(context, ips)
                            Toast.makeText(
                                context,
                                "${fa(ips.size)} ریزالور وارد شد؛ اسکن بعدی روی همین‌ها است",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onClearCustom = {
                        customResolvers = emptyList()
                        Store.saveCustomResolvers(context, emptyList())
                        Toast.makeText(context, "لیست واردشده پاک شد", Toast.LENGTH_SHORT).show()
                    },
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange
                )
            }
        }

        // تب‌های پایین
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp)
                .padding(bottom = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val tabs = listOf("اسکن", "نتیجه", "تاریخچه", "تنظیمات")
            tabs.forEachIndexed { index, title ->
                val active = tab == index
                TactileButton(
                    text = title,
                    background = if (active) PrimaryBg else palette.softBg,
                    lip = if (active) PrimaryLip else palette.softBorder,
                    textColor = if (active) Color.White else palette.softText,
                    onClick = { tab = index },
                    modifier = Modifier.weight(1f),
                    height = 44.dp,
                    radius = 12.dp,
                    fontSize = 13f,
                    shadowDepth = 3.dp,
                    pressDepth = 2.dp
                )
            }
        }
    }
}

@Composable
private fun ScanScreen(
    networkLabel: String,
    resolverCount: Int,
    scanning: Boolean,
    scanStage: Int,
    checked: Int,
    total: Int,
    healthyCount: Int,
    liveResults: List<ResolverResult>,
    lastRecord: ScanRecord?,
    customCount: Int,
    onToggleScan: () -> Unit,
    onCopyIp: (String) -> Unit,
    onQuickRescan: () -> Unit
) {
    val palette = LocalPalette.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelCard(
                modifier = Modifier.weight(1f),
                background = palette.pinkCard
            ) {
                Column {
                    Text("شبکه فعلی", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.muted)
                    Text(networkLabel, fontSize = 15.sp, fontWeight = FontWeight.Black, color = palette.ink)
                }
            }
            PanelCard(
                modifier = Modifier.weight(1f),
                background = palette.blueCard
            ) {
                Column {
                    Text(
                        "ریزالور آماده بررسی",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.muted
                    )
                    Text(fa(resolverCount), fontSize = 15.sp, fontWeight = FontWeight.Black, color = palette.ink)
                }
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        PanelCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                if (scanning) {
                    TactileButton(
                        text = "در حال بررسی… توقف",
                        background = WarningBg,
                        lip = WarningLip,
                        onClick = onToggleScan,
                        modifier = Modifier.fillMaxWidth(),
                        loading = true
                    )
                } else {
                    TactileButton(
                        text = if (lastRecord != null) "بررسی دوباره" else "شروع اسکن",
                        background = SuccessBg,
                        lip = SuccessLip,
                        onClick = onToggleScan,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(11.dp))

                // نوار پیشرفت
                val fraction = if (total > 0) checked.toFloat() / total.toFloat() else 0f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(11.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.track)
                        .border(1.5.dp, palette.cardBorder, RoundedCornerShape(999.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .background(
                                Brush.horizontalGradient(listOf(SuccessBg, PrimaryBg))
                            )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val percent = if (total > 0) checked * 100 / total else 0
                    Text(
                        "${fa(percent)}٪",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.ink
                    )
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = palette.successText)) {
                                append("سالم: ${fa(healthyCount)}")
                            }
                            append(" · بررسی‌شده: ${fa(checked)}")
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.ink
                    )
                }

                if (scanning) {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        if (scanStage == 1) {
                            "مرحله ۱ از ۲: پیدا کردن ریزالورهای سالم"
                        } else {
                            "مرحله ۲ از ۲: تست سازگاری با تونل و امتیازدهی"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.muted
                    )
                }
                if (networkLabel == "VPN روشن است") {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        "برای نتیجه درست، اول VPN را خاموش کن و بعد اسکن بزن.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.warningText
                    )
                } else if (!scanning) {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        "تنظیمات اسکن به‌صورت خودکار انجام می‌شود.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.muted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        if (scanning) {
            // فقط همین بخش پیدا‌شده‌ها اسکرول می‌شود؛ بقیه صفحه ثابت است.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "سالم‌های پیدا‌شده تا اینجا",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = palette.ink
                )
                Text(
                    "${fa(liveResults.size)} تا",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.successText
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            if (liveResults.isEmpty()) {
                PanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "در حال جست‌وجو… اولین سالم‌ها همین‌جا ظاهر می‌شوند.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.muted
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(liveResults, key = { it.ip }) { result ->
                        ResolverRow(result, compact = true, onClick = { onCopyIp(result.ip) })
                    }
                }
            }
        } else {
            // قبل از اسکن: آخرین اسکن ذخیره‌شده و بهترین‌هایش، بعد راهنما.
            if (lastRecord != null) {
                PanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "آخرین اسکن · ${lastRecord.network}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = palette.ink
                            )
                            Text(
                                "${fa(lastRecord.results.size)} سالم",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = palette.successText
                            )
                        }
                        Text(
                            faDate(lastRecord.timestamp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.muted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    "بهترین‌های آخرین اسکن",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(7.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    lastRecord.results.take(3).forEach { result ->
                        ResolverRow(result, compact = true, onClick = { onCopyIp(result.ip) })
                    }
                }
                Spacer(modifier = Modifier.height(9.dp))
            }
            if (customCount > 0) {
                PanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "لیست واردشده خودت فعال است: ${fa(customCount)} ریزالور. از تنظیمات می‌توانی پاکش کنی.",
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                }
                Spacer(modifier = Modifier.height(9.dp))
            }
            if (lastRecord != null && lastRecord.results.isNotEmpty()) {
                TactileButton(
                    text = "اسکن دوباره بهترین‌های قبلی",
                    background = palette.softBg,
                    lip = palette.softBorder,
                    textColor = palette.softText,
                    onClick = onQuickRescan,
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp, radius = 12.dp, fontSize = 13f,
                    shadowDepth = 3.dp, pressDepth = 2.dp
                )
                Spacer(modifier = Modifier.height(9.dp))
            }
            TipsCard()
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ResultsScreen(
    results: List<ResolverResult>,
    scanning: Boolean,
    hijackedCount: Int,
    viewingTitle: String?,
    onBackToHistory: () -> Unit,
    onCopyIps: (List<String>, String) -> Unit,
    onExportTxt: (List<String>) -> Unit,
    onShareText: (List<String>) -> Unit
) {
    val palette = LocalPalette.current
    var pingLimit by remember { mutableIntStateOf(0) }
    var qualityFilter by remember { mutableStateOf("همه") }
    var sortByPing by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    val filtered = results
        .filter { pingLimit == 0 || it.pingMs < pingLimit }
        .filter { qualityFilter == "همه" || it.quality == qualityFilter }
        .filter { search.isBlank() || it.ip.contains(search.trim()) }
        .sortedWith(
            if (sortByPing) {
                compareBy<ResolverResult> { it.pingMs }.thenByDescending { it.score }
            } else {
                compareByDescending<ResolverResult> { it.score }.thenBy { it.pingMs }
            }
        )
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                viewingTitle ?: "بهترین ریزالورها",
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = palette.ink
            )
            if (viewingTitle != null) {
                TactileButton(
                    text = "تاریخچه",
                    background = palette.softBg,
                    lip = palette.softBorder,
                    textColor = palette.softText,
                    onClick = onBackToHistory,
                    modifier = Modifier.width(96.dp),
                    height = 44.dp,
                    radius = 12.dp,
                    fontSize = 13f,
                    shadowDepth = 3.dp,
                    pressDepth = 2.dp
                )
            }
        }
        if (hijackedCount > 0) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "${fa(hijackedCount)} ریزالور هایجک‌کننده حذف شد.",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.warningText
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (results.isNotEmpty()) {
            // فیلتر پینگ
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0 to "همه پینگ‌ها", 100 to "زیر ۱۰۰", 300 to "زیر ۳۰۰", 500 to "زیر ۵۰۰")
                    .forEach { (limit, title) ->
                        val active = pingLimit == limit
                        TactileButton(
                            text = title,
                            background = if (active) PrimaryBg else palette.softBg,
                            lip = if (active) PrimaryLip else palette.softBorder,
                            textColor = if (active) Color.White else palette.softText,
                            onClick = { pingLimit = limit },
                            modifier = Modifier.width(104.dp),
                            height = 44.dp, radius = 999.dp, fontSize = 13f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                    }
            }
            Spacer(modifier = Modifier.height(6.dp))
            // فیلتر کیفیت و مرتب‌سازی
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("همه", "عالی", "خوب", "متوسط").forEach { quality ->
                    val active = qualityFilter == quality
                    TactileButton(
                        text = quality,
                        background = if (active) PrimaryBg else palette.softBg,
                        lip = if (active) PrimaryLip else palette.softBorder,
                        textColor = if (active) Color.White else palette.softText,
                        onClick = { qualityFilter = quality },
                        modifier = Modifier.width(76.dp),
                        height = 44.dp, radius = 999.dp, fontSize = 13f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                }
                TactileButton(
                    text = if (sortByPing) "مرتب: پینگ" else "مرتب: امتیاز",
                    background = palette.softBg,
                    lip = palette.softBorder,
                    textColor = palette.softText,
                    onClick = { sortByPing = !sortByPing },
                    modifier = Modifier.width(116.dp),
                    height = 44.dp, radius = 999.dp, fontSize = 13f,
                    shadowDepth = 3.dp, pressDepth = 2.dp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("جست‌وجوی آی‌پی…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.ink,
                        unfocusedTextColor = palette.ink,
                        focusedBorderColor = PrimaryBg,
                        unfocusedBorderColor = palette.softBorder,
                        focusedContainerColor = palette.card,
                        unfocusedContainerColor = palette.card,
                        cursorColor = PrimaryBg
                    )
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "${fa(filtered.size)} ریزالور با این فیلتر · روی هر ریزالور بزن تا آی‌پی‌اش کپی شود.",
                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
            )
            Spacer(modifier = Modifier.height(7.dp))
        }

        if (results.isEmpty()) {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (scanning) {
                        "در حال بررسی… ریزالورهای سالم همین‌جا ظاهر می‌شوند."
                    } else {
                        "هنوز اسکنی انجام نشده. از صفحه اسکن شروع کن."
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.muted
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            TipsCard()
            Spacer(modifier = Modifier.weight(1f))
        } else {
            if (filtered.isEmpty()) {
                PanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "با این فیلتر چیزی پیدا نشد؛ فیلتر را کمتر کن.",
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(filtered, key = { it.ip }) { result ->
                        ResolverRow(result, onClick = {
                            onCopyIps(listOf(result.ip), "کپی شد: ${result.ip}")
                        })
                    }
                }
            }
            Spacer(modifier = Modifier.height(9.dp))
        }

        TactileButton(
            text = "کپی بهترین‌ها (${fa(minOf(10, filtered.size))} تا)",
            background = PrimaryBg,
            lip = PrimaryLip,
            onClick = {
                onCopyIps(
                    filtered.take(10).map { it.ip },
                    "${fa(minOf(10, filtered.size))} ریزالور اول کپی شد"
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = filtered.isNotEmpty()
        )
        Spacer(modifier = Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TactileButton(
                text = "کپی همه (${fa(filtered.size)})",
                background = palette.softBg,
                lip = palette.softBorder,
                textColor = palette.softText,
                onClick = {
                    onCopyIps(filtered.map { it.ip }, "${fa(filtered.size)} ریزالور کپی شد")
                },
                modifier = Modifier.weight(1f),
                height = 44.dp, radius = 12.dp, fontSize = 13f,
                shadowDepth = 3.dp, pressDepth = 2.dp,
                enabled = filtered.isNotEmpty()
            )
            TactileButton(
                text = "خروجی txt",
                background = palette.softBg,
                lip = palette.softBorder,
                textColor = palette.softText,
                onClick = { onExportTxt(filtered.map { it.ip }) },
                modifier = Modifier.weight(1f),
                height = 44.dp, radius = 12.dp, fontSize = 13f,
                shadowDepth = 3.dp, pressDepth = 2.dp,
                enabled = filtered.isNotEmpty()
            )
            TactileButton(
                text = "اشتراک",
                background = palette.softBg,
                lip = palette.softBorder,
                textColor = palette.softText,
                onClick = { onShareText(filtered.take(50).map { it.ip }) },
                modifier = Modifier.weight(1f),
                height = 44.dp, radius = 12.dp, fontSize = 13f,
                shadowDepth = 3.dp, pressDepth = 2.dp,
                enabled = filtered.isNotEmpty()
            )
        }
    }
}

@Composable
private fun HistoryScreen(
    history: List<ScanRecord>,
    onOpen: (ScanRecord) -> Unit,
    onDelete: (ScanRecord) -> Unit,
    onRescan: (ScanRecord) -> Unit,
    onClearAll: () -> Unit
) {
    val palette = LocalPalette.current
    var confirmClear by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("اسکن‌های قبلی", fontSize = 15.sp, fontWeight = FontWeight.Black, color = palette.ink)
            if (history.isNotEmpty()) {
                TactileButton(
                    text = if (confirmClear) "مطمئنی؟ پاک کن" else "پاک کردن همه",
                    background = if (confirmClear) Color(0xFFDC2626) else palette.softBg,
                    lip = if (confirmClear) Color(0xFF991B1B) else palette.softBorder,
                    textColor = if (confirmClear) Color.White else palette.dangerText,
                    onClick = {
                        if (confirmClear) {
                            confirmClear = false
                            onClearAll()
                        } else {
                            confirmClear = true
                        }
                    },
                    modifier = Modifier.width(132.dp),
                    height = 44.dp,
                    radius = 12.dp,
                    fontSize = 13f,
                    shadowDepth = 3.dp,
                    pressDepth = 2.dp
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (history.isEmpty()) {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "هنوز اسکنی ثبت نشده است. اولین اسکنت همین‌جا ذخیره می‌شود و با بستن برنامه هم می‌ماند.",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.muted
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            TipsCard()
            Spacer(modifier = Modifier.weight(1f))
        } else {
            // خلاصه بالای تاریخچه
            val totalHealthy = history.sumOf { it.results.size }
            val networks = history.map { it.network }.distinct().size
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelCard(modifier = Modifier.weight(1f), background = palette.blueCard) {
                    Column {
                        Text("اسکن ذخیره‌شده", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.muted)
                        Text(fa(history.size), fontSize = 15.sp, fontWeight = FontWeight.Black, color = palette.ink)
                    }
                }
                PanelCard(modifier = Modifier.weight(1f), background = palette.pinkCard) {
                    Column {
                        Text("شبکه", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.muted)
                        Text(fa(networks), fontSize = 15.sp, fontWeight = FontWeight.Black, color = palette.ink)
                    }
                }
                PanelCard(modifier = Modifier.weight(1f)) {
                    Column {
                        Text("مجموع سالم‌ها", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.muted)
                        Text(fa(totalHealthy), fontSize = 15.sp, fontWeight = FontWeight.Black, color = palette.successText)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "روی هر اسکن بزن تا نتیجه‌اش را ببینی و کپی کنی.",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.muted
            )
            Spacer(modifier = Modifier.height(7.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(history, key = { it.id }) { record ->
                    // مقایسه با اسکن قبلیِ همان شبکه
                    val index = history.indexOf(record)
                    val previous = history.drop(index + 1)
                        .firstOrNull { it.network == record.network }
                    PanelCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpen(record) },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        record.network,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = palette.ink
                                    )
                                    Text(
                                        faDate(record.timestamp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.muted
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${fa(record.results.size)} سالم",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        color = palette.successText
                                    )
                                    val best = record.results.firstOrNull()
                                    if (best != null) {
                                        Text(
                                            "بهترین پینگ ${fa(record.results.minOf { it.pingMs })}ms",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.muted
                                        )
                                    }
                                }
                            }
                            if (previous != null) {
                                val diff = record.results.size - previous.results.size
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    when {
                                        diff > 0 ->
                                            "نسبت به اسکن قبلی همین شبکه: ${fa(diff)} سالم بیشتر"
                                        diff < 0 ->
                                            "نسبت به اسکن قبلی همین شبکه: ${fa(-diff)} سالم کمتر"
                                        else ->
                                            "نسبت به اسکن قبلی همین شبکه: همان تعداد سالم"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        diff > 0 -> palette.successText
                                        diff < 0 -> palette.warningText
                                        else -> palette.muted
                                    }
                                )
                            }
                            if (record.hijackedCount > 0) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    "${fa(record.hijackedCount)} هایجک‌کننده حذف شده بود.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.warningText
                                )
                            }
                            Spacer(modifier = Modifier.height(7.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TactileButton(
                                    text = "اسکن دوباره همین‌ها",
                                    background = SuccessBg,
                                    lip = SuccessLip,
                                    onClick = { onRescan(record) },
                                    modifier = Modifier.weight(1.4f),
                                    height = 44.dp, radius = 12.dp, fontSize = 13f,
                                    shadowDepth = 3.dp, pressDepth = 2.dp,
                                    enabled = record.results.isNotEmpty()
                                )
                                TactileButton(
                                    text = "حذف",
                                    background = palette.softBg,
                                    lip = palette.softBorder,
                                    textColor = palette.dangerText,
                                    onClick = { onDelete(record) },
                                    modifier = Modifier.weight(1f),
                                    height = 44.dp, radius = 12.dp, fontSize = 13f,
                                    shadowDepth = 3.dp, pressDepth = 2.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    tunnelDomain: String,
    onDomainChange: (String) -> Unit,
    onPaste: () -> Unit,
    resolverCount: Int,
    customCount: Int,
    onImportCustom: (String) -> Unit,
    onClearCustom: () -> Unit,
    themeMode: Int,
    onThemeModeChange: (Int) -> Unit
) {
    val palette = LocalPalette.current
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("تنظیمات", fontSize = 15.sp, fontWeight = FontWeight.Black, color = palette.ink)
        Spacer(modifier = Modifier.height(8.dp))

        PanelCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text("ظاهر برنامه", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = palette.ink)
                Spacer(modifier = Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val options = listOf("خودکار" to 0, "روشن" to 1, "تیره" to 2)
                    options.forEach { (title, mode) ->
                        val active = themeMode == mode
                        TactileButton(
                            text = title,
                            background = if (active) PrimaryBg else palette.softBg,
                            lip = if (active) PrimaryLip else palette.softBorder,
                            textColor = if (active) Color.White else palette.softText,
                            onClick = { onThemeModeChange(mode) },
                            modifier = Modifier.weight(1f),
                            height = 44.dp,
                            radius = 12.dp,
                            fontSize = 13f,
                            shadowDepth = 3.dp,
                            pressDepth = 2.dp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "خودکار یعنی با روشن و تیره شدن گوشی عوض می‌شود.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.muted
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        PanelCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("دامنه تونل", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = palette.ink)
                    Text(
                        "اختیاری",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.muted
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = tunnelDomain,
                        onValueChange = onDomainChange,
                        placeholder = { Text("t.example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.ink,
                            unfocusedTextColor = palette.ink,
                            focusedBorderColor = PrimaryBg,
                            unfocusedBorderColor = palette.softBorder,
                            focusedContainerColor = palette.card,
                            unfocusedContainerColor = palette.card,
                            cursorColor = PrimaryBg
                        )
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                TactileButton(
                    text = "چسباندن دامنه",
                    background = palette.softBg,
                    lip = palette.softBorder,
                    textColor = palette.softText,
                    onClick = onPaste,
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp,
                    radius = 12.dp,
                    fontSize = 13f,
                    shadowDepth = 3.dp,
                    pressDepth = 2.dp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "فهرست ریزالورها",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.ink
                    )
                    Text(
                        "به‌روز ✓ (${fa(resolverCount)})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = palette.successText
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "درباره برنامه",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.ink
                    )
                    Text(
                        "نسخه ۱",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.muted
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    "دامنه تونل در فاز بعدی روی اسکن اثر می‌گذارد.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "لیست ریزالورها از پروژه findns (مجوز MIT) گرفته شده است.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.muted
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        PanelCard(modifier = Modifier.fillMaxWidth()) {
            var importText by remember { mutableStateOf("") }
            Column {
                Text(
                    "وارد کردن لیست ریزالور",
                    fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = palette.ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    if (customCount > 0) {
                        "الان لیست خودت فعال است: ${fa(customCount)} ریزالور."
                    } else {
                        "آی‌پی‌ها را از برنامه‌های دیگر کپی و اینجا بچسبان؛ اسکن بعدی فقط روی همان‌ها است."
                    },
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                )
                Spacer(modifier = Modifier.height(6.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        placeholder = { Text("1.1.1.1\n8.8.8.8") },
                        modifier = Modifier.fillMaxWidth().height(84.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.ink,
                            unfocusedTextColor = palette.ink,
                            focusedBorderColor = PrimaryBg,
                            unfocusedBorderColor = palette.softBorder,
                            focusedContainerColor = palette.card,
                            unfocusedContainerColor = palette.card,
                            cursorColor = PrimaryBg
                        )
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactileButton(
                        text = "وارد کردن",
                        background = PrimaryBg,
                        lip = PrimaryLip,
                        onClick = {
                            onImportCustom(importText)
                            importText = ""
                        },
                        modifier = Modifier.weight(1f),
                        height = 44.dp, radius = 12.dp, fontSize = 13f,
                        shadowDepth = 3.dp, pressDepth = 2.dp,
                        enabled = importText.isNotBlank()
                    )
                    if (customCount > 0) {
                        TactileButton(
                            text = "پاک کردن لیست من",
                            background = palette.softBg,
                            lip = palette.softBorder,
                            textColor = palette.dangerText,
                            onClick = onClearCustom,
                            modifier = Modifier.weight(1f),
                            height = 44.dp, radius = 12.dp, fontSize = 13f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(9.dp))
        TipsCard()
        Spacer(modifier = Modifier.weight(1f))
    }
}
