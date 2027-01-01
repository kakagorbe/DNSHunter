package com.dnshunter.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat

/**
 * نگه‌دارنده اسکن در پس‌زمینه.
 *
 * خود اسکن در برنامه اجرا می‌شود؛ این سرویس پیش‌زمینه فقط به اندروید
 * می‌گوید «کار مهمی در جریان است» تا وقتی کاربر وسط اسکن به برنامه
 * دیگری می‌رود یا صفحه خاموش می‌شود، سیستم برنامه را نکشد. اعلان
 * پیشرفت فقط بیرون برنامه دیده می‌شود؛ داخل برنامه پنهان است و با
 * خروج کاربر با آخرین درصد برمی‌گردد. با پایان یا توقف اسکن سرویس
 * و قفل بیداری (WakeLock) هر دو آزاد می‌شوند تا باتری هدر نرود.
 */
class ScanService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        createChannel(this)
        // قفل بیداری فقط با شروع واقعی اسکن گرفته می‌شود، نه با هر اینتنت.
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val power = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "DNSHunter:scan").apply {
                    setReferenceCounted(false)
                }
            }
            // هر شروع/پیشرفت سقف را تازه می‌کند تا اسکن بزرگ صفحه‌خاموش نخوابد؛
            // سقف هر بار نیم‌ساعت است تا باتری بی‌نهایت خالی نشود.
            wakeLock?.acquire(30 * 60 * 1000L)
        } catch (_: Exception) {}
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        try { onStopRequested?.invoke() } catch (_: Exception) {}
        stopSelfSafely()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISMISSED) {
            notificationDismissed = true
            notificationShown = false
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_FINISH) {
            if (onFinishRequested == null) { stopSelfSafely(); return START_NOT_STICKY }
            // همان لحظه روی اعلان معلوم شود پایان زده شده؛ دکمه پایان
            // می‌ماند تا اگر مرحله ۲ شروع شد، زدن دوباره‌اش تست عمیق
            // را هم فوری رد کند و مستقیم نتیجه بیاید.
            lastText = "پایان فوری — نتیجه‌ها آماده می‌شوند…"
            if (notificationShown && !appForeground) {
                try {
                    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    manager.notify(NOTIFICATION_ID, buildNotification(this, lastPercent, lastText))
                } catch (_: Exception) {}
            }
            // پایان زودهنگام: سرویس نمی‌خوابد؛ اسکن پیدا‌شده‌ها را
            // نهایی می‌کند و خودش در پایان سرویس را متوقف می‌کند.
            try {
                onFinishRequested?.invoke()
            } catch (e: Exception) {
                // پایان دادن نباید برنامه را خراب کند.
            }
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_STOP) {
            val callback = onStopRequested
            onStopRequested = null
            onFinishRequested = null
            // اول اسکن واقعاً متوقف شود، بعد سرویس بخوابد.
            try {
                callback?.invoke()
            } catch (e: Exception) {
                // توقف نباید برنامه را خراب کند.
            }
            stopSelfSafely()
            return START_NOT_STICKY
        }
        if (intent?.hasExtra(EXTRA_PERCENT) == true) {
            lastPercent = intent.getIntExtra(EXTRA_PERCENT, 0)
        }
        intent?.getStringExtra(EXTRA_TEXT)?.let { lastText = it }
        active = true
        acquireWakeLock()
        // قرارداد startForegroundService همیشه اول انجام می‌شود تا برگشت سریع
        // کاربر یا چرخش صفحه باعث کرش did-not-start-in-time نشود؛ بعد اگر
        // برنامه جلو است اعلان پنهان می‌شود.
        val notification = buildNotification(this, lastPercent, lastText)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else startForeground(NOTIFICATION_ID, notification)
            running = true
            notificationShown = !notificationDismissed
            if (appForeground || notificationDismissed) hideNotification()
        } catch (_: Exception) {
            running = true
            if (!appForeground && !notificationDismissed) {
                try {
                    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    manager.notify(NOTIFICATION_ID, notification)
                    notificationShown = true
                } catch (_: Exception) { notificationShown = false }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        running = false
        active = false
        notificationShown = false
        if (instance === this) instance = null
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (e: Exception) {
            // آزادسازی نباید خطا بدهد.
        }
        wakeLock = null
        super.onDestroy()
    }

    private fun hideNotification() {
        notificationShown = false
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            // اگر سرویس پیش‌زمینه نشده باشد هم اشکالی ندارد.
        }
        try {
            val manager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(NOTIFICATION_ID)
        } catch (e: Exception) {
            // نادیده گرفته می‌شود.
        }
    }

    private fun stopSelfSafely() {
        running = false
        active = false
        notificationShown = false
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            // نادیده گرفته می‌شود.
        }
        stopSelf()
    }

    companion object {
        private const val ACTION_START = "com.dnshunter.app.SCAN_START"
        private const val ACTION_STOP = "com.dnshunter.app.SCAN_STOP"
        private const val ACTION_FINISH = "com.dnshunter.app.SCAN_FINISH"
        private const val ACTION_DISMISSED = "com.dnshunter.app.SCAN_DISMISSED"
        private const val EXTRA_PERCENT = "percent"
        private const val EXTRA_TEXT = "text"
        private const val CHANNEL_ID = "scan_running"
        private const val NOTIFICATION_ID = 2

        /** دکمه توقف اعلان این را صدا می‌زند تا خود اسکن هم بایستد. */
        @Volatile
        var onStopRequested: (() -> Unit)? = null

        /** دکمه «پایان» اعلان: بقیه رد شود و پیدا‌شده‌ها به نتیجه بروند. */
        @Volatile
        var onFinishRequested: (() -> Unit)? = null

        @Volatile
        private var running = false

        /** اسکن یا تست دوباره در جریان است، حتی وقتی اعلان پنهان است. */
        @Volatile
        private var active = false

        @Volatile
        private var notificationShown = false
        @Volatile
        private var notificationDismissed = false

        /** برنامه روی صفحه است؛ اعلان پیشرفت در این حالت پنهان می‌شود. */
        @Volatile
        private var appForeground = true

        @Volatile
        private var lastPercent = 0

        @Volatile
        private var lastText = "در حال آماده‌سازی…"

        fun isAppForeground(): Boolean = appForeground

        /**
         * ورود و خروج از برنامه: داخل برنامه اعلان پیشرفت برداشته
         * می‌شود و اسکن ادامه دارد؛ با خروج، صفحه خاموش یا رفتن به
         * برنامه دیگر، همان اعلان با آخرین درصد و سالم‌ها برمی‌گردد.
         */
        fun setAppForeground(context: Context, foreground: Boolean) {
            appForeground = foreground
            if (foreground) {
                instance?.hideNotification()
                try {
                    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    manager.cancel(NOTIFICATION_ID)
                } catch (_: Exception) {}
                notificationShown = false
                return
            }
            notificationDismissed = false
            if (!active) return
            try {
                val intent = Intent(context, ScanService::class.java).apply {
                    action = ACTION_START
                    putExtra(EXTRA_PERCENT, lastPercent)
                    putExtra(EXTRA_TEXT, lastText)
                }
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                // اگر شروع سرویس پیش‌زمینه در لحظه خروج پذیرفته نشد،
                // اعلان معمولی را نشان بده تا کاربر بداند اسکن در کار است.
                try {
                    val manager = context.getSystemService(
                        Context.NOTIFICATION_SERVICE
                    ) as NotificationManager
                    manager.notify(
                        NOTIFICATION_ID,
                        buildNotification(context, lastPercent, lastText)
                    )
                    notificationShown = true
                } catch (ignored: Exception) {
                    notificationShown = false
                }
            }
        }

        @Volatile
        private var instance: ScanService? = null

        /** شروع سرویس؛ فقط وقتی برنامه جلو است صدا زده می‌شود. */
        fun start(context: Context, text: String) {
            active = true
            notificationDismissed = false
            lastPercent = 0
            lastText = text
            try {
                val intent = Intent(context, ScanService::class.java).apply {
                    action = ACTION_START
                    putExtra(EXTRA_PERCENT, 0)
                    putExtra(EXTRA_TEXT, text)
                }
                if (appForeground) {
                    // داخل برنامه سرویس عادی کافی است و اعلانی نمی‌آید؛
                    // هنگام خروج به سرویس پیش‌زمینه ارتقا پیدا می‌کند.
                    context.startService(intent)
                } else {
                    ContextCompat.startForegroundService(context, intent)
                }
            } catch (e: Exception) {
                // اسکن بدون سرویس هم در برنامه ادامه دارد.
            }
        }

        /**
         * به‌روزرسانی پیشرفت اعلان، بدون شروع دوباره سرویس؛
         * چون وسط اسکن برنامه ممکن است در پس‌زمینه باشد و اندروید
         * اجازه شروع سرویس تازه از پس‌زمینه را نمی‌دهد.
         */
        fun updateProgress(context: Context, percent: Int, text: String) {
            lastPercent = percent
            lastText = text
            if (!active || notificationDismissed) return
            instance?.acquireWakeLock()
            if (appForeground) {
                if (notificationShown) instance?.hideNotification()
                return
            }
            try {
                val manager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.notify(NOTIFICATION_ID, buildNotification(context, percent, text))
                notificationShown = true
            } catch (e: Exception) {
                // اعلان نباید اسکن را خراب کند.
            }
        }

        fun stop(context: Context) {
            active = false
            notificationDismissed = false
            try {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(NOTIFICATION_ID)
            } catch (_: Exception) {}
            notificationShown = false
            onStopRequested = null
            onFinishRequested = null
            val service = instance
            if (service != null) {
                service.stopSelfSafely()
            } else {
                try {
                    context.stopService(Intent(context, ScanService::class.java))
                } catch (e: Exception) {
                    // نادیده گرفته می‌شود.
                }
            }
        }

        private fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID, "پیشرفت اسکن",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "وضعیت اسکن در پس‌زمینه"
                        setShowBadge(false)
                    }
                )
            }
        }

        private fun buildNotification(
            context: Context,
            percent: Int,
            text: String
        ): Notification {
            createChannel(context)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context, 10, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val stopIntent = Intent(context, ScanService::class.java).apply {
                action = ACTION_STOP
            }
            val stopPending = PendingIntent.getService(
                context, 11, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val finishIntent = Intent(context, ScanService::class.java).apply {
                action = ACTION_FINISH
            }
            val finishPending = PendingIntent.getService(
                context, 12, finishIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val safePercent = percent.coerceIn(0, 100)
            // چیدمان سفارشی، چون قالب پیش‌فرض بعضی گوشی‌ها (مثل سامسونگ)
            // متن پیشرفت را ریز و چسبیده کنار عنوان می‌گذارد و ترتیب
            // راست‌به‌چپش را به هم می‌ریزد. اینجا عنوان در خط خودش است،
            // متن زیر آن، نوار پیشرفت طلایی و دکمه توقف هم‌تراز با متن.
            // حالت بسته هم هر دو دکمه را دارد؛ کاربر نباید برای توقف
            // یا پایان اول اعلان را باز کند.
            val compact = notificationViews(
                context, R.layout.notification_scan_compact,
                title = "اسکن ریزالورها", text = text,
                percent = safePercent,
                actionLabel = "توقف", action = stopPending,
                secondActionLabel = if (onFinishRequested != null) "پایان" else null,
                secondAction = if (onFinishRequested != null) finishPending else null
            )
            val full = notificationViews(
                context, R.layout.notification_scan,
                title = "اسکن ریزالورها", text = text,
                percent = safePercent,
                actionLabel = "توقف", action = stopPending,
                secondActionLabel = if (onFinishRequested != null) "پایان" else null,
                secondAction = if (onFinishRequested != null) finishPending else null
            )
            return Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.notification_gold))
                .setContentTitle("اسکن ریزالورها")
                .setContentText(text)
                .setStyle(Notification.DecoratedCustomViewStyle())
                .setCustomContentView(compact)
                .setCustomBigContentView(full)
                .setContentIntent(openPending)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setDeleteIntent(PendingIntent.getService(
                    context, 13,
                    Intent(context, ScanService::class.java).apply { action = ACTION_DISMISSED },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                ))
                .setShowWhen(false)
                // نوار پیشرفت سیستم عمداً تنظیم نمی‌شود؛ نوار طلایی
                // چیدمان سفارشی کافی است و دو نوار روی هم نمی‌افتند.
                .apply {
                    if (Build.VERSION.SDK_INT >= 31) {
                        setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
                    }
                }
                .build()
        }

        /**
         * نمای سفارشی اعلان؛ اعلان پیشرفت و اعلان پایان هر دو از همین
         * چیدمان استفاده می‌کنند تا ظاهرشان یکی باشد. درصد منفی یعنی
         * نوار پیشرفت نشان داده نشود (اعلان پایان).
         */
        fun notificationViews(
            context: Context,
            layoutId: Int,
            title: String,
            text: String,
            percent: Int,
            actionLabel: String?,
            action: PendingIntent?,
            secondActionLabel: String? = null,
            secondAction: PendingIntent? = null
        ): RemoteViews {
            val views = RemoteViews(context.packageName, layoutId)
            // نشان راست‌به‌چپ اول متن تا درصد و عدد فارسی جابه‌جا نشوند.
            views.setTextViewText(R.id.notification_title, "\u200F$title")
            views.setTextViewText(R.id.notification_text, "\u200F$text")
            if (percent >= 0) {
                views.setViewVisibility(R.id.notification_progress, View.VISIBLE)
                views.setProgressBar(
                    R.id.notification_progress, 100,
                    percent.coerceIn(0, 100), false
                )
            } else {
                views.setViewVisibility(R.id.notification_progress, View.GONE)
            }
            if (actionLabel != null && action != null) {
                views.setViewVisibility(R.id.notification_action_row, View.VISIBLE)
                views.setTextViewText(R.id.notification_action, actionLabel)
                views.setOnClickPendingIntent(R.id.notification_action, action)
            } else {
                views.setViewVisibility(R.id.notification_action_row, View.GONE)
            }
            if (layoutId == R.layout.notification_scan ||
                layoutId == R.layout.notification_scan_compact
            ) {
                if (secondActionLabel != null && secondAction != null) {
                    views.setViewVisibility(R.id.notification_finish_action, View.VISIBLE)
                    views.setTextViewText(R.id.notification_finish_action, secondActionLabel)
                    views.setOnClickPendingIntent(
                        R.id.notification_finish_action, secondAction
                    )
                } else {
                    views.setViewVisibility(R.id.notification_finish_action, View.GONE)
                }
            }
            return views
        }
    }
}
