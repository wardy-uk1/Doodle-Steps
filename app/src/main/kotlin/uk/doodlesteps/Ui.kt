package uk.doodlesteps

import android.graphics.*
import java.io.File
import kotlin.math.*

/** Small drawing kit shared by every screen. Sizes are in "units": the screen is 800 units tall. */
class Kit(val host: Host) {
    companion object { fun pagePen(w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Pal.ink; style = Paint.Style.STROKE; strokeWidth = w; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND } }
    /** Only used by the tests, to find words that had to be squeezed. */
    var tight: ((String, Float) -> Unit)? = null
    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG); private val r = RectF(); private val path = Path()
    /** Easier reading: off-white instead of white, and letters a little bigger and further apart. */
    var easy = false; private val cream = LightingColorFilter(Color.rgb(0xFF, 0xF4, 0xDC), 0)
    fun fill(col: Int): Paint { p.reset(); p.isAntiAlias = true; p.isFilterBitmap = true; p.color = col; if (easy && col == Color.WHITE) p.colorFilter = cream; return p }
    fun line(col: Int, w: Float): Paint { fill(col); p.style = Paint.Style.STROKE; p.strokeWidth = w; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; return p }
    fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, col: Int = Pal.ink, bold: Boolean = false, align: Paint.Align = Paint.Align.CENTER, maxW: Float = 1000f, raw: Boolean = false) {
        val s = if (raw) s else Lang.t(s)
        fill(col); p.typeface = if (bold) host.bold else host.font; p.textAlign = align; val size = if (easy && !raw1(s)) size * 1.08f else size; p.textSize = size; val wide = easy && !raw1(s); p.letterSpacing = if (wide) .06f else 0f; p.wordSpacing = if (wide) size * .16f else 0f
        val w = p.measureText(s); if (w > maxW) { p.textSize = size * maxW / w; tight?.invoke(s, maxW / w) }
        c.drawText(s, x, y + p.textSize * .34f, p)
    }
    /** White round the edge of a number, so it can be read over a line. */
    fun halo(c: Canvas, s: String, x: Float, y: Float, size: Float, bold: Boolean) { line(Color.WHITE, size * .32f); p.typeface = if (bold) host.bold else host.font; p.textSize = size; p.textAlign = Paint.Align.CENTER; c.drawText(s, x, y + size * .34f, p) }
    /** Numbers in the puzzles have to fit where they are. */
    private fun raw1(s: String) = s.none { it.isLetter() }
    fun wrap(c: Canvas, s: String, x: Float, y: Float, size: Float, w: Float, col: Int = Pal.ink, align: Paint.Align = Paint.Align.CENTER): Float {
        fill(col); p.typeface = host.font; p.textSize = if (easy) size * 1.2f else size; p.letterSpacing = if (easy) .06f else 0f; var line = ""; val lines = ArrayList<String>()
        for (t in Lang.t(s).split(" ")) { val n = if (line.isEmpty()) t else "$line $t"; if (p.measureText(n) > w) { lines.add(line); line = t } else line = n }
        lines.add(line); var yy = y; for (l in lines) { text(c, l, x, yy, size, col, false, align, raw = true); yy += size * 1.45f }; return yy
    }
    fun box(c: Canvas, a: RectF, rad: Float, col: Int) { c.drawRoundRect(a, rad, rad, fill(col)) }
    /** A sheet of paper lying on the mat. */
    fun sheet(c: Canvas, a: RectF, col: Int = Pal.paper) { r.set(a); r.offset(3f, 6f); c.drawRoundRect(r, 5f, 5f, fill(Pal.shade)); c.drawRoundRect(a, 4f, 4f, fill(col)) }
    fun mat(c: Canvas, w: Float, h: Float) {
        c.drawColor(Pal.mat); line(Pal.matLine, 1f)
        var x = 40f; while (x < w) { c.drawLine(x, 0f, x, h, p); x += 40 }; var y = 40f; while (y < h) { c.drawLine(0f, y, w, y, p); y += 40 }
    }
    fun icon(c: Canvas, name: String, x: Float, y: Float, s: Float, col: Int) {
        c.save(); c.translate(x, y); c.scale(s / 24f, s / 24f); line(col, 2.4f); path.reset()
        when (name) {
            "home" -> { path.moveTo(-10f, 0f); path.lineTo(0f, -9f); path.lineTo(10f, 0f); path.moveTo(-7f, -2f); path.lineTo(-7f, 9f); path.lineTo(7f, 9f); path.lineTo(7f, -2f); path.moveTo(-2f, 9f); path.lineTo(-2f, 3f); path.lineTo(2f, 3f); path.lineTo(2f, 9f) }
            "undo", "redo" -> { if (name == "redo") c.scale(-1f, 1f); path.moveTo(-4f, -9f); path.lineTo(-10f, -3f); path.lineTo(-4f, 3f); path.moveTo(-10f, -3f); path.lineTo(3f, -3f); path.cubicTo(12f, -3f, 12f, 9f, 3f, 9f); path.lineTo(-2f, 9f) }
            "bin" -> { path.moveTo(-9f, -6f); path.lineTo(9f, -6f); path.moveTo(-3f, -6f); path.lineTo(-3f, -9f); path.lineTo(3f, -9f); path.lineTo(3f, -6f); path.moveTo(-7f, -6f); path.lineTo(-6f, 9f); path.lineTo(6f, 9f); path.lineTo(7f, -6f); path.moveTo(-2f, -1f); path.lineTo(-2f, 5f); path.moveTo(2f, -1f); path.lineTo(2f, 5f) }
            "plus" -> { path.moveTo(-8f, 0f); path.lineTo(8f, 0f); path.moveTo(0f, -8f); path.lineTo(0f, 8f) }
            "eye", "shut" -> { path.moveTo(-10f, 0f); path.cubicTo(-5f, -8f, 5f, -8f, 10f, 0f); if (name == "eye") { path.cubicTo(5f, 8f, -5f, 8f, -10f, 0f); path.addCircle(0f, 0f, 2.6f, Path.Direction.CW) } else { path.moveTo(-9f, 8f); path.lineTo(9f, -9f) } }
            "play" -> { path.moveTo(-6f, -8f); path.lineTo(8f, 0f); path.lineTo(-6f, 8f); path.close() }
            "next" -> { path.moveTo(-9f, 0f); path.lineTo(9f, 0f); path.moveTo(2f, -7f); path.lineTo(9f, 0f); path.lineTo(2f, 7f) }
            "back" -> { path.moveTo(9f, 0f); path.lineTo(-9f, 0f); path.moveTo(-2f, -7f); path.lineTo(-9f, 0f); path.lineTo(-2f, 7f) }
            "photo" -> { path.addRoundRect(RectF(-10f, -7f, 10f, 8f), 2f, 2f, Path.Direction.CW); path.moveTo(-9f, 5f); path.lineTo(-3f, -1f); path.lineTo(2f, 4f); path.lineTo(5f, 1f); path.lineTo(9f, 5f); path.addCircle(5f, -3f, 1.4f, Path.Direction.CW) }
            "drop" -> { path.moveTo(0f, -10f); path.cubicTo(3f, -4f, 7f, -1f, 7f, 3f); path.cubicTo(7f, 12f, -7f, 12f, -7f, 3f); path.cubicTo(-7f, -1f, -3f, -4f, 0f, -10f) }
            "finger" -> { path.moveTo(-3f, 3f); path.lineTo(-3f, -8f); path.cubicTo(-3f, -11f, 1f, -11f, 1f, -8f); path.lineTo(1f, -1f); path.lineTo(6f, 0f); path.cubicTo(9f, .6f, 9f, 3f, 8.5f, 5f); path.lineTo(7f, 10f); path.lineTo(-2f, 10f); path.lineTo(-7.5f, 4.5f); path.cubicTo(-9f, 2f, -6.5f, 0f, -5f, 1.4f); path.close() }
            "pen" -> { path.moveTo(-9f, 9f); path.lineTo(-7f, 3f); path.lineTo(5f, -9f); path.lineTo(9f, -5f); path.lineTo(-3f, 7f); path.close(); path.moveTo(2f, -6f); path.lineTo(6f, -2f); path.moveTo(-7f, 3f); path.lineTo(-3f, 7f) }
            "down" -> { path.moveTo(0f, -10f); path.lineTo(0f, 3f); path.moveTo(-6f, -3f); path.lineTo(0f, 3f); path.lineTo(6f, -3f); path.moveTo(-9f, 9f); path.lineTo(9f, 9f) }
            "heart", "loved" -> { path.moveTo(0f, -4.5f); path.cubicTo(-2.5f, -10f, -10f, -9.5f, -10f, -3f); path.cubicTo(-10f, 2f, -4f, 5.5f, 0f, 9.5f); path.cubicTo(4f, 5.5f, 10f, 2f, 10f, -3f); path.cubicTo(10f, -9.5f, 2.5f, -10f, 0f, -4.5f); path.close(); if (name == "loved") { c.drawPath(path, fill(Pal.tomato)); line(Pal.tomato, 2.4f) } }
            "star" -> { for (i in 0..9) { val q = -PI.toFloat() / 2 + i * PI.toFloat() / 5; val r0 = if (i % 2 == 0) 10f else 4.6f; if (i == 0) path.moveTo(r0 * cos(q), r0 * sin(q)) else path.lineTo(r0 * cos(q), r0 * sin(q)) }; path.close(); c.drawPath(path, fill(col)); line(col, 1.4f) }
            "mirror" -> { path.moveTo(0f, -10f); path.lineTo(0f, 10f); path.moveTo(-4f, -7f); path.lineTo(-4f, 7f); path.lineTo(-11f, 7f); path.close(); path.moveTo(4f, -7f); path.lineTo(4f, 7f); path.lineTo(11f, 7f); path.close() }
            "voice", "mute" -> { path.moveTo(-10f, -3.5f); path.lineTo(-6f, -3.5f); path.lineTo(0f, -9f); path.lineTo(0f, 9f); path.lineTo(-6f, 3.5f); path.lineTo(-10f, 3.5f); path.close()
                if (name == "voice") { path.moveTo(4f, -4f); path.cubicTo(6.5f, -1.5f, 6.5f, 1.5f, 4f, 4f); path.moveTo(7.5f, -7.5f); path.cubicTo(12f, -3f, 12f, 3f, 7.5f, 7.5f) } else { path.moveTo(4.5f, -3.5f); path.lineTo(11f, 3.5f); path.moveTo(11f, -3.5f); path.lineTo(4.5f, 3.5f) } }
            "dots" -> { for ((x, y) in listOf(-9f to 6f, -4f to -4f, 4f to -7f, 9f to 3f)) path.addCircle(x, y, 1.3f, Path.Direction.CW) }
            "globe" -> { path.addCircle(0f, 0f, 10f, Path.Direction.CW); path.addOval(RectF(-4.5f, -10f, 4.5f, 10f), Path.Direction.CW); path.moveTo(-10f, 0f); path.lineTo(10f, 0f) }
            "whole" -> { for (sx in floatArrayOf(-1f, 1f)) for (sy in floatArrayOf(-1f, 1f)) { path.moveTo(sx * 3, sy * 9); path.lineTo(sx * 9, sy * 9); path.lineTo(sx * 9, sy * 3) } }
            "tick" -> { path.moveTo(-9f, 0f); path.lineTo(-3f, 7f); path.lineTo(9f, -7f) }
        }
        c.drawPath(path, p); c.restore()
    }
    /** A pen lying across the edge of the tray, tip to the right. The chosen one slides out. */
    fun pen(c: Canvas, tool: Tool, right: Float, y: Float, col: Int, on: Boolean) {
        val x = right; val h = 27f; fun q(vararg v: Float): Path { path.reset(); path.moveTo(v[0], v[1]); var i = 2; while (i < v.size) { path.lineTo(v[i], v[i + 1]); i += 2 }; path.close(); return path }
        fun bar(a: Float, b: Float, hh: Float, colr: Int, rad: Float = 0f) { r.set(a, y - hh, b, y + hh); c.drawRoundRect(r, rad, rad, fill(colr)) }
        val rim = Color.argb(60, 0, 0, 0)
        r.set(-20f, y - h + 5, x - 4, y + h + 5); c.drawRoundRect(r, 12f, 12f, fill(Color.argb(if (on) 70 else 40, 0, 20, 20)))
        when (tool) {
            Tool.PENCIL -> { bar(-20f, x - 42, h, Color.rgb(0xF6, 0xB9, 0x2E)); bar(-20f, x - 42, h / 3, Color.rgb(0xFF, 0xD0, 0x5C)); c.drawPath(q(x - 42, y - h, x - 42, y + h, x, y), fill(Color.rgb(0xF0, 0xD2, 0xA8))); c.drawPath(q(x - 16, y - h * .38f, x - 16, y + h * .38f, x, y), fill(col)) }
            Tool.FELT -> { bar(-20f, x - 34, h, Color.WHITE, 5f); bar(x - 58, x - 34, h, col); bar(x - 36, x - 15, h * .6f, Color.rgb(0xD5, 0xDC, 0xE6), 3f); bar(x - 17, x, h * .3f, col, 7f) }
            Tool.PAINT -> { bar(-20f, x - 60, h * .8f, Color.rgb(0xC9, 0x4F, 0x3A), 9f); bar(x - 64, x - 42, h * .92f, Color.rgb(0xB9, 0xC4, 0xD2)); path.reset(); path.moveTo(x - 42, y - h * .92f); path.cubicTo(x - 22, y - h * 1.15f, x - 12, y - 8, x, y); path.cubicTo(x - 12, y + 8, x - 22, y + h * 1.15f, x - 42, y + h * .92f); path.close(); c.drawPath(path, fill(col)) }
            Tool.RAINBOW -> { bar(-20f, x - 34, h, Color.WHITE, 5f); val cs = intArrayOf(0xE0392B, 0xFF8A1F, 0xFFC93C, 0x4CB05A, 0x39B7E8, 0x8A56C9); for (i in 0..5) c.drawRect(x - 36, y - h + i * h / 3, x - 14, y - h + (i + 1) * h / 3 + .5f, fill(cs[i] or (0xFF shl 24))); r.set(x - 22, y - h * .45f, x, y + h * .45f); c.drawRoundRect(r, 11f, 11f, fill(cs[0] or (0xFF shl 24))); r.set(x - 22, y, x, y + h * .45f); c.drawRoundRect(r, 9f, 9f, fill(cs[4] or (0xFF shl 24))) }
            Tool.GLITTER -> { bar(-20f, x - 30, h, Color.rgb(0xF9, 0xD3, 0xE6), 5f); bar(x - 48, x - 30, h, col); bar(x - 32, x, h * .5f, col, 12f); val s = Path(); for ((dx, dy, q) in listOf(Triple(-39f, -10f, 7f), Triple(-37f, 13f, 5f), Triple(-14f, 0f, 8f))) { s.reset(); for (i in 0..7) { val a = i * PI.toFloat() / 4; val z = if (i % 2 == 0) q else q * .3f; if (i == 0) s.moveTo(x + dx + z * cos(a), y + dy + z * sin(a)) else s.lineTo(x + dx + z * cos(a), y + dy + z * sin(a)) }; s.close(); c.drawPath(s, fill(if (col == Color.WHITE) Pal.sun else Color.WHITE)) } }
            Tool.RUBBER -> { bar(-20f, x, h, Color.rgb(0xF7, 0xA8, 0xB8), 9f); bar(-20f, x - 26, h + 1, Color.rgb(0x2B, 0x62, 0xC9), 3f) }
            Tool.FILL -> { bar(-20f, x - 30, h, Color.rgb(0x9A, 0xA8, 0xB8), 5f); r.set(x - 46, y - h, x - 14, y + h); c.drawOval(r, fill(Color.rgb(0x6E, 0x7D, 0x90))); r.set(x - 42, y - h + 5, x - 18, y + h - 5); c.drawOval(r, fill(col)); path.reset(); path.moveTo(x - 30, y - 6); path.cubicTo(x - 6, y - 8, x, y, x, y + 14); path.cubicTo(x, y + 24, x - 12, y + 24, x - 12, y + 14); path.cubicTo(x - 13, y + 6, x - 20, y + 6, x - 30, y + 8); path.close(); c.drawPath(path, fill(col)) }
            Tool.STICKER -> { bar(-20f, x, h, Color.rgb(0xFF, 0xF1, 0xC2), 5f) }
            Tool.BLEND -> { bar(-20f, x - 30, h * .5f, Color.rgb(0xBF, 0xE3, 0xF7), 6f); r.set(x - 46, y - h * .85f, x, y + h * .85f); c.drawRoundRect(r, 22f, 22f, fill(Color.WHITE)) }
        }
        if (col == Color.WHITE && (tool == Tool.PENCIL || tool == Tool.PAINT || tool == Tool.FELT)) { line(Color.argb(90, 30, 42, 74), 1.5f); r.set(x - 16, y - 8, x, y + 8); c.drawArc(r, -90f, 180f, false, p) }
        val tc = if (tool == Tool.PAINT || tool == Tool.RUBBER) Color.WHITE else Pal.ink
        text(c, tool.label, 12f, y, 19f, tc, true, Paint.Align.LEFT, x - (if (tool == Tool.PAINT) 80 else 68))
        if (on) line(rim, 0f)
    }
}

