package com.dnshunter.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.PI
import kotlin.math.sin
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val NavyDeep = Color(0xFF141233)
private val Navy = Color(0xFF2B2A6B)
private val NavyLight = Color(0xFF5A4FCF)
private val Gold = Color(0xFFFFD166)
private const val CreatorName = "Aminnoo Mehraban"

/**
 * اسکوپ اسکن به عمر برنامه وصل است، نه به صفحه؛ تا رفتن به برنامه
 * دیگر یا ساخته‌شدن دوباره صفحه وسط اسکن، اسکن را قطع نکند.
 * زنده ماندن خود برنامه در پس‌زمینه با ScanService است.
 */
private val scanScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
/** حالت اسکن بیرون از صفحه می‌ماند تا چرخش/تغییر تم وسط اسکن آن را گم نکند. */
private object ScanRuntime {
    val scanning = mutableStateOf(false)
    val stage = mutableIntStateOf(1)
    val checked = mutableIntStateOf(0)
    val total = mutableIntStateOf(0)
    val healthy = mutableIntStateOf(0)
    val hijacked = mutableIntStateOf(0)
    val results = mutableStateOf<List<ResolverResult>>(emptyList())
    val live = mutableStateOf<List<ResolverResult>>(emptyList())
    val canResume = mutableStateOf(false)
    val networkPaused = mutableStateOf(false)
    val finishing = mutableStateOf(false)
    val retesting = mutableStateOf(false)
    var job: Job? = null
    var networkWaitJob: Job? = null
    var checkpointChecked: Set<String> = emptySet()
    var retestJob: Job? = null
    var generation = 0
    val checkedIps = mutableSetOf<String>()
    val checkedLock = Any()
    val liveBuffer = LinkedHashMap<String, ResolverResult>()
    val liveLock = Any()
    var resumeOnlyIps: List<String>? = null
    var splashShown = false
}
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
private val LocalBigUi = staticCompositionLocalOf { false }

/** ارتفاع کم (حالت افقی گوشی): هدر، دکمه‌ها و منو خودکار جمع‌وجور می‌شوند. */
private val LocalCompactHeight = staticCompositionLocalOf { false }
private val LocalHapticEnabled = staticCompositionLocalOf { true }
private val LocalSoundEnabled = staticCompositionLocalOf { true }

/**
 * صدای نرم کلید مکانیکی دکمه‌ها (انتخاب امین: نمونه تاکتیلی آخر).
 * منبع: سری Keyboard_Tactile از StavSounds در Freesound، مجوز CC0؛
 * هر دسته دکمه صدای خودش را دارد، مثل کلیدهای مختلف کیبورد؛
 * نسخه داخل برنامه نرم‌تر و کوتاه‌تر شده است.
 * با SoundPool پخش می‌شود تا بدون تأخیر باشد؛ حالت بی‌صدا/لرزش
 * گوشی رعایت می‌شود و پخش‌های پشت سر هم محدود می‌شوند.
 */
private enum class KeySound { DEFAULT, MAIN, TAB, TRIGGER, CHIP, COPY }

private object ButtonSound {
    private var pool: SoundPool? = null
    private val soundIds = mutableMapOf<KeySound, Int>()
    private val loadedIds = mutableSetOf<Int>()
    private var lastPlayAt = 0L

    private fun resFor(kind: KeySound): Int = when (kind) {
        KeySound.MAIN -> R.raw.button_main
        KeySound.TAB -> R.raw.button_tab
        KeySound.TRIGGER -> R.raw.button_trigger
        KeySound.CHIP -> R.raw.button_chip
        KeySound.COPY -> R.raw.button_copy
        KeySound.DEFAULT -> R.raw.button_click
    }

    private fun baseRate(kind: KeySound): Float = when (kind) {
        KeySound.MAIN -> 0.88f
        KeySound.TAB -> 0.94f
        KeySound.TRIGGER -> 1.0f
        KeySound.CHIP -> 1.12f
        KeySound.COPY -> 1.05f
        KeySound.DEFAULT -> 1.0f
    }

    private fun baseVolume(kind: KeySound): Float = when (kind) {
        KeySound.MAIN -> 0.65f
        KeySound.CHIP -> 0.42f
        KeySound.TAB -> 0.5f
        else -> 0.55f
    }

    fun play(context: Context, kind: KeySound = KeySound.DEFAULT, rateOffset: Float = 0f) {
        try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
            val now = System.currentTimeMillis()
            if (now - lastPlayAt < 70) return
            lastPlayAt = now
            if (pool == null) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                pool = SoundPool.Builder()
                    .setMaxStreams(2)
                    .setAudioAttributes(attrs)
                    .build()
                pool?.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) loadedIds.add(sampleId)
                }
                KeySound.values().forEach { k ->
                    soundIds[k] = pool?.load(context, resFor(k), 1) ?: 0
                }
                return
            }
            val id = soundIds[kind] ?: 0
            if (id != 0 && loadedIds.contains(id)) {
                // تغییر خیلی ریز هر ضربه تا صدا دقیقاً تکراری نباشد.
                val jitter = (kotlin.random.Random.nextFloat() - 0.5f) * 0.06f
                val rate = (baseRate(kind) + rateOffset + jitter).coerceIn(0.7f, 1.35f)
                val vol = baseVolume(kind)
                pool?.play(id, vol, vol, 1, 0, rate)
            }
        } catch (e: Exception) {
            // صدای دکمه نباید برنامه را خراب کند.
        }
    }

    /** پیش‌بارگذاری تا اولین ضربه هم صدا داشته باشد. */
    fun preload(context: Context) {
        if (pool == null) {
            lastPlayAt = 0L
            play(context)
            lastPlayAt = 0L
        }
    }
}

/**
 * لرزش خیلی خفیف و صدای نرم دکمه‌ها برای حس تاکتیلی.
 * هر دو از تنظیمات برنامه قابل خاموش کردن‌اند و مجوز جدا لازم نیست.
 */
@Composable
private fun rememberButtonHaptic(
    kind: KeySound = KeySound.DEFAULT,
    rateOffset: Float = 0f
): (Boolean) -> Unit {
    val hapticEnabled = LocalHapticEnabled.current
    val soundEnabled = LocalSoundEnabled.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    return { strong ->
        if (soundEnabled) ButtonSound.play(context, kind, rateOffset)
        if (hapticEnabled) {
            haptic.performHapticFeedback(
                if (strong) HapticFeedbackType.LongPress
                else HapticFeedbackType.TextHandleMove
            )
        }
    }
}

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
    val results: List<ResolverResult>,
    /** اسکن با «پایان و دیدن نتیجه‌ها» زودتر تمام شده است. */
    val partial: Boolean = false
)

/** ذخیره دائمی تاریخچه و حالت تم روی خود گوشی؛ هیچ داده‌ای بیرون نمی‌رود. */
private object Store {
    private const val PREFS = "dnshunter"
    private const val KEY_HISTORY = "history"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_CUSTOM = "custom_resolvers"
    private const val KEY_SOURCE_LABEL = "resolver_source_label"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_DOMAIN = "tunnel_domain"
    private const val KEY_LIST_UPDATED = "list_updated_at"
    private const val KEY_GUIDE_SEEN = "guide_seen"
    private const val KEY_SCAN_MODE = "scan_mode_quick"
    private const val KEY_TARGET_HEALTHY = "target_healthy"
    private const val KEY_BIG_UI = "big_ui"
    private const val KEY_HAPTIC = "button_haptic"
    private const val KEY_SOUND = "button_sound"
    private const val MAX_FAVORITES = 1000
    private const val MAX_RESULTS_PER_RECORD = 5000

    private fun atomicWrite(file: java.io.File, text: String) {
        val temp = java.io.File(file.parentFile, file.name + ".tmp")
        temp.writeText(text)
        if (!temp.renameTo(file)) {
            file.writeText(text)
            temp.delete()
        }
    }
    private fun historyFile(context: Context) = java.io.File(context.filesDir, "history.json")
    private fun favoritesFile(context: Context) = java.io.File(context.filesDir, "favorites.json")
    private fun customFile(context: Context) = java.io.File(context.filesDir, "custom_resolvers.txt")
    fun pausedScanFile(context: Context) = java.io.File(context.filesDir, "paused_scan.json")
    fun savePausedScan(context: Context, text: String) { try { atomicWrite(pausedScanFile(context), text) } catch (_: Exception) {} }
    fun loadPausedScan(context: Context): String? = try { pausedScanFile(context).takeIf { it.exists() && it.length() in 1..20_000_000 }?.readText() } catch (_: Exception) { null }
    fun clearPausedScan(context: Context) { try { pausedScanFile(context).delete() } catch (_: Exception) {} }
    fun savePendingExport(context: Context, name: String, text: String) { try { atomicWrite(java.io.File(context.filesDir, name), text) } catch (_: Exception) {} }
    fun loadPendingExport(context: Context, name: String): String = try { java.io.File(context.filesDir, name).takeIf { it.exists() }?.readText().orEmpty() } catch (_: Exception) { "" }

    fun loadGuideSeen(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_GUIDE_SEEN, false)

    fun saveGuideSeen(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_GUIDE_SEEN, true).apply()
    }

    fun loadQuickMode(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_SCAN_MODE, true)

    fun saveQuickMode(context: Context, quick: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SCAN_MODE, quick).apply()
    }

    /** صفر یعنی همه لیست؛ عدد یعنی فقط همان تعداد سالم عادی لازم است. */
    fun loadTargetHealthy(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_TARGET_HEALTHY, 0).coerceIn(0, DnsScanner.MAX_IMPORTED)

    fun saveTargetHealthy(context: Context, target: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_TARGET_HEALTHY, target.coerceIn(0, DnsScanner.MAX_IMPORTED)).apply()
    }

    fun loadBigUi(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_BIG_UI, false)

    fun saveBigUi(context: Context, big: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_BIG_UI, big).apply()
    }

    fun loadHaptic(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_HAPTIC, true)

    fun saveHaptic(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_HAPTIC, enabled).apply()
    }

    fun loadSound(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_SOUND, true)

    fun saveSound(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SOUND, enabled).apply()
    }

    /** پشتیبان کامل و خوانا؛ شامل تاریخچه، علاقه‌مندی، دامنه و منبع. */
    fun exportBackup(context: Context): String {
        val root = JSONObject()
        root.put("app", "DNSHunter")
        root.put("version", 2)
        root.put("history", JSONArray(historyToJson(loadHistory(context))))
        root.put("favorites", JSONArray(favoritesToJson(loadFavorites(context))))
        root.put("domain", loadDomain(context))
        root.put("customResolvers", JSONArray(loadCustomResolvers(context)))
        root.put("sourceLabel", loadSourceLabel(context))
        return root.toString()
    }

    fun importBackup(context: Context, text: String): Boolean {
        return try {
            if (text.length > 20_000_000) return false
            val root = JSONObject(text)
            if (root.optString("app") != "DNSHunter") return false
            if (!root.has("history") && !root.has("favorites")) return false
            val history = parseHistory(root.optJSONArray("history") ?: JSONArray())
            val favorites = parseFavorites(root.optJSONArray("favorites") ?: JSONArray())
            // فقط بعد از اعتبارسنجی کامل جایگزین می‌شود؛ فایل خراب داده فعلی را پاک نمی‌کند.
            saveHistory(context, history)
            saveFavorites(context, favorites)
            if (root.has("domain")) saveDomain(context, DnsScanner.cleanDomain(root.optString("domain")).take(253))
            if (root.has("customResolvers")) {
                val arr = root.optJSONArray("customResolvers") ?: JSONArray()
                val ips = (0 until minOf(arr.length(), DnsScanner.MAX_IMPORTED)).mapNotNull { i ->
                    arr.optString(i).takeIf { DnsScanner.isValidIpv4(it) }
                }.distinct()
                saveCustomResolvers(context, ips)
            }
            if (root.has("sourceLabel")) saveSourceLabel(context, root.optString("sourceLabel").take(80).ifBlank { "همه رنج‌ها" })
            true
        } catch (_: Exception) { false }
    }
    private const val MAX_RECORDS = 30

    fun loadThemeMode(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_THEME, 0).coerceIn(0, 2)

    fun saveThemeMode(context: Context, mode: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_THEME, mode.coerceIn(0, 2)).apply()
    }

    fun loadCustomResolvers(context: Context): List<String> {
        val raw = try {
            val file = customFile(context)
            if (file.exists()) file.readText().take(2_000_000)
            else context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CUSTOM, null).orEmpty()
        } catch (_: Exception) { "" }
        return DnsScanner.parseIps(raw).take(DnsScanner.MAX_IMPORTED)
    }

    fun saveCustomResolvers(context: Context, ips: List<String>) {
        val clean = ips.filter { DnsScanner.isValidIpv4(it) }.distinct().take(DnsScanner.MAX_IMPORTED)
        try { atomicWrite(customFile(context), clean.joinToString("\n")) } catch (_: Exception) {}
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_CUSTOM).apply()
    }

    /** اسم منبع فعلی اسکن؛ مثل «همه رنج‌ها» یا «بسته سبک». */
    fun loadSourceLabel(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SOURCE_LABEL, "همه رنج‌ها") ?: "همه رنج‌ها"

    fun saveSourceLabel(context: Context, label: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SOURCE_LABEL, label).apply()
    }

    fun loadDomain(context: Context): String =
        DnsScanner.cleanDomain(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_DOMAIN, "") ?: ""
        ).take(253)

    fun saveDomain(context: Context, domain: String) {
        // اگر کانفیگ کامل چسبانده شده باشد فقط دامنه‌اش ذخیره می‌شود؛
        // خود کانفیگ و کلیدش هیچ‌وقت روی گوشی ذخیره نمی‌شود.
        val stored = DnsScanner.extractTunnelDomain(domain)
            ?: if (DnsScanner.looksLikeConfig(domain)) "" else domain.take(253)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_DOMAIN, stored).apply()
    }

    fun loadListUpdatedAt(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_LIST_UPDATED, 0L)

    fun saveListUpdatedAt(context: Context, time: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(KEY_LIST_UPDATED, time).apply()
    }

    private fun resultToJson(r: ResolverResult): JSONObject = JSONObject()
        .put("ip", r.ip)
        .put("ping", r.pingMs)
        .put("score", r.score)
        .put("nx", r.nxdomainOk)
        .put("edns", r.ednsOk)
        .put("long", r.longNameOk)
        .put("txt", r.txtOk)
        .put("domain", r.domainOk)
        .put("domainPassed", r.domainProbesPassed)
        .put("domainTotal", r.domainProbesTotal)
        .put("domainPing", r.domainPingMs)
        .put("stable", r.stableOk)
        .put("loss", r.lossPercent)
        .put("jitter", r.jitterMs)
        .put("strictPassed", r.strictPassed)
        .put("strictTotal", r.strictTotal)

    private fun resultFromJson(r: JSONObject): ResolverResult? {
        val ip = r.optString("ip")
        if (!DnsScanner.isValidIpv4(ip)) return null
        return ResolverResult(
            ip = ip,
            pingMs = r.optLong("ping", 0).coerceIn(0, 60000),
            score = r.optInt("score").coerceIn(0, 100),
            nxdomainOk = r.optBoolean("nx"),
            ednsOk = r.optBoolean("edns"),
            longNameOk = r.optBoolean("long"),
            txtOk = r.optBoolean("txt"),
            domainOk = r.optBoolean("domain"),
            domainProbesPassed = r.optInt("domainPassed").coerceIn(0, 100),
            domainProbesTotal = r.optInt("domainTotal").coerceIn(0, 100),
            domainPingMs = r.optLong("domainPing", -1).coerceIn(-1, 60000),
            stableOk = r.optBoolean("stable"),
            lossPercent = r.optInt("loss", -1).coerceIn(-1, 100),
            jitterMs = r.optLong("jitter", -1).coerceIn(-1, 60000),
            strictPassed = r.optInt("strictPassed").coerceIn(0, 100),
            strictTotal = r.optInt("strictTotal").coerceIn(0, 100)
        )
    }

    private fun parseFavorites(array: JSONArray): List<ResolverResult> =
        (0 until minOf(array.length(), MAX_FAVORITES)).mapNotNull { i ->
            array.optJSONObject(i)?.let { resultFromJson(it) }
        }.distinctBy { it.ip }

    private fun favoritesToJson(favorites: List<ResolverResult>): String {
        val array = JSONArray()
        favorites.distinctBy { it.ip }.take(MAX_FAVORITES).forEach { array.put(resultToJson(it)) }
        return array.toString()
    }

    fun loadFavorites(context: Context): List<ResolverResult> {
        return try {
            val file = favoritesFile(context)
            val raw = if (file.exists()) file.readText().take(5_000_000)
            else context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_FAVORITES, null) ?: return emptyList()
            parseFavorites(JSONArray(raw))
        } catch (_: Exception) { emptyList() }
    }

    fun saveFavorites(context: Context, favorites: List<ResolverResult>) {
        try { atomicWrite(favoritesFile(context), favoritesToJson(favorites)) } catch (_: Exception) {}
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_FAVORITES).apply()
    }

    private fun parseHistory(array: JSONArray): List<ScanRecord> =
        (0 until minOf(array.length(), MAX_RECORDS)).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            val resultsArray = obj.optJSONArray("results") ?: JSONArray()
            val results = (0 until minOf(resultsArray.length(), MAX_RESULTS_PER_RECORD)).mapNotNull { j ->
                resultsArray.optJSONObject(j)?.let { resultFromJson(it) }
            }.distinctBy { it.ip }
            ScanRecord(
                id = obj.optLong("id", obj.optLong("time")).takeIf { it > 0 } ?: (System.currentTimeMillis() - i),
                network = obj.optString("network", "شبکه فعلی").take(80),
                timestamp = obj.optLong("time").coerceIn(0, System.currentTimeMillis() + 86400000L),
                hijackedCount = obj.optInt("hijacked").coerceAtLeast(0),
                results = results,
                partial = obj.optBoolean("partial")
            )
        }.distinctBy { it.id }

    private fun historyToJson(records: List<ScanRecord>): String {
        val array = JSONArray()
        records.take(MAX_RECORDS).forEach { record ->
            val resultsArray = JSONArray()
            record.results.distinctBy { it.ip }.take(MAX_RESULTS_PER_RECORD).forEach { resultsArray.put(resultToJson(it)) }
            array.put(JSONObject()
                .put("id", record.id).put("network", record.network.take(80))
                .put("time", record.timestamp).put("hijacked", record.hijackedCount)
                .put("partial", record.partial).put("results", resultsArray))
        }
        return array.toString()
    }

    data class PausedScan(val checked: Set<String>, val live: List<ResolverResult>, val onlyIps: List<String>?, val network: String, val domain: String = "", val quick: Boolean = false, val targetHealthy: Int = 0)
    fun encodePaused(checked: Set<String>, live: List<ResolverResult>, onlyIps: List<String>?, network: String, domain: String = "", quick: Boolean = false, targetHealthy: Int = 0): String {
        val root = JSONObject()
        root.put("checked", JSONArray(checked.take(DnsScanner.MAX_IMPORTED)))
        val liveArray = JSONArray(); live.take(MAX_RESULTS_PER_RECORD).forEach { liveArray.put(resultToJson(it).put("pending", it.pending)) }
        root.put("live", liveArray)
        root.put("onlyIps", JSONArray(onlyIps.orEmpty().take(DnsScanner.MAX_IMPORTED)))
        root.put("hasOnly", onlyIps != null)
        root.put("network", network.take(80)); root.put("domain", domain.take(253)); root.put("quick", quick); root.put("targetHealthy", targetHealthy.coerceIn(0, DnsScanner.MAX_IMPORTED))
        return root.toString()
    }
    fun decodePaused(text: String): PausedScan? = try {
        val root = JSONObject(text)
        val checkedArray = root.optJSONArray("checked") ?: JSONArray()
        val checked = (0 until minOf(checkedArray.length(), DnsScanner.MAX_IMPORTED)).mapNotNull { checkedArray.optString(it).takeIf { ip -> DnsScanner.isValidIpv4(ip) } }.toSet()
        val liveArray = root.optJSONArray("live") ?: JSONArray()
        val live = (0 until minOf(liveArray.length(), MAX_RESULTS_PER_RECORD)).mapNotNull { i ->
            liveArray.optJSONObject(i)?.let { obj -> resultFromJson(obj)?.copy(pending = obj.optBoolean("pending")) }
        }.distinctBy { it.ip }
        val onlyArray = root.optJSONArray("onlyIps") ?: JSONArray()
        val only = if (root.optBoolean("hasOnly")) (0 until minOf(onlyArray.length(), DnsScanner.MAX_IMPORTED)).mapNotNull { onlyArray.optString(it).takeIf { ip -> DnsScanner.isValidIpv4(ip) } }.distinct() else null
        if (checked.isEmpty() && live.isEmpty()) null else PausedScan(checked, live, only, root.optString("network"), root.optString("domain"), root.optBoolean("quick"), root.optInt("targetHealthy").coerceIn(0, DnsScanner.MAX_IMPORTED))
    } catch (_: Exception) { null }

    fun loadHistory(context: Context): List<ScanRecord> {
        return try {
            val file = historyFile(context)
            val raw = if (file.exists()) file.readText().take(20_000_000)
            else context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_HISTORY, null) ?: return emptyList()
            parseHistory(JSONArray(raw))
        } catch (_: Exception) { emptyList() }
    }

    fun saveHistory(context: Context, records: List<ScanRecord>) {
        try { atomicWrite(historyFile(context), historyToJson(records)) } catch (_: Exception) {}
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_HISTORY).apply()
    }
}

