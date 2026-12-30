package uk.doodlesteps

import android.graphics.*
import java.io.File
import kotlin.math.*

/** Everything the app needs from Android, so the rest can be run and tested without a tablet. */
interface Host {
    val dir: File
    val font: Typeface
    val bold: Typeface
    fun asset(name: String): String
    fun invalidate()
    fun later(ms: Long, f: () -> Unit)
    fun background(work: () -> Unit)      // one at a time, in order
    fun ui(f: () -> Unit)
    fun now(): Long
    fun getFlag(k: String, d: Boolean): Boolean
    fun setFlag(k: String, v: Boolean)
    fun pickPhoto(done: (Bitmap?) -> Unit)
    /** Puts a drawing in the tablet's Photos, replacing the last copy of the same one. Call in the background. */
    fun keep(id: String, png: File): Boolean
    fun leave()
    /** Lets a grown-up type something in. */
    fun askText(title: String, about: String, now: String, done: (String) -> Unit)
    /** Reads out loud with the tablet's own voice. */
    fun say(text: String)
    fun hush()
    /** False when the tablet has no voice to use. */
    val hasVoice: Boolean
    /** True until it has finished saying the last thing. */
    val speaking: Boolean
    /** True when the tablet's sound is right down. */
    val turnedDown: Boolean
    /** Changes the language of the voice. hasVoice then says whether the tablet has one for it. */
    fun speakIn(code: String)
    /** Opens the tablet's own voice settings. False if they can't be opened. */
    fun voiceSettings(): Boolean
    val version: String
    /** Looks for a newer version. The second value says what went wrong, if anything did. */
    fun findUpdate(done: (Update?, String?) -> Unit)
    /** Downloads it and hands it to Android to install. Finishes with a message to show. */
    fun install(u: Update, progress: (Int) -> Unit, done: (String) -> Unit)
}

/** The languages. Everything is written in English in the code and looked up here when it is drawn or spoken. */
object Lang {
    val all = listOf("en" to "English", "fr" to "Français", "es" to "Español", "de" to "Deutsch", "it" to "Italiano", "pl" to "Polski", "pt" to "Português", "ro" to "Română", "tr" to "Türkçe")
    var code = "en"; private set
    val name get() = all.first { it.first == code }.second
    private var words: Map<String, String> = emptyMap()
    private val abc = mapOf("fr" to "aàâbcçdeéèêëfghiîïjklmnoôœpqrstuùûvwxyz", "es" to "aábcdeéfghiíjklmnñoópqrstuúüvwxyz", "de" to "aäbcdefghijklmnoöpqrsßtuüvwxyz", "it" to "aàbcdeéèfghiìjklmnoòpqrstuùvwxyz", "pl" to "aąbcćdeęfghijklłmnńoóprsśtuwyzźż", "pt" to "aáâãàbcçdeéêfghiíjklmnoóôõpqrstuúvwxyz", "ro" to "aăâbcdefghiîjklmnopqrsștțuvwxyz", "tr" to "abcçdefgğhıijklmnoöprsştuüvyz")
    fun load(host: Host, to: String) {
        code = if (all.any { it.first == to }) to else "en"
        words = if (code == "en") emptyMap() else host.asset("$code.txt").lineSequence().filter { '\t' in it }.associate { it.substringBefore('\t') to it.substringAfter('\t') }
    }
    /** Only used by the tests, to find words nobody translated. */
    var missing: ((String) -> Unit)? = null
    fun t(s: String, vararg a: String): String {
        var r = words[s]
        if (r == null && words.isNotEmpty()) {
            // "Big A", "Write é", "First the 1": the letter or number itself stays as it is
            val n = s.length; if (n > 2 && s[n - 2] == ' ') r = words[s.substring(0, n - 1) + "{0}"]?.replace("{0}", s.substring(n - 1))
            if (r == null) missing?.invoke(s)
        }
        var o = r ?: s; if (a.isNotEmpty()) o = o.replace("{0}", a[0]); return o
    }
    /** A step's words. A few mean something else on one picture, such as the cup of an acorn. */
    fun step(p: Pic, s: Step) = words[p.name + ">" + s.caption] ?: if (p.group == "My photos") s.caption.let { words[it] ?: it } else t(s.caption)
    /** Puts letters in the order of that language's alphabet. */
    fun order(p: Pic): Int = abc[code]?.indexOf(p.name.last()) ?: 0
}