class Btn(val r: RectF, val on: Boolean = true, val hold: Long = 0, val draw: (Canvas, RectF, Boolean) -> Unit, val tap: () -> Unit)

abstract class Screen(val app: App) {
    val k get() = app.kit; val W get() = app.W; val H get() = app.H
    val btns = ArrayList<Btn>()
    var pressed: Btn? = null; private var pressId = -1; private var pressAt = 0L
    /** Rebuild the buttons for the current state. */
    abstract fun layout()
    abstract fun draw(c: Canvas)
    open fun canvasPtr(e: Ptr) {}
    /** Where Back goes. Set when a drawing is opened from somewhere other than usual. */
    var from: (() -> Screen)? = null
    open fun back() { app.go(from?.invoke() ?: Home(app)) }
    open fun save(leaving: Boolean) {}
    open fun shown() {}
    fun redraw() = app.host.invalidate()
    open fun refresh() { btns.clear(); layout(); redraw() }
    /** A small button in the corner of a zoomed picture that shows all of it again. */
    fun whole(r: RectF, tap: () -> Unit) { btns.add(Btn(RectF(r.left + 10, r.bottom - 68, r.left + 68, r.bottom - 10), draw = { c, a, d -> k.box(c, a, 14f, if (d) Pal.sun else Pal.ink); k.icon(c, "whole", a.centerX(), a.centerY(), 30f, if (d) Pal.ink else Color.WHITE) }, tap = tap)) }
    fun drawBtns(c: Canvas) { for (b in btns) b.draw(c, b.r, b === pressed) }

