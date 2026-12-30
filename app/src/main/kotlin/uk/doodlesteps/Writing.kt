package uk.doodlesteps

import android.graphics.*
import kotlin.math.*

/** Looks at a line of writing and picks one thing that went well and one to try next. */
object Judge {
    const val BW = 800
    class Result(val stars: Int, val good: String, val tip: String?, val back: Map<Int, IntArray> = emptyMap(), val match: Float = 0f, val notes: String = "")
    /** Ink in one band of the page: `base` is how far down the band the writing line is. */
    class Band(val h: Int, val base: Float, val xh: Float, val ink: BooleanArray) { fun at(x: Int, y: Int) = x in 0 until BW && y in 0 until h && ink[y * BW + x] }
    fun draw(w: Hand.Word, x0: Float, h: Int, base: Float, xh: Float, thick: Float): BooleanArray {
        val b = Bitmap.createBitmap(BW, h, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.translate(x0, base); c.scale(xh, -xh); val p = Kit.pagePen(thick / xh); for (m in w.moves) c.drawPath(m.path, p); return bits(b) }
    fun bits(b: Bitmap): BooleanArray { val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height); return BooleanArray(px.size) { px[it] ushr 24 > 90 } }
    private fun span(a: BooleanArray, h: Int, from: Int = 0, to: Int = BW): IntArray? { var lo = to; var hi = -1; for (y in 0 until h) for (x in from until to) if (a[y * BW + x]) { if (x < lo) lo = x; if (x > hi) hi = x }; return if (hi < 0) null else intArrayOf(lo, hi) }
    /** Spreads the ink outwards, so that near enough counts. */
    private fun fat(a: BooleanArray, h: Int, r: Int): BooleanArray { val m = BooleanArray(a.size); val o = BooleanArray(a.size)
        for (y in 0 until h) { var last = -9999; for (x in 0 until BW) { if (a[y * BW + x]) last = x; if (x - last <= r) m[y * BW + x] = true }; last = 9999999; for (x in BW - 1 downTo 0) { if (a[y * BW + x]) last = x; if (last - x <= r) m[y * BW + x] = true } }
        for (x in 0 until BW) { var last = -9999; for (y in 0 until h) { if (m[y * BW + x]) last = y; if (y - last <= r) o[y * BW + x] = true }; last = 9999999; for (y in h - 1 downTo 0) { if (m[y * BW + x]) last = y; if (last - y <= r) o[y * BW + x] = true } }; return o }
    /** How well two bits of writing agree once they are stretched to the same width. */
    private fun agree(ink: BooleanArray, i: IntArray, model: BooleanArray, m: IntArray, h: Int, r: Int): Float {
        val fi = fat(ink, h, r); val fm = fat(model, h, r); val iw = max(1, i[1] - i[0]); val mw = max(1, m[1] - m[0]); var a = 0; var ah = 0; var b = 0; var bh = 0
        for (y in 0 until h) { for (x in m[0]..m[1]) if (model[y * BW + x]) { a++; val t = (x - m[0]) / mw.toFloat(); if (fi[y * BW + i[0] + (t * iw).toInt()]) ah++ }
            for (x in i[0]..i[1]) if (ink[y * BW + x]) { b++; val t = (x - i[0]) / iw.toFloat(); if (fm[y * BW + m[0] + (t * mw).toInt()]) bh++ } }
        return min(ah / max(1, a).toFloat(), bh / max(1, b).toFloat())
    }
    /** Closed shapes, such as the round part of an a or a d. */
    fun holes(a: BooleanArray, h: Int, small: Int): Int = gaps(a, h, small).size
    /** Where they are: the left and right edge of each. */
    private fun gaps(a: BooleanArray, h: Int, small: Int): List<IntArray> { val seen = BooleanArray(a.size); val st = IntArray(a.size); val n = ArrayList<IntArray>()
        for (s in a.indices) { if (a[s] || seen[s]) continue; var top = 0; st[top++] = s; seen[s] = true; var size = 0; var edge = false; var lo = BW; var hi = -1
            while (top > 0) { val i = st[--top]; size++; val x = i % BW; val y = i / BW; if (x < lo) lo = x; if (x > hi) hi = x; if (x == 0 || y == 0 || x == BW - 1 || y == h - 1) edge = true
                if (x > 0 && !a[i - 1] && !seen[i - 1]) { seen[i - 1] = true; st[top++] = i - 1 }; if (x < BW - 1 && !a[i + 1] && !seen[i + 1]) { seen[i + 1] = true; st[top++] = i + 1 }; if (y > 0 && !a[i - BW] && !seen[i - BW]) { seen[i - BW] = true; st[top++] = i - BW }; if (y < h - 1 && !a[i + BW] && !seen[i + BW]) { seen[i + BW] = true; st[top++] = i + BW } }
            if (!edge && size >= small) n.add(intArrayOf(lo, hi)) }
        return n }
    fun look(b: Band, w: Hand.Word, x0: Float, text: String, slots: Boolean): Result? {
        val h = b.h; val xh = b.xh; val i = span(b.ink, h) ?: return null; val model = draw(w, x0, h, b.base, xh, 6f); val m = span(model, h) ?: return null
        val count = b.ink.count { it }; if (count < model.count { it } * .12f) return null
        if (count > draw(w, x0, h, b.base, xh, xh * .115f).count { it } * 2.1f) return Result(1, "Good try!", "Go slowly, and look at each letter.", notes = "scribble")
        val bad = backwards(b, w, x0, text, slots); if (bad.isNotEmpty()) return Result(1, "Look at the red one.", cue(text.filter { it != ' ' }[bad.keys.first()]), bad, notes = "backwards")
        val match = agree(b.ink, i, model, m, h, max(4, (xh * .27f).toInt()))
        val iw = max(1, i[1] - i[0]).toFloat(); val mw = max(1, m[1] - m[0]).toFloat(); val step = max(4, (xh * .5f).toInt()); var line = 0f; var ln = 0; var size = 0f; var sn = 0; var big = 0f
        fun top(a: BooleanArray, x1: Int, x2: Int): Int { for (y in 0 until h) for (x in max(0, x1)..min(BW - 1, x2)) if (a[y * BW + x]) return y; return -1 }
        fun low(a: BooleanArray, x1: Int, x2: Int): Int { for (y in h - 1 downTo 0) for (x in max(0, x1)..min(BW - 1, x2)) if (a[y * BW + x]) return y; return -1 }
        var x = m[0]; while (x < m[1]) { val x2 = min(m[1], x + step); fun q(v: Int) = (i[0] + (v - m[0]) / mw * iw).toInt()
            val mt = top(model, x, x2); val ml = low(model, x, x2); val it = top(b.ink, q(x), q(x2)); val il = low(b.ink, q(x), q(x2))
            if (it >= 0 && mt >= 0) { if (abs(ml - b.base) < xh * .16f) { val d = min(1f, abs(il - b.base) / xh); line += d; ln++ }; if (abs(mt - (b.base - xh)) < xh * .16f) { val d = (b.base - xh - it) / xh; size += min(1f, abs(d)); big += d; sn++ } }
            x += step }
        val lineOff = if (ln == 0) 0f else line / ln; val sizeOff = if (sn == 0) 0f else size / sn; val small = (xh * xh * .035f).toInt().coerceAtLeast(8); val near = max(1, (xh * .04f).roundToInt()); val round = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD).sumOf { (if (it in "B8") 2 else if (it in "abdegopq0469ADOPQR") 1 else 0).toInt() }; val mh = min(round, holes(fat(model, h, near), h, small)); val ih = holes(fat(b.ink, h, near), h, small / 2); val wide = iw / mw
        val okLine = lineOff < .24f; val okSize = sizeOff < .3f; val okShut = mh == 0 || ih >= ceil(mh * .7f); val okWide = slots || wide in .7f..1.4f; val note = "match %.2f line %.2f size %.2f holes %d/%d wide %.2f".format(match, lineOff, sizeOff, ih, mh, wide)
        if (match < .4f) return Result(1, "Good try!", "Go slowly, and look at each letter.", match = match, notes = note)
        val passed = listOf(okLine, okSize, okShut, okWide).count { it }
        val good = if (okShut && mh > 0 && (passed < 4 || text.length % 2 == 0)) "Your round letters are nicely closed." else if (okLine) "Your letters sit well on the line." else if (okSize) "Your letters are a good, even size." else if (okWide) "Your spacing is just right." else "Good try!"
        val tip = if (!okLine) "Next, sit every letter on the line." else if (!okSize) (if (big < 0) "Next, make small letters reach the middle line." else "Next, keep small letters under the middle line.") else if (!okShut) "Next, close up the round letters, like a, d and o." else if (!okWide) (if (wide < 1) "Next, leave a little more room." else "Next, keep the letters closer together.") else null
        return Result(if (tip == null && match > .5f) 3 else if (passed >= 2) 2 else 1, if (tip == null) "Clear and easy to read!" else good, tip, match = match, notes = note)
    }
    /** Finds any b, d, p or q that is the wrong way round, and where it is. Only when each letter stands on its own, so we can be sure which is which. */
    private fun backwards(b: Band, w: Hand.Word, x0: Float, text: String, slots: Boolean): Map<Int, IntArray> {
        val chars = text.filter { it != ' ' }; if (chars.none { it in "bdpq" } || chars.length != w.boxes.size) return emptyMap(); val spans = ArrayList<IntArray>(); var from = -1; var last = -9
        for (x in 0 until BW) { if ((0 until b.h).any { b.at(x, it) }) { if (from < 0) from = x; last = x } else if (from >= 0 && x - last > 3) { spans.add(intArrayOf(from, last)); from = -1 } }; if (from >= 0) spans.add(intArrayOf(from, last))
        if (spans.size != chars.length) { if (!slots || chars[0] !in "bdpq") return stems(b, w, x0, chars); spans.clear(); w.boxes.forEach { r -> spans.add(intArrayOf(max(0, (x0 + r.left * b.xh - b.xh * .3f).toInt()), min(BW - 1, (x0 + r.right * b.xh + b.xh * .3f).toInt()))) } }
        val out = LinkedHashMap<Int, IntArray>()
        for ((n, ch) in chars.withIndex()) { if (ch !in "bdpq") continue; val s = spans[n]; var up = 0; var ux = 0L; var dn = 0; var dx = 0L; var lo = BW; var hi = -1
            for (y in 0 until b.h) for (x in s[0]..s[1]) if (b.at(x, y)) { if (y < b.base - b.xh * 1.3f) { up++; ux += x } else if (y > b.base + b.xh * .3f) { dn++; dx += x } else { lo = min(lo, x); hi = max(hi, x) } }
            val need = (b.xh * b.xh * .02f).toInt() + 3; if (hi - lo < b.xh * .3f) continue; val high = ch == 'b' || ch == 'd'; val main = if (high) up else dn; val other = if (high) dn else up; val at = (if (high) ux else dx) / max(1, main).toFloat(); val mid = (lo + hi) / 2f
            if (main < need) { if (other > need * 2) out[n] = s } else if ((ch == 'b' || ch == 'p') != (at < mid)) out[n] = s }
        return out
    }
    /** The same check when letters touch or join: is a tall (or hanging) line on the wrong side of its letter? Says nothing unless every other line is where it should be. */
    private fun stems(b: Band, w: Hand.Word, x0: Float, chars: String): Map<Int, IntArray> {
        val h = b.h; val model = draw(w, x0, h, b.base, b.xh, 6f); val m = span(model, h) ?: return emptyMap(); val i = span(b.ink, h) ?: return emptyMap(); val out = LinkedHashMap<Int, IntArray>()
        fun lines(a: BooleanArray, up: Boolean): List<Float> { val l = ArrayList<Float>(); var from = -1; var last = -9; val rows = if (up) 0 until (b.base - b.xh * 1.4f).toInt().coerceAtLeast(0) else (b.base + b.xh * .35f).toInt() until h
            for (x in 0..BW) { if (x < BW && rows.any { a[it * BW + x] }) { if (from < 0) from = x; last = x } else if (from >= 0 && (x - last > 3 || x == BW)) { l.add((from + last) / 2f); from = -1 } }; return l }
        val round = gaps(b.ink, h, (b.xh * b.xh * .08f).toInt())
        /** Which side of a line its round part is on: 1 right, -1 left, 0 can't tell. */
        fun side(x: Float): Int { val r = round.map { abs(it[0] - x) / b.xh }.minOrNull() ?: 9f; val l = round.map { abs(it[1] - x) / b.xh }.minOrNull() ?: 9f; return if (min(r, l) > .3f || abs(r - l) < .06f) 0 else if (r < l) 1 else -1 }
        for (up in listOf(true, false)) { val want = lines(model, up); val raw = lines(b.ink, up); val got = raw.map { m[0] + (it - i[0]) / max(1, i[1] - i[0]) * (m[1] - m[0]) }; if (want.isEmpty() || want.size != got.size) continue; val found = LinkedHashMap<Int, IntArray>(); var sure = true
            for (n in want.indices) { val off = (got[n] - want[n]) / b.xh; if (abs(off) < .3f) continue
                val c = chars.indices.firstOrNull { q -> val bx = w.boxes[q]; want[n] in x0 + bx.left * b.xh..x0 + bx.right * b.xh && chars[q] in (if (up) "bd" else "pq") }; val turn = if (c != null && chars[c] in "bp") .78f else -.78f
                if (c == null || abs(off - turn) > .4f || side(raw[n]) != (if (turn > 0) -1 else 1)) { sure = false; break }; val bx = w.boxes[c]; fun q(v: Float) = (i[0] + (v - m[0]) / max(1, m[1] - m[0]) * (i[1] - i[0])).toInt()
                found[c] = intArrayOf(q(x0 + bx.left * b.xh), q(x0 + bx.right * b.xh)) }
            if (sure) out.putAll(found) }
        return out
    }
    /** The same, for saying: letter names come out right when they are capitals. */
    fun aloud(ch: Char) = spoken(Lang.t(cue(ch)))
    private fun spoken(s: String) = s.replace(Regex("^([bdpq]) ?: ")) { it.groupValues[1].uppercase() + ". " }.replace(Regex("(?<![\\p{L}'])c(?![\\p{L}'])"), "C")
    fun aloud(r: Result): String { val t = r.tip?.let { Lang.t(it) } ?: ""; return Lang.t(r.good) + " " + if (r.back.isNotEmpty()) spoken(t) else if (r.tip?.startsWith("Next, close") == true) t.replace("a, d", "A, D").replace(Regex(" o(?=[ .])"), " O") else t }
    fun cue(ch: Char) = when (ch) { 'b' -> "b: tall line down first, then round to the right."; 'd' -> "d: start with a c, then go up tall."; 'p' -> "p: long line down first, then round to the right."; else -> "q: start with a c, then a long line down." }
}

