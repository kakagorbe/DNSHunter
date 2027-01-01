import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.net.URI
import java.util.Base64
import javax.imageio.ImageIO
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.dnshunter.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dnshunter.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 12
        versionName = "1.0"
        resourceConfigurations += listOf("en", "fa")
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        // امضای انتشار فقط از متغیرهای محیطی CI خوانده می‌شود؛ هیچ رازی در ریپو نیست.
        val keystorePath = System.getenv("DNSHUNTER_KEYSTORE_PATH")
        if (!keystorePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("DNSHUNTER_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("DNSHUNTER_KEY_ALIAS")
                keyPassword = System.getenv("DNSHUNTER_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// فونت‌های وزیرمتن و لاله‌زار هنگام بیلد دانلود و داخل برنامه گذاشته می‌شوند،
// چون فایل فونت باینری است و در ریپو نگه داشته نمی‌شود.
abstract class DownloadFontsTask : DefaultTask() {
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun download() {
        val fontDir = File(outputDir.get().asFile, "font")
        fontDir.mkdirs()
        val fonts = listOf(
            "vazirmatn_bold.ttf" to
                "https://cdn.jsdelivr.net/gh/rastikerdar/vazirmatn@v33.003/fonts/ttf/Vazirmatn-Bold.ttf",
            "vazirmatn_extrabold.ttf" to
                "https://cdn.jsdelivr.net/gh/rastikerdar/vazirmatn@v33.003/fonts/ttf/Vazirmatn-ExtraBold.ttf",
            "lalezar_regular.ttf" to
                "https://cdn.jsdelivr.net/gh/google/fonts@main/ofl/lalezar/Lalezar-Regular.ttf"
        )
        fonts.forEach { (name, url) ->
            val target = File(fontDir, name)
            if (!target.exists() || target.length() == 0L) {
                val connection = URI(url).toURL().openConnection().apply {
                    connectTimeout = 20000
                    readTimeout = 30000
                }
                val temp = File(fontDir, "$name.tmp")
                connection.getInputStream().use { input ->
                    temp.outputStream().use { output -> input.copyTo(output) }
                }
                check(temp.length() > 10000) { "Downloaded font is incomplete: $name" }
                check(temp.renameTo(target)) { "Could not store font: $name" }
            }
        }
    }
}

val downloadFonts by tasks.registering(DownloadFontsTask::class) {
    inputs.property("fontUrlsVersion", 2)
    outputDir.set(layout.buildDirectory.dir("generated/res/fonts"))
}

// آیکون نهایی (رادار واقعی، لوگوی DNS و امضای Meh) به‌صورت متنی در
// app/icon/icon.b64 نگه داشته می‌شود و هنگام بیلد به PNGهای لازم تبدیل می‌شود،
// چون فایل باینری در ریپو نگه داشته نمی‌شود.
abstract class GenerateIconTask : DefaultTask() {
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    private fun scaled(src: BufferedImage, size: Int): BufferedImage {
        val out = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g.drawImage(src, 0, 0, size, size, null)
        g.dispose()
        return out
    }

    // اثر را با حاشیه امن و کمی جابه‌جایی به راست و بالا می‌نشاند؛
    // امضای Meh گوشه پایین چپ اثر است و با این جابه‌جایی زیر ماسک
    // دایره‌ای آیکون تطبیقی و اسپلش بومی اندروید نمی‌رود.
    private fun padded(
        src: BufferedImage,
        canvas: Int,
        fraction: Double,
        shiftX: Double = 0.0,
        shiftY: Double = 0.0,
        backgroundRgb: Int? = null
    ): BufferedImage {
        val inner = (canvas * fraction).toInt()
        val out = BufferedImage(canvas, canvas, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        if (backgroundRgb != null) {
            g.color = Color(backgroundRgb)
            g.fillRect(0, 0, canvas, canvas)
        }
        val offsetX = (canvas - inner) / 2 + (canvas * shiftX).toInt()
        val offsetY = (canvas - inner) / 2 + (canvas * shiftY).toInt()
        g.drawImage(src, offsetX, offsetY, inner, inner, null)
        g.dispose()
        return out
    }

    @TaskAction
    fun generate() {
        val b64 = File(project.projectDir, "icon/icon.b64").readText().replace("\\s".toRegex(), "")
        val src = ImageIO.read(Base64.getDecoder().decode(b64).inputStream())
        val root = outputDir.get().asFile
        fun write(dir: String, name: String, img: BufferedImage) {
            val d = File(root, dir); d.mkdirs()
            ImageIO.write(img, "png", File(d, name))
        }
        // پیش‌زمینه آیکون تطبیقی: اثر در ناحیه امن و کمی راست و بالا،
        // تا ماسک دایره/مربع رادار و امضای Meh را نبرد.
        write(
            "drawable-xxxhdpi", "ic_launcher_artwork.png",
            padded(src, 432, 0.62, shiftX = 0.04, shiftY = -0.04)
        )
        // اسپلش داخل برنامه: اثر کامل و بدون برش، با گوشه گرد در رابط کاربری.
        write("drawable-xxxhdpi", "ic_splash_artwork.png", scaled(src, 640))
        // اسپلش بومی اندروید: نسخه کوچک‌تر با حاشیه امن، چون سیستم آن را
        // داخل ماسک آیکون می‌گذارد و نسخه کامل را از وسط می‌برید.
        write(
            "drawable-xxxhdpi", "ic_splash_native.png",
            padded(src, 640, 0.58, shiftX = 0.03, shiftY = -0.03)
        )
        // کره هدر (نمونه انتخابی امین: شیشه‌ای سرمه‌ای با حلقه طلایی)
        // به‌صورت WebP متنی در app/icon/globe.b64 است و مستقیم نوشته می‌شود.
        val globeB64 = File(project.projectDir, "icon/globe.b64")
            .readText().replace("\\s".toRegex(), "")
        val globeDir = File(root, "drawable-xxxhdpi"); globeDir.mkdirs()
        File(globeDir, "header_globe.webp")
            .writeBytes(Base64.getDecoder().decode(globeB64))
        // نسخه تک‌رنگ برای آیکون تم‌دار اندروید ۱۳ به بعد
        val monoBase = padded(src, 432, 0.62, shiftX = 0.04, shiftY = -0.04)
        val mono = BufferedImage(432, 432, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until 432) for (x in 0 until 432) {
            val rgb = monoBase.getRGB(x, y)
            val a = (rgb ushr 24) and 0xFF
            if (a > 0) {
                val r = (rgb shr 16) and 0xFF
                val g = (rgb shr 8) and 0xFF
                val b = rgb and 0xFF
                val lum = (r * 299 + g * 587 + b * 114) / 1000
                if (lum > 45) mono.setRGB(x, y, (lum shl 24) or 0xFFFFFF)
            }
        }
        write("drawable-xxxhdpi", "ic_launcher_monochrome.png", mono)
        listOf(
            "mipmap-mdpi" to 48, "mipmap-hdpi" to 72, "mipmap-xhdpi" to 96,
            "mipmap-xxhdpi" to 144, "mipmap-xxxhdpi" to 192
        ).forEach { (dir, size) ->
            // آیکون قدیمی هم روی پس‌زمینه سرمه‌ای هم‌رنگ لبه اثر و با حاشیه امن،
            // تا ماسک لانچر امضای Meh را نبرد.
            val legacy = padded(
                src, size, 0.86, shiftX = 0.015, shiftY = -0.015,
                backgroundRgb = 0x050B18
            )
            write(dir, "ic_launcher.png", legacy)
            write(dir, "ic_launcher_round.png", legacy)
        }
    }
}

val generateIcon by tasks.registering(GenerateIconTask::class) {
    inputs.files(file("icon/icon.b64"), file("icon/globe.b64"))
    outputDir.set(layout.buildDirectory.dir("generated/res/icon"))
}

// صداهای نرم کلید مکانیکی دکمه‌ها (سری Keyboard_Tactile، مجوز CC0)
// به‌صورت متنی در app/sound نگه داشته می‌شوند و هنگام بیلد به raw تبدیل
// می‌شوند، چون فایل باینری در ریپو نگه داشته نمی‌شود.
abstract class GenerateSoundTask : DefaultTask() {
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val rawDir = File(outputDir.get().asFile, "raw")
        rawDir.mkdirs()
        listOf(
            "button_click", "button_main", "button_tab",
            "button_trigger", "button_chip", "button_copy"
        ).forEach { name ->
            val b64 = File(project.projectDir, "sound/$name.b64")
                .readText().replace("\\s".toRegex(), "")
            File(rawDir, "$name.ogg").writeBytes(Base64.getDecoder().decode(b64))
        }
    }
}

val generateSound by tasks.registering(GenerateSoundTask::class) {
    inputs.files(fileTree("sound") { include("*.b64") })
    outputDir.set(layout.buildDirectory.dir("generated/res/sound"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.res?.addGeneratedSourceDirectory(
            downloadFonts,
            DownloadFontsTask::outputDir
        )
        variant.sources.res?.addGeneratedSourceDirectory(
            generateIcon,
            GenerateIconTask::outputDir
        )
        variant.sources.res?.addGeneratedSourceDirectory(
            generateSound,
            GenerateSoundTask::outputDir
        )
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    debugImplementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

// بیلد انتشار بدون امضا نباید بی‌صدا APK نصب‌نشدنی بدهد.
tasks.configureEach {
    if (name in setOf("assembleRelease", "packageRelease", "bundleRelease")) {
        doFirst {
            val required = listOf(
                "DNSHUNTER_KEYSTORE_PATH", "DNSHUNTER_KEYSTORE_PASSWORD",
                "DNSHUNTER_KEY_ALIAS", "DNSHUNTER_KEY_PASSWORD"
            )
            val missing = required.filter { System.getenv(it).isNullOrBlank() }
            val allowUnsigned = System.getenv("DNSHUNTER_ALLOW_UNSIGNED_RELEASE") == "1"
            check(allowUnsigned || missing.isEmpty()) {
                "Release signing is not configured. Missing: " + missing.joinToString() +
                    ". Set DNSHUNTER_ALLOW_UNSIGNED_RELEASE=1 only for a compile check."
            }
            if (missing.isEmpty()) {
                check(file(System.getenv("DNSHUNTER_KEYSTORE_PATH")).exists()) {
                    "DNSHUNTER_KEYSTORE_PATH does not exist"
                }
            }
        }
    }
}
