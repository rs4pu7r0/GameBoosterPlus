package com.gamebooster.plus

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

object Store {
    private fun p(c: Context) = c.getSharedPreferences("booster", Context.MODE_PRIVATE)
    fun bool(c: Context, k: String, d: Boolean = false) = p(c).getBoolean(k, d)
    fun int(c: Context, k: String, d: Int = 0) = p(c).getInt(k, d)
    fun str(c: Context, k: String, d: String = "") = p(c).getString(k, d) ?: d
    fun has(c: Context, k: String) = p(c).contains(k)
    fun put(c: Context, k: String, v: Any) {
        val e = p(c).edit()
        when (v) {
            is Boolean -> e.putBoolean(k, v)
            is Int -> e.putInt(k, v)
            is Float -> e.putFloat(k, v)
            else -> e.putString(k, v.toString())
        }
        e.apply()
    }
    fun float(c: Context, k: String, d: Float) = p(c).getFloat(k, d)
    fun remove(c: Context, k: String) = p(c).edit().remove(k).apply()
}

data class AppEntry(val label: String, val pkg: String, val icon: ImageBitmap, val systemGame: Boolean) {
    fun isGame(c: Context) = Store.bool(c, "game:$pkg", systemGame)
}

@Suppress("DEPRECATION")
fun loadApps(c: Context): List<AppEntry> {
    val pm = c.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(i, 0)
        .distinctBy { it.activityInfo.packageName }
        .filter { it.activityInfo.packageName != c.packageName }
        .map {
            val info = it.activityInfo.applicationInfo
            val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val d = it.loadIcon(pm)
            d.setBounds(0, 0, 96, 96)
            d.draw(Canvas(bmp))
            AppEntry(
                it.loadLabel(pm).toString(), info.packageName, bmp.asImageBitmap(),
                info.category == ApplicationInfo.CATEGORY_GAME ||
                    (info.flags and ApplicationInfo.FLAG_IS_GAME) != 0
            )
        }
        .sortedBy { it.label.lowercase() }
}