/** The front page for writing: how, which hand, what age, and what to write. */
class WritingMenu(app: App) : Screen(app) {
    override fun shown() {}
    private fun pick(x0: Float, y: Float, w: Float, names: List<String>, on: Int, tap: (Int) -> Unit) = names.forEachIndexed { i, n -> btns.add(Btn(RectF(x0 + i * w, y, x0 + (i + 1) * w, y + 58), draw = { c, r, d -> if (i == 0) k.box(c, RectF(x0 - 5, y - 5, x0 + names.size * w + 5, y + 63), 18f, Pal.matDark); if (i == on || d) k.box(c, r, 14f, if (i == on) Color.WHITE else Pal.mat); k.text(c, n, r.centerX(), r.centerY(), 23f, if (i == on) Pal.ink else Color.WHITE, true, maxW = w - 16) }) { tap(i); refresh() }) }
    override fun layout() {
        btns.add(plate(20f, 20f, 180f, 62f, "back", "Back") { back() }); btns.add(plate(W - 200, 20f, 180f, 62f, if (app.voice) "voice" else "mute", if (app.voice) "Voice on" else "Voice off") { app.swapVoice { app.say("Writing") }; refresh() }); val m = W / 2
        pick(m - 530, 112f, 170f, listOf("Normal", "Joined"), if (app.joined) 1 else 0) { app.joined = it == 1 }
        pick(m - 140, 112f, 222f, listOf("Left hand", "Both hands", "Right hand"), app.hand) { app.hand = it }
        pick(m - 530, 200f, 170f, listOf("Age 5 to 7", "Age 7 to 9", "Age 9 to 11"), app.age) { app.age = it }
        if (app.joined) pick(m + 26, 200f, 250f, listOf("Plain tails", "Looped tails"), if (app.loops) 1 else 0) { app.loops = it == 1 }
        val en = app.words.sentences(app.age).isNotEmpty()
        val l = ArrayList<Triple<String, String, () -> Unit>>(); l.add(Triple("Letters", "Aa") { app.go(LetterPage(app)) }); l.add(Triple("b and d", "bd") { app.go(MixUps(app)) }); if (app.joined) l.add(Triple("Joins", "th") { app.go(Write(app, Write.Set("Joins", app.words.joins, true, true))) })
        l.add(Triple("Words", app.words.words(app.age).filter { it.length in 3..6 }.minByOrNull { it.length } ?: "word") { app.go(Write(app, Write.Set("Words", app.words.words(app.age).shuffled()))) }); if (en) l.add(Triple("Sentences", "I can.") { app.go(Write(app, Write.Set("Sentences", app.words.sentences(app.age).shuffled()))) }); l.add(Triple("My spellings", "1. 2. 3.") { app.go(Spellings(app)) })
        val cols = 3; val g = 24f; val rows = (l.size + 2) / cols; val w = min(356f, (W - 80 - 2 * g) / 3); val h = min(224f, (H - 300 - g * (rows - 1) - 24) / rows)
        l.forEachIndexed { i, (n, s, f) -> val r = i / cols; val inRow = min(cols, l.size - r * cols); val x = (W - inRow * w - (inRow - 1) * g) / 2 + (i - r * cols) * (w + g); val y = 296 + r * (h + g)
            btns.add(Btn(RectF(x, y, x + w, y + h), draw = { c, a, d -> c.save(); if (d) c.scale(.97f, .97f, a.centerX(), a.centerY()); k.sheet(c, a); glyphs(c, s, RectF(a.left + 30, a.top + 14, a.right - 30, a.bottom - 66)); k.text(c, n, a.centerX(), a.bottom - 34, 29f, Pal.ink, true, maxW = a.width() - 30); c.restore() }) { f() }) }
    }
    private fun glyphs(c: Canvas, s: String, r: RectF) = sample(app, k, c, s, r)
    companion object {
        /** A bit of handwriting on school lines, fitted into a box. */
        fun sample(app: App, k: Kit, c: Canvas, s: String, r: RectF, col: Int = Pal.ink, lines: Boolean = true) { val w = Hand.write(s, app.joined, app.loops); val xh = min(r.height() / 2.7f, r.width() / max(.6f, w.width)); val base = r.centerY() + xh * .52f; if (lines) { k.line(Pal.rule, 2.5f); c.drawLine(r.left, base, r.right, base, k.p); k.line(Pal.rule, 1.2f); c.drawLine(r.left, base - xh, r.right, base - xh, k.p) }
            c.save(); c.translate(r.centerX() - w.width * xh / 2, base); c.scale(xh, -xh); k.line(col, .13f); for (m in w.moves) c.drawPath(m.path, k.p); c.restore() }
    }
    override fun draw(c: Canvas) { k.mat(c, W, H); k.text(c, "Writing", W / 2, 52f, 46f, Color.WHITE, true); drawBtns(c) }
}

