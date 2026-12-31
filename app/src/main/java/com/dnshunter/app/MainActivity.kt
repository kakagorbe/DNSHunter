package com.dnshunter.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val Ink = Color(0xFF17142B)
private val NavyDeep = Color(0xFF141233)
private val Navy = Color(0xFF2B2A6B)
private val NavyLight = Color(0xFF5A4FCF)
private val Gold = Color(0xFFFFD166)
private val Cream = Color(0xFFFFFDF7)
private val Muted = Color(0xFF776B9E)
private val SuccessBg = Color(0xFF22C55E)
private val SuccessLip = Color(0xFF15803D)
private val PrimaryBg = Color(0xFF4F46E5)
private val PrimaryLip = Color(0xFF3730A3)
private val WarningBg = Color(0xFFF59E0B)
private val WarningLip = Color(0xFFB45309)
private val SoftBg = Color(0xFFEEF2FF)
private val SoftBorder = Color(0xFFC7D2FE)
private val SoftText = Color(0xFF3730A3)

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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = PrimaryBg,
                    background = Cream,
                    surface = Color.White,
                    onBackground = Ink,
                    onSurface = Ink
                ),
                typography = appTypography()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DnsHunterApp()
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
    background: Color = Color.White,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .shadow(4.dp, shape)
            .background(background, shape)
            .border(1.5.dp, Ink, shape)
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