object Pal {
    val mat = Color.rgb(0x1F, 0x6F, 0x68); val matDark = Color.rgb(0x17, 0x57, 0x52); val matLine = Color.argb(46, 255, 255, 255)
    val ink = Color.rgb(0x1E, 0x2A, 0x4A); val paper = Color.WHITE; val rule = Color.rgb(0x7F, 0xB4, 0xC9); val shade = Color.argb(70, 0, 20, 20)
    val sun = Color.rgb(0xFF, 0xC9, 0x3C); val tomato = Color.rgb(0xD9, 0x3F, 0x2B); val leaf = Color.rgb(0x1F, 0x8A, 0x5B)
    val soft = Color.rgb(0xE3, 0xEE, 0xEC); val grey = Color.rgb(0x5B, 0x68, 0x78)
    val simple = intArrayOf(c(0x1E2A4A), c(0xE0392B), c(0xFF8A1F), c(0xFFC93C), c(0x7CC242), c(0x1F8A5B), c(0x39B7E8), c(0x2B62C9), c(0x8A56C9), c(0xF277AE), c(0x8A5A33), c(0xF2BE98), c(0x8E99A8), c(0xFFFFFF))
    private fun c(v: Int) = v or (0xFF shl 24)
}

const val DW = 1800; const val DH = 1350        // drawing size in pixels
const val PW = 800f; const val PH = 600f         // picture (tracing) units
const val P2D = DW / PW

class Step(val caption: String, val raw: List<String>) { val paths by lazy { raw.map { parsePath(it) } } }   // lines are only worked out when needed
class Pic(val id: String, val name: String, val group: String, val level: Int, val steps: List<Step>, val langs: String = "") {
    /** A detailed page: its many lines are in a file of their own, and it opens ready to colour. */
    val page get() = steps[0].raw[0].startsWith("@")
    /** "fr,es": only in those languages. "-tr": in all but that one. */
    fun isFor(code: String) = langs.isEmpty() || (code in langs.removePrefix("-").split(",")) != langs.startsWith("-")
}

fun parsePath(s: String): Path {
    val p = Path(); val v = FloatArray(6); var k = 0; var cmd = ' '; var i = 0; val n = s.length
    while (i < n) {
        val ch = s[i]
        if (ch == 'Z') { p.close(); i++; continue }
        if (ch == 'M' || ch == 'L' || ch == 'C') { cmd = ch; k = 0; i++; continue }
        if (ch != '-' && ch != '.' && ch !in '0'..'9') { i++; continue }
        val neg = ch == '-'; if (neg) i++
        var x = 0f; var d = 0f
        while (i < n) { val q = s[i]; if (q == '.') d = 1f else if (q in '0'..'9') { x = x * 10 + (q - '0'); d *= 10 } else break; i++ }
        if (d > 1) x /= d
        v[k++] = if (neg) -x else x
        if (cmd == 'C') { if (k == 6) { p.cubicTo(v[0], v[1], v[2], v[3], v[4], v[5]); k = 0 } }
        else if (k == 2) { if (cmd == 'M') { p.moveTo(v[0], v[1]); cmd = 'L' } else p.lineTo(v[0], v[1]); k = 0 }
    }
    return p
}

fun parsePics(text: String): List<Pic> {
    val out = ArrayList<Pic>(); var head: List<String>? = null; var steps = ArrayList<Step>(); var cap = ""; var raw = ArrayList<String>()
    fun endStep() { if (raw.isNotEmpty()) steps.add(Step(cap, raw)); raw = ArrayList() }
    fun endPic() { endStep(); head?.let { if (steps.isNotEmpty()) out.add(Pic(it[0], it[1], it[2], it[3].toInt(), steps, it.getOrElse(4) { "" })) }; steps = ArrayList() }
    for (l in text.lineSequence()) when {
        l.isBlank() -> {}
        l[0] == '#' -> { endPic(); head = l.substring(1).split("|") }
        l[0] == '=' -> { endStep(); cap = l.substring(1) }
        else -> raw.add(l)
    }
    endPic(); return out
}