class MainActivity : ComponentActivity() {
    companion object {
        /** زدن روی اعلان پایان اسکن، صفحه نتیجه را باز می‌کند. */
        var openResultsRequest by mutableIntStateOf(0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && intent?.getBooleanExtra("open_results", false) == true) {
            openResultsRequest++
        }
        setContent {
            // حالت تم: ۰ خودکار، ۱ روشن، ۲ تیره
            var themeMode by remember { mutableIntStateOf(Store.loadThemeMode(this)) }
            var bigUi by remember { mutableStateOf(Store.loadBigUi(this)) }
            var hapticEnabled by remember { mutableStateOf(Store.loadHaptic(this)) }
            var soundEnabled by remember { mutableStateOf(Store.loadSound(this)) }
            LaunchedEffect(Unit) { ButtonSound.preload(this@MainActivity) }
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
                val baseDensity = LocalDensity.current
                val compactHeight = LocalConfiguration.current.screenHeightDp <= 480
                CompositionLocalProvider(
                    LocalCompactHeight provides compactHeight,
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalPalette provides palette,
                    LocalBigUi provides bigUi,
                    LocalHapticEnabled provides hapticEnabled,
                    LocalSoundEnabled provides soundEnabled,
                    LocalDensity provides if (bigUi) {
                        Density(baseDensity.density, baseDensity.fontScale * 1.2f)
                    } else {
                        baseDensity
                    }
                ) {
                    DnsHunterApp(
                        themeMode = themeMode,
                        onThemeModeChange = { mode ->
                            themeMode = mode
                            Store.saveThemeMode(this, mode)
                        },
                        bigUi = bigUi,
                        onBigUiChange = { big ->
                            bigUi = big
                            Store.saveBigUi(this, big)
                        },
                        hapticEnabled = hapticEnabled,
                        onHapticChange = { enabled ->
                            hapticEnabled = enabled
                            Store.saveHaptic(this, enabled)
                        },
                        soundEnabled = soundEnabled,
                        onSoundChange = { enabled ->
                            soundEnabled = enabled
                            Store.saveSound(this, enabled)
                        }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // داخل برنامه اعلان پیشرفت پنهان است؛ اسکن ادامه دارد.
        ScanService.setAppForeground(this, true)
    }

    override fun onStop() {
        // خروج از برنامه یا خاموش شدن صفحه: اعلان پیشرفت برگردد.
        ScanService.setAppForeground(this, false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_results", false)) {
            openResultsRequest++
        }
    }
}

/** خلاصه ساده وارد کردن لیست برای کاربر. */
private fun importSummary(parsed: DnsScanner.ImportResult, verb: String): String {
    val parts = mutableListOf("${fa(parsed.ips.size)} ریزالور $verb؛ اسکن بعدی روی همین‌ها است")
    if (parsed.rangeCount > 0) parts.add("${fa(parsed.rangeCount)} رنج باز شد")
    if (parsed.skippedPrivate > 0) parts.add("${fa(parsed.skippedPrivate)} آی‌پی خصوصی رد شد")
    if (parsed.skippedPort > 0) parts.add("${fa(parsed.skippedPort)} پورت غیر ۵۳ رد شد")
    if (parsed.truncated) parts.add("رنج خیلی بزرگ بود و تا سقف ${fa(DnsScanner.MAX_IMPORTED)} بریده شد")
    return parts.joinToString("؛ ")
}

fun fa(value: Number): String = fa(value.toString())

/** درصد فارسی: نشانه ٪ سمت راست عدد می‌نشیند (٪۶۱ در خواندن راست‌به‌چپ)؛
 * جداکننده راست‌به‌چپ نمی‌گذارد گوشی ترتیب را برعکس نشان دهد. */
private fun faPercent(value: Number): String = "\u2067٪${fa(value)}\u2069"

/** تکه انگلیسی/عددی داخل جمله فارسی را جدا نگه می‌دارد تا جابه‌جا دیده نشود. */
private fun ltrText(value: String): String = "\u2066$value\u2069"

/** زمان پاسخ با جداکننده جهت؛ عدد و ms کنار هم و به ترتیب درست می‌مانند. */
private fun faMs(value: Number): String = ltrText("${fa(value)} ms")

private fun fa(value: String): String {
    val persian = "۰۱۲۳۴۵۶۷۸۹"
    return value.map { ch ->
        when (ch) { in '0'..'9' -> persian[ch - '0']; in '٠'..'٩' -> persian[ch - '٠']; else -> ch }
    }.joinToString("")
}

/** عدد فارسی/عربی/انگلیسی را به عدد تبدیل می‌کند؛ خالی یا نامعتبر یعنی null. */
private fun parseFaInt(text: String): Int? {
    val normalized = text.map { ch ->
        when (ch) {
            in '۰'..'۹' -> '0' + (ch - '۰')
            in '٠'..'٩' -> '0' + (ch - '٠')
            else -> ch
        }
    }.joinToString("").filter { it.isDigit() }
    return normalized.toIntOrNull()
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

/**
 * نام فارسی اپراتور سیم‌کارتِ دیتا، بدون هیچ مجوز حساسی.
 * در گوشی دوسیم‌کارته، سیم‌کارت پیش‌فرض دیتا ملاک است؛ اگر معلوم نشد null.
 */
private fun detectOperator(context: Context): String? {
    return try {
        val base = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return null
        val dataSubId = SubscriptionManager.getDefaultDataSubscriptionId()
        val telephony = if (dataSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            base.createForSubscriptionId(dataSubId)
        } else {
            base
        }
        val code = listOf(telephony.simOperator, telephony.networkOperator)
            .firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()
        val rawName = listOf(telephony.simOperatorName, telephony.networkOperatorName)
            .firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()
        val lower = rawName.lowercase(Locale.US)
        // اول اسم سیم‌کارت: بعضی کدها بین دو برند مشترک‌اند (مثل آپ‌تل/آذرتِل)
        val byName = when {
            rawName.isBlank() -> null
            "irancell" in lower || "ایرانسل" in rawName -> "ایرانسل"
            "rightel" in lower || "رایتل" in rawName -> "رایتل"
            "aptel" in lower || "آپ‌تل" in rawName || "آپتل" in rawName -> "آپ‌تل"
            "azartel" in lower || "آذرت" in rawName -> "آذرتِل"
            "shatel" in lower || "شاتل" in rawName -> "شاتل موبایل"
            "samantel" in lower || "سامانتل" in rawName -> "سامانتل"
            "taliya" in lower || "تالیا" in rawName -> "تالیا"
            "mobin" in lower || "مبین" in rawName -> "مبین‌نت"
            "hiweb" in lower || "avacell" in lower || "های‌وب" in rawName -> "های‌وب"
            "arian" in lower || "آرین" in rawName -> "آرین‌تل"
            "lotus" in lower || "لوتوس" in rawName -> "لوتوس‌تل"
            "zi-tel" in lower || "zitel" in lower || "زی‌تل" in rawName -> "زی‌تل"
            "asiatech" in lower || "آسیاتک" in rawName -> "آسیاتک"
            "espadan" in lower || "اسپادان" in rawName -> "اسپادان"
            "iraphone" in lower || "ایرافون" in rawName -> "ایرافون"
            "wenex" in lower || "farzanegan" in lower || "ونکس" in rawName -> "ونکس"
            "respina" in lower || "رسپینا" in rawName -> "رسپینا"
            "fanap" in lower || "فناپ" in rawName -> "فناپ‌تلکام"
            "sabanet" in lower || "صبانِت" in rawName -> "صبانِت"
            "pishgaman" in lower || "پیشگامان" in rawName -> "پیشگامان"
            "koohe" in lower || "کوه نور" in rawName -> "کوه نور"
            "telekish" in lower || "تله‌کیش" in rawName -> "تله‌کیش"
            "kish" in lower || "کیش" in rawName -> "کیش‌سل پارس"
            "hamrah" in lower || "mci" in lower || "همراه اول" in rawName -> "همراه اول"
            else -> null
        }
        if (byName != null) return byName
        // همه کدهای MCC/MNC ایران (432)
        val byCode = when (code) {
            "43201" -> "کیش‌سل پارس"
            "43202" -> "آپ‌تل"
            "43203" -> "لوتوس‌تل"
            "43204" -> "نوین‌همراه"
            "43205" -> "همراه هوشمند"
            "43206" -> "آرین‌تل"
            "43207" -> "هوشمند امین"
            "43208", "43250" -> "شاتل موبایل"
            "43209", "43212", "43213", "43246" -> "های‌وب"
            "43210" -> "سامانتل"
            "43211" -> "همراه اول"
            "43214" -> "تله‌کیش"
            "43219" -> "اسپادان"
            "43220", "43221" -> "رایتل"
            "43232" -> "تالیا"
            "43235" -> "ایرانسل"
            "43240", "43244" -> "مبین‌نت"
            "43245" -> "زی‌تل"
            "43249" -> "مبنا"
            "43251" -> "پیشگامان"
            "43252" -> "آسیاتک"
            "43270", "43299" -> "مخابرات"
            "43271" -> "کوه نور"
            "43290" -> "ایرافون"
            "43293" -> "ونکس"
            else -> null
        }
        if (byCode != null) return byCode
        // اپراتور ناشناخته: اسم خام خودش، کوتاه و کوچک در چیپ
        when {
            rawName.isBlank() || rawName.all { it.isDigit() } -> null
            rawName.length <= 18 -> rawName
            else -> rawName.take(17).trimEnd() + "…"
        }
    } catch (e: Exception) {
        null
    }
}

private fun detectNetworkKey(context: Context): String {
    return try {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return "none"
        val caps = manager.getNetworkCapabilities(network)
        val transports = listOf(
            NetworkCapabilities.TRANSPORT_VPN, NetworkCapabilities.TRANSPORT_WIFI,
            NetworkCapabilities.TRANSPORT_CELLULAR, NetworkCapabilities.TRANSPORT_ETHERNET
        ).filter { caps?.hasTransport(it) == true }.joinToString(",")
        "${network.networkHandle}:$transports:${caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true}"
    } catch (_: Exception) { detectNetwork(context) }
}

private fun detectNetwork(context: Context): String {
    return try {
        val manager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return "بدون شبکه"
        val caps = manager.getNetworkCapabilities(network) ?: return "بدون شبکه"
        when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "\u2066VPN\u2069 روشن است"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "وای‌فای"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                detectOperator(context)?.let { "دیتای گوشی • $it" } ?: "دیتای گوشی"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "شبکه سیمی"
            else -> "شبکه فعلی"
        }
    } catch (e: Exception) {
        "شبکه فعلی"
    }
}

/** نشانی‌های DNS فعلی خود گوشی؛ فقط برای وضعیت ساده شبکه و جزئیات اختیاری. */
private fun currentDnsServers(context: Context): List<String> = try {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = manager.activeNetwork
    if (network == null) {
        emptyList()
    } else {
        manager.getLinkProperties(network)?.dnsServers
            ?.mapNotNull { it.hostAddress }
            ?.filter { DnsScanner.isValidIpv4(it) }
            ?.distinct()
            .orEmpty()
    }
} catch (_: Exception) {
    emptyList()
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
    loading: Boolean = false,
    strongHaptic: Boolean = false,
    soundKind: KeySound = KeySound.DEFAULT,
    soundRateOffset: Float = 0f
) {
    val effectiveKind = when {
        soundKind != KeySound.DEFAULT -> soundKind
        strongHaptic -> KeySound.MAIN
        height <= 44.dp -> KeySound.CHIP
        else -> KeySound.DEFAULT
    }
    val buttonHaptic = rememberButtonHaptic(effectiveKind, soundRateOffset)
    val bigUi = LocalBigUi.current
    val compactHeight = LocalCompactHeight.current
    val effectiveHeight = when {
        bigUi && compactHeight -> minOf(height + 4.dp, 52.dp)
        bigUi -> height + 10.dp
        compactHeight -> minOf(height, 42.dp)
        else -> height
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .height(effectiveHeight + shadowDepth)
            .alpha(if (enabled) 1f else 0.55f)
    ) {
        // لبه پایینی تیره‌تر
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(effectiveHeight)
                .background(lip, shape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = if (pressed && enabled) pressDepth else 0.dp)
                .fillMaxWidth()
                .height(effectiveHeight)
                .background(background, shape)
                .border(2.dp, lip, shape)
                .semantics { role = Role.Button }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClickLabel = text
                ) {
                    buttonHaptic(strongHaptic)
                    onClick()
                },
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
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * دکمه تریگر مربعی تاکتیلی فقط‌آیکون (نمونه ۲ انتخابی امین، نسخه بهتر):
 * بدون متن، لبه پایینی تیره، فشار که خورد پایین می‌رود؛ نگه‌داشتن
 * طولانی اسم فارسی‌اش را نشان می‌دهد و برای صفحه‌خوان هم برچسب دارد.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IconTriggerButton(
    description: String,
    background: Color,
    lip: Color,
    iconColor: Color,
    open: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    enabled: Boolean = true,
    soundRateOffset: Float = 0f,
    icon: @Composable (Color) -> Unit
) {
    val buttonHaptic = rememberButtonHaptic(KeySound.TRIGGER, soundRateOffset)
    val bigUi = LocalBigUi.current
    val compactHeight = LocalCompactHeight.current
    val context = LocalContext.current
    val side = when {
        bigUi && compactHeight -> 50.dp
        bigUi -> 62.dp
        compactHeight -> 44.dp
        else -> 48.dp
    }
    val shadowDepth = 5.dp
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .size(width = side, height = side + shadowDepth)
            .alpha(if (enabled) 1f else 0.55f)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(side)
                .background(lip, shape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = if (pressed && enabled) 4.dp else 0.dp)
                .size(side)
                .background(
                    Brush.verticalGradient(
                        listOf(background.copy(alpha = 0.92f), background)
                    ),
                    shape
                )
                .border(2.dp, lip, shape)
                .semantics { contentDescription = description; role = Role.Button; selected = open }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onLongClickLabel = description,
                    onLongClick = {
                        Toast.makeText(context, description, Toast.LENGTH_SHORT).show()
                    }
                ) {
                    buttonHaptic(false)
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            icon(iconColor)
            // نقطه طلایی پایین دکمه یعنی بخشش باز است.
            if (open) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 5.dp)
                        .size(6.dp)
                        .background(Gold, CircleShape)
                )
            }
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 5.dp, y = (-5).dp)
                    .size(20.dp)
                    .background(Gold, CircleShape)
                    .border(1.5.dp, NavyDeep, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = fa(badgeCount),
                    color = NavyDeep,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** آیکون فیلتر: سه خط لغزنده با دستگیره، برداری و بدون فایل. */
@Composable
private fun FilterSlidersIcon(color: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val stroke = size.width * 0.11f
        val rows = listOf(0.24f, 0.5f, 0.76f)
        val knobs = listOf(0.68f, 0.34f, 0.58f)
        rows.forEachIndexed { i, y ->
            drawLine(
                color = color,
                start = Offset(size.width * 0.12f, size.height * y),
                end = Offset(size.width * 0.88f, size.height * y),
                strokeWidth = stroke,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            drawCircle(
                color = color,
                radius = size.width * 0.13f,
                center = Offset(size.width * knobs[i], size.height * y)
            )
            drawCircle(
                color = PrimaryBg,
                radius = size.width * 0.055f,
                center = Offset(size.width * knobs[i], size.height * y)
            )
        }
    }
}

/** آیکون گزینه‌ها: سه گره اشتراک با خط‌های وصل‌کننده. */
@Composable
private fun OptionsShareIcon(color: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val stroke = size.width * 0.10f
        val left = Offset(size.width * 0.26f, size.height * 0.5f)
        val top = Offset(size.width * 0.74f, size.height * 0.22f)
        val bottom = Offset(size.width * 0.74f, size.height * 0.78f)
        drawLine(color, left, top, strokeWidth = stroke)
        drawLine(color, left, bottom, strokeWidth = stroke)
        listOf(left, top, bottom).forEach { center ->
            drawCircle(color = color, radius = size.width * 0.15f, center = center)
        }
        listOf(left, top, bottom).forEach { center ->
            drawCircle(color = NavyDeep, radius = size.width * 0.06f, center = center)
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
    val compactHeight = LocalCompactHeight.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .shadow(4.dp, shape)
            .background(background ?: palette.card, shape)
            .border(1.5.dp, palette.cardBorder, shape)
            .padding(if (compactHeight) 7.dp else 8.dp)
    ) {
        content()
    }
}

/** آیکن برداری غنی هر بخش تنظیمات؛ داخل کاشی طلایی/سرمه‌ای تریگر. */
@Composable
private fun TriggerGraphicIcon(kind: String, color: Color, accent: Color) {
    Canvas(modifier = Modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.085f
        val cap = androidx.compose.ui.graphics.StrokeCap.Round
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, c: Color = color, sw: Float = stroke) {
            drawLine(c, Offset(w * x1, h * y1), Offset(w * x2, h * y2), strokeWidth = sw, cap = cap)
        }
        fun circle(x: Float, y: Float, r: Float, c: Color = color, filled: Boolean = false, sw: Float = stroke) {
            if (filled) drawCircle(c, radius = w * r, center = Offset(w * x, h * y))
            else drawCircle(c, radius = w * r, center = Offset(w * x, h * y), style = Stroke(width = sw))
        }
        fun roundRect(x: Float, y: Float, rw: Float, rh: Float, c: Color = color, filled: Boolean = false, sw: Float = stroke) {
            val topLeft = Offset(w * x, h * y)
            val rectSize = Size(w * rw, h * rh)
            if (filled) drawRoundRect(c, topLeft = topLeft, size = rectSize, cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f, h * 0.08f))
            else drawRoundRect(c, topLeft = topLeft, size = rectSize, cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f, h * 0.08f), style = Stroke(width = sw))
        }
        when (kind) {
            "appearance" -> {
                circle(0.5f, 0.5f, 0.34f)
                drawArc(color, startAngle = -90f, sweepAngle = 180f, useCenter = true,
                    topLeft = Offset(w * 0.16f, h * 0.16f), size = Size(w * 0.68f, h * 0.68f))
                circle(0.5f, 0.5f, 0.10f, accent, filled = true)
                line(0.5f, 0.05f, 0.5f, 0.14f, accent); line(0.5f, 0.86f, 0.5f, 0.95f, accent)
                line(0.05f, 0.5f, 0.14f, 0.5f, accent); line(0.86f, 0.5f, 0.95f, 0.5f, accent)
            }
            "domain" -> {
                circle(0.5f, 0.52f, 0.32f)
                drawArc(color, 0f, 360f, false, Offset(w * 0.34f, h * 0.20f), Size(w * 0.32f, h * 0.64f), style = Stroke(width = stroke * 0.8f))
                line(0.20f, 0.40f, 0.80f, 0.40f, sw = stroke * 0.8f)
                line(0.20f, 0.64f, 0.80f, 0.64f, sw = stroke * 0.8f)
                drawArc(accent, 18f, 310f, false, Offset(w * 0.04f, h * 0.30f), Size(w * 0.92f, h * 0.42f), style = Stroke(width = stroke))
                circle(0.88f, 0.34f, 0.075f, accent, filled = true)
                circle(0.50f, 0.52f, 0.055f, accent, filled = true)
            }
            "list" -> {
                roundRect(0.16f, 0.10f, 0.68f, 0.80f)
                roundRect(0.34f, 0.04f, 0.32f, 0.16f, accent, filled = true)
                listOf(0.36f, 0.56f, 0.76f).forEach { y ->
                    line(0.28f, y, 0.36f, y + 0.07f, accent); line(0.36f, y + 0.07f, 0.47f, y - 0.06f, accent)
                    line(0.55f, y, 0.74f, y)
                }
            }
            "offline" -> {
                // بسته/جعبه با رادار رویش
                val box = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f); lineTo(w * 0.86f, h * 0.30f); lineTo(w * 0.86f, h * 0.72f)
                    lineTo(w * 0.50f, h * 0.90f); lineTo(w * 0.14f, h * 0.72f); lineTo(w * 0.14f, h * 0.30f); close()
                }
                drawPath(box, color, style = Stroke(width = stroke))
                line(0.14f, 0.30f, 0.50f, 0.48f); line(0.86f, 0.30f, 0.50f, 0.48f); line(0.50f, 0.48f, 0.50f, 0.90f)
                circle(0.50f, 0.30f, 0.11f, accent)
                circle(0.50f, 0.30f, 0.035f, accent, filled = true)
                line(0.50f, 0.30f, 0.59f, 0.22f, accent)
            }
            "import" -> {
                roundRect(0.14f, 0.58f, 0.72f, 0.30f)
                line(0.14f, 0.72f, 0.36f, 0.72f); line(0.64f, 0.72f, 0.86f, 0.72f)
                line(0.50f, 0.08f, 0.50f, 0.52f, accent, stroke * 1.25f)
                line(0.32f, 0.36f, 0.50f, 0.55f, accent, stroke * 1.25f)
                line(0.68f, 0.36f, 0.50f, 0.55f, accent, stroke * 1.25f)
                circle(0.50f, 0.72f, 0.045f, accent, filled = true)
            }
            "backup" -> {
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.07f); lineTo(w * 0.82f, h * 0.20f); lineTo(w * 0.82f, h * 0.48f)
                    cubicTo(w * 0.82f, h * 0.72f, w * 0.68f, h * 0.86f, w * 0.50f, h * 0.94f)
                    cubicTo(w * 0.32f, h * 0.86f, w * 0.18f, h * 0.72f, w * 0.18f, h * 0.48f)
                    lineTo(w * 0.18f, h * 0.20f); close()
                }
                drawPath(shield, color, style = Stroke(width = stroke))
                drawArc(accent, -35f, 255f, false, Offset(w * 0.31f, h * 0.27f), Size(w * 0.38f, h * 0.38f), style = Stroke(width = stroke))
                line(0.68f, 0.20f, 0.70f, 0.34f, accent); line(0.70f, 0.34f, 0.57f, 0.31f, accent)
                circle(0.50f, 0.46f, 0.045f, accent, filled = true)
            }
            "tips" -> {
                circle(0.50f, 0.42f, 0.27f, accent)
                line(0.38f, 0.68f, 0.62f, 0.68f); line(0.41f, 0.79f, 0.59f, 0.79f); line(0.45f, 0.90f, 0.55f, 0.90f, accent)
                line(0.50f, 0.04f, 0.50f, 0.12f, accent); line(0.13f, 0.18f, 0.19f, 0.24f, accent)
                line(0.87f, 0.18f, 0.81f, 0.24f, accent); line(0.08f, 0.45f, 0.16f, 0.45f, accent); line(0.92f, 0.45f, 0.84f, 0.45f, accent)
                val filament = Path().apply {
                    moveTo(w * 0.40f, h * 0.58f); lineTo(w * 0.46f, h * 0.38f); lineTo(w * 0.54f, h * 0.52f); lineTo(w * 0.60f, h * 0.34f)
                }
                drawPath(filament, color, style = Stroke(width = stroke * 0.85f))
            }
            else -> { // about / guide: کتاب باز با نشان
                val book = Path().apply {
                    moveTo(w * 0.50f, h * 0.24f)
                    cubicTo(w * 0.38f, h * 0.13f, w * 0.24f, h * 0.12f, w * 0.13f, h * 0.17f)
                    lineTo(w * 0.13f, h * 0.82f)
                    cubicTo(w * 0.25f, h * 0.76f, w * 0.39f, h * 0.77f, w * 0.50f, h * 0.88f)
                    cubicTo(w * 0.61f, h * 0.77f, w * 0.75f, h * 0.76f, w * 0.87f, h * 0.82f)
                    lineTo(w * 0.87f, h * 0.17f)
                    cubicTo(w * 0.76f, h * 0.12f, w * 0.62f, h * 0.13f, w * 0.50f, h * 0.24f)
                    close()
                }
                drawPath(book, color, style = Stroke(width = stroke))
                line(0.50f, 0.24f, 0.50f, 0.88f)
                line(0.23f, 0.34f, 0.41f, 0.36f, accent, stroke * 0.8f); line(0.23f, 0.50f, 0.41f, 0.52f, accent, stroke * 0.8f)
                line(0.59f, 0.36f, 0.77f, 0.34f, accent, stroke * 0.8f); line(0.59f, 0.52f, 0.77f, 0.50f, accent, stroke * 0.8f)
                circle(0.50f, 0.16f, 0.055f, accent, filled = true)
            }
        }
    }
}

/**
 * تریگر بازشوندهٔ substantial: کارت بلند با آیکن، عنوان، توضیح کوتاه و
 * فلش؛ در تنظیمات صفحه را پر و مرتب نگه می‌دارد و در بقیه صفحه‌ها هم
 * همان زبان بصری را دارد. وضعیت باز بودن می‌تواند از بیرون کنترل شود تا
 * در تنظیمات فقط یک بخش هم‌زمان باز بماند.
 */
@Composable
private fun TriggerSection(
    title: String,
    subtitle: String = "",
    icon: String = "›",
    initiallyOpen: Boolean = false,
    open: Boolean? = null,
    onOpenChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier.fillMaxWidth(),
    content: @Composable () -> Unit
) {
    val palette = LocalPalette.current
    val bigUi = LocalBigUi.current
    val compactHeight = LocalCompactHeight.current
    var internalOpen by rememberSaveable(title) { mutableStateOf(initiallyOpen) }
    val isOpen = open ?: internalOpen
    val toggle = {
        val next = !isOpen
        if (open == null) internalOpen = next
        onOpenChange?.invoke(next)
    }
    val buttonHaptic = rememberButtonHaptic(KeySound.TRIGGER)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(18.dp)
    val cardHeight = when {
        compactHeight && bigUi -> 56.dp
        compactHeight -> 50.dp
        bigUi -> 74.dp
        else -> 62.dp
    }
    val lip = if (isOpen) PrimaryLip else palette.softBorder
    Column(modifier = modifier) {
        Box(modifier = Modifier.fillMaxWidth().height(cardHeight + 5.dp)) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(cardHeight)
                    .background(lip, shape)
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = if (pressed) 3.dp else 0.dp)
                    .fillMaxWidth()
                    .height(cardHeight)
                    .background(
                        if (isOpen) {
                            Brush.verticalGradient(listOf(NavyLight, PrimaryBg))
                        } else {
                            Brush.verticalGradient(listOf(palette.card, palette.softBg))
                        },
                        shape
                    )
                    .border(2.dp, lip, shape)
                    .semantics {
                        contentDescription = title
                        role = Role.Button
                        selected = isOpen
                    }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClickLabel = title
                    ) {
                        buttonHaptic(false)
                        toggle()
                    }
                    .padding(
                        horizontal = if (compactHeight) 10.dp else 12.dp,
                        vertical = if (compactHeight) 4.dp else 7.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(when { compactHeight -> 34.dp; bigUi -> 48.dp; else -> 42.dp })
                        .background(if (isOpen) Gold else Navy, RoundedCornerShape(15.dp))
                        .border(1.5.dp, if (isOpen) Color.White.copy(alpha = 0.55f) else Gold.copy(alpha = 0.65f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    TriggerGraphicIcon(
                        kind = icon,
                        color = if (isOpen) NavyDeep else Gold,
                        accent = if (isOpen) PrimaryBg else Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        fontSize = when {
                            compactHeight && bigUi -> 15.sp
                            compactHeight -> 14.sp
                            bigUi -> 16.sp
                            else -> 15.sp
                        },
                        lineHeight = if (compactHeight) 17.sp else 20.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isOpen) Color.White else palette.ink,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(if (compactHeight) 1.dp else 3.dp))
                        Text(
                            subtitle,
                            fontSize = when {
                                compactHeight && bigUi -> 11.5.sp
                                compactHeight -> 11.sp
                                bigUi -> 12.5.sp
                                else -> 11.5.sp
                            },
                            lineHeight = if (compactHeight) 14.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isOpen) Color.White.copy(alpha = 0.82f) else palette.muted,
                            maxLines = if (compactHeight) 1 else 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(if (compactHeight) 26.dp else 30.dp)
                        .background(
                            if (isOpen) Gold else palette.softBg,
                            CircleShape
                        )
                        .border(1.5.dp, if (isOpen) Gold else palette.softBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (isOpen) "▲" else "▼",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isOpen) NavyDeep else palette.softText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        AnimatedVisibility(visible = isOpen) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) { content() }
        }
    }
}