    fun ptr(e: Ptr) {
        if (e.act == Act.DOWN && pressed == null) {
            val b = btns.lastOrNull { it.r.contains(e.x, e.y) }
            if (b != null) { if (b.on) { pressed = b; pressId = e.id; pressAt = app.host.now(); redraw()
                if (b.hold > 0) app.host.later(b.hold) { if (pressed === b) { pressed = null; pressId = -1; b.tap(); redraw() } } }
                swallowed.add(e.id); return }
        }
        if (e.id in swallowed) {
            val b = pressed
            if (e.id == pressId && b != null) when (e.act) {
                Act.UP -> { pressed = null; pressId = -1; val r = RectF(b.r); r.inset(-14f, -14f); if (b.hold == 0L && r.contains(e.x, e.y)) b.tap(); redraw() }
                Act.CANCEL -> { pressed = null; pressId = -1; redraw() }
                else -> {}
            }
            if (e.act == Act.UP || e.act == Act.CANCEL) swallowed.remove(e.id)
            return
        }
        canvasPtr(e)
    }
    private val swallowed = HashSet<Int>()

    // ready-made buttons
    fun plate(x: Float, y: Float, w: Float, h: Float, icon: String, label: String?, on: Boolean = true, hot: Boolean = false, paper: Boolean = false, tap: () -> Unit) = Btn(RectF(x, y, x + w, y + h), on, 0, { c, r, d ->
        val col = if (hot) Pal.sun else if (paper) Pal.soft else Color.WHITE
        c.save(); if (d) c.translate(0f, 3f)
        if (!on) { k.box(c, r, 14f, if (paper) Color.rgb(0xF1, 0xF4, 0xF4) else Color.argb(70, 255, 255, 255)) } else { val s = RectF(r); s.offset(0f, if (d) 1f else 4f); k.box(c, s, 14f, Pal.matDark); k.box(c, r, 14f, col) }
        val ink = if (on) Pal.ink else if (paper) Color.rgb(0x9A, 0xA8, 0xB8) else Color.argb(150, 255, 255, 255)
        if (label == null) k.icon(c, icon, r.centerX(), r.centerY(), 30f, ink)
        else if (r.width() < 150 && r.height() > 58) { k.icon(c, icon, r.centerX(), r.top + r.height() * .36f, 28f, ink); k.text(c, label, r.centerX(), r.bottom - 17f, 19f, ink, true, maxW = r.width() - 12) }
        else { k.fill(ink); k.p.typeface = app.host.bold; k.p.textSize = 22f; val tw = min(k.p.measureText(Lang.t(label)), r.width() - 66); val x0 = r.centerX() - (tw + 38) / 2; k.icon(c, icon, x0 + 13, r.centerY(), 26f, ink); k.text(c, label, x0 + 38, r.centerY(), 22f, ink, true, Paint.Align.LEFT, r.width() - 66) }
        c.restore() }, tap)
}

