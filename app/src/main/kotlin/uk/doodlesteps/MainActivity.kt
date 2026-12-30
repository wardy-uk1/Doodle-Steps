package uk.doodlesteps

import android.app.Activity
import android.app.PendingIntent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.provider.Settings
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import android.content.ContentValues
import android.content.Intent
import android.graphics.*
import android.os.*
import android.provider.MediaStore
import android.view.*
import java.io.File
import java.util.concurrent.Executors

/** Connects the app to Android: the window, pen input, photo picker and storage. */
class MainActivity : Activity(), Host {
    private lateinit var app: App; private lateinit var view: Pad
    private val main = Handler(Looper.getMainLooper()); private val worker = Executors.newSingleThreadExecutor()
    private var picked: ((Bitmap?) -> Unit)? = null
    override val dir: File get() = filesDir
    override val font: Typeface by lazy { Typeface.createFromAsset(assets, "Andika-Regular.ttf") }
    override val bold: Typeface by lazy { Typeface.createFromAsset(assets, "Andika-Bold.ttf") }
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); volumeControlStream = android.media.AudioManager.STREAM_MUSIC; voice.start()
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
        app = App(this); view = Pad(); setContentView(view); view.requestFocus(); app.screen.shown()
    }
    override fun onWindowFocusChanged(f: Boolean) { super.onWindowFocusChanged(f); if (f) fullScreen() }
    @Suppress("DEPRECATION")
    private fun fullScreen() {
        if (Build.VERSION.SDK_INT >= 30) { window.setDecorFitsSystemWindows(false); window.insetsController?.let { it.hide(WindowInsets.Type.systemBars()); it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE } }
        else window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }
    override fun onResume() { super.onResume(); app.lookForUpdate(); app.shelf.catchUp(); voice.recheck(); waiting?.let { w -> waiting = null; if (packageManager.canRequestPackageInstalls()) w() else installDone?.invoke("Android needs your permission first. Press Update to try again.") } }
    override fun onDestroy() { InstallReceiver.heard = null; voice.end(); super.onDestroy() }
    override fun onPause() { super.onPause(); hush(); app.pause() }
    @Deprecated("Deprecated in Java") override fun onBackPressed() = app.back()

    override fun asset(name: String) = assets.open(name).bufferedReader().use { it.readText() }
    override fun invalidate() { if (::view.isInitialized) view.invalidate() }
    override fun later(ms: Long, f: () -> Unit) { main.postDelayed(f, ms) }
    override fun background(work: () -> Unit) { worker.execute { try { work() } catch (e: Exception) { android.util.Log.e("DoodleSteps", "background work failed", e) } } }
    override fun ui(f: () -> Unit) { main.post(f) }
    override fun now() = System.currentTimeMillis()
    override fun getFlag(k: String, d: Boolean) = prefs.getBoolean(k, d)
    override fun setFlag(k: String, v: Boolean) { prefs.edit().putBoolean(k, v).apply() }
    // ---- updates from GitHub
    private val net = Executors.newSingleThreadExecutor(); private var waiting: (() -> Unit)? = null; private var installDone: ((String) -> Unit)? = null
    override val version: String get() = packageManager.getPackageInfo(packageName, 0).versionName ?: "0"
    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 30000; setRequestProperty("User-Agent", "DoodleSteps/$version") }
    override fun findUpdate(done: (Update?, String?) -> Unit) = net.execute {
        var u: Update? = null; var e: String? = null
        try { val h = open(Updates.LATEST); h.setRequestProperty("Accept", "application/vnd.github+json")
            when (h.responseCode) { 200 -> u = Updates.read(h.inputStream.bufferedReader().use { it.readText() }, version); 404 -> e = "No versions have been released yet."; else -> e = "GitHub is busy. Try again later." }; h.disconnect()
        } catch (x: java.io.IOException) { e = "No internet. Check the wifi and try again." } catch (x: Exception) { android.util.Log.e("DoodleSteps", "update check failed", x); e = "The check didn't work. Try again later." }
        ui { done(u, e) }
    }
    override fun install(u: Update, progress: (Int) -> Unit, done: (String) -> Unit) {
        installDone = done
        if (!packageManager.canRequestPackageInstalls()) {
            waiting = { install(u, progress, done) }
            try { startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))) } catch (e: Exception) { waiting = null; done("Allow Doodle Steps to install apps in the tablet's settings, then try again.") }
            return
        }
        net.execute {
            val f = File(cacheDir, "update.apk")
            try {
                val h = open(u.url); if (h.responseCode != 200) throw java.io.IOException("answer ${h.responseCode}"); val total = if (u.size > 0) u.size else h.contentLengthLong
                val sum = MessageDigest.getInstance("SHA-256"); var n = 0L; var last = -1
                h.inputStream.use { i -> f.outputStream().use { o -> val buf = ByteArray(65536); while (true) { val r = i.read(buf); if (r < 0) break; o.write(buf, 0, r); sum.update(buf, 0, r); n += r; val p = if (total > 0) (n * 100 / total).toInt().coerceAtMost(100) else 0; if (p != last) { last = p; ui { progress(p) } } } } }
                val hex = sum.digest().joinToString("") { "%02x".format(it) }
                if ((u.size > 0 && n != u.size) || (u.sha256 != null && !u.sha256.equals(hex, true)) || packageManager.getPackageArchiveInfo(f.path, 0)?.packageName != packageName) { ui { done("The download was damaged. Try again.") }; return@execute }
                ui { app.pause() }                                   // save the drawing before Android restarts the app
                InstallReceiver.heard = { i -> heard(i) }
                val pi = packageManager.packageInstaller; val id = pi.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(packageName); setSize(n) })
                pi.openSession(id).use { s -> s.openWrite("DoodleSteps", 0, n).use { o -> f.inputStream().use { it.copyTo(o) }; s.fsync(o) }
                    s.commit(PendingIntent.getBroadcast(this, id, Intent(this, InstallReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0).intentSender) }
            } catch (e: java.io.IOException) { ui { done("The download stopped. Check the wifi and try again.") } } catch (e: Exception) { android.util.Log.e("DoodleSteps", "update failed", e); ui { done("The update didn't install. Try again.") } } finally { f.delete() }
        }
    }
    @Suppress("DEPRECATION")
    private fun heard(i: Intent) {
        when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> { val ask = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT); if (ask != null) startActivity(ask); installDone?.invoke("Press Update when Android asks.") }
            PackageInstaller.STATUS_SUCCESS -> installDone?.invoke("Updated.")
            PackageInstaller.STATUS_FAILURE_ABORTED -> installDone?.invoke("The update was cancelled.")
            PackageInstaller.STATUS_FAILURE_STORAGE -> installDone?.invoke("The tablet is full. Free some space and try again.")
            else -> { android.util.Log.e("DoodleSteps", "install: " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)); installDone?.invoke("Android couldn't install the update.") }
        }
    }
    // ---- voice
    private var tts: android.speech.tts.TextToSpeech? = null
    private val mouth = object : Mouth {
        override fun engines(): List<String?> { val i = Intent(android.speech.tts.TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE); val mine = android.provider.Settings.Secure.getString(contentResolver, "tts_default_synth"); return listOf<String?>(null) + packageManager.queryIntentServices(i, 0).map { it.serviceInfo.packageName }.distinct().filter { it != mine } }
        override fun open(engine: String?, ready: (Boolean) -> Unit) {
            val t = android.speech.tts.TextToSpeech(this@MainActivity, { ok -> ready(ok == android.speech.tts.TextToSpeech.SUCCESS) }, engine); tts = t
            t.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(id: String) { runOnUiThread { voice.started(id) } }
                override fun onDone(id: String) { runOnUiThread { voice.started(id) } }
                @Deprecated("") override fun onError(id: String) { runOnUiThread { voice.failed(id) } }
                override fun onError(id: String, code: Int) { android.util.Log.w("DoodleSteps", "voice error $code"); runOnUiThread { voice.failed(id) } }
            })
        }
        private fun set(l: String): java.util.Locale? { val t = tts ?: return null; for (loc in listOf(java.util.Locale(l, if (l == "en") "GB" else l.uppercase()), java.util.Locale(l))) if (t.setLanguage(loc) >= 0) return loc; return null }
        override fun voices(lang: String): List<Any?> = try { val loc = set(lang); if (loc == null) emptyList() else { val three = java.util.Locale(lang).isO3Language; val land = if (lang == "en") "GB" else lang.uppercase(); val land3 = java.util.Locale(lang, land).isO3Country
            (tts?.voices ?: emptySet()).filter { (it.locale.language == lang || it.locale.language == three) && !it.isNetworkConnectionRequired && "notInstalled" !in (it.features ?: emptySet()) }.sortedWith(compareByDescending<android.speech.tts.Voice> { it.locale.country == land || it.locale.country == land3 }.thenByDescending { it.quality }).take(2) + listOf<Any?>(null) } } catch (e: Exception) { android.util.Log.w("DoodleSteps", "voices", e); listOf(null) }
        override fun use(lang: String, voice: Any?): Boolean = try { val ok = set(lang) != null; if (ok && voice != null) tts?.voice = voice as android.speech.tts.Voice; tts?.setSpeechRate(.9f); ok } catch (e: Exception) { android.util.Log.w("DoodleSteps", "voice setup", e); false }
        override fun speak(text: String, id: String) = try { tts?.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, id) == android.speech.tts.TextToSpeech.SUCCESS } catch (e: Exception) { false }
        override fun stop() { try { tts?.stop() } catch (e: Exception) { } }
        override val talking get() = try { tts?.isSpeaking == true } catch (e: Exception) { false }
        override fun close() { try { tts?.shutdown() } catch (e: Exception) { }; tts = null }
    }
    private val voice: Voice = Voice(mouth, { ms, go -> later(ms) { go() } }) { app.noVoice() }
    override val hasVoice get() = voice.has
    override val speaking get() = voice.busy
    override val turnedDown get() = (getSystemService(AUDIO_SERVICE) as android.media.AudioManager).getStreamVolume(android.media.AudioManager.STREAM_MUSIC) == 0
    override fun speakIn(code: String) { voice.language(code) }
    override fun voiceSettings(): Boolean {
        for (i in listOf(Intent("com.android.settings.TTS_SETTINGS"), Intent(android.speech.tts.TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA))) try { startActivity(i); return true } catch (e: Exception) { android.util.Log.w("DoodleSteps", "voice settings", e) }
        return false
    }
    override fun askText(title: String, about: String, now: String, done: (String) -> Unit) {
        val e = android.widget.EditText(this); e.setText(now); e.setSelection(now.length); e.minLines = 5; e.maxLines = 9; e.gravity = android.view.Gravity.TOP
        e.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        val pad = (20 * resources.displayMetrics.density).toInt(); val box = android.widget.FrameLayout(this); box.setPadding(pad, 0, pad, 0); box.addView(e)
        android.app.AlertDialog.Builder(this).setTitle(title).setMessage(about).setView(box).setPositiveButton(Lang.t("Done")) { _, _ -> done(e.text.toString()) }.setNegativeButton(Lang.t("Back"), null).show()
    }
    override fun say(text: String) = voice.say(text)
    override fun hush() = voice.hush()
    override fun leave() { moveTaskToBack(true) }

    override fun pickPhoto(done: (Bitmap?) -> Unit) {
        picked = done
        val i = if (Build.VERSION.SDK_INT >= 33) Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*") else Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
        try { startActivityForResult(i, 7) } catch (e: Exception) { try { startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 7) } catch (e2: Exception) { picked = null } }
    }
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(code: Int, result: Int, data: Intent?) {
        val cb = picked ?: return; picked = null; val uri = data?.data; if (code != 7 || result != RESULT_OK || uri == null) return
        background {
            val b = try { ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { d, info, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val big = maxOf(info.size.width, info.size.height); if (big > 1600) d.setTargetSize(maxOf(1, info.size.width * 1600 / big), maxOf(1, info.size.height * 1600 / big)) } } catch (e: Exception) { null }
            ui { cb(b) }
        }
    }
    override fun keep(id: String, png: File): Boolean {
        val r = contentResolver; val old = prefs.getString("photo_$id", null)?.let { Uri.parse(it) }
        if (old != null) try {
            val there = r.query(old, arrayOf(MediaStore.Images.Media._ID), null, null, null)?.use { it.moveToFirst() } == true
            if (there) { r.openOutputStream(old, "wt")!!.use { o -> png.inputStream().use { it.copyTo(o) } }; return true }
        } catch (e: Exception) { android.util.Log.w("DoodleSteps", "old copy can't be changed, making a new one", e) }
        var u: Uri? = null
        return try {
            val name = "Doodle " + java.text.SimpleDateFormat("yyyy-MM-dd HH.mm.ss", java.util.Locale.UK).format(java.util.Date(id.toLongOrNull() ?: now())) + ".png"
            u = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, name); put(MediaStore.Images.Media.MIME_TYPE, "image/png"); put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Doodle Steps"); put(MediaStore.Images.Media.IS_PENDING, 1) })!!
            r.openOutputStream(u)!!.use { o -> png.inputStream().use { it.copyTo(o) } }
            r.update(u, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null); prefs.edit().putString("photo_$id", u.toString()).apply(); true
        } catch (e: Exception) { android.util.Log.e("DoodleSteps", "copy to Photos failed", e); u?.let { try { r.delete(it, null, null) } catch (e2: Exception) {} }; false }
    }

    inner class Pad : View(this@MainActivity) {
        init { isFocusable = true; contentDescription = "Doodle Steps drawing screen" }
        override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = app.size(w, h)
        override fun onDraw(c: Canvas) = app.draw(c)
        private fun kind(e: MotionEvent, i: Int) = when (e.getToolType(i)) {
            MotionEvent.TOOL_TYPE_ERASER -> Kind.ERASER
            MotionEvent.TOOL_TYPE_STYLUS -> if (e.buttonState and (MotionEvent.BUTTON_STYLUS_PRIMARY or MotionEvent.BUTTON_STYLUS_SECONDARY) != 0) Kind.ERASER else Kind.PEN
            MotionEvent.TOOL_TYPE_MOUSE -> Kind.PEN
            else -> Kind.FINGER
        }
        private fun send(a: Act, e: MotionEvent, i: Int) { val k = kind(e, i); app.ptr(a, e.getPointerId(i), e.getX(i), e.getY(i), if (k == Kind.FINGER) .5f else e.getPressure(i).coerceIn(0f, 1f), k) }
        override fun onHoverEvent(e: MotionEvent): Boolean { if (e.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS) app.penNear(); return true }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            val i = e.actionIndex
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> { if (kind(e, i) != Kind.FINGER) requestUnbufferedDispatch(e); send(Act.DOWN, e, i) }
                MotionEvent.ACTION_MOVE -> {
                    for (p in 0 until e.pointerCount) { val k = kind(e, p); val id = e.getPointerId(p)
                        if (k != Kind.FINGER) for (h in 0 until e.historySize) app.ptr(Act.MOVE, id, e.getHistoricalX(p, h), e.getHistoricalY(p, h), e.getHistoricalPressure(p, h).coerceIn(0f, 1f), k)
                        send(Act.MOVE, e, p) }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> send(if (e.flags and 0x20 != 0) Act.CANCEL else Act.UP, e, i)   // 0x20: Android decided this was a palm
                MotionEvent.ACTION_CANCEL -> for (p in 0 until e.pointerCount) send(Act.CANCEL, e, p)
            }
            return true
        }
    }
}