/** فاصله امن بالای صفحه: زیر استاتوس‌بار و ناچ/حفره دوربین هر گوشی. */
@Composable
private fun topSafePadding(): Dp {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    return maxOf(statusTop, cutoutTop)
}

/**
 * اسم برنامه با انیمیشن یکی بالا یکی پایین (نمونهٔ دوم انتخاب امین): هر حرف
 * جدا و در فاز مخالف حرف قبلی، آروم و نرم با دورهٔ حدود ۳٫۶ ثانیه، دامنهٔ
 * حدود ۳ dp و چرخش خیلی ملایم ±۲ درجه در جهت مخالف همسایه‌اش. حرکت فقط در
 * لایهٔ گرافیکی است و چیدمان صفحه را تکان نمی‌دهد.
 */
@Composable
private fun WaveTitle(fontSize: TextUnit, amplitude: Dp) {
    val transition = rememberInfiniteTransition(label = "waveTitle")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val density = LocalDensity.current
    val amplitudePx = with(density) { amplitude.toPx() }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = "DNS Hunter"
            }
        ) {
            var letterIndex = 0
            "DNS Hunter".forEachIndexed { index, letter ->
                if (letter == ' ') {
                    Spacer(modifier = Modifier.width(fontSize.value.dp * 0.32f))
                } else {
                    // فاز مخالف برای هر حرف نسبت به حرف قبلی (فاصله حساب نمی‌شود)
                    val direction = if (letterIndex % 2 == 0) -1f else 1f
                    letterIndex++
                    Text(
                        text = letter.toString(),
                        color = if (index < 3) Color.White else Gold,
                        fontFamily = LalezarFamily,
                        fontSize = fontSize,
                        modifier = Modifier.graphicsLayer {
                            val offset = sin(phase) * direction
                            translationY = offset * amplitudePx
                            rotationZ = offset * 2f
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun Header() {
    val compactHeight = LocalCompactHeight.current
    // پس‌زمینه تا لبه بالای صفحه می‌آید، ولی اسم و کره کامل زیر استاتوس‌بار
    // می‌نشینند؛ پایین هدر هم گرد و قاب‌دار است تا از بدنه تمیز جدا شود.
    val headerShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, headerShape)
            .clip(headerShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(NavyLight, Navy, NavyDeep),
                    center = Offset(900f, 0f),
                    radius = 1100f
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.10f), headerShape)
            .padding(horizontal = if (compactHeight) 14.dp else 16.dp)
            .padding(
                top = topSafePadding() + if (compactHeight) 5.dp else 7.dp,
                bottom = if (compactHeight) 8.dp else 9.dp
            )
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
                WaveTitle(
                    fontSize = if (compactHeight) 25.sp else 28.sp,
                    amplitude = if (compactHeight) 2.dp else 3.dp
                )
                if (!compactHeight) {
                    Text(
                        text = "اسکنر ریزالور \u2066DNS\u2069",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            // کره هدر: نمونه انتخابی امین (شیشه‌ای سرمه‌ای، حلقه طلایی)
            val globeShape = RoundedCornerShape(18.dp)
            Image(
                painter = painterResource(R.drawable.header_globe),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(if (compactHeight) 42.dp else 48.dp)
                    .shadow(6.dp, globeShape)
                    .clip(globeShape)
                    .border(1.5.dp, Gold.copy(alpha = 0.65f), globeShape)
            )
        }
    }
}

/** ردیف یک ریزالور: آی‌پی، پینگ و برچسب کیفیت یا «در حال تست». */
@Composable
private fun ResolverRow(
    result: ResolverResult,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: ((ResolverResult) -> Unit)? = null,
    onQualityClick: ((ResolverResult) -> Unit)? = null,
    showDomainBadge: Boolean = false
) {
    val palette = LocalPalette.current
    val compactHeight = LocalCompactHeight.current
    val copyHaptic = rememberButtonHaptic(KeySound.COPY)
    val chipHaptic = rememberButtonHaptic(KeySound.CHIP)
    PanelCard(
        modifier = Modifier.fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable {
                    copyHaptic(false)
                    onClick()
                } else Modifier
            )
    ) {
        Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onToggleFavorite != null && !result.pending) {
                Box(
                    modifier = Modifier
                        .size(if (compactHeight) 40.dp else 44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .semantics { contentDescription = if (isFavorite) "برداشتن از علاقه‌مندی‌ها" else "افزودن به علاقه‌مندی‌ها"; role = Role.Button; selected = isFavorite }
                        .clickable {
                            chipHaptic(false)
                            onToggleFavorite(result)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (isFavorite) "★" else "☆",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isFavorite) Gold else palette.muted
                    )
                }
            }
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
                "${faMs(result.pingMs)}",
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
                    "${result.quality} ${fa(result.score)}"
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(chipBg)
                    .then(
                        if (onQualityClick != null && !result.pending) {
                            Modifier.clickable {
                                chipHaptic(false)
                                onQualityClick(result)
                            }
                        } else {
                            Modifier
                        }
                    )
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
        if (showDomainBadge && result.domainProbesTotal > 0) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (result.domainOk) palette.chipExcellentBg else palette.chipMediumBg)
                    .padding(horizontal = 9.dp, vertical = 2.dp)
            ) {
                Text(
                    if (result.domainOk) {
                        "✓ برای دامنه‌ات تأیید شد · ${fa(result.domainProbesPassed)}/${fa(result.domainProbesTotal)}" +
                            if (result.domainPingMs >= 0) " · ${faMs(result.domainPingMs)}" else ""
                    } else {
                        "برای دامنه‌ات تأیید نشد · ${fa(result.domainProbesPassed)}/${fa(result.domainProbesTotal)}"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = if (result.domainOk) palette.chipExcellentText else palette.chipMediumText
                )
            }
        }
        }
    }
}

/**
 * راهنمای سریع هر بخش؛ متن‌ها مخصوص همان صفحه‌اند تا هر راهنما
 * فقط درباره بخش خودش توضیح بدهد و تکراری نباشد.
 */
@Composable
private fun TipsCard(
    tips: List<String>,
    open: Boolean? = null,
    onOpenChange: ((Boolean) -> Unit)? = null
) {
    val palette = LocalPalette.current
    val compactHeight = LocalCompactHeight.current
    TriggerSection(
        title = "راهنمای سریع",
        subtitle = "نکته‌های همین صفحه، کوتاه و ساده",
        icon = "tips",
        open = open,
        onOpenChange = onOpenChange,
        // در حالت افقی تمام عرض کشیده نشود؛ جمع‌وجور کنار صفحه بماند.
        modifier = if (compactHeight) {
            Modifier.widthIn(max = 440.dp).fillMaxWidth()
        } else {
            Modifier.fillMaxWidth()
        }
    ) {
        PanelCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                tips.forEach { tip ->
                    Text(
                        "• $tip",
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                }
            }
        }
    }
}

/**
 * دکمه ریز راهنما کنار اسم بخش؛ وقتی صفحه مقدار دارد راهنمای
 * پایین صفحه پنهان می‌شود و همین آیکن طلایی جایش را می‌گیرد.
 * زدن رویش راهنما را در پاپ‌آپ جمع‌وجور وسط صفحه باز می‌کند.
 */
@Composable
private fun GuideIconButton(sectionTitle: String, tips: List<String>) {
    val palette = LocalPalette.current
    val compactHeight = LocalCompactHeight.current
    val haptic = rememberButtonHaptic(KeySound.CHIP)
    var show by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(if (compactHeight) 36.dp else 40.dp)
            .semantics {
                role = Role.Button
                contentDescription = "راهنمای سریع $sectionTitle"
            }
            .clickable { haptic(false); show = true },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (compactHeight) 29.dp else 32.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF2B2A6B), Color(0xFF141233))
                    )
                )
                .border(1.5.dp, Gold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "؟",
                fontSize = if (compactHeight) 15.sp else 17.sp,
                lineHeight = if (compactHeight) 17.sp else 19.sp,
                fontWeight = FontWeight.Black,
                color = Gold
            )
        }
    }
    if (show) {
        Dialog(onDismissRequest = { show = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 330.dp)
                    .shadow(14.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(palette.card, palette.softBg)
                        )
                    )
                    .border(1.5.dp, Gold.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
                    .padding(
                        horizontal = if (compactHeight) 13.dp else 15.dp,
                        vertical = if (compactHeight) 10.dp else 13.dp
                    )
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF2B2A6B), Color(0xFF141233))
                                    )
                                )
                                .border(1.5.dp, Gold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "؟", fontSize = 18.sp,
                                fontWeight = FontWeight.Black, color = Gold
                            )
                        }
                        Spacer(modifier = Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "راهنمای سریع",
                                fontSize = 15.sp, fontWeight = FontWeight.Black,
                                color = palette.ink
                            )
                            Text(
                                sectionTitle,
                                fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                color = palette.muted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(palette.softBg)
                                .border(1.dp, palette.softBorder, CircleShape)
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "بستن راهنما"
                                }
                                .clickable { haptic(false); show = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "×", fontSize = 18.sp,
                                fontWeight = FontWeight.Black, color = palette.softText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Gold, PrimaryBg, SuccessBg)
                                )
                            )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .heightIn(max = if (compactHeight) 190.dp else 330.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tips.forEach { tip ->
                            Row {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Gold)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    tip,
                                    fontSize = 12.sp, lineHeight = 19.sp,
                                    fontWeight = FontWeight.Bold, color = palette.muted,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    TactileButton(
                        text = "بستن",
                        background = SuccessBg,
                        lip = SuccessLip,
                        onClick = { show = false },
                        modifier = Modifier.fillMaxWidth(),
                        height = 42.dp, radius = 13.dp, fontSize = 13f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                }
            }
        }
    }
}

/**
 * اعلان پایان اسکن؛ فقط وقتی کاربر بیرون برنامه است می‌آید، چون
 * داخل برنامه نتیجه را همان‌جا می‌بیند. زدن روی آن نتیجه را باز می‌کند.
 */
private fun notifyScanFinished(
    context: Context,
    results: List<ResolverResult>,
    partial: Boolean = false
) {
    if (ScanService.isAppForeground()) return
    try {
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    "scan_done", "نتیجه اسکن", NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "نتیجه نهایی اسکن"
                    setShowBadge(false)
                }
            )
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_results", true)
        }
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val best = results.firstOrNull()
        val text = if (best == null) {
            "ریزالور سالمی یافت نشد."
        } else {
            "${fa(results.size)} ریزالور سالم — بهترین: \u2066${best.ip}\u2069 " +
                "(${fa(best.pingMs)} میلی‌ثانیه)"
        }
        // همان چیدمان سفارشی اعلان پیشرفت، بدون نوار پیشرفت و با
        // دکمه دیدن نتیجه‌ها، تا هر دو اعلان یک‌دست و مرتب باشند.
        val compact = ScanService.notificationViews(
            context, R.layout.notification_scan_compact,
            title = if (partial) "اسکن زودتر به پایان رسید" else "اسکن به پایان رسید",
            text = text,
            percent = -1, actionLabel = null, action = null
        )
        val full = ScanService.notificationViews(
            context, R.layout.notification_scan,
            title = if (partial) "اسکن زودتر به پایان رسید" else "اسکن به پایان رسید",
            text = text,
            percent = -1, actionLabel = "نتیجه‌ها", action = pending
        )
        val notification = android.app.Notification.Builder(context, "scan_done")
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(
                androidx.core.content.ContextCompat.getColor(
                    context, R.color.notification_gold
                )
            )
            .setContentTitle(if (partial) "اسکن زودتر به پایان رسید" else "اسکن به پایان رسید")
            .setContentText(text)
            .setStyle(android.app.Notification.DecoratedCustomViewStyle())
            .setCustomContentView(compact)
            .setCustomBigContentView(full)
            .setCategory(android.app.Notification.CATEGORY_STATUS)
            .setVisibility(android.app.Notification.VISIBILITY_PUBLIC)
            .setShowWhen(false)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        manager.notify(1, notification)
    } catch (e: Exception) {
        // اعلان نباید برنامه را خراب کند.
    }
}