class App(val host: Host) {
    val kit = Kit(host); var W = 1200f; var H = 800f; private var scale = 1f
    fun pageLines(p: Pic) = host.asset(p.id + ".txt").lines().filter { it.isNotEmpty() }.map { parsePath(it) }
    val allPics by lazy { parsePics(host.asset("pictures.txt")) }
    private var shownPics: List<Pic>? = null
    /** The pictures for the language in use: letters and short words differ. */
    val pics: List<Pic> get() = shownPics ?: allPics.filter { it.isFor(Lang.code) }.let { l -> if (Lang.code == "en") l else l.filter { it.group == "Letters" }.sortedBy { Lang.order(it) }.let { a -> l.filter { it.group != "Letters" } + a } }.also { shownPics = it }
    init { val c = Lang.all.map { it.first }.firstOrNull { host.getFlag("lang_$it", false) } ?: "en"; Lang.load(host, c); host.speakIn(c) }
    fun setLang(c: String) { for ((k, _) in Lang.all) host.setFlag("lang_$k", k == c); Lang.load(host, c); shownPics = null; host.hush(); host.speakIn(c) }
    val stickers by lazy { parseStickers(host.asset("stickers.txt")) }
    val shelf = Shelf(this); val puzzles by lazy { Puzzles(this) }; val words by lazy { Words(this) }
    private fun flag(k: String, d: Boolean) = host.getFlag(k, d)
    var joined = flag("write_joined", true); set(v) { field = v; host.setFlag("write_joined", v) }
    var loops = flag("write_loops", false); set(v) { field = v; host.setFlag("write_loops", v) }
    /** 0 left, 1 both, 2 right. Decides where the buttons go, so the writing hand is clear of them. */
    var hand = if (flag("hand_left", false)) 0 else if (flag("hand_both", false)) 1 else 2; set(v) { field = v; host.setFlag("hand_left", v == 0); host.setFlag("hand_both", v == 1) }
    var age = if (flag("age_young", false)) 0 else if (flag("age_old", false)) 2 else 1; set(v) { field = v; host.setFlag("age_young", v == 0); host.setFlag("age_old", v == 2) }
    var easy = flag("easy", false); set(v) { field = v; host.setFlag("easy", v); kit.easy = v }
    init { kit.easy = easy }
    /** Sums and times tables in the puzzles. */
    var learning = host.getFlag("learning", false)
    var screen: Screen = Home(this); private set
    var fingers = host.getFlag("fingers", false)
    var artist = host.getFlag("artist", false)
    var keepCopies = host.getFlag("copies", true)
    private val favs = HashMap<String, Boolean>()
    fun isFav(id: String) = favs.getOrPut(id) { host.getFlag("fav_$id", false) }
    fun setFav(id: String, on: Boolean) { favs[id] = on; host.setFlag("fav_$id", on) }
    /** Which levels of a picture have been finished: traced, dots, memory. */
    fun finished(id: String, level: Int) = host.getFlag("done_${id}_$level", false)
    var voice = host.getFlag("voice", true)
    fun say(t: String) { if (voice) host.say(Lang.t(t)) }
    /** Says words that are already in the right language. */
    fun sayRaw(t: String) { if (voice) host.say(t) }
    /** For the Hear it buttons and the listening game: always speaks, even with the voice switched off, and says why if it can't be heard. */
    fun hear(t: String) { toldAt = -999999L; host.say(t); if (host.turnedDown) note("Turn the tablet's volume up.") }
    private var toldAt = -999999L
    /** Says so now and then, not at every step. */
    fun noVoice() { if (host.now() - toldAt < 120_000L) return; toldAt = host.now(); note("No voice is working on this tablet. Ask a grown-up to press Voices in Grown-ups.") }
    private var noted = ""; private var noteEnd = -9999L
    private fun note(t: String) { noted = t; noteEnd = host.now() + 5000; host.invalidate(); host.later(5100) { host.invalidate() } }
    fun swapVoice(again: () -> Unit) { voice = !voice; host.setFlag("voice", voice); if (voice) again() else host.hush() }
    private var ready = false

    fun size(w: Int, h: Int) { if (w <= 0 || h <= 0) return; scale = min(h / 800f, w / 1060f); W = w / scale; H = h / scale; ready = true; screen.refresh() }
    fun go(s: Screen) { host.hush(); screen.save(true); screen = s; if (ready) s.refresh(); s.shown(); if (s is Board && !host.getFlag("tip_zoom", false)) { host.setFlag("tip_zoom", true); s.tell("Two fingers zoom in and move the picture.") }; host.invalidate() }
    fun draw(c: Canvas) { if (!ready) return; c.save(); c.scale(scale, scale); screen.draw(c)
        if (host.now() < noteEnd) { val r = RectF(W / 2 - 480, H - 170, W / 2 + 480, H - 96); kit.box(c, r, 20f, Pal.ink); kit.text(c, noted, r.centerX(), r.centerY(), 27f, Color.WHITE, true, maxW = r.width() - 50) }
        c.restore() }
    private var penAt = -9999L; private val palms = HashSet<Int>()
    fun penNear() { penAt = host.now() }
    fun penRecent() = host.now() - penAt < 3000
    fun ptr(act: Act, id: Int, x: Float, y: Float, pr: Float, kind: Kind) {
        if (kind != Kind.FINGER) penNear()
        else {
            // a hand resting on the glass while the pen is close must not press buttons or zoom
            if (act == Act.DOWN) { palms.remove(id); if (screen is Board && host.now() - penAt < 350) palms.add(id) }
            if (id in palms) { if (act == Act.UP || act == Act.CANCEL) palms.remove(id); screen.canvasPtr(Ptr(act, id, x / scale, y / scale, pr, kind, true)); return }   // still allowed to pinch
        }
        screen.ptr(Ptr(act, id, x / scale, y / scale, pr, kind))
    }
    var update: Update? = null; private var lookedAt = 0L
    /** A quiet check when the app opens, at most twice a day while it stays open. */
    fun lookForUpdate() { val t = host.now(); if (t - lookedAt < 12 * 3600_000L) return; lookedAt = t; host.findUpdate { u, _ -> if (u != null) { update = u; if (ready && (screen is Home || screen is GrownUps)) screen.refresh() } } }
    fun pause() = screen.save(false)
    fun back() = screen.back()
}