/** Every letter and number, to choose one. */
class LetterPage(app: App) : Scroller(app) {
    companion object { private var at = 0f }
    private val abc = if (Lang.code == "en") "abcdefghijklmnopqrstuvwxyz".map { it.toString() } else app.pics.filter { it.group == "Letters" }.map { it.name.last().toString().lowercase(java.util.Locale(Lang.code)) }.distinct().filter { Hand.knows(it) }
    private val all = abc + abc.map { it.uppercase(java.util.Locale(Lang.code)) }.filter { it.length == 1 && Hand.knows(it) } + (0..9).map { "$it" }; private val cols = 9; private val g = 16f
    override val view get() = RectF(40f, 104f, W - 40, H - 10); private val cw get() = (view.width() - g * (cols - 1)) / cols; private val ch get() = cw * 1.02f
    override fun layout() { btns.add(plate(20f, 20f, 180f, 62f, "back", "Back") { back() }); tall = ((all.size + cols - 1) / cols) * (ch + g) + 20; top = at.coerceIn(0f, max(0f, tall - view.height())) }
    override fun draw(c: Canvas) { k.mat(c, W, H); k.text(c, "Pick a letter", W / 2, 50f, 40f, Color.WHITE, true); at = top; val v = view; c.save(); c.clipRect(0f, 94f, W, H)
        all.forEachIndexed { i, s -> val x = v.left + (i % cols) * (cw + g); val y = v.top + (i / cols) * (ch + g) - top; if (y < H && y + ch > 90) { val r = RectF(x, y, x + cw, y + ch); k.sheet(c, r); WritingMenu.sample(app, k, c, s, RectF(r.left + 10, r.top + 8, r.right - 10, r.bottom - 8)) } }
        c.restore(); bar(c); drawBtns(c) }
    override fun tapAt(x: Float, y: Float) { val v = view; val cx = ((x - v.left) / (cw + g)).toInt(); val i = ((y - v.top) / (ch + g)).toInt() * cols + cx; if (cx in 0 until cols && i in all.indices) app.go(Write(app, Write.Set("Letters", all.drop(i) + all.take(i), true)).also { it.from = { LetterPage(app) } }) }
    override fun back() { at = 0f; app.go(WritingMenu(app)) }
}

