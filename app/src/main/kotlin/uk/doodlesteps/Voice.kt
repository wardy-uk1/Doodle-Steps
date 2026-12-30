package uk.doodlesteps

/** What the tablet's speaking part can do. Android's own is in MainActivity; the tests have a pretend one. */
interface Mouth {
    /** The speaking apps to try, best first. null is whichever the tablet is set to. */
    fun engines(): List<String?>
    fun open(engine: String?, ready: (Boolean) -> Unit)
    /** Voices for a language, best first. null is the speaking app's own choice. Empty when it can't speak it. */
    fun voices(lang: String): List<Any?>
    fun use(lang: String, voice: Any?): Boolean
    fun speak(text: String, id: String): Boolean
    fun stop()
    val talking: Boolean
    fun close()
}

/**
 * Makes sure words really are heard. Android can quietly shut the speaking part down, or offer a voice that makes no sound,
 * so when nothing starts we open it again, then try the other voices, then the other speaking apps, before giving up.
 */
class Voice(private val mouth: Mouth, private val later: (Long, () -> Unit) -> Unit, private val gaveUp: () -> Unit) {
    var has = true; private set
    private var lang = "en"; private var open = false; private var opening = 0; private var round = 0; private var engine = 0; private var pick = 0; private var tries = 0; private var id = 0; private var want: String? = null; private var stopping = false
    private var list: List<Any?> = emptyList(); private var apps: List<String?> = listOf(null)
    val busy get() = want != null || (open && mouth.talking)
    fun start() { if (opening == 0) reopen() }
    private fun reopen() { val r = ++round; open = false; opening = r; mouth.close(); apps = mouth.engines().ifEmpty { listOf(null) }
        // later, because a missing speaking app answers before open() has even returned
        mouth.open(apps[engine.coerceIn(apps.indices)]) { ok -> later(0) { if (opening == r) { opening = 0; open = ok; setUp(); go() } } }
        later(8000) { if (opening == r) { opening = 0; open = false; setUp(); if (want != null) next() } } }
    private fun setUp() { list = if (open) mouth.voices(lang) else emptyList(); if (pick !in list.indices) pick = 0; has = list.isNotEmpty() && mouth.use(lang, list[pick]) }
    fun language(l: String) { lang = l; pick = 0; tries = 0; if (open) setUp() }
    /** Back from the tablet's settings, perhaps with a new voice. */
    fun recheck() { if (!has && opening == 0) { engine = 0; pick = 0; reopen() } }
    fun say(t: String) { want = t; stopping = false; tries = 0; go() }
    /** Waits a moment before stopping, as some tablets lose words that come straight after a stop. */
    fun hush() { want = null; stopping = true; later(0) { if (stopping) { stopping = false; if (open) mouth.stop() } } }
    private fun go() { val t = want ?: return; if (opening != 0) return; if (!open) { if (tries++ == 0) reopen() else next(); return }; if (!has) { next(); return }
        val me = ++id; if (!mouth.speak(t, "$me")) trouble() else later(6000) { if (id == me && want != null) trouble() } }
    fun started(i: String) { if (i == "$id") { want = null; tries = 0 } }
    fun failed(i: String) { if (i == "$id" && want != null) trouble() }
    private fun trouble() { if (want == null) return; id++; if (tries++ == 0) reopen() else if (pick + 1 < list.size) { pick++; has = mouth.use(lang, list[pick]); go() } else next() }
    private fun next() { pick = 0; tries = 1; if (engine + 1 < apps.size) { engine++; reopen() } else { engine = 0; tries = 0; want = null; has = false; open = false; gaveUp() } }
    fun end() { round++; opening = 0; want = null; open = false; mouth.close() }
}