class Home(app: App) : Screen(app) {
    private var said = -9999L; private var saying = ""; private var choosing = false; private var latest: List<Pair<Shelf.Item, Bitmap>> = emptyList(); private var looked = false; private val art = HashMap<String, Bitmap>()
    private fun announce(t: String) { saying = t; said = app.host.now(); redraw(); app.host.later(3100) { redraw() } }
    override fun shown() { load() }
    private fun load() { app.host.background { val l = app.shelf.list().take(6).mapNotNull { i -> BitmapFactory.decodeFile(File(i.dir, "thumb.png").path, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 })?.let { i to it } }; app.host.ui { latest = l; looked = true; if (app.screen === this) refresh() } }
        app.host.background { val a = Chooser.sample(app, Chooser.Kind.NUMBERS); val b = Chooser.sample(app, Chooser.Kind.DOTS); app.host.ui { art["colour"] = a; art["dots"] = b; redraw() } } }
    private val low get() = 118f + (H - 800) / 2; private val strip get() = RectF(40f, low + 446, W - 40, low + 446 + 200)
    override fun layout() {
        val g = 20f; val w = min(300f, (W - 72 - 4 * g) / 5); val h = 410f; val x0 = (W - 5 * w - 4 * g) / 2; val y = low
        fun card(i: Int, tilt: Float, name: String, art: (Canvas, RectF) -> Unit, tap: () -> Unit) {
            val r = RectF(x0 + i * (w + g), y, x0 + i * (w + g) + w, y + h)
            btns.add(Btn(r, draw = { c, a, d -> c.save(); c.rotate(if (d) 0f else tilt, a.centerX(), a.centerY()); if (d) c.scale(.97f, .97f, a.centerX(), a.centerY())
                k.sheet(c, a); art(c, RectF(a.left + 18, a.top + 24, a.right - 18, a.bottom - 100)); k.text(c, name, a.centerX(), a.bottom - 52, 34f, Pal.ink, true, maxW = a.width() - 26); c.restore() }, tap = tap))
        }
        fun shot(n: String): (Canvas, RectF) -> Unit = { c, a -> art[n]?.let { b -> val hh = a.width() * .75f; c.drawBitmap(b, null, RectF(a.left, a.centerY() - hh / 2, a.right, a.centerY() + hh / 2), k.fill(Color.WHITE)) } }
        card(0, -1.6f, "Trace", { c, a -> traceArt(c, a) }) { app.go(Picker(app)) }
        card(1, 1f, "Colour", shot("colour")) { app.go(Menu.colour(app)) }
        card(2, -.7f, "Puzzles", shot("dots")) { app.go(Menu.puzzles(app)) }
        card(3, .8f, "Writing", { c, a -> for (i in 0..2) WritingMenu.sample(app, k, c, listOf("abc", "bd", "the")[i], RectF(a.left, a.top + i * a.height() / 3, a.right, a.top + (i + 1) * a.height() / 3), if (i == 1) Pal.leaf else Pal.ink) }) { app.go(WritingMenu(app)) }
        card(4, -1.2f, "Free Draw", { c, a -> drawArt(c, a) }) { app.go(Editor.blank(app)) }
        // the newest drawings, ready to carry on with
        val s = strip; btns.add(Btn(s, draw = { c, r, d -> k.box(c, r, 18f, if (d) Color.rgb(0x12, 0x47, 0x43) else Pal.matDark); val w1 = 200f; k.icon(c, "photo", r.left + w1 / 2, r.centerY() - 34, 46f, Color.WHITE); k.text(c, "My Pictures", r.left + w1 / 2, r.centerY() + 24, 30f, Color.WHITE, true, maxW = w1 - 24)
            if (looked && latest.isEmpty()) k.text(c, "Pictures you trace or draw are kept here for you.", r.left + w1 + (r.width() - w1) / 2, r.centerY(), 27f, Color.WHITE, maxW = r.width() - w1 - 40) }) { app.go(Gallery(app)) })
        val th = s.height() - 36; val tw = th * 4 / 3; var x = s.left + 206
        for ((i, b) in latest) { if (x + tw > s.right - 10) break; val r = RectF(x, s.top + 18, x + tw, s.bottom - 18); x += tw + 16
            btns.add(Btn(r, draw = { c, a, d -> if (d) { c.save(); c.scale(.96f, .96f, a.centerX(), a.centerY()) }; k.sheet(c, a); c.drawBitmap(b, null, RectF(a.left + 5, a.top + 5, a.right - 5, a.bottom - 5), k.fill(Color.WHITE)); if (i.unfinished) { val t = RectF(a.left + 5, a.bottom - 37, a.left + 116, a.bottom - 5); k.box(c, t, 0f, Pal.sun); k.text(c, "Keep going", t.centerX(), t.centerY(), 17f, Pal.ink, true, maxW = 102f) }; if (d) c.restore() }) { app.shelf.open(i) { q -> if (app.screen === this && q != null) { q.from = { Home(app) }; app.go(q) } } }) }
        val gr = RectF(W - 190, 26f, W - 26, 80f)
        btns.add(Btn(gr, draw = { c, r, d -> k.box(c, r, 27f, if (d) Pal.sun else Pal.matDark); k.text(c, "Grown-ups", r.centerX(), r.centerY(), 21f, if (d) Pal.ink else Color.WHITE, true, maxW = r.width() - 26); if (app.update != null) { c.drawCircle(r.right - 10, r.top + 8, 13f, k.fill(Pal.mat)); c.drawCircle(r.right - 10, r.top + 8, 10f, k.fill(Pal.sun)) } }) { app.go(GrownUps(app)) })
        // shows what a press will change to: a finger while the pen is in use, a pen while fingers are
        btns.add(Btn(RectF(26f, 26f, 236f, 84f), draw = { c, r, d ->
            val s = RectF(r); s.offset(0f, 5f); k.box(c, s, 18f, Pal.matDark); val a = RectF(r); if (d) a.offset(0f, 3f); k.box(c, a, 18f, if (d) Pal.sun else Color.WHITE)
            k.icon(c, if (app.fingers) "pen" else "finger", a.left + 40, a.centerY(), 42f, Pal.ink); k.text(c, if (app.fingers) "Use pen" else "Use finger", a.left + 74, a.centerY(), 24f, Pal.ink, true, Paint.Align.LEFT, 112f) }) {
            app.fingers = !app.fingers; app.host.setFlag("fingers", app.fingers); announce(if (app.fingers) "You can draw with your finger now" else "Only the pen draws now") })
        btns.add(Btn(RectF(W - 380, 26f, W - 204, 80f), draw = { c, r, d -> k.box(c, r, 27f, if (d) Pal.sun else Pal.matDark); val col = if (d) Pal.ink else Color.WHITE; k.icon(c, "globe", r.left + 30, r.centerY(), 27f, col); k.text(c, Lang.name, r.left + 52, r.centerY(), 21f, col, true, Paint.Align.LEFT, r.width() - 72, raw = true) }) { choosing = true; refresh() })
        if (choosing) {
            btns.add(Btn(RectF(0f, 0f, W, H), draw = { c, r, _ -> c.drawRect(r, k.fill(Color.argb(150, 0, 20, 20))) }) { choosing = false; refresh() })
            val b = RectF(W / 2 - 400, H / 2 - 190, W / 2 + 400, H / 2 + 190); btns.add(Btn(b, draw = { c, r, _ -> k.sheet(c, r) }) {})
            Lang.all.forEachIndexed { i, (code, name) -> val bw = 240f; val bh = 100f; val x = b.left + 20 + (i % 3) * (bw + 20); val y = b.top + 20 + (i / 3) * (bh + 20)
                btns.add(Btn(RectF(x, y, x + bw, y + bh), draw = { c, r, d -> k.box(c, r, 16f, if (code == Lang.code || d) Pal.sun else Pal.soft); k.text(c, name, r.centerX(), r.centerY(), 32f, Pal.ink, true, maxW = bw - 24, raw = true) }) {
                    choosing = false; app.setLang(code); refresh(); if (app.host.hasVoice) app.say("Hello!") else announce(Lang.t("This tablet has no {0} voice yet", name)) }) }
        }
    }
    private fun traceArt(c: Canvas, a: RectF) {
        val pic = app.pics.first { it.id == "elephant" }; val s = a.width() / 700f; c.save(); c.translate(a.centerX() - 395 * s, a.centerY() - 320 * s); c.scale(s, s)
        pic.steps.forEachIndexed { i, st -> for (p in st.paths) { if (i < 3) k.line(Pal.ink, 15f) else { k.line(Color.rgb(0x8F, 0xB7, 0xB2), 10f); k.p.pathEffect = DashPathEffect(floatArrayOf(4f, 22f), 0f) }; c.drawPath(p, k.p) } }
        c.restore()
    }
    private val squiggle = listOf(parsePath("M10 60 C50 5 70 5 80 50 C90 95 110 95 130 50 C150 10 170 20 180 60 C190 95 215 90 235 45"), parsePath("M10 130 C60 85 90 175 130 130 C170 85 200 170 235 125"), parsePath("M10 200 C50 160 80 240 120 200 C160 160 190 235 235 195"))
    private fun drawArt(c: Canvas, a: RectF) {
        c.save(); c.translate(a.left + 10, a.top + 18); val s = (a.width() - 20) / 245f; c.scale(s, s)
        val cs = intArrayOf(Pal.tomato, Pal.sun, Color.rgb(0x2B, 0x62, 0xC9)); val ws = floatArrayOf(13f, 24f, 17f)
        for (i in 0..2) { k.line(cs[i], ws[i]); c.drawPath(squiggle[i], k.p) }; c.restore()
    }
    override fun draw(c: Canvas) { k.mat(c, W, H); k.text(c, "Doodle Steps", W / 2, 56f, 54f, Color.WHITE, true, maxW = W - 780)
        drawBtns(c); if (app.host.now() - said < 3000) { k.fill(Color.WHITE); k.p.typeface = app.host.bold; k.p.textSize = 27f; val tw = k.p.measureText(Lang.t(saying)) / 2 + 34; val b = RectF(W / 2 - tw, 100f, W / 2 + tw, 156f); k.box(c, b, 28f, Pal.ink); k.text(c, saying, W / 2, b.centerY(), 27f, Color.WHITE, true) } }
    override fun back() { if (choosing) { choosing = false; refresh() } else app.host.leave() }
}