/** "a cat", "an owl", "sunglasses", "Earth", "some popcorn", "a Christmas tree" */
private val some = setOf("Sunshine", "Popcorn", "Toast", "Broccoli", "Sushi", "Spaghetti", "Coral", "Cheese", "Sweetcorn", "Hot Chocolate", "Treasure Under the Sea", "Bowling", "Golf", "Rice and Curry", "Bubble Tea", "Orange Juice", "Garlic", "Candyfloss")
private val proper = setOf("Earth", "T-Rex", "Christmas", "Easter", "Diwali", "Valentine", "Lunar", "New", "Year", "Father", "Dutch", "3D", "A")
private val places = setOf("Big Ben", "Tower Bridge", "Buckingham Palace", "Stonehenge", "Edinburgh Castle", "Mount Fuji", "Niagara Falls")
private val thePlaces = setOf("London Eye", "Eiffel Tower", "Arc de Triomphe", "Leaning Tower of Pisa", "Colosseum", "Parthenon", "Brandenburg Gate", "Great Sphinx", "Taj Mahal", "Great Wall of China", "Sydney Opera House", "Statue of Liberty", "Golden Gate Bridge", "Grand Canyon", "Easter Island Heads")
fun named(n: String): String {
    if (n in places) return n; if (n in thePlaces) return "the $n"; if (n == "A Room" || n == "Road to the Mountains" || n.startsWith("Stack of ")) return "a " + n.lowercase().removePrefix("a ")
    val w = n.split(" ").joinToString(" ") { if (it in proper) it else it.lowercase() }; if (n == "Earth" || n == "Father Christmas") return n
    if (n == "Golf" || n == "Bowling") return "a game of $w"; if (n in some) return "some $w"
    if (n.startsWith("The ")) return w
    val many = w.endsWith("s") && !w.endsWith("us") && !w.endsWith("ss") && !w.endsWith("ops") || n in setOf("Peas in a Pod", "Clam and Pearl", "Pets Together", "Dinner Time", "Two Dice")
    return if (many) w else (if (w[0].lowercaseChar() in "aeiou" && !w.startsWith("uni") && !w.startsWith("one")) "an " else "a ") + w
}

fun picText(p: Pic) = buildString {
    append("#${p.id}|${p.name}|${p.group}|${p.level}${if (p.langs.isEmpty()) "" else "|" + p.langs}\n")
    for (s in p.steps) { append("=${s.caption}\n"); s.raw.forEach { append(it).append('\n') } }
}

class Sticker(val name: String, val parts: List<Pair<Int, Path>>) {
    fun draw(c: Canvas, x: Float, y: Float, size: Float, p: Paint) {
        c.save(); c.translate(x - size / 2, y - size / 2); c.scale(size / 100, size / 100)
        p.reset(); p.isAntiAlias = true
        for ((col, path) in parts) { p.color = col; c.drawPath(path, p) }
        c.restore()
    }
}
fun parseStickers(t: String): List<Sticker> {
    val out = ArrayList<Sticker>(); var name = ""; var parts = ArrayList<Pair<Int, Path>>()
    fun end() { if (parts.isNotEmpty()) out.add(Sticker(name, parts)); parts = ArrayList() }
    for (l in t.lineSequence()) if (l.isNotBlank()) {
        if (l[0] == '#' && !l.contains(" M")) { end(); name = l.substring(1) }
        else { val k = l.indexOf(' '); parts.add(Color.parseColor(l.substring(0, k)) to parsePath(l.substring(k + 1))) }
    }
    end(); return out
}

enum class Kind { PEN, ERASER, FINGER }
enum class Act { DOWN, MOVE, UP, CANCEL }
class Ptr(val act: Act, val id: Int, val x: Float, val y: Float, val pressure: Float, val kind: Kind, val palm: Boolean = false)

fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
