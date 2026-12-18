package com.gamebooster.plus

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.*
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Mem(val total: Long, val avail: Long) {
    val used get() = total - avail
    val percent get() = if (total == 0L) 0 else (used * 100 / total).toInt()
}

fun readMem(c: Context): Mem {
    val mi = ActivityManager.MemoryInfo()
    c.getSystemService(ActivityManager::class.java).getMemoryInfo(mi)
    return Mem(mi.totalMem, mi.availMem)
}

fun gb(bytes: Long): String = String.format(Locale.US, "%.1f GB", bytes / 1073741824.0)

/** Asks Android to kill background processes of launchable apps. Call off the main thread. */
@Suppress("DEPRECATION")
fun clearBackground(c: Context, keep: String?) {
    val am = c.getSystemService(ActivityManager::class.java)
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    c.packageManager.queryIntentActivities(i, 0)
        .map { it.activityInfo.packageName }.distinct()
        .filter { it != c.packageName && it != keep }
        .forEach { runCatching { am.killBackgroundProcesses(it) } }
}

val hudItems = listOf("clock" to "Clock", "ram" to "RAM usage", "battery" to "Battery",
    "temp" to "Battery temperature", "timer" to "Play time")
val hudPositions = listOf("Top left", "Top center", "Top right", "Bottom left", "Bottom center", "Bottom right")

fun hudGravity(pos: Int): Int =
    (if (pos < 3) Gravity.TOP else Gravity.BOTTOM) or when (pos % 3) {
        0 -> Gravity.LEFT
        1 -> Gravity.CENTER_HORIZONTAL
        else -> Gravity.RIGHT
    }

fun hudLines(c: Context, startedAt: Long): List<String> {
    val bat = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = (bat?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0) * 100 /
        maxOf(1, bat?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100)
    val temp = (bat?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    val secs = (SystemClock.elapsedRealtime() - startedAt) / 1000
    return hudItems.map { it.first }
        .filter { Store.bool(c, "hud.$it", it != "timer") }
        .map {
            when (it) {
                "clock" -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                "ram" -> "RAM ${readMem(c).percent}%"
                "battery" -> "BAT $level%"
                "temp" -> String.format(Locale.US, "%.1f°C", temp)
                else -> String.format(Locale.US, "%02d:%02d:%02d", secs / 3600, secs / 60 % 60, secs % 60)
            }
        }
}

class HudView(c: Context) : View(c) {
    var lines: List<String> = emptyList()
        set(v) { field = v; requestLayout(); invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = resources.displayMetrics.density
    private fun setup() {
        p.textSize = (10 + Store.int(context, "hud.size", 2) * 2) * d
        p.isFakeBoldText = true
    }
    override fun onMeasure(w: Int, h: Int) {
        setup()
        val width = (lines.maxOfOrNull { p.measureText(it) } ?: 0f) + 20 * d
        setMeasuredDimension(width.toInt(), (lines.size * p.textSize * 1.3f + 12 * d).toInt())
    }
    override fun onDraw(canvas: Canvas) {
        if (lines.isEmpty()) return
        setup()
        if (Store.bool(context, "hud.bg", true)) {
            p.color = 0x99000000.toInt()
            canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), 12 * d, 12 * d, p)
        }
        p.color = reticleColors[Store.int(context, "hud.color", 0)]
        lines.forEachIndexed { i, t -> canvas.drawText(t, 10 * d, 6 * d + p.textSize * (1f + i * 1.3f), p) }
    }
}

class BoosterService : Service() {
    companion object {
        var running = false
        private const val STOP = "stop"
        fun start(c: Context, pkg: String) {
            c.startForegroundService(Intent(c, BoosterService::class.java).putExtra("pkg", pkg))
        }
        fun stop(c: Context) { c.stopService(Intent(c, BoosterService::class.java)) }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var hud: HudView? = null
    private var startedAt = 0L
    private var lastClear = 0L
    private var pkg: String? = null

    private val tick = object : Runnable {
        override fun run() {
            updateHud()
            val minutes = Store.int(this@BoosterService, "auto.minutes", 0)
            val now = SystemClock.elapsedRealtime()
            if (minutes > 0 && now - lastClear >= minutes * 60_000L) {
                lastClear = now
                val keep = pkg
                Thread { clearBackground(applicationContext, keep) }.start()
            }
            handler.postDelayed(this, 1000)
        }
    }

    private fun updateHud() {
        val wm = getSystemService(WindowManager::class.java)
        if (!Store.bool(this, "hud.on", true) || !Settings.canDrawOverlays(this)) { removeHud(); return }
        val gravity = hudGravity(Store.int(this, "hud.pos", 0))
        var v = hud
        if (v == null) {
            v = HudView(this)
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT)
            lp.gravity = gravity
            lp.alpha = 0.8f
            wm.addView(v, lp)
            hud = v
        } else {
            val lp = v.layoutParams as WindowManager.LayoutParams
            if (lp.gravity != gravity) { lp.gravity = gravity; wm.updateViewLayout(v, lp) }
        }
        v.lines = hudLines(this, startedAt)
    }

    private fun removeHud() {
        hud?.let { getSystemService(WindowManager::class.java).removeView(it) }
        hud = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) { stopSelf(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("booster", "Game Booster", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 1,
            Intent(this, BoosterService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, "booster")
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Game Booster is active")
            .setContentText("Tap Stop when you finish playing")
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .build()
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(2, n)

        pkg = intent?.getStringExtra("pkg") ?: pkg
        startedAt = SystemClock.elapsedRealtime()
        lastClear = startedAt
        running = true
        Gfx.apply(this, pkg)

        if (Store.bool(this, "boost.dnd") && nm.isNotificationPolicyAccessGranted &&
            !Store.has(this, "boost.prevFilter")) {
            Store.put(this, "boost.prevFilter", nm.currentInterruptionFilter)
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        }
        if (Store.bool(this, "boost.reticle") && ReticleService.view == null && Settings.canDrawOverlays(this)) {
            ReticleService.set(this, true)
            Store.put(this, "boost.ownsReticle", true)
        }
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        removeHud()
        running = false
        Gfx.restore(this)
        val nm = getSystemService(NotificationManager::class.java)
        if (Store.has(this, "boost.prevFilter")) {
            if (nm.isNotificationPolicyAccessGranted)
                nm.setInterruptionFilter(Store.int(this, "boost.prevFilter", NotificationManager.INTERRUPTION_FILTER_ALL))
            Store.remove(this, "boost.prevFilter")
        }
        if (Store.bool(this, "boost.ownsReticle")) {
            ReticleService.set(this, false)
            Store.remove(this, "boost.ownsReticle")
        }
        super.onDestroy()
    }
}