/** Vertical scrolling with a finger or the pen, shared by the picture grids. */
abstract class Scroller(app: App) : Screen(app) {
    var top = 0f; var tall = 0f; private var id = -1; private var y0 = 0f; private var x0 = 0f; private var t0 = 0f; private var moved = false
    abstract val view: RectF
    abstract fun tapAt(x: Float, y: Float)
    override fun canvasPtr(e: Ptr) {
        when (e.act) {
            Act.DOWN -> if (id < 0 && view.contains(e.x, e.y)) { id = e.id; y0 = e.y; x0 = e.x; t0 = top; moved = false }
            Act.MOVE -> if (e.id == id) { if (abs(e.y - y0) > 12) moved = true; if (moved) { top = (t0 + y0 - e.y).coerceIn(0f, max(0f, tall - view.height())); redraw() } }
            Act.UP -> if (e.id == id) { id = -1; if (!moved && hypot(e.x - x0, e.y - y0) < 16) tapAt(e.x, e.y + top) }
            Act.CANCEL -> if (e.id == id) id = -1
        }
    }
    fun bar(c: Canvas) { if (tall > view.height() + 1) { val h = view.height() * view.height() / tall; val y = view.top + (view.height() - h) * top / (tall - view.height()); k.box(c, RectF(view.right + 8, y, view.right + 14, y + h), 3f, Color.argb(150, 255, 255, 255)) } }
}

class Picker(app: App) : Scroller(app) {
    companion object { var group = "Animals"; val thumbs = HashMap<String, Bitmap>(); private var side = 0f }
    private val groups = listOf("Favourites", "Animals", "Pets", "Jungle and Safari", "Horses", "Under the Sea", "Dinosaurs", "People and Jobs", "Monsters and Robots", "Space", "Fairies and Magic", "Sparkly Things", "Food", "Sports", "Music", "Toys and Games", "Vehicles", "Buildings", "Famous Places", "Nature", "Holidays", "Faces", "Shapes", "Patterns", "3D Drawing", "Letters", "Words", "Numbers", "My photos").let { l -> val have = app.pics.mapTo(HashSet()) { it.group }; l.filter { it in have || it == "Favourites" || it == "My photos" } }
    // the list of groups slides up and down on its own
    private val rowH get() = max(47f, (H - 110) / groups.size); private val sideMax get() = max(0f, groups.size * rowH - (H - 108)); private var sideId = -1; private var sy = 0f; private var s0 = 0f; private var slid = false; private var held = -1
    private fun showGroup() { val i = max(0, groups.indexOf(group)); val y = i * rowH; if (y < side) side = y - rowH / 2; if (y + rowH > side + H - 108) side = y + rowH - (H - 108) + rowH / 2; side = side.coerceIn(0f, sideMax) }
    override fun canvasPtr(e: Ptr) {
        if (e.act == Act.DOWN && sideId < 0 && e.x < 272 && e.y > 94) { sideId = e.id; sy = e.y; s0 = side; slid = false; held = ((e.y - 98 + side) / rowH).toInt(); redraw(); return }
        if (e.id != sideId) { super.canvasPtr(e); return }
        when (e.act) {
            Act.MOVE -> { if (abs(e.y - sy) > 14) { slid = true; held = -1 }; if (slid) { side = (s0 + sy - e.y).coerceIn(0f, sideMax); redraw() } }
            Act.UP -> { val i = held; sideId = -1; held = -1; if (!slid && i in groups.indices) { if (group != groups[i]) { group = groups[i]; thumbs.clear() }; load() }; redraw() }
            Act.CANCEL -> { sideId = -1; held = -1; redraw() }
            else -> {}
        }
    }
    private var items: List<Pic> = emptyList()
    override val view get() = RectF(290f, 20f, W - 30, H - 10)
    private val cols = 4; private val gap = 20f
    private val cw get() = (view.width() - gap * (cols - 1)) / cols; private val ch get() = cw * .75f + 68
    override fun shown() { load() }
    private fun load() { if (group == "Favourites") app.host.background { val l = app.pics.filter { app.isFav(it.id) } + app.shelf.photos().filter { app.isFav(it.id) }; app.host.ui { if (group == "Favourites") { val t = top; items = l; measure(); top = t.coerceIn(0f, max(0f, tall - view.height())); redraw() } } }
        else if (group == "My photos") app.host.background { val l = app.shelf.photos(); app.host.ui { items = l; measure(); redraw() } } else { items = app.pics.filter { it.group == group }; measure(); redraw() } }
    private val extra get() = if (group == "My photos") 1 else 0
    private fun measure() { tall = ((items.size + extra + cols - 1) / cols) * (ch + gap) + 20; top = 0f }
    override fun layout() {
        btns.add(plate(20f, 20f, 236f, 62f, "back", "Back") { back() })
        showGroup()
    }
    private fun drawSide(c: Canvas) {
        c.save(); c.clipRect(0f, 92f, 274f, H)
        groups.forEachIndexed { i, g -> val y = 98 + i * rowH - side; if (y < H && y + rowH > 90) { val on = g == group; val a = RectF(-10f, y, if (on) 268f else if (i == held) 250f else 236f, y + rowH - 8)
            k.box(c, a, 12f, if (on) Color.WHITE else Pal.matDark); k.text(c, g, 22f, a.centerY(), 25f, if (on) Pal.ink else Color.WHITE, on, Paint.Align.LEFT, 206f) } }
        // a small arrow while there is more to see
        fun more(y: Float, d: Float) { c.drawCircle(253f, y, 17f, k.fill(Pal.sun)); k.line(Pal.ink, 4f); c.drawLine(245f, y - 3 * d, 253f, y + 5 * d, k.p); c.drawLine(253f, y + 5 * d, 261f, y - 3 * d, k.p) }
        if (side < sideMax - 8) more(H - 26, 1f); if (side > 8) more(118f, -1f)
        c.restore()
    }
    override fun draw(c: Canvas) {
        k.mat(c, W, H); val v = view; c.save(); c.clipRect(v.left - 8, 0f, v.right + 8, H)
        for (i in 0 until items.size + extra) {
            val x = v.left + (i % cols) * (cw + gap); val y = v.top + (i / cols) * (ch + gap) - top; if (y > H || y + ch < 0) continue
            val r = RectF(x, y, x + cw, y + ch); k.sheet(c, r)
            if (i < extra) { k.icon(c, "photo", r.centerX(), r.top + ch * .36f, 62f, Pal.leaf); k.text(c, "Use a photo", r.centerX(), r.bottom - 34, 25f, Pal.ink, true, maxW = cw - 20); continue }
            val pic = items[i - extra]; val loved = app.isFav(pic.id); thumb(pic)?.let { b -> c.drawBitmap(b, null, RectF(x + 6, y + 6, x + cw - 6, y + 6 + (cw - 12) * .75f), k.fill(Color.WHITE)) }
            val y1 = r.top + 6 + (cw - 12) * .75f
            k.icon(c, if (loved) "loved" else "heart", r.right - 25, r.top + 25, 25f, Color.rgb(0xB4, 0xC0, 0xCC))
            val lv = (0..2).filter { app.finished(pic.id, it) }
            if (lv.isNotEmpty()) { c.drawCircle(r.left + 23, r.top + 23, 16f, k.fill(Pal.leaf)); k.icon(c, "tick", r.left + 23, r.top + 23, 18f, Color.WHITE); lv.filter { it > 0 }.forEachIndexed { j, _ -> k.icon(c, "star", r.left + 23, r.top + 56 + j * 27, 20f, Pal.sun) } }
            if (pic.page) k.text(c, pic.name, r.centerX(), (y1 + r.bottom) / 2 - 2, 23f, Pal.ink, true, maxW = cw - 20)
            else if (pic.group in listOf("Letters", "Words", "Numbers", "Shapes", "My photos")) k.text(c, pic.name, r.centerX(), (y1 + r.bottom) / 2 - 2, 25f, Pal.ink, true, maxW = cw - 20, raw = pic.group != "Shapes")
            else { k.text(c, pic.name, r.centerX(), y1 + 20, 23f, Pal.ink, true, maxW = cw - 20); k.text(c, arrayOf("Easy", "Medium", "Tricky")[pic.level - 1], r.centerX(), y1 + 47, 17f, Pal.grey) }
        }
        c.restore(); bar(c)
        if (group == "Favourites" && items.isEmpty()) { k.text(c, "No favourites yet", v.centerX(), H / 2 - 30, 40f, Color.WHITE, true); k.text(c, "Press the heart on a picture to keep it here.", v.centerX(), H / 2 + 24, 27f, Color.WHITE, maxW = v.width() - 30) }; drawSide(c)
        drawBtns(c)
    }
    private val drawing = HashSet<String>()
    /** Detailed pages take a moment to draw, so that happens in the background. */
    private fun pageThumb(p: Pic): Bitmap? {
        thumbs[p.id]?.let { return it }
        if (drawing.add(p.id)) app.host.background {
            if (app.screen !== this) { app.host.ui { drawing.remove(p.id) }; return@background }
            val b = Bitmap.createBitmap(400, 300, Bitmap.Config.RGB_565); val c = Canvas(b); c.drawColor(Color.WHITE); c.scale(.5f, .5f); val q = Kit.pagePen(2.4f)
            for (l in app.pageLines(p)) c.drawPath(l, q)
            app.host.ui { drawing.remove(p.id); thumbs[p.id] = b; redraw() }
        }
        return null
    }
    private fun thumb(p: Pic): Bitmap? = if (p.page) pageThumb(p) else thumbs.getOrPut(p.id) {
        val b = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.drawColor(Color.WHITE); c.scale(.5f, .5f); k.line(Pal.ink, if (p.group == "My photos") 5f else 8f)
        for (s in p.steps) for (q in s.paths) c.drawPath(q, k.p); b }
    override fun tapAt(x: Float, y: Float) {
        val v = view; val cx = ((x - v.left) / (cw + gap)).toInt(); val i = ((y - v.top) / (ch + gap)).toInt() * cols + cx - extra; if (cx !in 0 until cols || i >= items.size) return
        if (i >= 0) { val lx = (x - v.left) % (cw + gap); val ly = (y - v.top) % (ch + gap); if (lx > cw || ly > ch) return
            if (lx > cw - 54 && ly < 54) { val p = items[i]; app.setFav(p.id, !app.isFav(p.id)); if (group == "Favourites") load() else redraw(); return } }
        if (i < 0) app.host.pickPhoto { b -> if (b != null) app.go(PhotoScreen(app, b)) } else items[i].let { app.go(if (it.page) Editor.page(app, it).also { e -> e.from = { Picker(app) } } else Trace(app, it)) }
    }
}