@Composable
private fun DnsHunterApp(
    themeMode: Int,
    onThemeModeChange: (Int) -> Unit,
    bigUi: Boolean,
    onBigUiChange: (Boolean) -> Unit,
    hapticEnabled: Boolean,
    onHapticChange: (Boolean) -> Unit,
    soundEnabled: Boolean,
    onSoundChange: (Boolean) -> Unit
) {
    val buttonHaptic = rememberButtonHaptic()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val palette = LocalPalette.current

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var scanning by ScanRuntime.scanning
    var scanStage by ScanRuntime.stage
    var hijackedCount by ScanRuntime.hijacked
    var checked by ScanRuntime.checked
    var total by ScanRuntime.total
    var healthyCount by ScanRuntime.healthy
    var results by ScanRuntime.results
    var liveResults by ScanRuntime.live
    var history by remember { mutableStateOf(Store.loadHistory(context)) }
    var viewingRecord by remember { mutableStateOf<ScanRecord?>(null) }
    var tunnelDomain by remember { mutableStateOf(Store.loadDomain(context)) }
    var favorites by remember { mutableStateOf(Store.loadFavorites(context)) }
    var listUpdatedAt by remember { mutableStateOf(Store.loadListUpdatedAt(context)) }
    var updatingList by remember { mutableStateOf(false) }
    var retesting by ScanRuntime.retesting
    var retestJob by remember { mutableStateOf(ScanRuntime.retestJob) }
    var showGuide by remember { mutableStateOf(!Store.loadGuideSeen(context)) }
    var showSplash by remember { mutableStateOf(!ScanRuntime.splashShown) }
    LaunchedEffect(Unit) {
        if (showSplash) {
            delay(2100)
            ScanRuntime.splashShown = true
            showSplash = false
        }
    }
    var quickMode by remember { mutableStateOf(Store.loadQuickMode(context)) }
    var targetHealthy by remember { mutableIntStateOf(Store.loadTargetHealthy(context)) }
    var networkPaused by ScanRuntime.networkPaused
    var qualityInfo by remember { mutableStateOf<ResolverResult?>(null) }
    var answerDetail by remember { mutableStateOf<ResolverAnswerDetail?>(null) }
    var answerDetailLoading by remember { mutableStateOf(false) }
    var networkCheck by remember { mutableStateOf<NetworkCheck?>(null) }
    var checkingNetwork by remember { mutableStateOf(false) }
    var famousDns by remember { mutableStateOf<List<FamousDns>>(emptyList()) }
    var testingFamous by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var canResume by ScanRuntime.canResume
    val checkedIps = ScanRuntime.checkedIps
    val checkedLock = ScanRuntime.checkedLock
    val liveBuffer = ScanRuntime.liveBuffer
    val liveLock = ScanRuntime.liveLock
    var resumeOnlyIps by remember { mutableStateOf(ScanRuntime.resumeOnlyIps) }
    var networkLabel by remember { mutableStateOf(detectNetwork(context)) }
    var scanJob by remember { mutableStateOf(ScanRuntime.job) }
    // مرحله‌ای که کاربر در آن «پایان و دیدن نتیجه‌ها» را زده است.
    val finishAtStage = remember { AtomicInteger(0) }
    var finishing by ScanRuntime.finishing
    var generation by remember { mutableIntStateOf(ScanRuntime.generation) }
    var defaultResolverCount by remember { mutableIntStateOf(DnsScanner.loadResolvers(context).size) }
    var customResolvers by remember { mutableStateOf(Store.loadCustomResolvers(context)) }
    var sourceLabel by remember { mutableStateOf(Store.loadSourceLabel(context)) }
    LaunchedEffect(scanJob) { ScanRuntime.job = scanJob }
    LaunchedEffect(retestJob) { ScanRuntime.retestJob = retestJob }
    LaunchedEffect(generation) { ScanRuntime.generation = generation }
    LaunchedEffect(resumeOnlyIps) { ScanRuntime.resumeOnlyIps = resumeOnlyIps }
    // بازیابی اسکن متوقف/کشته‌شده از چک‌پوینت روی گوشی.
    LaunchedEffect(Unit) {
        if (!scanning && !canResume) {
            val paused = withContext(Dispatchers.IO) { Store.loadPausedScan(context)?.let { Store.decodePaused(it) } }
            if (paused != null) {
                synchronized(checkedLock) { checkedIps.clear(); checkedIps.addAll(paused.checked) }
                synchronized(liveLock) { liveBuffer.clear(); paused.live.forEach { liveBuffer[it.ip] = it } }
                liveResults = paused.live
                results = paused.live.filter { !it.pending }
                resumeOnlyIps = paused.onlyIps
                if (paused.domain.isNotBlank()) {
                    tunnelDomain = DnsScanner.extractTunnelDomain(paused.domain)
                        ?: if (DnsScanner.looksLikeConfig(paused.domain)) "" else paused.domain
                }
                quickMode = paused.quick
                targetHealthy = paused.targetHealthy
                ScanRuntime.checkpointChecked = paused.checked
                canResume = paused.network.isBlank() || paused.network.substringBefore(" •") == detectNetwork(context).substringBefore(" •")
            }
        }
    }
    val offlinePacks = remember(defaultResolverCount) { DnsScanner.offlinePacks(context) }
    val resolverCount = if (customResolvers.isNotEmpty()) customResolvers.size else defaultResolverCount

    /** منبع اسکن را عوض می‌کند؛ یا فقط همین‌ها، یا ترکیب با لیست فعلی. */
    fun useResolverSource(ips: List<String>, label: String, merge: Boolean) {
        if (ips.isEmpty()) {
            Toast.makeText(context, "این منبع خالی است", Toast.LENGTH_SHORT).show()
            return
        }
        val current = customResolvers.ifEmpty { DnsScanner.loadResolvers(context) }
        val next = if (merge) {
            (current + ips).distinct().take(DnsScanner.MAX_IMPORTED)
        } else {
            ips.distinct().take(DnsScanner.MAX_IMPORTED)
        }
        // «همه رنج‌ها» بدون ترکیب یعنی همان لیست پیش‌فرض؛ چیزی ذخیره نمی‌شود.
        customResolvers = if (!merge && label == "همه رنج‌ها") emptyList() else next
        Store.saveCustomResolvers(context, customResolvers)
        sourceLabel = if (merge) (sourceLabel.split(" + ") + label).distinct().takeLast(3).joinToString(" + ").take(80) else label
        Store.saveSourceLabel(context, sourceLabel)
        Toast.makeText(
            context,
            "منبع اسکن: $sourceLabel — ${fa(next.size)} ریزالور" +
                if (next.size >= DnsScanner.MAX_IMPORTED) " (تا سقف امن بریده شد)" else "",
            Toast.LENGTH_LONG
        ).show()
    }
    var pendingExport by remember { mutableStateOf(Store.loadPendingExport(context, "pending_export.txt")) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val text = pendingExport
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
                    } catch (_: Exception) { false }
                }
                Toast.makeText(context, if (ok) "فایل \u2066txt\u2069 ذخیره شد" else "ذخیره فایل نشد", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun toggleFavorite(result: ResolverResult) {
        favorites = if (favorites.any { it.ip == result.ip }) {
            favorites.filterNot { it.ip == result.ip }
        } else {
            listOf(result.copy(pending = false)) + favorites
        }
        Store.saveFavorites(context, favorites)
        Toast.makeText(
            context,
            if (favorites.any { it.ip == result.ip }) "به علاقه‌مندی‌ها اضافه شد" else "از علاقه‌مندی‌ها برداشته شد",
            Toast.LENGTH_SHORT
        ).show()
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    try {
                        val text = context.contentResolver.openInputStream(uri)?.use { input ->
                            val buf = ByteArray(2_000_000); var total = 0
                            while (total < buf.size) { val n = input.read(buf, total, buf.size - total); if (n < 0) break; total += n }
                            String(buf, 0, total, Charsets.UTF_8)
                        }.orEmpty()
                        DnsScanner.parseImport(text)
                    } catch (_: Exception) { null }
                }
                if (parsed == null || parsed.ips.isEmpty()) {
                    Toast.makeText(context, "توی این فایل آی‌پی درستی پیدا نشد؛ فایل \u2066txt\u2069 یا \u2066csv\u2069 یا \u2066json\u2069 لیست ریزالور را انتخاب کن", Toast.LENGTH_LONG).show()
                } else {
                    customResolvers = parsed.ips
                    withContext(Dispatchers.IO) { Store.saveCustomResolvers(context, parsed.ips) }
                    sourceLabel = "لیست واردشده از فایل"; Store.saveSourceLabel(context, sourceLabel)
                    Toast.makeText(context, importSummary(parsed, "از فایل وارد شد"), Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    var pendingBackup by remember { mutableStateOf(Store.loadPendingExport(context, "pending_backup.json")) }
    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val text = pendingBackup
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
                    } catch (_: Exception) { false }
                }
                Toast.makeText(context, if (ok) "پشتیبان ذخیره شد" else "پشتیبان ذخیره نشد؛ دوباره تلاش کن", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val text = context.contentResolver.openInputStream(uri)?.use { input ->
                            val buf = ByteArray(20_000_000); var total = 0
                            while (total < buf.size) { val n = input.read(buf, total, buf.size - total); if (n < 0) break; total += n }
                            if (input.read() >= 0) return@withContext false
                            String(buf, 0, total, Charsets.UTF_8)
                        }.orEmpty()
                        Store.importBackup(context, text)
                    } catch (_: Exception) { false }
                }
                if (ok) {
                    history = withContext(Dispatchers.IO) { Store.loadHistory(context) }
                    favorites = withContext(Dispatchers.IO) { Store.loadFavorites(context) }
                    customResolvers = withContext(Dispatchers.IO) { Store.loadCustomResolvers(context) }
                    tunnelDomain = Store.loadDomain(context)
                    sourceLabel = Store.loadSourceLabel(context)
                    Toast.makeText(context, "پشتیبان برگشت؛ تاریخچه و علاقه‌مندی‌ها آمدند", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "این فایل پشتیبان \u2066DNS Hunter\u2069 نیست؛ فایل درست را انتخاب کن", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // بافر زنده وسط اسکن؛ هر ۳۰۰ میلی‌ثانیه یکجا روی صفحه می‌نشیند تا رابط گیر نکند.
    var liveDirty by remember { mutableStateOf(false) }

    fun publishLive() {
        val snapshot = synchronized(liveLock) { liveBuffer.values.toList() }
        liveResults = snapshot.sortedWith(
            compareBy<ResolverResult> { it.pending }
                .thenByDescending { it.domainOk }
                .thenByDescending { it.domainProbesPassed }
                .thenByDescending { it.strictPassed }
                .thenByDescending { it.score }
                .thenBy { it.lossPercent.takeIf { loss -> loss >= 0 } ?: Int.MAX_VALUE }
                .thenBy { it.jitterMs.takeIf { jitter -> jitter >= 0 } ?: Long.MAX_VALUE }
                .thenBy { it.pingMs }
        )
        results = liveResults.filter { !it.pending }
        liveDirty = false
    }

    // برچسب شبکه زنده است: روشن/خاموش شدن VPN یا جابه‌جایی وای‌فای و
    // دیتا همان لحظه روی صفحه عوض می‌شود و لازم نیست برنامه بسته شود.
    // فقط ACCESS_NETWORK_STATE لازم است؛ دسترسی مکان گرفته نمی‌شود.
    DisposableEffect(context) {
        networkLabel = detectNetwork(context)
        val manager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val handler = Handler(Looper.getMainLooper())
        fun refresh(delayMs: Long = 0L) {
            handler.postDelayed({ networkLabel = detectNetwork(context) }, delayMs)
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = refresh()
            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) = refresh()
            override fun onLost(network: Network) {
                // شبکه جایگزین ممکن است چند لحظه بعد پیش‌فرض شود.
                refresh()
                refresh(400L)
            }
        }
        try {
            manager.registerDefaultNetworkCallback(callback, handler)
        } catch (e: Exception) {
            // اگر ثبت نشد، برچسب هنگام شروع اسکن و جابه‌جایی صفحه تازه می‌شود.
        }
        onDispose {
            handler.removeCallbacksAndMessages(null)
            try {
                manager.unregisterNetworkCallback(callback)
            } catch (e: Exception) {
            }
        }
    }

    // وضعیت شبکه و تست معروف‌ها مال همان شبکه‌اند؛ با عوض شدن شبکه پاک می‌شوند.
    var lastNetworkForChecks by remember { mutableStateOf(networkLabel) }
    LaunchedEffect(networkLabel) {
        if (networkLabel != lastNetworkForChecks) {
            lastNetworkForChecks = networkLabel
            networkCheck = null
            famousDns = emptyList()
        }
    }

    LaunchedEffect(MainActivity.openResultsRequest) {
        if (MainActivity.openResultsRequest > 0) {
            // اگر صفحه از نو ساخته شده باشد، آخرین اسکن تاریخچه نشان داده می‌شود.
            if (results.isEmpty()) {
                history = Store.loadHistory(context)
                viewingRecord = history.firstOrNull()
            }
            tab = 1
            MainActivity.openResultsRequest = 0
        }
    }

    fun shareText(text: String, title: String) {
        try {
            val lines = text.lines().filter { it.isNotBlank() }
            val safe = if (lines.size > 200) lines.take(200).joinToString("\n") else text
            if (lines.size > 200) Toast.makeText(context, "برای اشتراک فقط ۲۰۰ تای اول فرستاده شد؛ برای همه از خروجی فایل استفاده کن", Toast.LENGTH_LONG).show()
            val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, safe) }
            context.startActivity(Intent.createChooser(intent, title))
        } catch (_: Exception) {
            Toast.makeText(context, "برنامه‌ای برای اشتراک پیدا نشد", Toast.LENGTH_SHORT).show()
        }
    }

    fun copyText(text: String, message: String) {
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun checkNetworkNow() {
        if (checkingNetwork || scanning) return
        networkLabel = detectNetwork(context)
        if (networkLabel == "بدون شبکه") {
            infoMessage = "اینترنت وصل نیست. اول وای‌فای یا دیتای گوشی را وصل کن، بعد وضعیت شبکه را بررسی کن."
            return
        }
        checkingNetwork = true
        scope.launch {
            networkCheck = withContext(Dispatchers.IO) {
                DnsScanner.checkNetwork(currentDnsServers(context))
            }
            checkingNetwork = false
        }
    }

    fun testFamousDns() {
        if (testingFamous || scanning || retesting) return
        networkLabel = detectNetwork(context)
        if (networkLabel == "بدون شبکه") {
            infoMessage = "اینترنت وصل نیست. اول وای‌فای یا دیتای گوشی را وصل کن، بعد تست سریع را بزن."
            return
        }
        testingFamous = true
        scope.launch {
            famousDns = withContext(Dispatchers.IO) {
                DnsScanner.quickFamousDns(DnsScanner.effectiveTunnelDomain(tunnelDomain))
            }
            testingFamous = false
        }
    }

    fun inspectAnswer(result: ResolverResult) {
        if (answerDetailLoading) return
        answerDetailLoading = true
        answerDetail = null
        scope.launch {
            answerDetail = withContext(Dispatchers.IO) {
                DnsScanner.inspectResolver(
                    result.ip,
                    DnsScanner.effectiveTunnelDomain(tunnelDomain)
                )
            }
            answerDetailLoading = false
        }
    }

    fun saveCheckpoint(network: String = networkLabel) {
        val checkedSnapshot = synchronized(checkedLock) { checkedIps.toSet() }
        val liveSnapshot = synchronized(liveLock) { liveBuffer.values.toList() }
        ScanRuntime.checkpointChecked = checkedSnapshot
        if (checkedSnapshot.isEmpty() && liveSnapshot.isEmpty()) return
        val targetSnapshot = targetHealthy
        val onlySnapshot = resumeOnlyIps
        val domainSnapshot = tunnelDomain
        val quickSnapshot = quickMode
        scanScope.launch(Dispatchers.IO) {
            Store.savePausedScan(context.applicationContext, Store.encodePaused(checkedSnapshot, liveSnapshot, onlySnapshot, network, domainSnapshot, quickSnapshot, targetSnapshot))
        }
    }

    fun stopScan() {
        finishing = false
        networkPaused = false
        ScanRuntime.networkWaitJob?.cancel()
        ScanRuntime.networkWaitJob = null
        generation++
        scanJob?.cancel()
        scanJob = null
        scanning = false
        ScanService.stop(context)
        // ادامه از همان‌جا ممکن است؛ بررسی‌شده‌ها و سالم‌ها نگه داشته می‌شوند.
        canResume = synchronized(checkedLock) { checkedIps.isNotEmpty() } || synchronized(liveLock) { liveBuffer.isNotEmpty() }
        if (canResume) saveCheckpoint()
    }

    // finishScan و startScan همدیگر را صدا می‌زنند؛ تابع محلی کاتلین
    // قبل از تعریفش دیده نمی‌شود، پس ارجاع شروع اسکن در این متغیر
    // نگه داشته و درست بعد از تعریف startScan پر می‌شود.
    var startScanRef: (List<String>?, Boolean, Boolean) -> Unit = { _, _, _ -> }

    /**
     * پایان زودهنگام: برخلاف توقف که برای ادامه نگه می‌دارد، بقیه اسکن
     * رد می‌شود و فقط پیدا‌شده‌های تا اینجا به نتیجه می‌روند. در مرحله ۱
     * فقط سریع‌ترین سالم‌ها تست عمیق و امتیاز می‌گیرند تا همان یک
     * ضربه نتیجه را آماده کند؛ در مرحله ۲ فقط نتیجه‌های کامل‌شده می‌آیند.
     */
    fun finishScan() {
        if (!scanning) return
        // پایان تک‌ضربه‌ای است؛ زدن دوباره لازم نیست و کاری هم نمی‌کند.
        if (finishing) return
        if (networkPaused) {
            // شبکه قطع است ولی پیدا‌شده‌ها همین حالا نهایی می‌شوند.
            networkPaused = false
            ScanRuntime.networkWaitJob?.cancel()
            ScanRuntime.networkWaitJob = null
            scanning = false
            infoMessage = null
            startScanRef(resumeOnlyIps, true, true)
            return
        }
        // بدون پیام انتظار: سوکت‌های در حال انجام همان لحظه بسته می‌شوند
        // و فقط نتیجه‌های آماده به صفحه نتیجه می‌روند.
        finishAtStage.set(scanStage)
        finishing = true
    }

    /**
     * قطع شبکه وسط اسکن: اسکن از اول شروع نمی‌شود. بررسی‌شده‌ها تا
     * آخرین چک‌پوینت برمی‌گردند تا آی‌پی‌هایی که درست لحظه قطع شبکه
     * بی‌جواب مانده‌اند الکی حذف نشوند؛ سالم‌های پیدا‌شده می‌مانند.
     * وقتی همان شبکه برگشت، ادامه خودکار از همان‌جاست. اگر شبکه
     * دیگری آمد، برای قاطی نشدن نتیجه‌ها منتظر شبکه اول می‌ماند و
     * کاربر می‌تواند با «توقف» نگهش دارد یا با «پایان» نهایی کند.
     */
    fun pauseForNetwork(originalNetwork: String, originalNetworkKey: String, onResume: () -> Unit) {
        if (networkPaused) return
        networkPaused = true
        generation++
        scanJob?.cancel()
        scanJob = null
        synchronized(checkedLock) {
            checkedIps.clear()
            checkedIps.addAll(ScanRuntime.checkpointChecked)
        }
        publishLive()
        saveCheckpoint(originalNetwork)
        val percent = if (total > 0) checked * 100 / total else 0
        infoMessage = "شبکه وسط اسکن قطع شد؛ اسکن نگه داشته شد. وقتی شبکه برگردد، از همان‌جا ادامه می‌دهد و از اول شروع نمی‌شود."
        ScanService.updateProgress(
            context.applicationContext, percent,
            "شبکه قطع شد؛ اسکن نگه داشته شد و با برگشت شبکه از همان‌جا ادامه می‌دهد"
        )
        ScanRuntime.networkWaitJob?.cancel()
        ScanRuntime.networkWaitJob = scanScope.launch {
            var toldDifferentNetwork = false
            while (networkPaused) {
                delay(1000)
                val nowNetwork = detectNetwork(context)
                networkLabel = nowNetwork
                if (nowNetwork == "بدون شبکه") continue
                val sameNetwork = nowNetwork.substringBefore(" •") ==
                    originalNetwork.substringBefore(" •") &&
                    (!originalNetworkKey.endsWith(":true") ||
                        detectNetworkKey(context).endsWith(":true"))
                if (sameNetwork) {
                    networkPaused = false
                    ScanRuntime.networkWaitJob = null
                    scanning = false
                    infoMessage = null
                    Toast.makeText(
                        context,
                        "شبکه برگشت؛ اسکن از همان‌جا ادامه دارد",
                        Toast.LENGTH_LONG
                    ).show()
                    ScanService.updateProgress(
                        context.applicationContext, percent,
                        "شبکه برگشت؛ ادامه اسکن از همان‌جا"
                    )
                    onResume()
                    break
                } else if (!toldDifferentNetwork) {
                    toldDifferentNetwork = true
                    infoMessage = "شبکه عوض شد ($originalNetwork به $nowNetwork)؛ برای قاطی نشدن نتیجه‌ها اسکن نگه داشته شد و منتظر برگشت شبکه اول است. اگر نمی‌خواهی صبر کنی، «پایان» را بزن تا همین پیدا‌شده‌ها نتیجه شوند یا «توقف» را بزن."
                    ScanService.updateProgress(
                        context.applicationContext, percent,
                        "شبکه عوض شد؛ اسکن نگه داشته شد و منتظر برگشت شبکه اول است"
                    )
                }
            }
        }
    }

    fun startScan(onlyIps: List<String>? = null, resume: Boolean = false, finishImmediately: Boolean = false) {
        if (scanning || retesting) {
            Toast.makeText(context, "یک اسکن در حال انجام است؛ اول همان را تمام یا متوقف کن", Toast.LENGTH_SHORT).show()
            return
        }
        networkLabel = detectNetwork(context)
        if (networkLabel == "بدون شبکه") {
            infoMessage = "اینترنت وصل نیست. اول وای‌فای یا دیتای گوشی را وصل کن، بعد دوباره اسکن بزن."
            return
        }
        if (resolverCount == 0 && onlyIps.isNullOrEmpty()) {
            Toast.makeText(context, "فهرست ریزالورها خوانده نشد", Toast.LENGTH_SHORT).show()
            return
        }
        ensureNotificationPermission()
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(context, "اعلان‌ها خاموش‌اند؛ اسکن ادامه دارد ولی بیرون برنامه اعلان پیشرفت نمی‌آید. از تنظیمات برنامه اعلان را روشن کن", Toast.LENGTH_LONG).show()
        }
        // اسکن در پس‌زمینه هم زنده بماند؛ دکمه توقف اعلان همین stopScan را می‌زند.
        ScanService.onStopRequested = { stopScan() }
        ScanService.onFinishRequested = { finishScan() }
        ScanService.start(context, "در حال آماده‌سازی…")
        val scanNetwork = networkLabel
        val scanNetworkKey = detectNetworkKey(context)
        val myGeneration = ++generation
        // پایان از حالت توقف: بقیه مرحله ۱ رد می‌شود و فقط پیدا‌شده‌ها نهایی می‌شوند.
        finishAtStage.set(if (finishImmediately) 1 else 0)
        finishing = finishImmediately
        scanning = true
        scanStage = 1
        hijackedCount = 0
        checked = 0
        total = 0
        healthyCount = 0
        viewingRecord = null
        val seedAlive: List<ResolverResult>
        val skipIps: Set<String>
        if (resume) {
            seedAlive = liveResults
            skipIps = synchronized(checkedLock) { checkedIps.toSet() }
            ScanRuntime.checkpointChecked = skipIps
            canResume = false
        } else {
            results = emptyList()
            liveResults = emptyList()
            synchronized(liveLock) { liveBuffer.clear() }
            synchronized(checkedLock) { checkedIps.clear() }
            resumeOnlyIps = onlyIps
            ScanRuntime.checkpointChecked = emptySet()
            Store.clearPausedScan(context.applicationContext)
            seedAlive = emptyList()
            skipIps = emptySet()
            canResume = false
        }
        // انتشار دسته‌ای لیست زنده
        val flushJob = scanScope.launch {
            var flushTicks = 0
            while (myGeneration == generation) {
                delay(300)
                if (++flushTicks % 17 == 0) saveCheckpoint(scanNetwork)
                if (liveDirty && myGeneration == generation) publishLive()
                // قطع/تغییر شبکه وسط اسکن: چک‌پوینت نگه داشته می‌شود و
                // با برگشت همان شبکه، ادامه از همان‌جاست، نه از اول.
                val nowNetwork = detectNetwork(context)
                if (myGeneration == generation && detectNetworkKey(context) != scanNetworkKey) {
                    networkLabel = nowNetwork
                    pauseForNetwork(scanNetwork, scanNetworkKey) {
                        startScan(resumeOnlyIps, resume = true)
                    }
                    break
                }
            }
        }
        var lastNotifiedPercent = -1
        scanJob = scanScope.launch {
            try {
                val outcome = DnsScanner.scan(
                    context = context.applicationContext,
                    onProgress = { stage, doneCount, totalCount, healthy ->
                        if (myGeneration == generation) {
                            scanStage = stage
                            checked = doneCount
                            total = totalCount
                            healthyCount = healthy
                            val percent =
                                if (totalCount > 0) doneCount * 100 / totalCount else 0
                            if (percent != lastNotifiedPercent) {
                                lastNotifiedPercent = percent
                                ScanService.updateProgress(
                                    context.applicationContext, percent,
                                    "مرحله ${fa(stage)} — پیشرفت ${faPercent(percent)} — ${fa(healthy)} ریزالور سالم"
                                )
                            }
                        }
                    },
                    onFound = { result ->
                        if (myGeneration == generation) {
                            synchronized(liveLock) { liveBuffer[result.ip] = result }
                            liveDirty = true
                        }
                    },
                    onlyIps = onlyIps ?: customResolvers.takeIf { it.isNotEmpty() },
                    tunnelDomain = DnsScanner.effectiveTunnelDomain(tunnelDomain),
                    quick = quickMode,
                    skipIps = skipIps,
                    seedAlive = seedAlive,
                    onCheckedIp = { ip ->
                        synchronized(checkedLock) { checkedIps.add(ip) }
                    },
                    finishAtStage = finishAtStage,
                    targetHealthy = targetHealthy,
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
                        results = outcome.results,
                        partial = outcome.partial
                    )
                    history = (listOf(record) + history).take(30)
                    Store.saveHistory(context.applicationContext, history)
                    Store.clearPausedScan(context.applicationContext)
                    notifyScanFinished(context.applicationContext, outcome.results, outcome.partial)
                    buttonHaptic(true)
                    canResume = false
                    finishing = false
                    synchronized(checkedLock) { checkedIps.clear() }
                    if (outcome.targetReached) {
                        val confirmed = outcome.results.count { it.domainOk }
                        Toast.makeText(
                            context,
                            if (DnsScanner.effectiveTunnelDomain(tunnelDomain) != null) {
                                "تعداد سالم عادی کامل شد؛ مرحله سخت‌گیرانه همان‌ها را تست کرد و ${fa(confirmed)} تا برای دامنه‌ات تأیید شدند"
                            } else {
                                "به تعداد سالم خواسته‌شده رسیدیم؛ بقیه لیست تست نشد"
                            },
                            Toast.LENGTH_LONG
                        ).show()
                    } else if (outcome.partial) {
                        Toast.makeText(
                            context,
                            if (outcome.results.isEmpty()) {
                                "اسکن زودتر تمام شد؛ هنوز ریزالور سالمی پیدا نشده بود"
                            } else {
                                "اسکن زودتر تمام شد؛ ${fa(outcome.results.size)} ریزالور سالم به نتیجه آمد"
                            },
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    tab = 1
                }
            } catch (e: CancellationException) {
                // توقف توسط کاربر؛ اسکن نصفه در تاریخچه ذخیره نمی‌شود.
            } finally {
                flushJob.cancel()
                if (myGeneration == generation) {
                    scanning = false
                    finishing = false
                    ScanService.stop(context.applicationContext)
                }
            }
        }
    }

    // ارجاع شروع اسکن برای finishScan؛ هر ترکیب‌بندی دوباره پر می‌شود.
    startScanRef = { onlyIps, resume, finishImmediately ->
        startScan(onlyIps, resume = resume, finishImmediately = finishImmediately)
    }

    fun quickRetest(source: List<ResolverResult>) {
        val top = source.take(10)
        if (top.isEmpty() || retesting || scanning) return
        networkLabel = detectNetwork(context)
        if (networkLabel == "بدون شبکه") {
            infoMessage = "اینترنت وصل نیست. اول وای‌فای یا دیتای گوشی را وصل کن، بعد دوباره تست بزن."
            return
        }
        ensureNotificationPermission()
        retesting = true
        ScanService.onStopRequested = { retestJob?.cancel() }
        ScanService.onFinishRequested = null
        ScanService.start(context, "تست دوباره بهترین‌ها…")
        retestJob = scanScope.launch {
            try {
                val outcome = DnsScanner.scan(
                    context = context.applicationContext,
                    onProgress = { stage, doneCount, totalCount, healthy ->
                        val percent =
                            if (totalCount > 0) doneCount * 100 / totalCount else 0
                        ScanService.updateProgress(
                            context.applicationContext, percent,
                            "مرحله ${fa(stage)} — پیشرفت ${faPercent(percent)} — ${fa(healthy)} ریزالور سالم"
                        )
                    },
                    onFound = { },
                    onlyIps = top.map { it.ip },
                    tunnelDomain = DnsScanner.effectiveTunnelDomain(tunnelDomain)
                )
                viewingRecord = null
                results = outcome.results
                liveResults = outcome.results
                hijackedCount = outcome.hijackedCount
                tab = 1
                Toast.makeText(
                    context,
                    "از ${fa(top.size)} تای اول، ${fa(outcome.results.size)} تا هنوز سالم‌اند",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: CancellationException) {
                // لغو شد
            } finally {
                retesting = false
                retestJob = null
                ScanService.stop(context.applicationContext)
            }
        }
    }

    fun updateResolverListOnline() {
        if (updatingList) return
        updatingList = true
        scope.launch {
            val message = withContext(Dispatchers.IO) {
                try {
                    val url = java.net.URL(
                        "https://raw.githubusercontent.com/SamNet-dev/findns/main/ir-resolvers.txt"
                    )
                    val connection = url.openConnection() as java.net.HttpURLConnection
                    connection.connectTimeout = 15000
                    connection.readTimeout = 20000
                    if (connection.responseCode !in 200..299) return@withContext "اینترنت یا منبع لیست در دسترس نیست؛ همان لیست قبلی ماند"
                    val text = connection.inputStream.use { input ->
                        val buf = ByteArray(2_000_000); var total = 0
                        while (total < buf.size) { val n = input.read(buf, total, buf.size - total); if (n < 0) break; total += n }
                        String(buf, 0, total, Charsets.UTF_8)
                    }
                    val fresh = DnsScanner.parseIps(text)
                    if (fresh.isEmpty()) {
                        "لیست تازه‌ای پیدا نشد؛ همان لیست قبلی ماند"
                    } else {
                        val merged = (DnsScanner.loadResolvers(context) + fresh).distinct().take(DnsScanner.MAX_IMPORTED)
                        val target = DnsScanner.updatedListFile(context)
                        val temp = java.io.File(target.parentFile, target.name + ".tmp")
                        temp.writeText(merged.joinToString("\n"))
                        if (!temp.renameTo(target)) { target.writeText(merged.joinToString("\n")); temp.delete() }
                        val now = System.currentTimeMillis()
                        Store.saveListUpdatedAt(context, now)
                        "لیست به‌روز شد: ${fa(merged.size)} ریزالور"
                    }
                } catch (e: Exception) {
                    "اینترنت یا منبع لیست در دسترس نیست؛ همان لیست قبلی ماند"
                }
            }
            updatingList = false
            listUpdatedAt = Store.loadListUpdatedAt(context)
            defaultResolverCount = withContext(Dispatchers.IO) { DnsScanner.loadResolvers(context).size }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    val shownResults = viewingRecord?.results ?: results
    val shownHijacked = viewingRecord?.hijackedCount ?: hijackedCount
    val compactHeight = LocalCompactHeight.current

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
                .padding(if (compactHeight) 7.dp else 9.dp)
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
                    },
                    favorites = favorites,
                    onToggleFavorite = { toggleFavorite(it) },
                    retesting = retesting,
                    onQuickRetestBest = {
                        history.firstOrNull()?.let { quickRetest(it.results) }
                    },
                    quickMode = quickMode,
                    onQuickModeChange = { quick ->
                        quickMode = quick
                        Store.saveQuickMode(context, quick)
                    },
                    targetHealthy = targetHealthy,
                    onTargetHealthyChange = { target ->
                        targetHealthy = target.coerceIn(0, DnsScanner.MAX_IMPORTED)
                        Store.saveTargetHealthy(context, targetHealthy)
                    },
                    networkPaused = networkPaused,
                    canResume = canResume,
                    onResume = { startScan(resumeOnlyIps, resume = true) },
                    finishing = finishing,
                    onFinishScan = { if (scanning) finishScan() else startScan(resumeOnlyIps, resume = true, finishImmediately = true) },
                    onQualityClick = { qualityInfo = it; answerDetail = null },
                    networkCheck = networkCheck,
                    checkingNetwork = checkingNetwork,
                    onCheckNetwork = { checkNetworkNow() },
                    famousDns = famousDns,
                    testingFamous = testingFamous,
                    onTestFamous = { testFamousDns() },
                    hasTunnelDomain = DnsScanner.effectiveTunnelDomain(tunnelDomain) != null
                )
                1 -> ResultsScreen(
                    results = shownResults,
                    scanning = scanning,
                    scanStage = scanStage,
                    finishing = finishing,
                    canResume = canResume,
                    onFinishScan = { if (scanning) finishScan() else startScan(resumeOnlyIps, resume = true, finishImmediately = true) },
                    hijackedCount = shownHijacked,
                    viewingTitle = viewingRecord?.let {
                        "اسکن ${it.network} · ${faDate(it.timestamp)}" +
                            if (it.partial) " · پایان زودهنگام" else ""
                    },
                    onBackToHistory = {
                        viewingRecord = null
                        tab = 2
                    },
                    onCopyIps = { ips, message ->
                        copyText(ips.joinToString("\n"), message)
                    },
                    onExportTxt = { ips ->
                        pendingExport = ips.joinToString("\n"); Store.savePendingExport(context, "pending_export.txt", pendingExport)
                        exportLauncher.launch("dnshunter-resolvers.txt")
                    },
                    favorites = favorites,
                    onToggleFavorite = { toggleFavorite(it) },
                    retesting = retesting,
                    onQuickRetest = { quickRetest(shownResults) },
                    hasDomainResults = shownResults.any { it.domainProbesTotal > 0 },
                    onQualityClick = { qualityInfo = it; answerDetail = null },
                    onShareReport = {
                        val top = shownResults.take(10)
                        val report = buildString {
                            appendLine("گزارش اسکن \u2066DNS Hunter\u2069")
                            appendLine("━━━━━━━━━━━━")
                            appendLine("شبکه: ${viewingRecord?.network ?: networkLabel}")
                            appendLine("زمان: ${faDate(viewingRecord?.timestamp ?: System.currentTimeMillis())}")
                            appendLine("منبع لیست: $sourceLabel")
                            val domain = DnsScanner.effectiveTunnelDomain(tunnelDomain)
                            appendLine(
                                if (domain == null) {
                                    "دامنه تونل وارد نشده؛ مرحله سخت‌گیرانه رد شد"
                                } else {
                                    "دامنه تونل: تنظیم شده؛ تأییدشده‌ها: ${fa(shownResults.count { it.domainOk })}"
                                }
                            )
                            networkCheck?.let { check ->
                                appendLine(
                                    "وضعیت شبکه: " +
                                        if (check.udp53Ok) "راه اسکن باز است" else "راه اسکن بسته است یا جواب نمی‌دهد" +
                                        " · " + when (check.hijackState) {
                                            "clean" -> "جواب جعلی دیده نشد"
                                            "suspicious" -> "جواب جعلی مشکوک دیده شد"
                                            else -> "جواب جعلی معلوم نشد"
                                        }
                                )
                            }
                            appendLine()
                            appendLine("خلاصه")
                            appendLine("ریزالور سالم: ${fa(shownResults.size)}")
                            appendLine(
                                "عالی: ${fa(shownResults.count { it.quality == "عالی" })} · " +
                                    "خوب: ${fa(shownResults.count { it.quality == "خوب" })} · " +
                                    "متوسط: ${fa(shownResults.count { it.quality == "متوسط" })} · " +
                                    "پاسخ‌دهنده: ${fa(shownResults.count { it.quality == "پاسخ‌دهنده" })}"
                            )
                            if (shownHijacked > 0) {
                                appendLine("ریزالور با جواب جعلی حذف‌شده: ${fa(shownHijacked)}")
                            }
                            appendLine()
                            appendLine("۱۰ بهترین")
                            top.forEachIndexed { index, r ->
                                appendLine(
                                    "${fa(index + 1)}. ${ltrText(r.ip)} · سرعت جواب ${faMs(r.pingMs)} · ${r.quality} ${fa(r.score)}" +
                                        if (r.domainOk) " · ✓ دامنه" else ""
                                )
                            }
                            appendLine()
                            appendLine("فقط آی‌پی‌ها")
                            top.forEach { appendLine(it.ip) }
                            appendLine()
                            appendLine("قدم بعدی: بهترین‌ها را در \u2066SlipNet\u2069 یا \u2066WhiteDNS\u2069 بگذار و همان‌جا تست نهایی را بگیر.")
                            append("ساخته‌شده با \u2066DNS Hunter\u2069 · ${ltrText(CreatorName)}")
                        }
                        shareText(report, "اشتراک گزارش اسکن")
                    },
                    onShareText = { ips ->
                        shareText(ips.joinToString("\n"), "اشتراک لیست ریزالورها")
                    },
                    onCopySmsCode = { ips ->
                        val code = DnsScanner.encodeSmsList(ips)
                        if (code.isBlank()) {
                            Toast.makeText(context, "ریزالوری برای کد پیامکی نیست", Toast.LENGTH_SHORT).show()
                        } else {
                            copyText(code, "کد پیامکی ${fa(ips.size)} ریزالور کپی شد")
                        }
                    },
                    onShareSmsCode = { ips ->
                        val code = DnsScanner.encodeSmsList(ips)
                        if (code.isBlank()) {
                            Toast.makeText(context, "ریزالوری برای کد پیامکی نیست", Toast.LENGTH_SHORT).show()
                        } else {
                            shareText(
                                "کد پیامکی \u2066DNS Hunter\u2069:\n${ltrText(code)}\nدر \u2066DNS Hunter\u2069 ← تنظیمات ← لیست ریزالورها ← وارد کردن بچسبانش.",
                                "اشتراک کد پیامکی ریزالورها"
                            )
                        }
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
                    onDomainChange = { input ->
                        val extracted = DnsScanner.extractTunnelDomain(input)
                        when {
                            extracted != null && (DnsScanner.looksLikeConfig(input) ||
                                input.contains("://") || input.contains('/')) -> {
                                tunnelDomain = extracted
                                Store.saveDomain(context, extracted)
                                Toast.makeText(
                                    context,
                                    if (DnsScanner.looksLikeConfig(input)) "دامنه از کانفیگ درآورده شد" else "دامنه چسبانده شد",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            DnsScanner.looksLikeConfig(input) && input.trim().length > 20 -> {
                                // کانفیگ ناقص/نامعتبر را نگه نمی‌داریم تا کلیدش ذخیره نشود.
                                Toast.makeText(context, "دامنه‌ای در این کانفیگ پیدا نشد؛ کانفیگ کامل را بچسبان", Toast.LENGTH_LONG).show()
                            }
                            else -> {
                                tunnelDomain = input
                                Store.saveDomain(context, input)
                            }
                        }
                    },
                    onPaste = {
                        val pasted = clipboard.getText()?.text?.trim().orEmpty()
                        if (pasted.isNotEmpty()) {
                            val extracted = DnsScanner.extractTunnelDomain(pasted)
                            if (extracted != null) {
                                tunnelDomain = extracted
                                Store.saveDomain(context, extracted)
                                Toast.makeText(
                                    context,
                                    when {
                                        DnsScanner.isPublicDomain(extracted) ->
                                            "این دامنه عمومی است و برای تست تونل درست نیست"
                                        DnsScanner.looksLikeConfig(pasted) ->
                                            "دامنه از کانفیگ درآورده شد"
                                        else -> "دامنه چسبانده شد"
                                    },
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    if (DnsScanner.looksLikeConfig(pasted)) {
                                        "دامنه‌ای در این کانفیگ پیدا نشد؛ کانفیگ کامل را بچسبان"
                                    } else {
                                        "این دامنه برای تست تونل درست نیست"
                                    },
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        } else {
                            Toast.makeText(context, "چیزی برای چسباندن نیست", Toast.LENGTH_SHORT)
                                .show()
                        }
                    },
                    resolverCount = resolverCount,
                    customCount = customResolvers.size,
                    onImportCustom = { text ->
                        val trimmed = text.trim()
                        if (trimmed.startsWith("https://") && !trimmed.contains(' ') &&
                            !trimmed.contains('\n')
                        ) {
                            // نشانی اینترنتی لیست: فقط https و با سقف حجم خوانده می‌شود.
                            Toast.makeText(context, "در حال گرفتن لیست از نشانی…", Toast.LENGTH_SHORT).show()
                            scope.launch {
                                val parsed = withContext(Dispatchers.IO) {
                                    try {
                                        val conn = java.net.URL(trimmed).openConnection()
                                            as java.net.HttpURLConnection
                                        conn.connectTimeout = 15000
                                        conn.readTimeout = 20000
                                        conn.instanceFollowRedirects = true
                                        if (conn.responseCode !in 200..299 || conn.url.protocol != "https") return@withContext null
                                        val body = conn.inputStream.use { input ->
                                            val buf = ByteArray(2_000_000)
                                            var total = 0
                                            while (total < buf.size) {
                                                val n = input.read(buf, total, buf.size - total)
                                                if (n < 0) break
                                                total += n
                                            }
                                            String(buf, 0, total, Charsets.UTF_8)
                                        }
                                        DnsScanner.parseImport(body)
                                    } catch (e: Exception) {
                                        null
                                    }
                                }
                                if (parsed == null || parsed.ips.isEmpty()) {
                                    Toast.makeText(
                                        context,
                                        "از این نشانی لیستی خوانده نشد؛ نشانی مستقیم فایل \u2066txt\u2069 را بزن",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    customResolvers = parsed.ips
                                    Store.saveCustomResolvers(context, parsed.ips)
                                    sourceLabel = "لیست واردشده از نشانی"
                                    Store.saveSourceLabel(context, sourceLabel)
                                    Toast.makeText(
                                        context, importSummary(parsed, "از نشانی وارد شد"),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        } else {
                            val parsed = DnsScanner.parseImport(text)
                            if (parsed.ips.isEmpty()) {
                                Toast.makeText(context, "آی‌پی درستی پیدا نشد", Toast.LENGTH_SHORT).show()
                            } else {
                                customResolvers = parsed.ips
                                Store.saveCustomResolvers(context, parsed.ips)
                                sourceLabel = "لیست واردشده من"
                                Store.saveSourceLabel(context, sourceLabel)
                                Toast.makeText(
                                    context, importSummary(parsed, "وارد شد"),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    onClearCustom = {
                        customResolvers = emptyList()
                        Store.saveCustomResolvers(context, emptyList())
                        sourceLabel = "همه رنج‌ها"
                        Store.saveSourceLabel(context, sourceLabel)
                        Toast.makeText(context, "لیست واردشده پاک شد", Toast.LENGTH_SHORT).show()
                    },
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    onUpdateListOnline = { updateResolverListOnline() },
                    updatingList = updatingList,
                    listUpdatedAt = listUpdatedAt,
                    onImportFile = {
                        importFileLauncher.launch(arrayOf("text/plain", "text/csv", "application/json", "text/*", "*/*"))
                    },
                    onOpenGuide = { showGuide = true },
                    bigUi = bigUi,
                    onBigUiChange = onBigUiChange,
                    hapticEnabled = hapticEnabled,
                    onHapticChange = onHapticChange,
                    soundEnabled = soundEnabled,
                    onSoundChange = onSoundChange,
                    onBackupExport = {
                        pendingBackup = Store.exportBackup(context); Store.savePendingExport(context, "pending_backup.json", pendingBackup)
                        backupExportLauncher.launch("dnshunter-backup.json")
                    },
                    onBackupImport = {
                        backupImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    offlinePacks = offlinePacks,
                    sourceLabel = sourceLabel,
                    onUseSource = { ips, label, merge -> useResolverSource(ips, label, merge) },
                    lastScanIps = history.firstOrNull()?.results?.map { it.ip }.orEmpty(),
                    favoriteIps = favorites.map { it.ip },
                    onExportCurrentList = {
                        pendingExport = customResolvers
                            .ifEmpty { DnsScanner.loadResolvers(context) }
                            .joinToString("\n")
                        Store.savePendingExport(context, "pending_export.txt", pendingExport)
                        exportLauncher.launch("dnshunter-resolvers.txt")
                    },
                    onShareCurrentList = {
                        val text = customResolvers
                            .ifEmpty { DnsScanner.loadResolvers(context) }
                            .joinToString("\n")
                        shareText(text, "اشتراک لیست ریزالورها")
                    },
                    onCopySmsCurrentList = {
                        val ips = customResolvers
                            .ifEmpty { DnsScanner.loadResolvers(context) }
                            .take(50)
                        val code = DnsScanner.encodeSmsList(ips)
                        if (code.isBlank()) {
                            Toast.makeText(context, "ریزالوری برای کد پیامکی نیست", Toast.LENGTH_SHORT).show()
                        } else {
                            copyText(code, "کد پیامکی ${fa(ips.size)} ریزالور اول کپی شد")
                        }
                    },
                    onShareSmsCurrentList = {
                        val ips = customResolvers
                            .ifEmpty { DnsScanner.loadResolvers(context) }
                            .take(50)
                        val code = DnsScanner.encodeSmsList(ips)
                        if (code.isBlank()) {
                            Toast.makeText(context, "ریزالوری برای کد پیامکی نیست", Toast.LENGTH_SHORT).show()
                        } else {
                            shareText(
                                "کد پیامکی \u2066DNS Hunter\u2069:\n${ltrText(code)}\nدر \u2066DNS Hunter\u2069 ← تنظیمات ← لیست ریزالورها ← وارد کردن بچسبانش.",
                                "اشتراک کد پیامکی ریزالورها"
                            )
                        }
                    }
                )
            }
        }

        // تب‌های پایین: داخل قاب، بالاتر از نوار حرکتی/ناوبری گوشی
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compactHeight) 7.dp else 9.dp)
                .padding(
                    top = if (compactHeight) 4.dp else 6.dp,
                    bottom = navBottom + if (compactHeight) 6.dp else 10.dp
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.card)
                    .border(2.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 6.dp, vertical = if (compactHeight) 4.dp else 6.dp),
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
                        soundKind = KeySound.TAB,
                        soundRateOffset = index * 0.05f,
                        modifier = Modifier.weight(1f),
                        height = if (compactHeight) 38.dp else 44.dp,
                        radius = 12.dp,
                        fontSize = 13f,
                        shadowDepth = 3.dp,
                        pressDepth = 2.dp
                    )
                }
            }
        }
    }

    BackHandler(enabled = qualityInfo != null || infoMessage != null || (showGuide && !showSplash) || tab != 0) {
        when {
            qualityInfo != null -> qualityInfo = null
            infoMessage != null -> infoMessage = null
            showGuide && !showSplash -> { showGuide = false; Store.saveGuideSeen(context) }
            else -> tab = 0
        }
    }
    if (showSplash) {
        SplashScreen()
    }
    if (showGuide && !showSplash) {
        GuideDialog(onClose = {
            showGuide = false
            Store.saveGuideSeen(context)
        })
    }
    qualityInfo?.let { result ->
        val body = buildString {
            appendLine("برچسب این ریزالور «${result.quality}» است و پینگش ${fa(result.pingMs)} میلی‌ثانیه است.")
            appendLine()
            if (result.strictSkipped) {
                appendLine("دامنه تونل وارد نشده؛ مرحله سخت‌گیرانه رد شد.")
                appendLine("این فقط یک پاسخ‌دهنده سالم است و برای تونل تأیید نشده.")
            } else {
                appendLine(if (result.nxdomainOk) "✓ برای نشانیِ وجودنداشته، جواب جعلی نمی‌دهد" else "• در تست جواب جعلی کامل قبول نشد")
                appendLine(if (result.ednsOk) "✓ پاسخ بزرگ می‌فرستد؛ برای تونل سریع‌تر است" else "• پاسخ بزرگ نمی‌فرستد")
                appendLine(if (result.longNameOk) "✓ نام‌های بسیار بلند شبیه ترافیک تونل را قبول می‌کند" else "• نام بلند را خوب قبول نکرد")
                appendLine(if (result.txtOk) "✓ پاسخ‌های متنی لازم برای تونل را رد می‌کند" else "• پاسخ‌های متنی لازم برای تونل را رد نکرد")
                appendLine(
                    if (result.stableOk) {
                        "✓ پایدار است" +
                            if (result.lossPercent >= 0) "؛ افت پاسخ ${fa(result.lossPercent)}٪" else "" +
                            if (result.jitterMs >= 0) "؛ نوسان ${fa(result.jitterMs)} میلی‌ثانیه" else ""
                    } else {
                        "• پایداری‌اش کامل قبول نشد" +
                            if (result.lossPercent >= 0) "؛ افت پاسخ ${fa(result.lossPercent)}٪" else "" +
                            if (result.jitterMs >= 0) "؛ نوسان ${fa(result.jitterMs)} میلی‌ثانیه" else ""
                    }
                )
                if (result.strictTotal > 0) {
                    appendLine("تست سخت عمومی: ${fa(result.strictPassed)} از ${fa(result.strictTotal)} قبول شد")
                }
            }
            if (result.domainOk) {
                appendLine(
                    "✓ برای دامنه تونل خودت تأیید شد" +
                        if (result.domainProbesTotal > 0) {
                            " (${fa(result.domainProbesPassed)} از ${fa(result.domainProbesTotal)} تست دامنه‌ای" +
                                if (result.domainPingMs >= 0) "، پینگ دامنه ${fa(result.domainPingMs)} میلی‌ثانیه" else "" +
                                ")"
                        } else {
                            ""
                        }
                )
            } else if (result.domainProbesTotal > 0) {
                appendLine("• برای دامنه‌ات تأیید نشد (${fa(result.domainProbesPassed)} از ${fa(result.domainProbesTotal)} تست دامنه‌ای قبول شد)")
            }
            appendLine()
            append("امتیاز بالاتر و پینگ کمتر یعنی انتخاب بهتر. این تضمین اتصال نیست؛ بهترین‌ها را در برنامه تونل امتحان کن.")
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable {
                    qualityInfo = null
                    answerDetail = null
                }
                .padding(horizontal = 18.dp)
                .padding(
                    top = topSafePadding() + 18.dp,
                    bottom = WindowInsets.navigationBars.asPaddingValues()
                        .calculateBottomPadding() + 18.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            PanelCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clickable { }
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "امتیاز ${fa(result.score)} یعنی چی؟",
                        fontSize = 16.sp, fontWeight = FontWeight.Black, color = palette.ink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(body, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.muted)
                    Spacer(modifier = Modifier.height(10.dp))
                    TriggerSection(
                        title = "جواب واقعی ریزالور (تخصصی، اختیاری)",
                        subtitle = "جواب خام، فقط برای بررسی دقیق‌تر",
                        icon = "domain"
                    ) {
                        PanelCard(modifier = Modifier.fillMaxWidth()) {
                            Column {
                                Text(
                                    "برای کاربر ساده لازم نیست؛ فقط اگر می‌خواهی خودت جواب خام را ببینی و مطمئن شوی جعلی نیست.",
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                                )
                                Spacer(modifier = Modifier.height(7.dp))
                                TactileButton(
                                    text = if (answerDetailLoading) "در حال گرفتن جواب واقعی…" else "دیدن جواب واقعی",
                                    background = palette.softBg,
                                    lip = palette.softBorder,
                                    textColor = palette.softText,
                                    onClick = { inspectAnswer(result) },
                                    modifier = Modifier.fillMaxWidth(),
                                    height = 44.dp, radius = 12.dp, fontSize = 13f,
                                    shadowDepth = 3.dp, pressDepth = 2.dp,
                                    enabled = !answerDetailLoading,
                                    loading = answerDetailLoading
                                )
                                answerDetail?.let { detail ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            detail.lines.joinToString("\n"),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.ink
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    TactileButton(
                        text = "فهمیدم",
                        background = PrimaryBg,
                        lip = PrimaryLip,
                        onClick = {
                            qualityInfo = null
                            answerDetail = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = 48.dp, radius = 14.dp, fontSize = 14f
                    )
                }
            }
        }
    }
    infoMessage?.let { message ->
        InfoDialog(title = "یه لحظه صبر کن", body = message, onClose = { infoMessage = null })
    }
}

@Composable
private fun InfoDialog(title: String, body: String, onClose: () -> Unit) {
    val palette = LocalPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable { onClose() }
            .padding(horizontal = 18.dp)
            .padding(
                top = topSafePadding() + 18.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues()
                    .calculateBottomPadding() + 18.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        PanelCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .clickable { }
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Black, color = palette.ink)
                Spacer(modifier = Modifier.height(8.dp))
                Text(body, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.muted)
                Spacer(modifier = Modifier.height(12.dp))
                TactileButton(
                    text = "فهمیدم",
                    background = PrimaryBg,
                    lip = PrimaryLip,
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp, radius = 14.dp, fontSize = 14f
                )
            }
        }
    }
}

/** نقشه جهان نقطه‌ای با پین‌های ریزالور و مسیرهای نورانی؛ پس‌زمینه صفحه شروع. */
@Composable
private fun WorldMapBackdrop(pulse: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // قاره‌ها به‌صورت بیضی‌های تقریبی (x, y, شعاع x, شعاع y) نسبت به صفحه
        val continents = listOf(
            floatArrayOf(0.18f, 0.30f, 0.16f, 0.10f), // آمریکای شمالی
            floatArrayOf(0.28f, 0.52f, 0.08f, 0.11f), // آمریکای جنوبی
            floatArrayOf(0.50f, 0.28f, 0.09f, 0.07f), // اروپا
            floatArrayOf(0.53f, 0.48f, 0.10f, 0.13f), // آفریقا
            floatArrayOf(0.72f, 0.30f, 0.20f, 0.11f), // آسیا
            floatArrayOf(0.82f, 0.58f, 0.09f, 0.07f)  // اقیانوسیه
        )
        val step = w / 34f
        var gy = step
        while (gy < h) {
            var gx = step / 2f
            while (gx < w) {
                val nx = gx / w
                val ny = gy / h
                val inside = continents.any { c ->
                    val dx = (nx - c[0]) / c[2]
                    val dy = (ny - c[1]) / c[3]
                    dx * dx + dy * dy <= 1f
                }
                if (inside) {
                    drawCircle(
                        color = Color(0xFF7DD3FC).copy(alpha = 0.20f),
                        radius = step * 0.13f,
                        center = Offset(gx, gy)
                    )
                }
                gx += step
            }
            gy += step
        }
        // پین‌های ریزالور و مسیرهای نورانی بینشان
        val pins = listOf(
            Offset(0.16f, 0.30f), Offset(0.30f, 0.50f), Offset(0.50f, 0.27f),
            Offset(0.57f, 0.38f), Offset(0.68f, 0.32f), Offset(0.82f, 0.57f),
            Offset(0.44f, 0.46f)
        ).map { Offset(it.x * w, it.y * h) }
        val routes = listOf(0 to 2, 2 to 3, 3 to 4, 4 to 5, 2 to 6, 0 to 1, 3 to 5)
        routes.forEach { (a, b) ->
            val p1 = pins[a]
            val p2 = pins[b]
            val mid = Offset((p1.x + p2.x) / 2f, minOf(p1.y, p2.y) - h * 0.07f)
            val path = Path().apply {
                moveTo(p1.x, p1.y)
                quadraticBezierTo(mid.x, mid.y, p2.x, p2.y)
            }
            drawPath(path, color = Gold.copy(alpha = 0.35f), style = Stroke(width = 2f))
        }
        pins.forEachIndexed { i, pin ->
            val phase = (pulse + i * 0.17f) % 1f
            drawCircle(
                color = Gold.copy(alpha = 0.35f * (1f - phase)),
                radius = 6f + phase * 26f,
                center = pin,
                style = Stroke(width = 2f)
            )
            drawCircle(color = Gold, radius = 5f, center = pin)
            drawCircle(color = Color.White, radius = 2f, center = pin)
        }
    }
}

@Composable
private fun SplashScreen() {
    val compactHeight = LocalCompactHeight.current
    val artworkShape = RoundedCornerShape(38.dp)
    val transition = rememberInfiniteTransition(label = "splash")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1230),
                        Color(0xFF050B18),
                        Color(0xFF020610)
                    )
                )
            )
    ) {
        // ترکیب نمونه ۱ و ۲: نقشه جهان با پین‌ها پشت رادار مرکزی
        WorldMapBackdrop(pulse)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp)
                .padding(
                    top = topSafePadding() + if (compactHeight) 8.dp else 36.dp,
                    bottom = WindowInsets.navigationBars.asPaddingValues()
                        .calculateBottomPadding() + if (compactHeight) 8.dp else 30.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.then(if (compactHeight) Modifier.height(8.dp) else Modifier.weight(1f)))
            Box(contentAlignment = Alignment.Center) {
                // حلقه‌های پالس و پرتو چرخان رادار دور اثر مرکزی
                Canvas(modifier = Modifier.size(if (compactHeight) 180.dp else 330.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.width / 2f
                    listOf(0.82f, 0.94f).forEach { f ->
                        drawCircle(
                            color = Gold.copy(alpha = 0.22f),
                            radius = maxR * f,
                            center = center,
                            style = Stroke(width = 2f)
                        )
                    }
                    drawCircle(
                        color = Color(0xFF22C55E).copy(alpha = 0.30f * (1f - pulse)),
                        radius = maxR * (0.70f + pulse * 0.30f),
                        center = center,
                        style = Stroke(width = 3f)
                    )
                    rotate(degrees = sweep, pivot = center) {
                        drawLine(
                            color = Gold.copy(alpha = 0.55f),
                            start = center,
                            end = Offset(center.x, center.y - maxR * 0.96f),
                            strokeWidth = 3f
                        )
                    }
                }
                // اثر رادار کامل و بدون برش؛ Meh هم داخلش دیده می‌شود.
                Image(
                    painter = painterResource(R.drawable.ic_splash_artwork),
                    contentDescription = "آیکون DNS Hunter",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(if (compactHeight) 0.32f else 0.72f)
                        .widthIn(max = if (compactHeight) 150.dp else 280.dp)
                        .aspectRatio(1f)
                        .shadow(18.dp, artworkShape)
                        .clip(artworkShape)
                        .border(1.5.dp, Gold.copy(alpha = 0.55f), artworkShape)
                )
            }
            Spacer(modifier = Modifier.height(if (compactHeight) 8.dp else 26.dp))
            WaveTitle(fontSize = if (compactHeight) 32.sp else 46.sp, amplitude = 3.dp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "اسکنر ریزالور \u2066DNS\u2069",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.then(if (compactHeight) Modifier.height(6.dp) else Modifier.weight(1.35f)))
            Text(
                text = "ساخته‌شده توسط $CreatorName",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GuideDialog(onClose: () -> Unit) {
    val palette = LocalPalette.current
    var page by remember { mutableIntStateOf(0) }
    val pages = listOf(
        "۱. \u2066VPN\u2069 را خاموش کن" to "قبل از اسکن، \u2066VPN\u2069 و برنامه‌های تونل را خاموش کن تا نتیجه مال شبکه واقعی خودت باشد.",
        "۲. اسکن بزن و صبر کن" to "دکمه سبز را بزن. سالم‌ها همان لحظه زیر نوار پیشرفت می‌آیند؛ اسکن کامل چند دقیقه طول می‌کشد.",
        "۳. بهترین‌ها را کپی کن" to "در صفحه نتیجه «کپی ۱۰ بهترین» را بزن، بعد لیست کپی‌شده را در \u2066SlipNet\u2069 یا \u2066WhiteDNS\u2069 بگذار."
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 18.dp)
            .padding(
                top = topSafePadding() + 18.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues()
                    .calculateBottomPadding() + 18.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        PanelCard(modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp)) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "به \u2066DNS Hunter\u2069 خوش آمدی",
                    fontSize = 17.sp, fontWeight = FontWeight.Black, color = palette.ink
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(pages[page].first, fontSize = 15.sp, fontWeight = FontWeight.Black, color = palette.successText)
                Spacer(modifier = Modifier.height(6.dp))
                Text(pages[page].second, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.muted)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "${fa(page + 1)} از ${fa(pages.size)}",
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                )
                if (page == pages.lastIndex) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "ساخته‌شده توسط $CreatorName",
                        fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.muted
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactileButton(
                        text = "رد کردن",
                        background = palette.softBg,
                        lip = palette.softBorder,
                        textColor = palette.softText,
                        onClick = onClose,
                        modifier = Modifier.weight(1f),
                        height = 48.dp, radius = 14.dp, fontSize = 14f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                    TactileButton(
                        text = if (page == pages.lastIndex) "شروع کنیم" else "بعدی",
                        background = SuccessBg,
                        lip = SuccessLip,
                        onClick = { if (page == pages.lastIndex) onClose() else page++ },
                        modifier = Modifier.weight(1f),
                        height = 48.dp, radius = 14.dp, fontSize = 14f
                    )
                }
            }
        }
    }
}