/** Letters that get mixed up: writing each one its own way, and two games. */
class MixUps(app: App) : Screen(app) {
    override fun shown() = app.say("Blue is the straight line. Orange is the round part.")
    override fun layout() {
        btns.add(plate(20f, 20f, 180f, 62f, "back", "Back") { back() }); btns.add(plate(W - 200, 20f, 180f, 62f, if (app.voice) "voice" else "mute", if (app.voice) "Voice on" else "Voice off") { app.swapVoice { shown() }; refresh() }); val g = 26f; val w = min(260f, (W - 80 - 3 * g) / 4); val x0 = (W - 4 * w - 3 * g) / 2
        "bdpq".forEachIndexed { i, ch -> val x = x0 + i * (w + g); btns.add(Btn(RectF(x, 116f, x + w, 416f), draw = { c, a, d -> c.save(); if (d) c.scale(.97f, .97f, a.centerX(), a.centerY()); k.sheet(c, a); two(c, k, ch, RectF(a.left + 20, a.top + 16, a.right - 20, a.bottom - 16)); c.restore() }) { app.go(Write(app, Write.Set("b and d", listOf("$ch") + "bdpq".filter { it != ch }.map { "$it" }, true)).also { it.from = { MixUps(app) } }) }) }
        val ears = app.words.starting('b').size > 3 && app.words.starting('d').size > 3; val l = ArrayList<Pair<String, () -> Unit>>(); if (ears) l.add("Listen and choose" to { app.go(Sort(app, true)) }); l.add("Find the letters" to { app.go(Sort(app, false)) }); if (app.words.mixed().size > 5) l.add("b and d words" to { app.go(Write(app, Write.Set("b and d words", app.words.mixed().shuffled())).also { it.from = { MixUps(app) } }) })
        val bw = min(356f, (W - 80 - 2 * g) / 3); val bx = (W - l.size * bw - (l.size - 1) * g) / 2
        l.forEachIndexed { i, (n, f) -> val x = bx + i * (bw + g); val y = 452f; btns.add(Btn(RectF(x, y, x + bw, y + 220), draw = { c, a, d -> c.save(); if (d) c.scale(.97f, .97f, a.centerX(), a.centerY()); k.sheet(c, a)
            when (n) { "Listen and choose" -> k.icon(c, "voice", a.centerX(), a.top + 84, 92f, Pal.ink); "Find the letters" -> WritingMenu.sample(app, k, c, "dbqpbd", RectF(a.left + 34, a.top + 14, a.right - 34, a.bottom - 66), lines = false); else -> WritingMenu.sample(app, k, c, app.words.mixed().first { it.length < 7 }, RectF(a.left + 34, a.top + 14, a.right - 34, a.bottom - 66)) }
            k.text(c, n, a.centerX(), a.bottom - 34, 28f, Pal.ink, true, maxW = a.width() - 30); c.restore() }) { f() }) }
    }
    companion object {
        val LINE = Color.rgb(0x2B, 0x62, 0xC9); val BOWL = Color.rgb(0xF0, 0x7B, 0x12)
        /** Where the line ends and the round part begins, or the other way about. */
        fun turn(ch: Char, m: Hand.Move): Int { val y = { i: Int -> m.pts[i * 2 + 1] }; return when (ch) { 'b' -> (0 until m.n).first { y(it) <= .01f }; 'p' -> (0 until m.n).first { y(it) <= -.74f }; else -> (m.n / 4 until m.n).first { y(it) >= .995f && m.pts[it * 2] > m.pts[0] } } }
        /** The straight part in blue and the round part in orange, always. */
        fun two(c: Canvas, k: Kit, ch: Char, r: RectF) { val w = Hand.write("$ch", false, false); val xh = min(r.height() / 2.7f, r.width() / 1.3f); val base = r.centerY() + xh * .5f; k.line(Pal.rule, 2.5f); c.drawLine(r.left, base, r.right, base, k.p); k.line(Pal.rule, 1.2f); c.drawLine(r.left, base - xh, r.right, base - xh, k.p); c.save(); c.translate(r.centerX() - w.width * xh / 2, base); c.scale(xh, -xh); val m = w.moves[0]; paint(c, k, ch, m, .15f, 0); c.drawCircle(m.pts[0], m.pts[1], .12f, k.fill(Pal.leaf)); c.restore() }
        fun paint(c: Canvas, k: Kit, ch: Char, m: Hand.Move, w: Float, from: Int) { val t = turn(ch, m); val lineFirst = ch == 'b' || ch == 'p'
            for (part in if (lineFirst) 1 downTo 0 else 0..1) { // the straight line goes on top
                val a = max(from, if (part == 0) 0 else t); val b = if (part == 0) t else m.n - 1; if (a >= b) continue; val p = Path(); for (i in a..b) if (i == a) p.moveTo(m.pts[i * 2], m.pts[i * 2 + 1]) else p.lineTo(m.pts[i * 2], m.pts[i * 2 + 1]); k.line(if ((part == 0) == lineFirst) LINE else BOWL, w); c.drawPath(p, k.p) } }
    }
    override fun draw(c: Canvas) { k.mat(c, W, H); k.text(c, "b and d", W / 2, 50f, 42f, Color.WHITE, true); drawBtns(c); k.text(c, "Blue is the straight line. Orange is the round part.", W / 2, H - 40, 26f, Color.WHITE, maxW = W - 80) }
    override fun back() = app.go(WritingMenu(app))
}