@Composable
private fun DnsHunterApp() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var tab by remember { mutableIntStateOf(0) }
    var scanning by remember { mutableStateOf(false) }
    var scanStage by remember { mutableIntStateOf(1) }
    var hijackedCount by remember { mutableIntStateOf(0) }
    var checked by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var healthyCount by remember { mutableIntStateOf(0) }
    var results by remember { mutableStateOf<List<ResolverResult>>(emptyList()) }
    var hasScanned by remember { mutableStateOf(false) }
    var lastScanNetwork by remember { mutableStateOf("") }
    var tunnelDomain by remember { mutableStateOf("") }
    var networkLabel by remember { mutableStateOf(detectNetwork(context)) }
    var scanJob by remember { mutableStateOf<Job?>(null) }
    var generation by remember { mutableIntStateOf(0) }
    val resultsLock = remember { Any() }
    val resolverCount = remember { DnsScanner.loadResolvers(context).size }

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

    fun startScan() {
        networkLabel = detectNetwork(context)
        if (networkLabel == "بدون شبکه") {
            Toast.makeText(context, "شبکه‌ای وصل نیست؛ اول اینترنت را وصل کن", Toast.LENGTH_SHORT)
                .show()
            return
        }
        if (resolverCount == 0) {
            Toast.makeText(context, "فهرست ریزالورها خوانده نشد", Toast.LENGTH_SHORT).show()
            return
        }
        val myGeneration = ++generation
        scanning = true
        scanStage = 1
        hijackedCount = 0
        checked = 0
        total = 0
        healthyCount = 0
        results = emptyList()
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
                            synchronized(resultsLock) {
                                results = (results + result).sortedWith(
                                    compareByDescending<ResolverResult> { it.score }
                                        .thenBy { it.pingMs }
                                )
                            }
                        }
                    }
                )
                if (myGeneration == generation) {
                    results = outcome.results
                    hijackedCount = outcome.hijackedCount
                    hasScanned = true
                    lastScanNetwork = networkLabel
                    tab = 1
                }
            } catch (e: CancellationException) {
                // توقف توسط کاربر
            } finally {
                if (myGeneration == generation) {
                    scanning = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Cream, Color.White)))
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
                    hasScanned = hasScanned,
                    onToggleScan = { if (scanning) stopScan() else startScan() }
                )
                1 -> ResultsScreen(
                    results = results,
                    scanning = scanning,
                    hijackedCount = hijackedCount,
                    onCopyTop = {
                        copyText(
                            results.take(10).joinToString("\n") { it.ip },
                            "${fa(minOf(10, results.size))} ریزالور اول کپی شد"
                        )
                    },
                    onCopyAll = {
                        copyText(
                            results.joinToString("\n") { it.ip },
                            "همه ریزالورها کپی شد"
                        )
                    }
                )
                2 -> HistoryScreen(
                    hasScanned = hasScanned,
                    lastScanNetwork = lastScanNetwork,
                    healthyCount = results.size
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
                    resolverCount = resolverCount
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
                    background = if (active) PrimaryBg else SoftBg,
                    lip = if (active) PrimaryLip else SoftBorder,
                    textColor = if (active) Color.White else SoftText,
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
    hasScanned: Boolean,
    onToggleScan: () -> Unit
) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelCard(
                modifier = Modifier.weight(1f),
                background = Color(0xFFFFE3EC)
            ) {
                Column {
                    Text("شبکه فعلی", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Muted)
                    Text(networkLabel, fontSize = 15.sp, fontWeight = FontWeight.Black)
                }
            }
            PanelCard(
                modifier = Modifier.weight(1f),
                background = Color(0xFFDDEEFF)
            ) {
                Column {
                    Text(
                        "ریزالور آماده بررسی",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Muted
                    )
                    Text(fa(resolverCount), fontSize = 15.sp, fontWeight = FontWeight.Black)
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
                        text = if (hasScanned) "بررسی دوباره" else "شروع اسکن",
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
                        .background(Color(0xFFF4F2FF))
                        .border(1.5.dp, Ink, RoundedCornerShape(999.dp))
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
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = SuccessLip)) {
                                append("سالم: ${fa(healthyCount)}")
                            }
                            append(" · بررسی‌شده: ${fa(checked)}")
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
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
                        color = Muted
                    )
                }
                if (networkLabel == "VPN روشن است") {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        "برای نتیجه درست، اول VPN را خاموش کن و بعد اسکن بزن.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarningLip
                    )
                } else {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        "تنظیمات اسکن به‌صورت خودکار انجام می‌شود.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Muted
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultsScreen(
    results: List<ResolverResult>,
    scanning: Boolean,
    hijackedCount: Int,
    onCopyTop: () -> Unit,
    onCopyAll: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "بهترین ریزالورها",
            fontSize = 15.sp,
            fontWeight = FontWeight.Black
        )
        if (hijackedCount > 0) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "${fa(hijackedCount)} ریزالور هایجک‌کننده حذف شد.",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = WarningLip
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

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
                    color = Muted
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(results) { result ->
                    PanelCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompositionLocalProvider(
                                LocalLayoutDirection provides LayoutDirection.Ltr
                            ) {
                                Text(
                                    result.ip,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Text(
                                "${fa(result.pingMs)}ms",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Muted
                            )
                            val (chipBg, chipText) = when (result.quality) {
                                "عالی" -> Color(0xFFDCFCE7) to SuccessLip
                                "خوب" -> SoftBg to SoftText
                                else -> Color(0xFFFEF3C7) to WarningLip
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(chipBg)
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "${result.quality} ${fa(result.score)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = chipText
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(9.dp))
        }

        TactileButton(
            text = "کپی بهترین‌ها",
            background = PrimaryBg,
            lip = PrimaryLip,
            onClick = onCopyTop,
            modifier = Modifier.fillMaxWidth(),
            enabled = results.isNotEmpty()
        )
        Spacer(modifier = Modifier.height(7.dp))
        TactileButton(
            text = "کپی همه",
            background = SoftBg,
            lip = SoftBorder,
            textColor = SoftText,
            onClick = onCopyAll,
            modifier = Modifier.fillMaxWidth(),
            height = 44.dp,
            radius = 12.dp,
            fontSize = 13f,
            shadowDepth = 3.dp,
            pressDepth = 2.dp,
            enabled = results.isNotEmpty()
        )
    }
}

@Composable
private fun HistoryScreen(
    hasScanned: Boolean,
    lastScanNetwork: String,
    healthyCount: Int
) {
    Column {
        Text("اسکن‌های قبلی", fontSize = 15.sp, fontWeight = FontWeight.Black)
        Spacer(modifier = Modifier.height(8.dp))
        PanelCard(modifier = Modifier.fillMaxWidth()) {
            if (hasScanned) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(lastScanNetwork, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Text("امروز", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Muted)
                    Text(
                        "${fa(healthyCount)} سالم",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = SuccessLip
                    )
                }
            } else {
                Text(
                    "هنوز اسکنی ثبت نشده است.",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Muted
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            "تاریخچه کامل هر شبکه در فاز بعدی اضافه می‌شود.",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Muted
        )
    }
}

@Composable
private fun SettingsScreen(
    tunnelDomain: String,
    onDomainChange: (String) -> Unit,
    onPaste: () -> Unit,
    resolverCount: Int
) {
    Column {
        Text("تنظیمات", fontSize = 15.sp, fontWeight = FontWeight.Black)
        Spacer(modifier = Modifier.height(8.dp))
        PanelCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("دامنه تونل", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "اختیاری",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Muted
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
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                TactileButton(
                    text = "چسباندن دامنه",
                    background = SoftBg,
                    lip = SoftBorder,
                    textColor = SoftText,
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
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "به‌روز ✓ (${fa(resolverCount)})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = SuccessLip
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
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "نسخه ۱",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Muted
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    "دامنه تونل در فاز بعدی روی اسکن اثر می‌گذارد.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Muted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "لیست ریزالورها از پروژه findns (مجوز MIT) گرفته شده است.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Muted
                )
            }
        }
    }
}