// لیست زنده حین اسکن: تا وقتی کاربر خودش اسکرول نکرده، همیشه بالای لیست
// (بهترین‌های تازه) می‌ماند؛ اگر کاربر پایین رفت، با او نمی‌جنگد و وقتی
// خودش به بالا برگشت یا دکمه «برگرد بالا» را زد، دوباره دنبال‌کردن فعال می‌شود.
private class FollowTopState(val listState: LazyListState) {
    var follow by mutableStateOf(true)

    // فقط وقتی واقعاً از بالای لیست دور شده‌ایم true است؛ کشیدن انگشت
    // بالای لیست (overscroll) آن را true نمی‌کند و دکمه «برگرد بالا» نمی‌آید.
    var awayFromTop by mutableStateOf(false)
}

@Composable
private fun rememberFollowTop(active: Boolean, topKey: Any?, count: Int): FollowTopState {
    val holder = remember { FollowTopState(LazyListState()) }
    val dragged by holder.listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(holder.listState) {
        snapshotFlow {
            holder.listState.firstVisibleItemIndex > 0 ||
                holder.listState.firstVisibleItemScrollOffset > 80
        }.collect { away ->
            holder.awayFromTop = away
            if (!away) holder.follow = true
        }
    }
    // دنبال‌کردن فقط وقتی قطع می‌شود که کاربر واقعاً لیست را از بالا دور کرده
    // باشد؛ لمس یا کشیدن بالای لیست به‌تنهایی آن را قطع نمی‌کند.
    LaunchedEffect(dragged, holder.awayFromTop) {
        if (dragged && holder.awayFromTop) holder.follow = false
    }
    LaunchedEffect(active) {
        if (active) holder.follow = true
    }
    LaunchedEffect(topKey, count, active) {
        if (active && holder.follow && count > 0) {
            holder.listState.scrollToItem(0)
        }
    }
    return holder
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
    onQuickRescan: () -> Unit,
    favorites: List<ResolverResult>,
    onToggleFavorite: (ResolverResult) -> Unit,
    retesting: Boolean,
    onQuickRetestBest: () -> Unit,
    quickMode: Boolean,
    onQuickModeChange: (Boolean) -> Unit,
    targetHealthy: Int,
    onTargetHealthyChange: (Int) -> Unit,
    networkPaused: Boolean,
    canResume: Boolean,
    onResume: () -> Unit,
    finishing: Boolean,
    onFinishScan: () -> Unit,
    onQualityClick: (ResolverResult) -> Unit,
    networkCheck: NetworkCheck?,
    checkingNetwork: Boolean,
    onCheckNetwork: () -> Unit,
    famousDns: List<FamousDns>,
    testingFamous: Boolean,
    onTestFamous: () -> Unit,
    hasTunnelDomain: Boolean
) {
    val palette = LocalPalette.current
    val liveList = rememberFollowTop(
        active = scanning,
        topKey = liveResults.firstOrNull()?.ip,
        count = liveResults.size
    )
    val scope = rememberCoroutineScope()
    val compactHeight = LocalCompactHeight.current
    val scanTips = listOf(
        "قبل از اسکن، \u2066VPN\u2069 را خاموش کن تا نتیجه شبکه خودت را بگیری.",
        "«وضعیت شبکه من» به زبان ساده می‌گوید راه اسکن باز است یا نه و جواب جعلی دیده می‌شود یا نه؛ جزئیات بیشترش اختیاری است.",
        "«تست سریع \u2066DNS\u2069 های معروف» برای انتخاب فوری است؛ برای پیدا کردن بهترین ریزالور همین شبکه، اسکن اصلی دقیق‌تر است.",
        "برای وای‌فای و دیتای گوشی جدا اسکن بزن؛ سالم هر شبکه فرق می‌کند.",
        "اسکن سریع بخشی از لیست را زودتر بررسی می‌کند؛ اسکن کامل همه لیست را دقیق‌تر و کندتر.",
        "در «چند سالم می‌خوای؟» اگر عدد انتخاب کنی، اسکن عادی به محض پیدا کردن همان تعداد سالم می‌ایستد و بقیه لیست را تست نمی‌کند؛ «همه» یعنی کل لیست. مرحله سخت‌گیرانه، اگر دامنه داشته باشی، فقط همان سالم‌ها را تست می‌کند.",
        "اگر شبکه وسط اسکن قطع شود، برنامه خبر می‌دهد، اسکن را نگه می‌دارد و وقتی همان شبکه برگشت از همان‌جا ادامه می‌دهد؛ از اول شروع نمی‌شود.",
        "وسط اسکن می‌توانی بروی برنامه دیگر؛ اسکن ادامه دارد. اعلان پیشرفت فقط بیرون برنامه می‌آید و وقتی برگردی پنهان می‌شود.",
        "اگر اسکن را متوقف کردی، با «ادامه اسکن از همان‌جا» از همان نقطه ادامه می‌دهد.",
        "اگر همین پیدا‌شده‌ها کافی است، «پایان و دیدن نتیجه‌ها» بقیه را رد می‌کند و فقط همان‌ها را به نتیجه می‌برد.",
        "اگر کانفیگ داری، قبل از اسکن کل کانفیگ را در تنظیمات ← دامنه تونل بچسبان تا برنامه خودش دامنه را دربیاورد؛ آن‌وقت هر ریزالور با پرسش‌های شبیه همه تونل‌ها (DNSTT، NetMod، Unbar و بقیه) زیر دامنه خودت تست می‌شود و اگر مسیر رسیدن به دامنه‌ات سالم باشد نشان تأیید می‌گیرد؛ دست‌دادن کامل با خود برنامه تونل است. اگر دامنه وارد نشده باشد، مرحله سخت‌گیرانه رد می‌شود و نتیجه‌ها فقط پاسخ‌دهنده‌اند."
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (compactHeight || !scanning) Modifier.verticalScroll(rememberScrollState()) else Modifier)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("اسکن", fontSize = 15.sp, fontWeight = FontWeight.Black, color = palette.ink)
            Spacer(modifier = Modifier.width(2.dp))
            GuideIconButton("اسکن", scanTips)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelCard(
                modifier = Modifier.weight(1f),
                background = palette.pinkCard
            ) {
                Column {
                    Text("شبکه فعلی", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.muted)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            networkLabel.substringBefore(" • "),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = palette.ink,
                            maxLines = 1
                        )
                        val operator = networkLabel.substringAfter(" • ", "")
                        if (operator.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .background(palette.softBg, RoundedCornerShape(50))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    operator,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.softText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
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

        Spacer(modifier = Modifier.height(if (scanning) 6.dp else 9.dp))

        if (scanning) {
            // حین اسکن کارت شبکه فقط یک نوار باریک خلاصه است تا لیست زنده دیده شود؛
            // جزئیات و تست معروف‌ها بعد از اسکن برمی‌گردند.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.card, RoundedCornerShape(12.dp))
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    "وضعیت شبکه: " + when {
                        checkingNetwork -> "در حال بررسی…"
                        networkCheck == null -> "بررسی نشده"
                        else -> {
                            val check = networkCheck
                            (if (check.udp53Ok) "راه اسکن باز است ✓" else "راه اسکن بسته است یا جواب نمی‌دهد ⚠") +
                                " · " + when (check.hijackState) {
                                    "clean" -> "جواب جعلی دیده نشد ✓"
                                    "suspicious" -> "جواب جعلی مشکوک است ⚠"
                                    else -> "جواب جعلی معلوم نشد"
                                }
                        }
                    },
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.muted,
                    maxLines = 1
                )
            }
        } else {
        PanelCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Column {
                        Text(
                            "وضعیت شبکه من",
                            fontSize = 13.sp, fontWeight = FontWeight.Black, color = palette.ink
                        )
                        Text(
                            when {
                                checkingNetwork -> "در حال بررسی ساده شبکه…"
                                networkCheck == null -> "قبل از اسکن ببین راه اسکن باز است یا نه و جواب جعلی می‌آید یا نه."
                                else -> {
                                    val check = networkCheck
                                    (if (check.udp53Ok) "راه اسکن باز است ✓" else "راه اسکن بسته است یا جواب نمی‌دهد ⚠") +
                                        " · " + when (check.hijackState) {
                                            "clean" -> "جواب جعلی دیده نشد ✓"
                                            "suspicious" -> "جواب جعلی مشکوک است ⚠"
                                            else -> "جواب جعلی معلوم نشد"
                                        }
                                }
                            },
                            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                        )
                    }
                networkCheck?.let { check ->
                    if (!check.udp53Ok) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            "راه اصلی اسکن روی این شبکه جواب نداد؛ پیدا کردن ریزالور سخت می‌شود. \u2066VPN\u2069 را خاموش کن یا شبکه را عوض کن.",
                            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.warningText
                        )
                    }
                    Spacer(modifier = Modifier.height(7.dp))
                    TriggerSection(
                        title = "جزئیات بیشتر (اختیاری)",
                        subtitle = "نشانی فعلی گوشی و معنی ساده نتیجه",
                        icon = "domain"
                    ) {
                        PanelCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                buildString {
                                    appendLine("• \u2066UDP\u2069 پورت ۵۳: " + if (check.udp53Ok) "باز است؛ یعنی اسکن ریزالورها روی این شبکه کار می‌کند ✓" else "بسته است یا جواب نمی‌دهد؛ پیدا کردن ریزالور سخت می‌شود ⚠")
                                    appendLine("• \u2066TCP\u2069 پورت ۵۳: " + if (check.tcp53Ok) "باز است" else "بسته است؛ اشکالی ندارد، برای اسکن لازم نیست")
                                    appendLine("• هایجک: " + when (check.hijackState) {
                                        "clean" -> "دیده نشد؛ برای دامنه ناموجود جواب جعلی برنگشت ✓"
                                        "suspicious" -> "مشکوک است؛ برای دامنه ناموجود جواب جعلی برگشت، به نتیجه‌ها کمتر اعتماد کن ⚠"
                                        else -> "معلوم نشد؛ این بخش جواب قطعی نداد"
                                    })
                                    appendLine("• \u2066DNS\u2069 فعلی گوشی: " + if (check.currentDns.isEmpty()) "خوانده نشد" else check.currentDns.joinToString(" · ") { ltrText(it) })
                                    if (check.pingMs >= 0) appendLine("• پینگ \u2066DNS\u2069 معروف: ${fa(check.pingMs)} میلی‌ثانیه؛ عدد کمتر یعنی سریع‌تر")
                                    append("برای نتیجه درست‌تر، \u2066VPN\u2069 را خاموش کن.")
                                },
                                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted, lineHeight = 17.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                // نمونه ۷ «دو ستونه»: دو کار شبکه کنار هم، جمع‌وجور و هم‌قد.
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactileButton(
                        text = if (checkingNetwork) "بررسی…" else if (networkCheck == null) "بررسی کن" else "دوباره بررسی کن",
                        background = palette.softBg,
                        lip = palette.softBorder,
                        textColor = palette.softText,
                        onClick = onCheckNetwork,
                        modifier = Modifier.weight(1f),
                        height = 40.dp, radius = 12.dp, fontSize = 12f,
                        shadowDepth = 3.dp, pressDepth = 2.dp,
                        enabled = !checkingNetwork && !scanning,
                        loading = checkingNetwork
                    )
                    TactileButton(
                        text = if (testingFamous) "در حال تست…" else "تست \u2066DNS\u2069 معروف",
                        background = palette.softBg,
                        lip = palette.softBorder,
                        textColor = palette.softText,
                        onClick = onTestFamous,
                        modifier = Modifier.weight(1f),
                        height = 40.dp, radius = 12.dp, fontSize = 12f,
                        shadowDepth = 3.dp, pressDepth = 2.dp,
                        enabled = !testingFamous && !scanning,
                        loading = testingFamous
                    )
                }
                if (famousDns.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "روی هرکدام بزن تا آی‌پی‌اش کپی شود؛ «بدون پاسخ» یعنی روی این شبکه جواب نداد.",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    famousDns.forEach { famous ->
                        val result = famous.result
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.softBg)
                                .border(1.dp, palette.softBorder, RoundedCornerShape(12.dp))
                                .clickable { onCopyIp(famous.ip) }
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                ltrText(famous.name),
                                fontSize = 12.sp, fontWeight = FontWeight.Black, color = palette.ink
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    famous.ip,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp, fontWeight = FontWeight.Black, color = palette.ink
                                )
                            }
                            Text(
                                if (result == null) {
                                    "بدون پاسخ"
                                } else {
                                    "${faMs(result.pingMs)} · ${result.quality} ${fa(result.score)}" +
                                        if (result.domainOk) " · ✓ دامنه" else ""
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (result == null) palette.dangerText else palette.successText
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                    }
                }
            }
        }
        }

        PanelCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                if (!scanning) {
                    // نمونه ۷ «دو ستونه»: نوع اسکن یک ستون، تعداد سالم ستون دیگر؛
                    // همان رنگ و دکمه‌های تاکتایل، فقط جمع‌وجورتر.
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(0.85f)) {
                        TactileButton(
                            text = "اسکن سریع",
                            background = if (quickMode) PrimaryBg else palette.softBg,
                            lip = if (quickMode) PrimaryLip else palette.softBorder,
                            textColor = if (quickMode) Color.White else palette.softText,
                            onClick = { onQuickModeChange(true) },
                            modifier = Modifier.fillMaxWidth(),
                            height = 40.dp, radius = 12.dp, fontSize = 12.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TactileButton(
                            text = "اسکن کامل",
                            background = if (!quickMode) PrimaryBg else palette.softBg,
                            lip = if (!quickMode) PrimaryLip else palette.softBorder,
                            textColor = if (!quickMode) Color.White else palette.softText,
                            onClick = { onQuickModeChange(false) },
                            modifier = Modifier.fillMaxWidth(),
                            height = 40.dp, radius = 12.dp, fontSize = 12.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            if (quickMode) "سریع: بخشی از لیست، زودتر تمام می‌شود." else "کامل: همه لیست، دقیق‌تر و کندتر.",
                            fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.muted
                        )
                    }
                    Column(modifier = Modifier.weight(1.15f)) {
                    Text(
                        "چند سالم می‌خوای؟",
                        fontSize = 12.sp, fontWeight = FontWeight.Black, color = palette.ink
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    listOf(0 to "همه", 10 to "۱۰", 25 to "۲۵", 50 to "۵۰", 100 to "۱۰۰").chunked(3).forEach { chipRow ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        chipRow.forEach { (value, title) ->
                            val active = targetHealthy == value
                            TactileButton(
                                text = title,
                                background = if (active) PrimaryBg else palette.softBg,
                                lip = if (active) PrimaryLip else palette.softBorder,
                                textColor = if (active) Color.White else palette.softText,
                                onClick = { onTargetHealthyChange(value) },
                                modifier = Modifier.weight(if (value == 0) 1.25f else 0.75f),
                                height = 36.dp, radius = 999.dp, fontSize = 12f,
                                shadowDepth = 3.dp, pressDepth = 2.dp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    }
                    }
                    }
                    var customTargetText by remember(targetHealthy) {
                        mutableStateOf(
                            if (targetHealthy > 0 && targetHealthy !in listOf(10, 25, 50, 100)) {
                                fa(targetHealthy)
                            } else ""
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customTargetText,
                            onValueChange = { input ->
                                customTargetText = input.filter { ch ->
                                    ch.isDigit() || ch in '۰'..'۹' || ch in '٠'..'٩'
                                }.take(5)
                            },
                            placeholder = { Text("تعداد دلخواه، مثلاً ۳۰") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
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
                        TactileButton(
                            text = "اعمال",
                            background = PrimaryBg,
                            lip = PrimaryLip,
                            onClick = {
                                val value = parseFaInt(customTargetText)
                                if (value != null && value in 1..DnsScanner.MAX_IMPORTED) {
                                    onTargetHealthyChange(value)
                                }
                            },
                            modifier = Modifier.width(62.dp),
                            height = 40.dp, radius = 12.dp, fontSize = 12.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp,
                            enabled = (parseFaInt(customTargetText) ?: 0) in 1..DnsScanner.MAX_IMPORTED
                        )
                    }
                    Text(
                        when {
                            targetHealthy == 0 ->
                                "«همه» یعنی کل لیست تست می‌شود."
                            hasTunnelDomain ->
                                "اسکن عادی با ${fa(targetHealthy)} سالم می‌ایستد؛ مرحله سخت‌گیرانه فقط همان‌ها را تست می‌کند."
                            else ->
                                "اسکن عادی با ${fa(targetHealthy)} سالم می‌ایستد و بقیه لیست تست نمی‌شود."
                        },
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (canResume) {
                        TactileButton(
                            text = "ادامه اسکن از همان‌جا",
                            background = WarningBg,
                            lip = WarningLip,
                            onClick = onResume,
                            modifier = Modifier.fillMaxWidth(),
                            height = 48.dp, radius = 14.dp, fontSize = 14f
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TactileButton(
                            text = "پایان و دیدن نتیجه‌ها",
                            background = PrimaryBg,
                            lip = PrimaryLip,
                            onClick = onFinishScan,
                            modifier = Modifier.fillMaxWidth(),
                            height = 48.dp, radius = 14.dp, fontSize = 14f,
                            strongHaptic = true
                        )
                        Text(
                            "«پایان» همین پیدا‌شده‌ها را نهایی می‌کند و به نتیجه می‌برد؛ ادامه لازم نیست.",
                            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
                if (scanning) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TactileButton(
                            text = when {
                                finishing -> "در حال آماده‌سازی نتیجه‌ها…"
                                else -> "پایان و دیدن نتیجه‌ها"
                            },
                            background = SuccessBg,
                            lip = SuccessLip,
                            onClick = onFinishScan,
                            modifier = Modifier.weight(1.5f),
                            height = 52.dp, radius = 16.dp, fontSize = 14f,
                            loading = finishing,
                            enabled = !finishing,
                            strongHaptic = true
                        )
                        TactileButton(
                            text = "توقف",
                            background = WarningBg,
                            lip = WarningLip,
                            onClick = onToggleScan,
                            modifier = Modifier.weight(1f),
                            height = 52.dp, radius = 16.dp, fontSize = 14f,
                            loading = !finishing
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "«توقف» برای ادامه از همان‌جاست؛ «پایان» بقیه را رد می‌کند و همین پیدا‌شده‌ها را به نتیجه می‌برد.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.muted
                    )
                } else {
                    TactileButton(
                        text = if (lastRecord != null) "بررسی دوباره" else "شروع اسکن",
                        background = SuccessBg,
                        lip = SuccessLip,
                        onClick = onToggleScan,
                        modifier = Modifier.fillMaxWidth(),
                        strongHaptic = true
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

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
                        "پیشرفت ${faPercent(percent)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.ink
                    )
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = palette.successText)) {
                                append(if (targetHealthy > 0) "سالم: ${fa(healthyCount)} از ${fa(targetHealthy)}" else "سالم: ${fa(healthyCount)}")
                            }
                            append(" · بررسی‌شده: ${fa(checked)}")
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.ink
                    )
                }

                if (networkPaused) {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        "شبکه قطع شد؛ اسکن نگه داشته شد و با برگشت همان شبکه از همان‌جا ادامه می‌دهد.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.warningText
                    )
                }
                if (scanning) {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        when {
                            networkPaused -> "منتظر برگشت شبکه… پیدا‌شده‌ها نگه داشته شده‌اند"
                            !hasTunnelDomain -> "دامنه تونل وارد نشده؛ مرحله سخت‌گیرانه رد می‌شود"
                            scanStage == 1 -> "مرحله ۱ از ۲: پیدا کردن ریزالورهای سالم"
                            else -> "مرحله ۲ از ۲: تست سخت‌گیرانه دامنه تونل"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.muted
                    )
                }
                if (networkLabel == "\u2066VPN\u2069 روشن است") {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        "برای نتیجه درست، اول \u2066VPN\u2069 را خاموش کن و بعد اسکن بزن.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.warningText
                    )
                } else if (!scanning) {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        if (hasTunnelDomain) {
                            "دامنه تونل وارد شده؛ مرحله سخت‌گیرانه اجرا می‌شود."
                        } else {
                            "دامنه تونل وارد نشده؛ مرحله سخت‌گیرانه رد می‌شود."
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.muted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(7.dp))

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "${fa(liveResults.size)} تا",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.successText
                    )
                    if (!liveList.follow && liveList.awayFromTop && liveResults.isNotEmpty()) {
                        TactileButton(
                            text = "برگرد بالا ↑",
                            background = palette.softBg,
                            lip = palette.softBorder,
                            textColor = palette.softText,
                            onClick = {
                                liveList.follow = true
                                scope.launch { liveList.listState.scrollToItem(0) }
                            },
                            modifier = Modifier.width(104.dp),
                            height = 44.dp, radius = 12.dp, fontSize = 13f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                    }
                }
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
                Spacer(modifier = Modifier.then(if (compactHeight || !scanning) Modifier.height(8.dp) else Modifier.weight(1f)))
            } else {
                LazyColumn(
                    state = liveList.listState,
                    modifier = if (compactHeight) Modifier.height(200.dp) else Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(liveResults, key = { it.ip }) { result ->
                        ResolverRow(
                            result, compact = true,
                            onClick = { onCopyIp(result.ip) },
                            isFavorite = favorites.any { it.ip == result.ip },
                            onToggleFavorite = onToggleFavorite,
                            onQualityClick = onQualityClick
                        )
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    lastRecord.results.take(3).forEach { result ->
                        ResolverRow(
                            result, compact = true,
                            onClick = { onCopyIp(result.ip) },
                            isFavorite = favorites.any { it.ip == result.ip },
                            onToggleFavorite = onToggleFavorite,
                            onQualityClick = onQualityClick
                        )
                    }
                }
                Spacer(modifier = Modifier.height(7.dp))
            }
            if (customCount > 0) {
                PanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "لیست واردشده خودت فعال است: ${fa(customCount)} ریزالور. از تنظیمات می‌توانی پاکش کنی.",
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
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
                Spacer(modifier = Modifier.height(7.dp))
            }
            if (lastRecord != null && lastRecord.results.isNotEmpty()) {
                TactileButton(
                    text = if (retesting) "در حال تست سریع…" else "تست سریع ۱۰ تای اول قبلی",
                    background = palette.softBg,
                    lip = palette.softBorder,
                    textColor = palette.softText,
                    onClick = onQuickRetestBest,
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp, radius = 12.dp, fontSize = 13f,
                    shadowDepth = 3.dp, pressDepth = 2.dp,
                    enabled = !retesting,
                    loading = retesting
                )
                Spacer(modifier = Modifier.height(7.dp))
            }
            Spacer(modifier = Modifier.then(if (compactHeight || !scanning) Modifier.height(8.dp) else Modifier.weight(1f)))
        }
    }
}