/** This week's spellings. */
class Spellings(app: App) : Screen(app) {
    private fun type() = app.host.askText(Lang.t("This week's spellings"), Lang.t("Put a comma or a new line between the words."), app.words.spellings.joinToString("\n")) { s -> app.words.spellings = app.words.read(s); if (app.screen === this) refresh() }
    override fun layout() { btns.add(plate(20f, 20f, 180f, 62f, "back", "Back") { back() }); val any = app.words.spellings.isNotEmpty()
        btns.add(plate(W / 2 - 330, H - 92, 320f, 68f, "pen", if (any) "Change the words" else "Type in the words", true, !any) { type() }); btns.add(plate(W / 2 + 10, H - 92, 320f, 68f, "next", "Start writing", any, any) { app.go(Write(app, Write.Set("My spellings", app.words.spellings)).also { it.from = { Spellings(app) } }) }) }
    override fun draw(c: Canvas) { k.mat(c, W, H); k.text(c, "My spellings", W / 2, 50f, 42f, Color.WHITE, true); val r = RectF(W / 2 - 480, 110f, W / 2 + 480, H - 116); k.sheet(c, r); val l = app.words.spellings
        if (l.isEmpty()) k.wrap(c, "Ask a grown-up to type in this week's spellings.", r.centerX(), r.centerY() - 20, 32f, 720f)
        else { val cols = if (l.size > 20) 4 else if (l.size > 10) 3 else 2; val rows = (l.size + cols - 1) / cols; val rh = min(58f, (r.height() - 30) / rows); val cw = (r.width() - 40) / cols; l.forEachIndexed { i, s -> k.text(c, s, r.left + 40 + (i / rows) * cw, r.top + 16 + (i % rows + .5f) * rh, min(30f, rh * .62f), Pal.ink, false, Paint.Align.LEFT, cw - 30, raw = true) } }
        drawBtns(c) }
    override fun back() = app.go(WritingMenu(app))
}

