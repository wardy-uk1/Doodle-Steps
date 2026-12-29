package uk.doodlesteps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.json.JSONObject

/** A newer version found on GitHub. */
class Update(val version: String, val url: String, val size: Long, val sha256: String?)

object Updates {
    const val LATEST = "https://api.github.com/repos/wardy-uk1/Doodle-Steps/releases/latest"
    private const val HOME = "https://github.com/wardy-uk1/Doodle-Steps/releases/download/"

    /** Reads GitHub's answer. Null means there is nothing newer. */
    fun read(json: String, mine: String): Update? {
        val o = JSONObject(json); if (o.optBoolean("draft") || o.optBoolean("prerelease")) return null
        val v = o.getString("tag_name").removePrefix("v"); if (!newer(v, mine)) return null
        val a = o.getJSONArray("assets")
        for (i in 0 until a.length()) { val x = a.getJSONObject(i); val u = x.getString("browser_download_url")
            if (x.getString("name") == "DoodleSteps.apk" && u.startsWith(HOME)) return Update(v, u, x.optLong("size"), x.optString("digest").takeIf { it.startsWith("sha256:") }?.substring(7)) }
        return null
    }
    fun newer(a: String, b: String): Boolean {
        fun n(s: String) = s.split(".").map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val x = n(a); val y = n(b)
        for (i in 0 until maxOf(x.size, y.size)) { val p = x.getOrElse(i) { 0 }; val q = y.getOrElse(i) { 0 }; if (p != q) return p > q }
        return false
    }
}

/** Hears back from Android's installer. Not reachable by other apps. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { heard?.invoke(i) }
    companion object { var heard: ((Intent) -> Unit)? = null }
}