@Composable
private fun ResultsScreen(
    results: List<ResolverResult>,
    scanning: Boolean,
    scanStage: Int,
    finishing: Boolean,
    canResume: Boolean,
    onFinishScan: () -> Unit,
    hijackedCount: Int,
    viewingTitle: String?,
    onBackToHistory: () -> Unit,
    onCopyIps: (List<String>, String) -> Unit,
    onExportTxt: (List<String>) -> Unit,
    onShareText: (List<String>) -> Unit,
    favorites: List<ResolverResult>,
    onToggleFavorite: (ResolverResult) -> Unit,
    retesting: Boolean,
    onQuickRetest: () -> Unit,
    hasDomainResults: Boolean,
    onQualityClick: (ResolverResult) -> Unit,
    onShareReport: () -> Unit,
    onCopySmsCode: (List<String>) -> Unit,
    onShareSmsCode: (List<String>) -> Unit
) {
    val palette = LocalPalette.current
    var pingLimit by rememberSaveable { mutableIntStateOf(0) }
    var customPingText by rememberSaveable { mutableStateOf("") }
    var qualityFilter by rememberSaveable { mutableStateOf("همه") }
    var sortByPing by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var domainOnly by rememberSaveable { mutableStateOf(false) }
    // تریگرها: پیش‌فرض بسته تا لیست همون اول دیده بشه و صفحه شلوغ نباشه.
    var filtersOpen by remember { mutableStateOf(false) }
    var toolsOpen by remember { mutableStateOf(false) }
    val activeFilters = listOf(
        pingLimit != 0, qualityFilter != "همه", sortByPing,
        search.isNotBlank(), favoritesOnly, domainOnly
    ).count { it }
    val baseResults = if (favoritesOnly) favorites else results
    val filtered = baseResults
        .filter { !domainOnly || it.domainOk }
        .filter { pingLimit == 0 || it.pingMs <= pingLimit }
        .filter { qualityFilter == "همه" || it.quality == qualityFilter }
        .filter { search.isBlank() || it.ip.contains(search.trim().map { ch -> when (ch) { in '۰'..'۹' -> '0' + (ch - '۰'); in '٠'..'٩' -> '0' + (ch - '٠'); else -> ch } }.joinToString("")) }
        .sortedWith(
            if (sortByPing) {
                compareBy<ResolverResult> { it.pingMs }.thenByDescending { it.score }
            } else {
                compareByDescending<ResolverResult> { it.domainOk }
                    .thenByDescending { it.domainProbesPassed }
                    .thenByDescending { it.strictPassed }
                    .thenByDescending { it.score }
                    .thenBy { it.lossPercent.takeIf { loss -> loss >= 0 } ?: Int.MAX_VALUE }
                    .thenBy { it.jitterMs.takeIf { jitter -> jitter >= 0 } ?: Long.MAX_VALUE }
                    .thenBy { if (it.domainPingMs >= 0) it.domainPingMs else it.pingMs }
            }
        )
    val confirmedResults = filtered.filter { it.domainOk }
    val bestPool = if (confirmedResults.isNotEmpty()) confirmedResults else filtered
    val strictSkipped = filtered.any { it.strictSkipped }
    val domainTestedNoneConfirmed = filtered.any { it.domainProbesTotal > 0 } && confirmedResults.isEmpty()
    val resultsList = rememberFollowTop(
        active = scanning,
        topKey = filtered.firstOrNull()?.ip,
        count = filtered.size
    )
    val scope = rememberCoroutineScope()
    val compactHeight = LocalCompactHeight.current
    val resultsTips = listOf(
        "روی هر ریزالور بزن تا آی‌پی‌اش کپی شود؛ ستاره کنارش آن را علاقه‌مندی می‌کند.",
        "روی برچسب کیفیت بزن تا ببینی امتیازش از کجا آمده؛ «پاسخ‌دهنده» یعنی دامنه وارد نشده و مرحله سخت‌گیرانه رد شده است.",
        "دکمه سبز «کپی ۱۰ بهترین» را با همان فیلترهای فعال کپی می‌کند.",
        "آیکون لغزنده فیلترهاست (پینگ، کیفیت، علاقه‌مندی و جست‌وجو)؛ آیکون اشتراک گزینه‌هاست (کپی همه، خروجی \u2066txt\u2069، اشتراک، گزارش مرتب و تست سریع).",
        "اگر اینترنت ملی است و فقط پیامک کار می‌کند، از گزینه‌ها «کد پیامکی ۱۰ بهترین» را بفرست؛ گیرنده همان کد را در تنظیمات ← لیست ریزالورها ← وارد کردن می‌چسباند.",
        "بهترین‌ها را در \u2066SlipNet\u2069 یا \u2066WhiteDNS\u2069 بگذار و همان‌جا تست نهایی را بگیر.",
        "اگر کانفیگ داری، کل کانفیگ را در تنظیمات ← دامنه تونل بچسبان تا برنامه خودش دامنه را دربیاورد؛ اسکن با همان دامنه و پرسش‌های شبیه همه تونل‌ها (DNSTT، NetMod، Unbar و بقیه) تست می‌شود و ریزالورهایی نشان «برای دامنه‌ات تأیید شد» می‌گیرند که مسیر رسیدن به دامنه‌ات از آن‌ها سالم باشد؛ دست‌دادن کامل با خود برنامه تونل است. اگر دامنه وارد نشده باشد، مرحله سخت‌گیرانه رد می‌شود و نتیجه‌ها فقط پاسخ‌دهنده‌اند."
    )
    // عوض‌کردن فیلتر یا جست‌وجو یعنی شروع از اول لیست.
    LaunchedEffect(pingLimit, qualityFilter, sortByPing, search, favoritesOnly, domainOnly) {
        if (filtered.isNotEmpty()) resultsList.listState.scrollToItem(0)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (compactHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    viewingTitle ?: "بهترین ریزالورها",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = palette.ink
                )
                if (baseResults.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(2.dp))
                    GuideIconButton("نتیجه", resultsTips)
                }
            }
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
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${fa(filtered.size)} ریزالور سالم · روی هرکدام بزن تا آی‌پی‌اش کپی شود." +
                    if (hijackedCount > 0) " ${fa(hijackedCount)} ریزالور با جواب جعلی حذف شد." else "",
                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted,
                maxLines = if (compactHeight) 1 else 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (scanning && !resultsList.follow && resultsList.awayFromTop && filtered.isNotEmpty()) {
                TactileButton(
                    text = "برگرد بالا ↑",
                    background = palette.softBg,
                    lip = palette.softBorder,
                    textColor = palette.softText,
                    onClick = {
                        resultsList.follow = true
                        scope.launch { resultsList.listState.scrollToItem(0) }
                    },
                    modifier = Modifier.width(104.dp),
                    height = 44.dp, radius = 12.dp, fontSize = 13f,
                    shadowDepth = 3.dp, pressDepth = 2.dp
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (strictSkipped || domainTestedNoneConfirmed) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                if (strictSkipped) {
                    "دامنه تونل وارد نشده؛ مرحله سخت‌گیرانه رد شد. این‌ها فقط پاسخ‌دهنده‌اند."
                } else {
                    "مرحله سخت‌گیرانه اجرا شد، ولی هیچ ریزالوری برای دامنه‌ات تأیید نشد."
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.warningText
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // دکمه سبز اصلی و دو تریگر مربعی فقط‌آیکون کنارش؛ باز شدن یکی،
        // دیگری را می‌بندد تا صفحه شلوغ نشود.
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top
        ) {
            TactileButton(
                text = "کپی ${fa(minOf(10, bestPool.size))} بهترین",
                soundKind = KeySound.COPY,
                background = SuccessBg,
                lip = SuccessLip,
                onClick = {
                    val best = bestPool.take(10)
                    onCopyIps(
                        best.map { it.ip },
                        when {
                            confirmedResults.isNotEmpty() -> "${fa(best.size)} ریزالور تأییدشده برای دامنه‌ات کپی شد"
                            strictSkipped -> "${fa(best.size)} پاسخ‌دهنده کپی شد؛ دامنه وارد نشده و مرحله سخت‌گیرانه رد شده"
                            domainTestedNoneConfirmed -> "${fa(best.size)} ریزالور کپی شد؛ هیچ‌کدام برای دامنه‌ات تأیید نشده‌اند"
                            else -> "${fa(best.size)} بهترین ریزالور کپی شد؛ در برنامه تونل بگذارشان"
                        }
                    )
                },
                modifier = Modifier.weight(1f),
                enabled = filtered.isNotEmpty(),
                strongHaptic = true
            )
            IconTriggerButton(
                description = "فیلترها" +
                    if (activeFilters > 0) "، ${fa(activeFilters)} فیلتر فعال" else "",
                background = PrimaryBg,
                lip = PrimaryLip,
                iconColor = Color.White,
                open = filtersOpen,
                badgeCount = activeFilters,
                onClick = {
                    filtersOpen = !filtersOpen
                    if (filtersOpen) toolsOpen = false
                },
                enabled = results.isNotEmpty() || favorites.isNotEmpty()
            ) { color -> FilterSlidersIcon(color) }
            IconTriggerButton(
                description = "گزینه‌ها",
                soundRateOffset = 0.07f,
                background = if (toolsOpen) Gold else NavyDeep,
                lip = WarningLip,
                iconColor = if (toolsOpen) NavyDeep else Gold,
                open = toolsOpen,
                onClick = {
                    toolsOpen = !toolsOpen
                    if (toolsOpen) filtersOpen = false
                },
                enabled = results.isNotEmpty() || favorites.isNotEmpty()
            ) { color -> OptionsShareIcon(color) }
        }

        if (scanning || canResume) {
            Spacer(modifier = Modifier.height(8.dp))
            TactileButton(
                text = when {
                    finishing -> "در حال آماده‌سازی نتیجه‌ها…"
                    else -> "همین‌ها کافی است؛ پایان و دیدن نتیجه‌ها"
                },
                background = PrimaryBg,
                lip = PrimaryLip,
                onClick = onFinishScan,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp, radius = 14.dp, fontSize = 14f,
                loading = finishing,
                enabled = !finishing,
                strongHaptic = true
            )
        }

        AnimatedVisibility(visible = filtersOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .background(palette.card, RoundedCornerShape(16.dp))
                    .border(1.dp, palette.softBorder, RoundedCornerShape(16.dp))
                    .padding(10.dp)
                    .heightIn(max = if (compactHeight) 190.dp else 340.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // مرتب‌سازی خط جدا، قبل از کیفیت‌ها
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "مرتب‌سازی:",
                        fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Gold
                    )
                    TactileButton(
                        text = "امتیاز",
                        background = if (!sortByPing) Gold else palette.softBg,
                        lip = if (!sortByPing) WarningLip else palette.softBorder,
                        textColor = if (!sortByPing) NavyDeep else palette.softText,
                        onClick = { sortByPing = false },
                        modifier = Modifier.width(64.dp),
                        height = 38.dp, radius = 999.dp, fontSize = 12.5f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                    TactileButton(
                        text = "پینگ",
                        background = if (sortByPing) Gold else palette.softBg,
                        lip = if (sortByPing) WarningLip else palette.softBorder,
                        textColor = if (sortByPing) NavyDeep else palette.softText,
                        onClick = { sortByPing = true },
                        modifier = Modifier.width(56.dp),
                        height = 38.dp, radius = 999.dp, fontSize = 12.5f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                // پینگ‌های آماده شبکه‌ای ولی چیپ‌ها اندازه متن
                listOf(
                    listOf(0 to "همه پینگ‌ها", 100 to "زیر ۱۰۰"),
                    listOf(300 to "زیر ۳۰۰", 500 to "زیر ۵۰۰")
                ).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEach { (limit, title) ->
                            val active = pingLimit == limit
                            TactileButton(
                                text = title,
                                background = if (active) PrimaryBg else palette.softBg,
                                lip = if (active) PrimaryLip else palette.softBorder,
                                textColor = if (active) Color.White else palette.softText,
                                onClick = { pingLimit = limit; customPingText = "" },
                                modifier = Modifier.width(if (limit == 0) 92.dp else 70.dp),
                                height = 38.dp, radius = 999.dp, fontSize = 12.5f,
                                shadowDepth = 3.dp, pressDepth = 2.dp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customPingText,
                        onValueChange = { input ->
                            customPingText = input.filter { ch ->
                                ch.isDigit() || ch in '۰'..'۹' || ch in '٠'..'٩'
                            }.take(5)
                        },
                        placeholder = { Text("حداکثر پینگ دلخواه (مثلاً ۱۵۰)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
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
                    TactileButton(
                        text = "اعمال",
                        background = PrimaryBg,
                        lip = PrimaryLip,
                        onClick = {
                            val value = parseFaInt(customPingText)
                            if (value != null && value in 1..10000) pingLimit = value
                        },
                        modifier = Modifier.width(62.dp),
                        height = 40.dp, radius = 12.dp, fontSize = 12.5f,
                        shadowDepth = 3.dp, pressDepth = 2.dp,
                        enabled = (parseFaInt(customPingText) ?: 0) in 1..10000
                    )
                    if (pingLimit != 0 && pingLimit !in listOf(100, 300, 500)) {
                        TactileButton(
                            text = "پاک",
                            background = palette.softBg,
                            lip = palette.softBorder,
                            textColor = palette.dangerText,
                            onClick = { pingLimit = 0; customPingText = "" },
                            modifier = Modifier.width(52.dp),
                            height = 40.dp, radius = 12.dp, fontSize = 12.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                    }
                }
                if (pingLimit != 0 && pingLimit !in listOf(100, 300, 500)) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "فیلتر فعال: فقط پینگ زیر ${fa(pingLimit)} میلی‌ثانیه",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("همه" to 52.dp, "عالی" to 52.dp, "خوب" to 52.dp, "متوسط" to 66.dp, "پاسخ‌دهنده" to 92.dp)
                        .forEach { (quality, chipWidth) ->
                            val active = qualityFilter == quality
                            TactileButton(
                                text = quality,
                                background = if (active) PrimaryBg else palette.softBg,
                                lip = if (active) PrimaryLip else palette.softBorder,
                                textColor = if (active) Color.White else palette.softText,
                                onClick = { qualityFilter = quality },
                                modifier = Modifier.width(chipWidth),
                                height = 38.dp, radius = 999.dp, fontSize = 12.5f,
                                shadowDepth = 3.dp, pressDepth = 2.dp
                            )
                        }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TactileButton(
                        text = "★ علاقه‌مندی‌ها (${fa(favorites.size)})",
                        background = if (favoritesOnly) PrimaryBg else palette.softBg,
                        lip = if (favoritesOnly) PrimaryLip else palette.softBorder,
                        textColor = if (favoritesOnly) Color.White else palette.softText,
                        onClick = { favoritesOnly = !favoritesOnly },
                        modifier = Modifier.width(132.dp),
                        height = 38.dp, radius = 999.dp, fontSize = 12.5f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                    if (hasDomainResults || domainOnly) {
                        TactileButton(
                            text = "فقط تأییدشده برای دامنه‌ام",
                            background = if (domainOnly) PrimaryBg else palette.softBg,
                            lip = if (domainOnly) PrimaryLip else palette.softBorder,
                            textColor = if (domainOnly) Color.White else palette.softText,
                            onClick = { domainOnly = !domainOnly },
                            modifier = Modifier.width(154.dp),
                            height = 38.dp, radius = 999.dp, fontSize = 12.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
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
                if (activeFilters > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TactileButton(
                        text = "پاک کردن همه فیلترها",
                        background = palette.softBg,
                        lip = palette.softBorder,
                        textColor = palette.dangerText,
                        onClick = {
                            pingLimit = 0
                            customPingText = ""
                            qualityFilter = "همه"
                            sortByPing = false
                            search = ""
                            favoritesOnly = false
                            domainOnly = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = 40.dp, radius = 12.dp, fontSize = 12.5f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                }
            }
        }

        AnimatedVisibility(visible = toolsOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = if (compactHeight) 180.dp else 320.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 7.dp)
            ) {
                TactileButton(
                    text = "بهترین انتخاب برای من (۱ تا)",
                    soundKind = KeySound.COPY,
                    background = PrimaryBg,
                    lip = PrimaryLip,
                    onClick = {
                        val best = bestPool.firstOrNull()
                        if (best != null) {
                            onCopyIps(
                                listOf(best.ip),
                                "بهترین ریزالور کپی شد: ${ltrText(best.ip)}"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp, radius = 12.dp, fontSize = 13f,
                    shadowDepth = 3.dp, pressDepth = 2.dp,
                    enabled = filtered.isNotEmpty()
                )
                Spacer(modifier = Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactileButton(
                        text = "کپی همه (${fa(filtered.size)})",
                    soundKind = KeySound.COPY,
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
                        text = "خروجی \u2066txt\u2069",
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
                Spacer(modifier = Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactileButton(
                        text = if (retesting) "در حال تست…" else "تست سریع ۱۰ تای اول",
                        background = palette.softBg,
                        lip = palette.softBorder,
                        textColor = palette.softText,
                        onClick = onQuickRetest,
                        modifier = Modifier.weight(1f),
                        height = 44.dp, radius = 12.dp, fontSize = 13f,
                        shadowDepth = 3.dp, pressDepth = 2.dp,
                        enabled = results.isNotEmpty() && !retesting,
                        loading = retesting
                    )
                    TactileButton(
                        text = "اشتراک گزارش",
                        background = palette.softBg,
                        lip = palette.softBorder,
                        textColor = palette.softText,
                        onClick = onShareReport,
                        modifier = Modifier.weight(1f),
                        height = 44.dp, radius = 12.dp, fontSize = 13f,
                        shadowDepth = 3.dp, pressDepth = 2.dp,
                        enabled = results.isNotEmpty()
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactileButton(
                        text = "کپی کد پیامکی ${fa(minOf(10, bestPool.size))} بهترین",
                        soundKind = KeySound.COPY,
                        background = palette.softBg,
                        lip = palette.softBorder,
                        textColor = palette.softText,
                        onClick = { onCopySmsCode(bestPool.take(10).map { it.ip }) },
                        modifier = Modifier.weight(1f),
                        height = 44.dp, radius = 12.dp, fontSize = 12f,
                        shadowDepth = 3.dp, pressDepth = 2.dp,
                        enabled = filtered.isNotEmpty()
                    )
                    TactileButton(
                        text = "اشتراک کد پیامکی",
                        background = palette.softBg,
                        lip = palette.softBorder,
                        textColor = palette.softText,
                        onClick = { onShareSmsCode(bestPool.take(10).map { it.ip }) },
                        modifier = Modifier.weight(1f),
                        height = 44.dp, radius = 12.dp, fontSize = 12f,
                        shadowDepth = 3.dp, pressDepth = 2.dp,
                        enabled = filtered.isNotEmpty()
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    "برای نت ملی: کد کوتاه را با پیامک بفرست؛ گیرنده در «لیست ریزالورها ← وارد کردن» می‌چسباندش.",
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))

        if (baseResults.isEmpty()) {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (favoritesOnly) {
                        "هنوز علاقه‌مندی نداری؛ روی ستاره کنار هر ریزالور بزن تا اینجا بیاید."
                    } else if (scanning) {
                        "در حال بررسی… ریزالورهای سالم همین‌جا ظاهر می‌شوند."
                    } else {
                        "هنوز اسکنی انجام نشده. از صفحه اسکن شروع کن."
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.muted
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            TipsCard(resultsTips)
            Spacer(modifier = Modifier.then(if (compactHeight) Modifier.height(8.dp) else Modifier.weight(1f)))
        } else if (filtered.isEmpty()) {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "با این فیلتر چیزی پیدا نشد؛ از «فیلترها» کمترش کن یا پاکشان کن.",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.muted
                )
            }
            Spacer(modifier = Modifier.then(if (compactHeight) Modifier.height(8.dp) else Modifier.weight(1f)))
        } else {
            LazyColumn(
                state = resultsList.listState,
                modifier = if (compactHeight) Modifier.height(220.dp) else Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.ip }) { result ->
                    ResolverRow(
                        result,
                        onClick = {
                            onCopyIps(listOf(result.ip), "کپی شد: ${ltrText(result.ip)}")
                        },
                        isFavorite = favorites.any { it.ip == result.ip },
                        onToggleFavorite = onToggleFavorite,
                        onQualityClick = onQualityClick,
                        showDomainBadge = hasDomainResults
                    )
                }
            }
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
    val compactHeight = LocalCompactHeight.current
    val historyHaptic = rememberButtonHaptic()
    var confirmClear by remember { mutableStateOf(false) }
    val historyListState = rememberLazyListState()
    val historyTips = listOf(
        "روی هر اسکن بزن تا نتیجه‌اش را ببینی و از همان‌جا کپی کنی.",
        "هر اسکن با شبکه خودش ذخیره می‌شود و با اسکن قبلی همان شبکه مقایسه می‌شود.",
        "«اسکن دوباره همین‌ها» فقط سالم‌های همان اسکن ذخیره‌شده را دوباره تست می‌کند.",
        "آخرین ۳۰ اسکن نگه داشته می‌شود و با بستن برنامه هم می‌ماند؛ حذف تکی و پاک کردن همه هم همین‌جاست."
    )
    // اسکن تازه که به اول تاریخچه آمد، لیست هم از اول نشان داده شود.
    LaunchedEffect(history.firstOrNull()?.id) {
        if (history.isNotEmpty()) historyListState.scrollToItem(0)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (compactHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("اسکن‌های قبلی", fontSize = 15.sp, fontWeight = FontWeight.Black, color = palette.ink)
                if (history.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(2.dp))
                    GuideIconButton("تاریخچه", historyTips)
                }
            }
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
            Spacer(modifier = Modifier.height(7.dp))
            TipsCard(historyTips)
            Spacer(modifier = Modifier.then(if (compactHeight) Modifier.height(8.dp) else Modifier.weight(1f)))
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
                state = historyListState,
                modifier = if (compactHeight) Modifier.height(220.dp) else Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    .clickable {
                                        historyHaptic(false)
                                        onOpen(record)
                                    },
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
                                            "بهترین سرعت جواب ${faMs(record.results.minOf { it.pingMs })}",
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
                                    "${fa(record.hijackedCount)} ریزالور با جواب جعلی حذف شده بود.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.warningText
                                )
                            }
                            if (record.partial) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    "پایان زودهنگام؛ فقط پیدا‌شده‌های تا همان لحظه.",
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
    onThemeModeChange: (Int) -> Unit,
    onUpdateListOnline: () -> Unit,
    updatingList: Boolean,
    listUpdatedAt: Long,
    onImportFile: () -> Unit,
    onOpenGuide: () -> Unit,
    bigUi: Boolean,
    onBigUiChange: (Boolean) -> Unit,
    hapticEnabled: Boolean,
    onHapticChange: (Boolean) -> Unit,
    soundEnabled: Boolean,
    onSoundChange: (Boolean) -> Unit,
    onBackupExport: () -> Unit,
    onBackupImport: () -> Unit,
    offlinePacks: List<DnsScanner.ResolverPack>,
    sourceLabel: String,
    onUseSource: (List<String>, String, Boolean) -> Unit,
    lastScanIps: List<String>,
    favoriteIps: List<String>,
    onExportCurrentList: () -> Unit,
    onShareCurrentList: () -> Unit,
    onCopySmsCurrentList: () -> Unit,
    onShareSmsCurrentList: () -> Unit
) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    // فقط یک بخش تنظیمات هم‌زمان باز است؛ انتخابش با چرخش صفحه هم می‌ماند.
    var openSection by rememberSaveable { mutableStateOf("") }
    val settingsTips = listOf(
        "ظاهر برنامه را خودکار، روشن یا تیره کن؛ «فونت و دکمه بزرگ» خواندن و زدن را راحت‌تر می‌کند.",
        "دامنه تونل اختیاری است و بیشتر کاربرها ندارند؛ خالی بماند مرحله سخت‌گیرانه رد می‌شود و فقط پاسخ‌دهنده‌ها می‌آیند. اگر کانفیگ داری، کل کانفیگ هر تونل \u2066DNS\u2069 را در بخش دامنه بچسبان؛ \u2066Soar\u2069، \u2066Unbar\u2069، \u2066DNSTT\u2069، \u2066Slipstream\u2069، \u2066MasterDNS\u2069، \u2066CottenDNS\u2069 و بقیه؛ برنامه خودش دامنه را درمی‌آورد و فقط همان را نگه می‌دارد.",
        "اگر اینترنت قطع یا ملی است، از «لیست ریزالورها ← آماده آفلاین» استفاده کن؛ همه رنج‌ها داخل برنامه‌اند و می‌توانی فقط یک بسته را اسکن کنی یا با لیست فعلی ترکیبش کنی. آخرین اسکن و علاقه‌مندی‌ها هم منبع آماده‌اند.",
        "در «لیست ریزالورها ← وارد کردن» وقتی اینترنت هست به‌روز کن یا لیست خودت را با چسباندن، رنج آی‌پی، فایل \u2066txt/csv/json\u2069 یا نشانی \u2066https\u2069 وارد کن؛ کد پیامکی \u2066DH1\u2069 را هم همان‌جا بچسبان. خروجی و اشتراک لیست فعلی آفلاین هم کار می‌کند و «پاک کردن لیست من» تو را به همه رنج‌ها برمی‌گرداند.",
        "از تاریخچه و علاقه‌مندی‌ها پشتیبان بگیر تا با عوض کردن گوشی برشان گردانی؛ «راهنمای شروع» هم آموزش اولین اجرا را دوباره نشان می‌دهد."
    )
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("تنظیمات", fontSize = 15.sp, fontWeight = FontWeight.Black, color = palette.ink)
            Spacer(modifier = Modifier.width(2.dp))
            GuideIconButton("تنظیمات", settingsTips)
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            "هر بخش را بزن تا باز شود؛ بقیه خودشان بسته می‌شوند.",
            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.muted
        )
        Spacer(modifier = Modifier.height(8.dp))

        TriggerSection(
            title = "ظاهر، صدا و لرزش",
            subtitle = when (themeMode) {
                1 -> "روشن"
                2 -> "تیره"
                else -> "خودکار"
            } + " · صدا " + if (soundEnabled) "روشن" else "خاموش",
            icon = "appearance",
            open = openSection == "appearance",
            onOpenChange = { openSection = if (it) "appearance" else "" }
        ) {
        PanelCard(modifier = Modifier.fillMaxWidth()) {
            Column {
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
                Spacer(modifier = Modifier.height(8.dp))
                TactileButton(
                        text = if (bigUi) "فونت و دکمه بزرگ: روشن" else "فونت و دکمه بزرگ: خاموش",
                        background = if (bigUi) PrimaryBg else palette.softBg,
                        lip = if (bigUi) PrimaryLip else palette.softBorder,
                        textColor = if (bigUi) Color.White else palette.softText,
                        onClick = { onBigUiChange(!bigUi) },
                        modifier = Modifier.fillMaxWidth(),
                        height = 44.dp, radius = 12.dp, fontSize = 13f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                Spacer(modifier = Modifier.height(6.dp))
                val rawHaptic = LocalHapticFeedback.current
                TactileButton(
                    text = if (hapticEnabled) "لرزش دکمه‌ها: روشن" else "لرزش دکمه‌ها: خاموش",
                    background = if (hapticEnabled) PrimaryBg else palette.softBg,
                    lip = if (hapticEnabled) PrimaryLip else palette.softBorder,
                    textColor = if (hapticEnabled) Color.White else palette.softText,
                    onClick = {
                        // روشن که شد یک لرزش نمونه بدهد تا حسش معلوم شود.
                        if (!hapticEnabled) {
                            rawHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onHapticChange(!hapticEnabled)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp, radius = 12.dp, fontSize = 13f,
                    shadowDepth = 3.dp, pressDepth = 2.dp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Spacer(modifier = Modifier.height(6.dp))
                TactileButton(
                    text = if (soundEnabled) "صدای دکمه‌ها: روشن" else "صدای دکمه‌ها: خاموش",
                    background = if (soundEnabled) PrimaryBg else palette.softBg,
                    lip = if (soundEnabled) PrimaryLip else palette.softBorder,
                    textColor = if (soundEnabled) Color.White else palette.softText,
                    onClick = {
                        // روشن که شد یک صدای نمونه پخش شود تا معلوم باشد.
                        if (!soundEnabled) {
                            ButtonSound.preload(context)
                            ButtonSound.play(context)
                        }
                        onSoundChange(!soundEnabled)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp, radius = 12.dp, fontSize = 13f,
                    shadowDepth = 3.dp, pressDepth = 2.dp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "لرزش و صدای نرم کلید مکانیکی موقع زدن دکمه‌هاست؛ در حالت بی‌صدای گوشی صدا پخش نمی‌شود.",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TactileButton(
                        text = "اعلان‌های برنامه",
                        background = palette.softBg, lip = palette.softBorder, textColor = palette.softText,
                        onClick = {
                            try {
                                context.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                                })
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier.weight(1f), height = 44.dp, radius = 12.dp, fontSize = 12f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                    TactileButton(
                        text = "باتری بدون محدودیت",
                        background = palette.softBg, lip = palette.softBorder, textColor = palette.softText,
                        onClick = {
                            try { context.startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } catch (_: Exception) {}
                        },
                        modifier = Modifier.weight(1f), height = 44.dp, radius = 12.dp, fontSize = 12f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "اگر گوشی اسکن پس‌زمینه را می‌کشد، اعلان را روشن کن و در تنظیمات باتری برای \u2066DNS Hunter\u2069 حالت بدون محدودیت را انتخاب کن.",
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                )
            }
        }
        }

        Spacer(modifier = Modifier.height(8.dp))

        TriggerSection(
            title = "دامنه تونل (اختیاری)",
            subtitle = if (tunnelDomain.isBlank()) "وارد نشده؛ مرحله سخت‌گیرانه رد می‌شود" else "دامنه تنظیم شده؛ مرحله سخت‌گیرانه اجرا می‌شود",
            icon = "domain",
            open = openSection == "domain",
            onOpenChange = { openSection = if (it) "domain" else "" }
        ) {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                Text(
                    "بیشتر کاربرها دامنه تونل ندارند؛ اگر نداری همین‌جا خالی بماند. بدون دامنه فقط پاسخ‌دهنده‌ها پیدا می‌شوند و مرحله سخت‌گیرانه رد می‌شود.",
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.muted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "لازم نیست دامنه را خودت پیدا کنی: کل کانفیگ هر تونل \u2066DNS\u2069 را همین‌جا بچسبان؛ \u2066Soar\u2069، \u2066Unbar\u2069، \u2066DNSTT\u2069، \u2066VayDNS\u2069، \u2066NoizDNS\u2069، \u2066Slipstream\u2069، \u2066MasterDNS\u2069، \u2066StormDNS\u2069، \u2066CottenDNS\u2069 و بقیه، با هر فرمتی که باشد؛ برنامه خودش دامنه تونل را درمی‌آورد و فقط دامنه را نگه می‌دارد، نه کل کانفیگ و کلیدش را. بعد مرحله سخت‌گیرانه با همان دامنه اجرا می‌شود. دامنه‌های عمومی مثل \u2066google.com\u2069 فایده‌ای ندارند.",
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.muted
                )
                Spacer(modifier = Modifier.height(8.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = tunnelDomain,
                        onValueChange = onDomainChange,
                        placeholder = { Text("t.example.com  یا  کل کانفیگ تونل DNS") },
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
                    text = "چسباندن دامنه یا کانفیگ",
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
                if (tunnelDomain.isNotBlank() && !DnsScanner.isValidDomain(tunnelDomain)) {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text("این دامنه درست نیست و در اسکن حساب نمی‌شود؛ دامنه را مثل t.example.com یا کل کانفیگ تونل DNS را بچسبان، یا خالی‌اش کن.", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.dangerText)
                }
                if (DnsScanner.isPublicDomain(tunnelDomain)) {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        "این دامنه عمومی است و برای تست تونل فایده‌ای ندارد؛ در اسکن حساب نمی‌شود. اگر دامنه کانفیگ نداری، خالی‌اش کن.",
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.dangerText
                    )
                }
                if (tunnelDomain.isNotBlank()) {
                    Spacer(modifier = Modifier.height(7.dp))
                    TactileButton(
                        text = "پاک کردن دامنه",
                        background = palette.softBg,
                        lip = palette.softBorder,
                        textColor = palette.dangerText,
                        onClick = { onDomainChange("") },
                        modifier = Modifier.fillMaxWidth(),
                        height = 44.dp, radius = 12.dp, fontSize = 13f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        TriggerSection(
            title = "لیست ریزالورها",
            subtitle = "${fa(resolverCount)} ریزالور · $sourceLabel",
            icon = "list",
            open = openSection == "list",
            onOpenChange = { openSection = if (it) "list" else "" }
        ) {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        "ساده است: ۱) انتخاب کن  ۲) استفاده کن  ۳) اسکن بزن",
                        fontSize = 13.sp, fontWeight = FontWeight.Black, color = palette.ink
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "الان این لیست فعال است: $sourceLabel · ${fa(resolverCount)} ریزالور. برای بیشتر کاربرها بسته پیشنهادی کافی است و بدون اینترنت هم کار می‌کند.",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val recommendedPack = offlinePacks.firstOrNull { it.id == "light" } ?: offlinePacks.firstOrNull()
                    if (recommendedPack != null) {
                        TactileButton(
                            text = "استفاده از بسته پیشنهادی · ${fa(recommendedPack.ips.size)} ریزالور",
                            background = SuccessBg,
                            lip = SuccessLip,
                            onClick = { onUseSource(recommendedPack.ips, recommendedPack.title, false) },
                            modifier = Modifier.fillMaxWidth(),
                            height = 48.dp, radius = 13.dp, fontSize = 13.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            "بعدش فقط برو صفحه اسکن و دکمه شروع را بزن.",
                            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TriggerSection(
                        title = "آماده آفلاین",
                        subtitle = "همه رنج‌ها داخل برنامه؛ بدون اینترنت",
                        icon = "offline"
                    ) {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                var selectedPackId by rememberSaveable { mutableStateOf("light") }
                val selectedPack = offlinePacks.firstOrNull { it.id == selectedPackId }
                Column {
                    Text(
                        "بدون دانلود، حتی با اینترنت ملی یا قطع. منبع فعلی: $sourceLabel · ${fa(resolverCount)} ریزالور",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    // بسته‌ها دو‌ستونه و جمع‌وجور؛ اسم و تعداد هر بسته واضح زیر هم.
                    offlinePacks.chunked(2).forEach { rowPacks ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowPacks.forEach { pack ->
                                val active = pack.id == selectedPackId
                                val packTitle = if (pack.id == "light") {
                                    "بسته سبک ⭐ پیشنهادی"
                                } else if (pack.id.startsWith("net-")) {
                                    "رنج \u2066${pack.title.removePrefix("رنج ")}\u2069"
                                } else pack.title
                                TactileButton(
                                    text = "$packTitle\n${fa(pack.ips.size)} ریزالور",
                                    background = if (active) Gold else palette.softBg,
                                    lip = if (active) WarningLip else palette.softBorder,
                                    textColor = if (active) NavyDeep else palette.softText,
                                    onClick = { selectedPackId = pack.id },
                                    modifier = Modifier.weight(1f),
                                    height = 48.dp, radius = 13.dp, fontSize = 12f,
                                    shadowDepth = 3.dp, pressDepth = 2.dp
                                )
                            }
                            if (rowPacks.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    if (selectedPack != null) {
                        Text(
                            "${selectedPack.detail} — ${fa(selectedPack.ips.size)} ریزالور اسکن می‌شود." +
                                if (selectedPack.ips.size > 10000) " این بسته بزرگ است و اسکنش طولانی می‌شود؛ «پایان و دیدن نتیجه‌ها» وسط اسکن دم دست است." else "",
                            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TactileButton(
                                text = "فقط همین بسته",
                                background = SuccessBg,
                                lip = SuccessLip,
                                onClick = { onUseSource(selectedPack.ips, selectedPack.title, false) },
                                modifier = Modifier.weight(1f),
                                height = 40.dp, radius = 12.dp, fontSize = 12.5f,
                                shadowDepth = 3.dp, pressDepth = 2.dp
                            )
                            TactileButton(
                                text = "ترکیب با فعلی",
                                background = palette.softBg,
                                lip = palette.softBorder,
                                textColor = palette.softText,
                                onClick = { onUseSource(selectedPack.ips, selectedPack.title, true) },
                                modifier = Modifier.weight(1f),
                                height = 40.dp, radius = 12.dp, fontSize = 12.5f,
                                shadowDepth = 3.dp, pressDepth = 2.dp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(7.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TactileButton(
                            text = "از آخرین اسکن · ${fa(lastScanIps.size)}",
                            background = palette.softBg,
                            lip = palette.softBorder,
                            textColor = palette.softText,
                            onClick = { onUseSource(lastScanIps, "آخرین اسکن", false) },
                            modifier = Modifier.weight(1f),
                            height = 40.dp, radius = 12.dp, fontSize = 11.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp,
                            enabled = lastScanIps.isNotEmpty()
                        )
                        TactileButton(
                            text = "از علاقه‌مندی‌ها · ${fa(favoriteIps.size)}",
                            background = palette.softBg,
                            lip = palette.softBorder,
                            textColor = palette.softText,
                            onClick = { onUseSource(favoriteIps, "علاقه‌مندی‌ها", false) },
                            modifier = Modifier.weight(1f),
                            height = 40.dp, radius = 12.dp, fontSize = 11.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp,
                            enabled = favoriteIps.isNotEmpty()
                        )
                    }
                }
            }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TriggerSection(
                        title = "وارد کردن",
                        subtitle = if (customCount > 0) "لیست خودت فعال است · ${fa(customCount)} ریزالور" else "به‌روزرسانی، آی‌پی، رنج یا فایل",
                        icon = "import"
                    ) {
        PanelCard(modifier = Modifier.fillMaxWidth()) {
                    var importText by rememberSaveable { mutableStateOf("") }
                    Column {
                TactileButton(
                    text = if (updatingList) "در حال به‌روزرسانی…" else "به‌روزرسانی لیست از اینترنت",
                    background = PrimaryBg,
                    lip = PrimaryLip,
                    onClick = onUpdateListOnline,
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp, radius = 12.dp, fontSize = 13f,
                    shadowDepth = 3.dp, pressDepth = 2.dp,
                    enabled = !updatingList,
                    loading = updatingList
                )
                if (listUpdatedAt > 0) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        "آخرین به‌روزرسانی لیست: ${faDate(listUpdatedAt)}",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "لیست ریزالورها از پروژه findns (مجوز MIT) گرفته شده است.",
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            if (customCount > 0) {
                                "الان لیست خودت فعال است: ${fa(customCount)} ریزالور."
                            } else {
                                "آی‌پی، رنج مثل 185.51.200.0/24 یا 1.2.3.1-50، لیست CSV و JSON، نشانی https فایل لیست یا کد پیامکی \u2066DH1\u2069 را بچسبان؛ اسکن بعدی فقط روی همان‌ها است."
                            },
                            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = importText,
                                onValueChange = { importText = DnsScanner.cleanImportText(it) },
                                placeholder = { Text("1.1.1.1\n185.51.200.0/24\nDH1:...") },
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
                        if (importText.isNotBlank()) {
                            var preview by remember { mutableStateOf<Pair<String, DnsScanner.ImportResult>?>(null) }
                            LaunchedEffect(importText) {
                                if (!importText.trim().startsWith("https://")) {
                                    delay(300)
                                    preview = importText to withContext(Dispatchers.IO) { DnsScanner.parseImport(importText) }
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            val currentPreview = preview?.takeIf { it.first == importText }?.second
                            Text(
                                when {
                                    importText.trim().startsWith("https://") -> "نشانی اینترنتی است؛ با زدن وارد کردن خوانده می‌شود."
                                    currentPreview == null -> "در حال بررسی…"
                                    currentPreview.ips.isEmpty() -> "هنوز آی‌پی درستی پیدا نشده."
                                    else -> buildString {
                                        if (importText.trim().startsWith("DH1:")) append("کد پیامکی شناخته شد؛ ")
                                        append("${fa(currentPreview.ips.size)} ریزالور آماده وارد شدن است")
                                        if (currentPreview.rangeCount > 0) append("؛ ${fa(currentPreview.rangeCount)} رنج باز می‌شود")
                                        if (currentPreview.skippedPrivate > 0) append("؛ ${fa(currentPreview.skippedPrivate)} خصوصی رد می‌شود")
                                        if (currentPreview.truncated) append("؛ رنج بزرگ تا سقف ${fa(DnsScanner.MAX_IMPORTED)} بریده می‌شود")
                                    }
                                },
                                fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                color = palette.muted
                            )
                        }
                        Spacer(modifier = Modifier.height(7.dp))
                        TactileButton(
                            text = "وارد کردن از فایل \u2066txt / csv / json\u2069",
                            background = palette.softBg,
                            lip = palette.softBorder,
                            textColor = palette.softText,
                            onClick = onImportFile,
                            modifier = Modifier.fillMaxWidth(),
                            height = 44.dp, radius = 12.dp, fontSize = 13f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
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
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TriggerSection(
                        title = "خروجی",
                        subtitle = "فرستادن لیست فعلی به گوشی دیگر",
                        icon = "list"
                    ) {
                        PanelCard(modifier = Modifier.fillMaxWidth()) {
                            Column {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TactileButton(
                            text = "خروجی لیست فعلی",
                            background = palette.softBg,
                            lip = palette.softBorder,
                            textColor = palette.softText,
                            onClick = onExportCurrentList,
                            modifier = Modifier.weight(1f),
                            height = 40.dp, radius = 12.dp, fontSize = 11.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                        TactileButton(
                            text = "اشتراک لیست فعلی",
                            background = palette.softBg,
                            lip = palette.softBorder,
                            textColor = palette.softText,
                            onClick = onShareCurrentList,
                            modifier = Modifier.weight(1f),
                            height = 40.dp, radius = 12.dp, fontSize = 11.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        "خروجی و اشتراک آفلاین است؛ فایل را به گوشی دیگر بفرست و آنجا از «وارد کردن از فایل» بیاور.",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TactileButton(
                            text = "کپی کد پیامکی ۵۰ تای اول",
                            soundKind = KeySound.COPY,
                            background = palette.softBg,
                            lip = palette.softBorder,
                            textColor = palette.softText,
                            onClick = onCopySmsCurrentList,
                            modifier = Modifier.weight(1f),
                            height = 42.dp, radius = 12.dp, fontSize = 11.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                        TactileButton(
                            text = "اشتراک کد پیامکی",
                            background = palette.softBg,
                            lip = palette.softBorder,
                            textColor = palette.softText,
                            onClick = onShareSmsCurrentList,
                            modifier = Modifier.weight(1f),
                            height = 42.dp, radius = 12.dp, fontSize = 11.5f,
                            shadowDepth = 3.dp, pressDepth = 2.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        "وقتی نت ملی است و فقط پیامک کار می‌کند، این کد کوتاه را بفرست؛ گیرنده در «وارد کردن» می‌چسباندش و لیست برمی‌گردد.",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        TriggerSection(
            title = "پشتیبان تاریخچه و علاقه‌مندی‌ها",
            subtitle = "گرفتن و برگرداندن همه داده‌هایت با یک فایل",
            icon = "backup",
            open = openSection == "backup",
            onOpenChange = { openSection = if (it) "backup" else "" }
        ) {
        PanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            "یک فایل پشتیبان بگیر و نگه دار؛ با همان فایل همه‌چیز برمی‌گردد.",
                            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TactileButton(
                                text = "گرفتن پشتیبان",
                                background = PrimaryBg,
                                lip = PrimaryLip,
                                onClick = onBackupExport,
                                modifier = Modifier.weight(1f),
                                height = 44.dp, radius = 12.dp, fontSize = 13f,
                                shadowDepth = 3.dp, pressDepth = 2.dp
                            )
                            TactileButton(
                                text = "برگرداندن پشتیبان",
                                background = palette.softBg,
                                lip = palette.softBorder,
                                textColor = palette.softText,
                                onClick = onBackupImport,
                                modifier = Modifier.weight(1f),
                                height = 44.dp, radius = 12.dp, fontSize = 13f,
                                shadowDepth = 3.dp, pressDepth = 2.dp
                            )
                        }
                    }
                }
        }
        Spacer(modifier = Modifier.height(8.dp))
        TriggerSection(
            title = "راهنما و درباره برنامه",
            subtitle = "نسخه ${ltrText(fa(BuildConfig.VERSION_NAME))} · ساخته ${ltrText(CreatorName)}",
            icon = "about",
            open = openSection == "about",
            onOpenChange = { openSection = if (it) "about" else "" }
        ) {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        "\u2066DNS Hunter\u2069 نسخه ${ltrText(fa(BuildConfig.VERSION_NAME))}",
                        fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = palette.ink
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "ساخته‌شده توسط $CreatorName",
                        fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.muted
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        "اگر کانفیگ داری، کل کانفیگ را در بخش «دامنه تونل (اختیاری)» بچسبان تا برنامه خودش دامنه را دربیاورد تا اسکن با همان دامنه انجام شود؛ بدون دامنه نتیجه عمومی است و برای تونل تضمینی نیست.",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.muted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TactileButton(
                        text = "راهنمای شروع",
                        background = PrimaryBg,
                        lip = PrimaryLip,
                        onClick = onOpenGuide,
                        modifier = Modifier.fillMaxWidth(),
                        height = 44.dp, radius = 12.dp, fontSize = 13f,
                        shadowDepth = 3.dp, pressDepth = 2.dp
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