class PhotoScreen(app: App, private val photo: Bitmap) : Screen(app) {
    private var detail = 1; private var pic: Pic? = null; private var busy = true; private val id = "photo_" + app.host.now(); private val name = Lang.t("Photo {0}", java.text.SimpleDateFormat("d MMM", java.util.Locale(Lang.code)).format(java.util.Date(app.host.now())))
    override fun shown() { work() }
    private fun work() { busy = true; refresh(); val d = detail; app.host.background { val r = try { PhotoLines.trace(photo, d, id, name) } catch (e: Throwable) { null }; app.host.ui { if (d == detail) { pic = r; busy = false; if (app.screen === this) refresh() } } } }
    override fun layout() {
        btns.add(plate(20f, 20f, 236f, 62f, "back", "Back") { back() })
        listOf("Fewer lines", "Some lines", "Lots of lines").forEachIndexed { i, t -> val w = 210f; val x = W / 2 - 1.5f * w - 10 + i * (w + 10)
            btns.add(Btn(RectF(x, H - 170, x + w, H - 112), draw = { c, r, _ -> k.box(c, r, 14f, if (i == detail) Pal.sun else Pal.matDark); k.text(c, t, r.centerX(), r.centerY(), 24f, if (i == detail) Pal.ink else Color.WHITE, true, maxW = w - 16) }) { if (detail != i) { detail = i; work() } }) }
        val ok = pic != null && !busy; btns.add(plate(W / 2 - 150, H - 92, 300f, 68f, "tick", "Trace this one", ok, ok) { pic?.let { app.shelf.savePhoto(it); Picker.group = "My photos"; Picker.thumbs.remove(it.id); app.go(Trace(app, it)) } })
    }
    override fun draw(c: Canvas) {
        k.mat(c, W, H); val h = H - 300; val w = min(h * 4 / 3, (W - 100) / 2); val hh = w * .75f; val y = 100f + (H - 290 - hh) / 2
        val a = RectF(W / 2 - w - 14, y, W / 2 - 14, y + hh); val b = RectF(W / 2 + 14, y, W / 2 + 14 + w, y + hh); k.sheet(c, a); k.sheet(c, b)
        val s = min((w - 20) / photo.width, (hh - 20) / photo.height); val pw = photo.width * s; val ph = photo.height * s
        c.drawBitmap(photo, null, RectF(a.centerX() - pw / 2, a.centerY() - ph / 2, a.centerX() + pw / 2, a.centerY() + ph / 2), k.fill(Color.WHITE))
        val p = pic
        if (busy) k.text(c, "Finding the lines", b.centerX(), b.centerY(), 28f, Pal.grey)
        else if (p == null) k.wrap(c, "No clear lines in this photo. Try one with a plain background and good light.", b.centerX(), b.centerY() - 40, 26f, w - 60)
        else { c.save(); c.translate(b.left, b.top); c.scale(w / PW, w / PW); k.line(Pal.ink, 5f); for (st in p.steps) for (q in st.paths) c.drawPath(q, k.p); c.restore() }
        drawBtns(c)
    }
    override fun back() = app.go(Picker(app))
}

class Gallery(app: App) : Scroller(app) {
    private var items: List<Shelf.Item> = emptyList(); private val thumbs = HashMap<String, Bitmap?>(); private var loaded = false; private var binning = false; private var ask: Shelf.Item? = null
    override val view get() = RectF(40f, 104f, W - 40, H - 10)
    private val cols = 4; private val gap = 22f; private val cw get() = (view.width() - gap * (cols - 1)) / cols; private val ch get() = (cw - 16) * .75f + 16
    override fun shown() { load() }
    private fun load() { app.host.background { val l = app.shelf.list(); val t = l.associate { it.id to BitmapFactory.decodeFile(File(it.dir, "thumb.png").path, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }) }; app.host.ui { items = l; thumbs.clear(); thumbs.putAll(t); loaded = true; tall = ((l.size + cols - 1) / cols) * (ch + gap) + 20; top = top.coerceIn(0f, max(0f, tall - view.height())); if (l.isEmpty()) binning = false; refresh() } } }
    override fun layout() {
        ask?.let { a ->
            val x = W / 2; val y = H / 2 + 90
            btns.add(Btn(RectF(0f, 0f, W, H), draw = { _, _, _ -> }) {})
            btns.add(plate(x - 250, y, 240f, 66f, "back", "Keep it", paper = true) { ask = null; refresh() }); btns.add(plate(x + 10, y, 240f, 66f, "bin", "Throw away", hot = true) { ask = null; app.shelf.delete(a); load() }); return }
        btns.add(plate(20f, 20f, 180f, 62f, "back", "Back") { back() })
        if (items.isNotEmpty()) btns.add(plate(W - 220, 20f, 200f, 62f, if (binning) "tick" else "bin", if (binning) "Done" else "Throw away", hot = binning) { binning = !binning; refresh() })
    }
    override fun draw(c: Canvas) {
        k.mat(c, W, H); val v = view; c.save(); c.clipRect(0f, 94f, W, H)
        items.forEachIndexed { i, it ->
            val x = v.left + (i % cols) * (cw + gap); val y = v.top + (i / cols) * (ch + gap) - top; if (y < H && y + ch > 0) {
                val r = RectF(x, y, x + cw, y + ch); k.sheet(c, r); thumbs[it.id]?.let { b -> c.drawBitmap(b, null, RectF(x + 8, y + 8, r.right - 8, r.bottom - 8), k.fill(Color.WHITE)) }
                if (it.unfinished) { val t = RectF(x + 8, r.bottom - 44, x + 128, r.bottom - 8); k.box(c, t, 0f, Pal.sun); k.text(c, "Keep going", t.centerX(), t.centerY(), 19f, Pal.ink, true, maxW = 110f) }
                if (binning) { c.drawCircle(r.right - 32, y + 32, 25f, k.fill(Pal.tomato)); k.icon(c, "bin", r.right - 32, y + 32, 27f, Color.WHITE) }
            } }
        c.restore(); bar(c); k.text(c, "My Pictures", W / 2, 50f, 40f, Color.WHITE, true)
        if (loaded && items.isEmpty()) { k.text(c, "Nothing here yet", W / 2, H / 2 - 30, 40f, Color.WHITE, true); k.text(c, "Pictures you trace or draw are kept here for you.", W / 2, H / 2 + 24, 27f, Color.WHITE) }
        ask?.let { a -> c.drawRect(0f, 0f, W, H, k.fill(Color.argb(150, 0, 20, 20))); val r = RectF(W / 2 - 290, H / 2 - 210, W / 2 + 290, H / 2 + 186); k.sheet(c, r)
            thumbs[a.id]?.let { b -> c.drawBitmap(b, null, RectF(W / 2 - 120, r.top + 26, W / 2 + 120, r.top + 206), k.fill(Color.WHITE)) }; k.text(c, "Throw this picture away for good?", W / 2, H / 2 + 42, 30f, Pal.ink, true, maxW = 530f) }
        drawBtns(c)
    }
    override fun tapAt(x: Float, y: Float) {
        val v = view; val cx = ((x - v.left) / (cw + gap)).toInt(); val i = ((y - v.top) / (ch + gap)).toInt() * cols + cx; if (cx !in 0 until cols || i !in items.indices) return
        if (binning) { ask = items[i]; refresh() } else app.shelf.open(items[i]) { s -> if (app.screen === this && s != null) { s.from = { Gallery(app) }; app.go(s) } }
    }
}

