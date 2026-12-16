package com.gamebooster.plus

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager

val reticleColors = intArrayOf(
    0xFF00FF00.toInt(), 0xFFFF3030.toInt(), 0xFF00E5FF.toInt(),
    0xFFFFEA00.toInt(), 0xFFFF40FF.toInt(), 0xFFFFFFFF.toInt()
)
const val SHAPES = 7

data class ReticleCfg(val shape: Int, val size: Int, val thick: Int, val color: Int, val opacity: Int) {
    fun save(c: Context) {
        Store.put(c, "r.shape", shape); Store.put(c, "r.size", size); Store.put(c, "r.thick", thick)
        Store.put(c, "r.color", color); Store.put(c, "r.opacity", opacity)
    }
    companion object {
        fun load(c: Context) = ReticleCfg(
            Store.int(c, "r.shape", 3), Store.int(c, "r.size", 4), Store.int(c, "r.thick", 5),
            Store.int(c, "r.color", 0), Store.int(c, "r.opacity", 6)
        )
    }
}

/** Shared by the preview, shape picker and the real overlay. s = half size in px. */
fun drawReticle(cv: Canvas, cx: Float, cy: Float, s: Float, stroke: Float, shape: Int, color: Int, alpha: Int) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = color
    p.alpha = alpha
    p.strokeWidth = stroke
    fun dot() { p.style = Paint.Style.FILL; cv.drawCircle(cx, cy, maxOf(stroke * .6f, s * .09f), p) }
    fun ring() { p.style = Paint.Style.STROKE; cv.drawCircle(cx, cy, s - stroke / 2, p) }
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
        p.style = Paint.Style.STROKE; cv.drawLine(cx + x1 * s, cy + y1 * s, cx + x2 * s, cy + y2 * s, p)
    }
    fun cross(g: Float) {
        line(-1f, 0f, -g, 0f); line(g, 0f, 1f, 0f); line(0f, -1f, 0f, -g); line(0f, g, 0f, 1f)
    }
    fun x(g: Float) {
        val e = .9f
        line(-e, -e, -g, -g); line(g, g, e, e); line(-e, e, -g, g); line(g, -g, e, -e)
    }
    when (shape) {
        0 -> dot()
        1 -> cross(0f)
        2 -> ring()
        3 -> { ring(); dot() }
        4 -> x(0f)
        5 -> x(.3f)
        else -> { x(.35f); dot() }
    }
}

class ReticleView(c: Context) : View(c) {
    override fun onDraw(canvas: Canvas) {
        val cfg = ReticleCfg.load(context)
        val d = resources.displayMetrics.density
        drawReticle(canvas, width / 2f, height / 2f, (10 + cfg.size * 6) * d, (1f + cfg.thick * .7f) * d,
            cfg.shape, reticleColors[cfg.color], 255 * (cfg.opacity + 1) / 7)
    }
}

class ReticleService : Service() {
    companion object {
        var view: ReticleView? = null
        fun set(c: Context, on: Boolean) {
            val i = Intent(c, ReticleService::class.java)
            if (on) c.startForegroundService(i) else c.stopService(i)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("reticle", "Aim assist", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, "reticle")
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Aim assist is on")
            .setContentText("Tap to change or turn off")
            .setContentIntent(open).build()
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)

        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        if (view == null) {
            val px = (110 * resources.displayMetrics.density).toInt()
            val lp = WindowManager.LayoutParams(px, px,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT)
            lp.gravity = Gravity.CENTER
            // Android 12+ blocks touches passing through overlays more opaque than 0.8
            lp.alpha = 0.8f
            if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            view = ReticleView(this)
            getSystemService(WindowManager::class.java).addView(view, lp)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        view?.let { getSystemService(WindowManager::class.java).removeView(it) }
        view = null
        super.onDestroy()
    }
}