/** One thing at a time to write: trace it, copy it, then write it with the top covered up. */
class Write(app: App, val set: Set) : Board(app, Doc().apply { layers.add(Layer(name = "Lines")) }) {
    /** letters: the same thing several times along the line. */
    class Set(val title: String, val items: List<String>, val letters: Boolean = false, val joined: Boolean? = null)
    var at = 0; val item get() = set.items[at % set.items.size]; val joined get() = set.joined ?: app.joined
    val text get() = if (set.letters) List(if (item.length > 1) 3 else 4) { item }.joinToString(" ") else item
    var word = Hand.write("a", false, false); private set; var xh = 50f; private set
    var row = 0; private set; var result: Judge.Result? = null; private set; private var mv = 0; private var pt = 0; private val past = ArrayList<IntArray>(); private var show = 0L; private var peekAt = -9999L; private var fresh = true; private var px0 = 0f; private var py0 = 0f; private var changed = false
    val x0 get() = 46f; fun base(r: Int) = 16 + r * 194 + (180 - 2.5f * xh) / 2 + 1.75f * xh
    init { tool = Tool.FELT; load() }
    private fun load() { word = Hand.write(text, joined, app.loops, .4f, if (set.letters) 1.5f else .95f); xh = min(54f, 706 / word.width); exact = xh * P2D * .115f; row = 0; mv = 0; pt = 0; past.clear(); result = null; show = 0; doc.layers[0].bmp.eraseColor(0); while (doc.canUndo) doc.undo(); doc.layers[0].bmp.eraseColor(0) }
    override val paper: RectF get() { val both = app.hand == 1; val top = 106f; val h = H - top - (if (both) 104 else 20); val w = min(W - (if (both) 40 else 190), h * 4 / 3); val hh = w * .75f; val x = if (both) (W - w) / 2 else if (app.hand == 2) 170 + (W - 190 - w) / 2 else 20 + (W - 190 - w) / 2; return RectF(x, top + (h - hh) / 2, x + w, top + (h - hh) / 2 + hh) }
    override val canDraw get() = result == null
    private val mix get() = set.letters && item.length == 1 && item[0] in "bdpq"
    override fun shown() { say() }
    private fun say() { if (row == 0) { if (mix) app.sayRaw(Judge.aloud(item[0])) else app.sayRaw(item) } else if (row == 1) app.say("Now copy it underneath.") else app.say(if (set.letters) "Once more, as neatly as you can." else "Now write it from memory.") }
    override fun strokeBegan() { fresh = true; show = 0; past.add(intArrayOf(mv, pt)) }
    override fun strokeMoved(x: Float, y: Float) {
        if (row > 0) return; val a = x / P2D; val b = y / P2D; if (fresh) { px0 = a; py0 = b; fresh = false }; val n = max(1, (hypot(a - px0, b - py0) / 3).toInt()); val tol = max(9f, xh * .3f)
        for (s in 1..n) { val ux = lerp(px0, a, s / n.toFloat()); val uy = lerp(py0, b, s / n.toFloat()); while (mv < word.moves.size) { val m = word.moves[mv]; if (hypot(x0 + m.pts[pt * 2] * xh - ux, base(0) - m.pts[pt * 2 + 1] * xh - uy) > tol) break; pt++; if (pt >= m.n) { pt = 0; mv++; break } } }
        px0 = a; py0 = b
    }
    override fun strokeDropped() { past.removeLastOrNull()?.let { mv = it[0]; pt = it[1] } }
    override fun strokeDone(changed: Boolean) { if (!changed) { past.removeLastOrNull(); return }; this.changed = true; while (past.size > doc.undoDepth) past.removeAt(0); if (row == 0 && mv >= word.moves.size) { row = 1; say(); refresh() } }
    /** Reads this line of the page and says how it went. */
    fun check() {
        val h = 188; val y0 = (base(row) - 1.75f * xh - 26).coerceAtLeast(0f); val b = Bitmap.createBitmap(Judge.BW, h, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.translate(0f, -y0); c.scale(1 / P2D, 1 / P2D); c.drawBitmap(doc.layers[0].bmp, 0f, 0f, k.fill(Color.BLACK))
        val r = Judge.look(Judge.Band(h, base(row) - y0, xh, Judge.bits(b)), word, x0, text, set.letters); if (r == null) { tell("Write it on the yellow line first."); return }
        result = r; if (row == 2 && r.stars > 1) app.host.setFlag("done_w_${set.title}_$item", true); app.sayRaw(Judge.aloud(r).trim()); refresh()
    }
    private fun again() { result = null; val l = doc.layers[0]; doc.begin(l); val y0 = (194f * row + 4) * P2D; doc.touch(0f, y0, DW.toFloat(), y0 + 194 * P2D); val p = Paint(); p.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR); l.canvas.drawRect(0f, y0, DW.toFloat(), y0 + 194 * P2D, p); doc.commit(); past.add(intArrayOf(mv, pt)); refresh() }
    fun goOn() { result = null; if (row < 2) { row++; say() } else { at++; load(); fit(); say() }; refresh() }
    private fun undo() { doc.undo(); past.removeLastOrNull()?.let { if (row == 0) { mv = it[0]; pt = it[1] } }; refresh() }
    private fun keep() { val l = Layer(name = "Page"); l.canvas.scale(P2D, P2D); rules(l.canvas, false); val d = Doc(); d.layers.add(l); d.layers.add(doc.layers[0]); app.shelf.save(app.host.now().toString(), d, mapOf("lines" to "1")); tell("Kept in My Pictures.") }
    private class Do(val icon: String, val label: String, val on: Boolean, val hot: Boolean, val f: () -> Unit)
    override fun layout() {
        val left = app.hand == 2; val sx = if (left) 14f else W - 148; btns.add(plate(sx, 20f, 60f, 60f, "back", null) { back() }); btns.add(plate(sx + 68, 20f, 60f, 60f, "home", null) { app.go(Home(app)) }); val l = ArrayList<Do>(); val r = result
        if (r == null) { l.add(Do("undo", "Undo", doc.canUndo, false) { undo() }); l.add(Do("voice", "Hear it", true, false) { app.hear(if (mix) Judge.aloud(item[0]) else item) }); if (row == 0) l.add(Do("play", "Show me", true, true) { show = app.host.now(); tick() }) else if (row == 2 && !set.letters) l.add(Do("eye", "Peek", true, false) { peekAt = app.host.now(); redraw(); app.host.later(2600) { redraw() } })
            if (row > 0) l.add(Do("tick", "Check it", true, true) { check() }); l.add(Do("next", "Skip", true, false) { if (row == 0) { row = 2; goOn() } else goOn() }) }
        else { l.add(Do("undo", "Try again", true, r.stars < 2) { again() }); if (row == 2) l.add(Do("photo", "Keep it", true, false) { keep() }); l.add(Do("next", if (row == 2) "Next one" else "Go on", true, r.stars > 1) { goOn() }) }
        if (app.hand == 1) { val w = 160f; val x = W / 2 - (l.size * w + (l.size - 1) * 14) / 2; l.forEachIndexed { i, d -> btns.add(plate(x + i * (w + 14), H - 88, w, 68f, d.icon, d.label, d.on, d.hot, tap = d.f)) } }
        else l.forEachIndexed { i, d -> btns.add(plate(sx, 122f + i * 104, 128f, 88f, d.icon, d.label, d.on, d.hot, tap = d.f)) }
    }
    private fun tick() { redraw(); if (app.screen === this && show > 0) app.host.later(16) { tick() } }
    private fun rules(c: Canvas, live: Boolean) { for (r in 0..2) { val b = base(r); if (live && r == row && result == null) c.drawRect(0f, 194f * r + 5, 800f, 194f * r + 197, k.fill(Color.rgb(0xFF, 0xF6, 0xD0)))
        k.line(Pal.rule, 3f); c.drawLine(24f, b, 776f, b, k.p); k.line(Pal.rule, 1.6f); k.p.pathEffect = DashPathEffect(floatArrayOf(9f, 9f), 0f); c.drawLine(24f, b - xh, 776f, b - xh, k.p); k.p.pathEffect = null; k.line(Color.argb(110, Color.red(Pal.rule), Color.green(Pal.rule), Color.blue(Pal.rule)), 1.2f); c.drawLine(24f, b - 1.75f * xh, 776f, b - 1.75f * xh, k.p); c.drawLine(24f, b + .75f * xh, 776f, b + .75f * xh, k.p) } }
    private val covered get() = row == 2 && !set.letters && result == null && app.host.now() - peekAt > 2500
    override fun under(c: Canvas) { c.save(); c.scale(P2D, P2D); rules(c, true)
        c.save(); c.translate(x0, base(0)); c.scale(xh, -xh)
        // the word to trace, or to look at while copying
        word.moves.forEachIndexed { i, m -> if (row == 0 && i >= mv) { k.line(Color.rgb(0xDC, 0xE6, 0xEA), .2f); c.drawPath(m.path, k.p) } }
        c.restore(); c.restore() }
    override fun over(c: Canvas) {
        c.save(); c.scale(P2D, P2D); val now = app.host.now(); c.save(); c.translate(x0, base(0)); c.scale(xh, -xh)
        if (row == 0) { for (i in mv until word.moves.size) { val m = word.moves[i]; val from = if (i == mv) pt else 0
                if (mix) MixUps.paint(c, k, item[0], m, .07f, from) else { k.line(Color.rgb(0x2B, 0x8F, 0x86), .065f); k.p.pathEffect = DashPathEffect(floatArrayOf(.13f, .15f), 0f); val p = Path(); for (j in from until m.n) if (j == from) p.moveTo(m.pts[j * 2], m.pts[j * 2 + 1]) else p.lineTo(m.pts[j * 2], m.pts[j * 2 + 1]); c.drawPath(p, k.p); k.p.pathEffect = null } }
            if (mv < word.moves.size) { val m = word.moves[mv]; val i = min(pt, m.n - 1); val j = min(m.n - 1, i + 4); val x = m.pts[i * 2]; val y = m.pts[i * 2 + 1]; c.drawCircle(x, y, .16f, k.fill(Pal.leaf)); val dx = m.pts[j * 2] - x; val dy = m.pts[j * 2 + 1] - y; val d = hypot(dx, dy)
                if (d > .02f) { val a = dx / d; val b = dy / d; val p = Path(); p.moveTo(x + a * .42f, y + b * .42f); p.lineTo(x + a * .2f - b * .15f, y + b * .2f + a * .15f); p.lineTo(x + a * .2f + b * .15f, y + b * .2f - a * .15f); p.close(); c.drawPath(p, k.fill(Pal.leaf)) } }
            if (show > 0) ghost(c, now) }
        c.restore(); val res = result
        if (row > 0) { c.save(); c.translate(x0, base(0)); c.scale(xh, -xh); for (m in word.moves) if (mix) MixUps.paint(c, k, item[0], m, .115f, 0) else { k.line(Color.rgb(0x2B, 0x8F, 0x86), .12f); c.drawPath(m.path, k.p) }; c.restore() }
        if (set.letters && row in 1..2 && res == null) word.boxes.forEach { b -> c.drawCircle(x0 + (b.left + .1f) * xh, base(row) + xh * .3f, 3.5f, k.fill(Pal.leaf)) }
        if (res != null) for ((n, at) in res.back) { val r = RectF(at[0] - 12f, base(row) - 1.9f * xh, at[1] + 12f, base(row) + .85f * xh); c.drawRoundRect(r, 16f, 16f, k.fill(Color.argb(215, 255, 255, 255))); k.line(Color.rgb(0xE0, 0x20, 0x20), 5f); c.drawRoundRect(r, 16f, 16f, k.p); val w = Hand.write("${text.filter { it != ' ' }[n]}", false, false); c.save(); c.translate(r.centerX() - w.width * xh / 2, base(row)); c.scale(xh, -xh); k.line(Color.rgb(0xE0, 0x20, 0x20), .1f); for (m in w.moves) c.drawPath(m.path, k.p); c.restore() }
        if (covered) { val r = RectF(12f, 8f, 788f, 388f); k.box(c, r, 12f, Pal.mat); k.icon(c, "shut", r.centerX(), r.centerY() - 40, 80f, Color.WHITE); k.text(c, "Covered up. Write it from memory.", r.centerX(), r.centerY() + 50, 32f, Color.WHITE, true, maxW = 720f) }
        c.restore()
    }
    private fun ghost(c: Canvas, now: Long) { val total = word.moves.sumOf { it.n }; val t = (now - show) / (total * 26f).coerceIn(1200f, 14000f); if (t > 1.15f) { show = 0; return }; var left = (min(1f, t) * total).toInt(); k.line(Pal.tomato, .1f); var x = 0f; var y = 0f
        for (m in word.moves) { val n = min(left, m.n); if (n < 1) break; val p = Path(); for (j in 0 until n) if (j == 0) p.moveTo(m.pts[0], m.pts[1]) else p.lineTo(m.pts[j * 2], m.pts[j * 2 + 1]); c.drawPath(p, k.p); x = m.pts[n * 2 - 2]; y = m.pts[n * 2 - 1]; left -= n; if (left <= 0) break }
        c.drawCircle(x, y, .17f, k.fill(Pal.tomato)) }
    override fun draw(c: Canvas) {
        k.mat(c, W, H); drawPaper(c); val m = paper.centerX(); val r = result
        if (r != null) { val tw = paper.width() - 260; for (i in 0..2) k.icon(c, "star", paper.left + 34 + i * 56, 54f, if (i < r.stars) 50f else 38f, if (i < r.stars) Pal.sun else Pal.matDark); val x = paper.left + 196; if (r.tip == null) k.text(c, r.good, x, 54f, 32f, Color.WHITE, true, Paint.Align.LEFT, tw + 60) else { k.text(c, r.good, x, 34f, 26f, Color.WHITE, true, Paint.Align.LEFT, tw + 60); k.text(c, r.tip, x, 74f, 26f, Pal.sun, true, Paint.Align.LEFT, tw + 60) } }
        else { k.text(c, if (row == 0) (if (mix) Judge.cue(item[0]) else "Trace it, starting at the green dot") else if (row == 1) "Copy it underneath" else if (set.letters) "Once more, as neatly as you can" else "Write it from memory", m, 40f, 32f, Color.WHITE, true, maxW = paper.width() - 30); for (i in 0..2) if (i == row) c.drawCircle(m + (i - 1) * 28, 82f, 8f, k.fill(Pal.sun)) else if (i < row) c.drawCircle(m + (i - 1) * 28, 82f, 6f, k.fill(Color.WHITE)) else { k.line(Color.WHITE, 2f); c.drawCircle(m + (i - 1) * 28, 82f, 5f, k.p) } }
        drawBtns(c)
    }
    override fun back() { app.go(from?.invoke() ?: WritingMenu(app)) }
}