class GrownUps(app: App) : Screen(app) {
    private var note = ""; private var photos = 0; private var sure = false; private var busy = false; private var got = -1; private var state = ""; private var about: Update? = null
    override fun shown() { app.host.background { val n = app.shelf.photos().size; app.host.ui { photos = n; refresh() } } }
    override fun layout() {
        btns.add(plate(20f, 20f, 180f, 62f, "back", "Back") { back() }); val x = W / 2 - 380
        fun switch(y: Float, title: String, about: () -> String, on: () -> Boolean, flip: () -> Unit) = btns.add(Btn(RectF(x, y, x + 760, y + 86), draw = { c, r, _ -> k.sheet(c, r); k.text(c, title, r.left + 28, r.top + 28, 26f, Pal.ink, true, Paint.Align.LEFT, 590f)
            k.text(c, about(), r.left + 28, r.top + 61, 19f, Pal.grey, false, Paint.Align.LEFT, 590f)
            val s = RectF(r.right - 116, r.centerY() - 26, r.right - 24, r.centerY() + 26); k.box(c, s, 26f, if (on()) Pal.leaf else Color.rgb(0x9A, 0xA8, 0xB8)); c.drawCircle(if (on()) s.right - 26 else s.left + 26, s.centerY(), 21f, k.fill(Color.WHITE)) }, tap = flip))
        switch(88f, "Draw with a finger", { "Turn on if the pen is lost or not working. Resting hands will leave marks." }, { app.fingers }) { app.fingers = !app.fingers; app.host.setFlag("fingers", app.fingers); redraw() }
        switch(180f, "Copy drawings to Photos", { if (!app.keepCopies) "Off. Drawings are only kept inside this app." else if (app.shelf.copyFailed) "The last copy didn't work. The tablet may be full." else "Finished drawings are copied by themselves, ready to print or share." }, { app.keepCopies }) {
            app.keepCopies = !app.keepCopies; app.host.setFlag("copies", app.keepCopies); note = if (app.keepCopies) "Copying drawings to Photos" else ""; redraw()
            if (app.keepCopies) app.shelf.catchUp { note = if (app.shelf.copyFailed) "" else "Finished drawings are in Photos, in the Doodle Steps folder."; redraw() } }
        switch(548f, "Learning", { if (app.learning) "On. Puzzles use sums and counting in 2s, 5s and 10s." else "Off. Turn on for sums and times tables in the puzzles." }, { app.learning }) { app.learning = !app.learning; app.host.setFlag("learning", app.learning); redraw() }
        switch(640f, "Easier reading", { "Off-white pages, with bigger, more spaced-out words." }, { app.easy }) { app.easy = !app.easy; refresh() }
        btns.add(plate(x + 480, 285f, 256f, 58f, "bin", if (sure) "Yes, remove" else "Remove", photos > 0, hot = sure, paper = true) { if (!sure) { sure = true; note = "Press again to remove them for good."; refresh(); return@plate }; sure = false; app.shelf.deletePhotos(); photos = 0; note = "Photo tracings removed. Finished drawings are still in My Pictures."; refresh() })
        btns.add(plate(x + 480, 377f, 256f, 58f, "voice", "Voices", paper = true) { if (!app.host.voiceSettings()) { note = "Open the tablet's settings and look for Text-to-speech."; redraw() } })
        val u = app.update
        btns.add(plate(x + 480, 469f, 256f, 58f, "down", if (got >= 0) "$got%" else if (busy) "Checking" else if (u != null) Lang.t("Update to {0}", u.version) else "Check now", !busy, hot = u != null, paper = true) {
            busy = true; state = ""
            if (u == null) app.host.findUpdate { n, e -> busy = false; app.update = n; state = e ?: if (n == null) "You have the newest version." else ""; about = n; if (app.screen === this) refresh() }
            else { got = 0; app.host.install(u, { got = it; if (app.screen === this) refresh() }) { m -> busy = false; got = -1; state = m; about = u; if (app.screen === this) refresh() } }
            refresh() })
    }
    override fun draw(c: Canvas) {
        k.mat(c, W, H); k.text(c, "Grown-ups", W / 2, 50f, 40f, Color.WHITE, true); val x = W / 2 - 380
        k.sheet(c, RectF(x, 272f, x + 760, 358f)); k.text(c, "Remove photo tracings", x + 28, 300f, 26f, Pal.ink, true, Paint.Align.LEFT, 430f); k.text(c, if (photos == 0) "There are none in the Trace list." else if (photos == 1) "There is 1 in the Trace list." else Lang.t("There are {0} in the Trace list.", "$photos"), x + 28, 333f, 19f, Pal.grey, false, Paint.Align.LEFT, 440f)
        k.sheet(c, RectF(x, 364f, x + 760, 450f)); k.text(c, Lang.t("Voice: {0}", Lang.name), x + 28, 392f, 26f, Pal.ink, true, Paint.Align.LEFT, 430f, raw = true); k.text(c, if (app.host.hasVoice) "Ready. Steps are read out loud." else "Not on this tablet yet. Press to add it.", x + 28, 425f, 19f, Pal.grey, false, Paint.Align.LEFT, 440f)
        k.sheet(c, RectF(x, 456f, x + 760, 542f)); k.text(c, Lang.t("App version {0}", app.host.version), x + 28, 484f, 26f, Pal.ink, true, Paint.Align.LEFT, 430f); k.text(c, if (got >= 0) "Downloading the update." else if (state.isNotEmpty() && about === app.update) state else if (app.update != null) "A new version is ready." else "New versions appear here.", x + 28, 517f, 19f, Pal.grey, false, Paint.Align.LEFT, 440f)
        k.text(c, note, W / 2, 746f, 20f, Color.WHITE, true, maxW = 760f); k.text(c, "This app never sends drawings or photos anywhere. It only goes online to look for updates.", W / 2, H - 21, 19f, Color.WHITE, maxW = W - 60); drawBtns(c)
    }
}