/** Two quick games for b, d, p and q. */
class Sort(app: App, private val ears: Boolean) : Screen(app) {
    private val rnd = java.util.Random(app.host.now()); var round = 0; private set; val rounds = if (ears) 10 else 4; var right = 0; private set; private var slips = 0
    class One(val pic: Pic, val ch: Char); val list = if (ears) (app.words.starting('b').shuffled(rnd).take(5).map { One(it, 'b') } + app.words.starting('d').shuffled(rnd).take(5).map { One(it, 'd') }).shuffled(rnd) else emptyList(); private val total get() = if (ears) list.size else rounds
    var chosen = ' '; private set; var grid = CharArray(24); private set; val hit = BooleanArray(24); private var bad = -1; private var badAt = -9999L; val done get() = round >= total; val want get() = if (ears) list[round].ch else "bdpq"[(round + first) % 4]; private val first = rnd.nextInt(2)
    init { deal() }
    private fun deal() { hit.fill(false); bad = -1; if (!ears && !done) { do { for (i in 0..23) grid[i] = "bdpq"[rnd.nextInt(4)] } while (grid.count { it == want } !in 5..8) } }
    override fun shown() { ask() }
    private fun ask() { if (done) app.say("Well done!") else if (ears) app.hear(Lang.t(list[round].pic.name)) else app.sayRaw(Lang.t("Find every {0}.", want.uppercase())) }
    private fun next() { round++; chosen = ' '; if (!done) deal(); refresh(); ask() }
    private fun answer(ch: Char) { if (chosen != ' ') return; chosen = ch; if (ch == want) right++; app.hear(if (ch == want) Lang.t("Yes!") else Judge.aloud(want)); refresh(); val r = round; app.host.later(if (ch == want) 1100 else 3600) { moveOn(r, 12) } }
    /** Lets it finish speaking before the next one. */
    private fun moveOn(r: Int, goes: Int) { if (app.screen !== this || round != r) return; if (goes > 0 && app.host.speaking) app.host.later(400) { moveOn(r, goes - 1) } else next() }
    override fun layout() {
        btns.add(plate(20f, 20f, 180f, 62f, "back", "Back") { back() })
        if (done) { btns.add(plate(W / 2 - 308, H / 2 + 90, 300f, 68f, "redo", "Play again", true, true) { app.go(Sort(app, ears)) }); btns.add(plate(W / 2 + 8, H / 2 + 90, 300f, 68f, "next", "Pick another") { back() }); return }
        if (ears) { btns.add(plate(W - 200, 20f, 180f, 62f, "voice", "Hear it") { ask() }); for ((i, ch) in "bd".withIndex()) { val x = W / 2 + 60 + i * 250; val y = H / 2 - 150; btns.add(Btn(RectF(x, y, x + 226, y + 300), draw = { c, a, d -> if (chosen != ' ' && ch == want) { val o = RectF(a); o.inset(-10f, -10f); k.box(c, o, 16f, if (chosen == want) Pal.leaf else Color.rgb(0xE0, 0x20, 0x20)) }; c.save(); if (d) c.scale(.97f, .97f, a.centerX(), a.centerY()); k.sheet(c, a); MixUps.two(c, k, ch, RectF(a.left + 16, a.top + 16, a.right - 16, a.bottom - 16)); c.restore() }) { answer(ch) }) } }
        else for (i in 0..23) { val cw = min(150f, (W - 80) / 8); val x = W / 2 + (i % 8 - 4) * cw; val y = H / 2 - 230 + (i / 8) * 176; btns.add(Btn(RectF(x + 7, y, x + cw - 7, y + 162), draw = { c, a, d -> val miss = i == bad && app.host.now() - badAt < 1400; if (hit[i]) { val o = RectF(a); o.inset(-6f, -6f); k.box(c, o, 12f, Pal.leaf) } else if (miss) { val o = RectF(a); o.inset(-6f, -6f); k.box(c, o, 12f, Color.rgb(0xE0, 0x20, 0x20)) }; c.save(); if (d) c.scale(.96f, .96f, a.centerX(), a.centerY()); k.sheet(c, a); if (hit[i] || miss) MixUps.two(c, k, grid[i], RectF(a.left + 8, a.top + 6, a.right - 8, a.bottom - 6)) else WritingMenu.sample(app, k, c, "${grid[i]}", RectF(a.left + 8, a.top + 6, a.right - 8, a.bottom - 6)); c.restore() }) { press(i) }) }
    }
    private fun press(i: Int) { if (hit[i]) return; if (grid[i] == want) { hit[i] = true; if (grid.indices.all { hit[it] || grid[it] != want }) { if (slips == 0) right++; slips = 0; app.say("Yes!"); val r = round; app.host.later(900) { if (app.screen === this && round == r) next() } } } else { slips++; bad = i; badAt = app.host.now(); app.sayRaw(Lang.t("That one is {0}.", grid[i].uppercase())); app.host.later(1500) { redraw() } }; redraw() }
    override fun draw(c: Canvas) {
        k.mat(c, W, H); if (done) { k.text(c, "Well done!", W / 2, H / 2 - 90, 64f, Color.WHITE, true); k.text(c, Lang.t("{0} right first time", "$right / $total"), W / 2, H / 2, 34f, Color.WHITE, raw = true); drawBtns(c); return }
        if (ears) { k.text(c, "Does it start with b or d?", W / 2, 50f, 38f, Color.WHITE, true, maxW = W - 440); val o = list[round]; val r = RectF(W / 2 - 540, H / 2 - 210, W / 2 + 10, H / 2 + 210); k.sheet(c, r); c.save(); c.translate(r.left + 15, r.top + 8); val s = (r.width() - 30) / PW * .86f; c.translate((r.width() - 30 - PW * s) / 2, 0f); c.scale(s, s); k.line(Pal.ink, 8f); for (st in o.pic.steps) for (p in st.paths) c.drawPath(p, k.p); c.restore()
            val n = Lang.t(o.pic.name).lowercase(); k.text(c, if (chosen == ' ') "_ " + n.drop(1) else n, r.centerX(), r.bottom - 38, 42f, Pal.ink, true, maxW = r.width() - 40, raw = true) }
        else k.text(c, Lang.t("Find every {0}", "$want"), W / 2, 50f, 42f, Color.WHITE, true, raw = true)
        for (i in 0 until total) { val x = W / 2 + (i - (total - 1) / 2f) * 30; if (i == round) c.drawCircle(x, H - 40, 9f, k.fill(Pal.sun)) else if (i < round) c.drawCircle(x, H - 40, 7f, k.fill(Color.WHITE)) else { k.line(Color.WHITE, 2f); c.drawCircle(x, H - 40, 6f, k.p) } }
        drawBtns(c)
    }
    override fun back() = app.go(MixUps(app))
}
