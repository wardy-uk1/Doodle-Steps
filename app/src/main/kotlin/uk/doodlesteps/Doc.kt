package uk.doodlesteps

import android.graphics.*
import kotlin.math.*

class Layer(val bmp: Bitmap = Bitmap.createBitmap(DW, DH, Bitmap.Config.ARGB_8888), var name: String = "Layer") {
    val canvas = Canvas(bmp); var visible = true
}

private const val T = 150
private const val COLS = DW / T

/** The drawing: up to four see-through layers plus undo. Undo keeps only the small squares that changed. */
class Doc {
    val layers = ArrayList<Layer>(); var active = 0; var dirty = false
    val layer get() = layers[active]

    private sealed class Edit {
        class Tiles(val layer: Layer, val map: HashMap<Int, Bitmap>) : Edit()
        class Add(val layer: Layer, val at: Int) : Edit()
        class Del(val layer: Layer, val at: Int) : Edit()
    }
    private class Entry(val edits: List<Edit>)
    private val undo = ArrayDeque<Entry>(); private val redo = ArrayDeque<Entry>()
    private var open: HashMap<Int, Bitmap>? = null; private var openLayer: Layer? = null
    private val copy = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC) }
    val canUndo get() = undo.isNotEmpty(); val canRedo get() = redo.isNotEmpty(); val undoDepth get() = undo.size

    fun begin(l: Layer) { open = HashMap(); openLayer = l }
    /** Call before changing pixels in this area. */
    fun touch(l: Float, t: Float, r: Float, b: Float) {
        val m = open ?: return; val src = openLayer ?: return
        val x0 = max(0, floor(l).toInt() / T); val x1 = min(COLS - 1, ceil(r).toInt() / T)
        val y0 = max(0, floor(t).toInt() / T); val y1 = min(DH / T - 1, ceil(b).toInt() / T)
        if (r < 0 || b < 0) return
        for (y in y0..y1) for (x in x0..x1) { val k = y * COLS + x; if (k !in m) m[k] = grab(src, k) }
    }
    private fun grab(l: Layer, k: Int): Bitmap {
        val x = (k % COLS) * T; val y = (k / COLS) * T
        val b = Bitmap.createBitmap(T, T, Bitmap.Config.ARGB_8888)
        Canvas(b).drawBitmap(l.bmp, Rect(x, y, x + T, y + T), Rect(0, 0, T, T), copy); return b
    }
    /** Returns true if something changed. */
    fun commit(): Boolean {
        val m = open; val l = openLayer; open = null; openLayer = null
        if (m == null || l == null || m.isEmpty()) return false
        push(Entry(listOf(Edit.Tiles(l, m)))); return true
    }
    /** Put back whatever the unfinished stroke changed. */
    fun rollback() {
        val m = open; val l = openLayer; open = null; openLayer = null
        if (m != null && l != null) for ((k, b) in m) l.canvas.drawBitmap(b, ((k % COLS) * T).toFloat(), ((k / COLS) * T).toFloat(), copy)
    }
    private fun push(e: Entry) {
        undo.addLast(e); redo.clear(); dirty = true
        var tiles = undo.sumOf { cost(it) }
        while ((tiles > 1000 || undo.size > 60) && undo.size > 1) tiles -= cost(undo.removeFirst())   // about 90 MB at most
    }
    private fun cost(e: Entry) = e.edits.sumOf { if (it is Edit.Tiles) it.map.size else 108 }
    private fun flip(e: Entry): Entry = Entry(e.edits.asReversed().map { x ->
        when (x) {
            is Edit.Tiles -> {
                val other = HashMap<Int, Bitmap>()
                for ((k, b) in x.map) { other[k] = grab(x.layer, k); x.layer.canvas.drawBitmap(b, ((k % COLS) * T).toFloat(), ((k / COLS) * T).toFloat(), copy) }
                val i = layers.indexOf(x.layer); if (i >= 0) active = i
                Edit.Tiles(x.layer, other)
            }
            is Edit.Add -> { layers.remove(x.layer); active = active.coerceIn(0, layers.size - 1); Edit.Del(x.layer, x.at) }
            is Edit.Del -> { layers.add(min(x.at, layers.size), x.layer); active = layers.indexOf(x.layer); Edit.Add(x.layer, x.at) }
        }
    })
    fun undo() { if (open != null) { rollback(); return }; if (undo.isEmpty()) return; redo.addLast(flip(undo.removeLast())); dirty = true }
    fun redo() { if (redo.isEmpty() || open != null) return; undo.addLast(flip(redo.removeLast())); dirty = true }

    fun addLayer(name: String) { val l = Layer(name = name); val at = active + 1; layers.add(at, l); active = at; push(Entry(listOf(Edit.Add(l, at)))) }
    fun removeLayer() { if (layers.size < 2) return; val at = active; val l = layers.removeAt(at); active = max(0, at - 1); push(Entry(listOf(Edit.Del(l, at)))) }
    fun clearAll(keep: String? = null) {
        val e = layers.filter { it.name != keep }.map { l -> val m = HashMap<Int, Bitmap>(); for (k in 0 until COLS * (DH / T)) m[k] = grab(l, k); l.bmp.eraseColor(0); Edit.Tiles(l, m) as Edit }
        push(Entry(e))
    }
    fun isBlank(): Boolean {
        val s = Bitmap.createBitmap(180, 135, Bitmap.Config.ARGB_8888); val c = Canvas(s); val p = Paint(Paint.FILTER_BITMAP_FLAG)
        val px = IntArray(180 * 135)
        for (l in layers) { // half-size steps so that thin lines are not missed
            var b = l.bmp; var w = DW / 2; var h = DH / 2
            while (w >= 225) { val n = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); Canvas(n).drawBitmap(b, null, Rect(0, 0, w, h), p); b = n; w /= 2; h /= 2 }
            c.drawBitmap(b, null, Rect(0, 0, 180, 135), p)
        }
        s.getPixels(px, 0, 180, 0, 0, 180, 135); return px.none { it ushr 24 > 0 }
    }
    fun flatten(w: Int, h: Int): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.drawColor(Color.WHITE)
        val p = Paint(Paint.FILTER_BITMAP_FLAG); val m = Matrix(); m.setScale(w / DW.toFloat(), h / DH.toFloat())
        for (l in layers) if (l.visible) c.drawBitmap(l.bmp, m, p); return b
    }
}

enum class Tool(val label: String) { PENCIL("Pencil"), FELT("Felt tip"), PAINT("Paint"), RUBBER("Rubber"), FILL("Fill"), STICKER("Stickers"), BLEND("Blend"), RAINBOW("Rainbow"), GLITTER("Glitter") }

/** Soft and grainy textures, made once. */
object Tex {
    val soft: Bitmap by lazy {
        val n = 96; val px = IntArray(n * n); val r = java.util.Random(4)
        val streak = FloatArray(n) { .72f + .28f * r.nextFloat() }
        for (y in 0 until n) for (x in 0 until n) {
            val d = hypot(x - 47.5f, y - 47.5f) / 47.5f
            val a = if (d >= 1) 0f else (1 - d * d * d) * streak[y]
            px[y * n + x] = (a * 255).toInt() shl 24
        }
        Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888).extractAlpha()
    }
    val smooth: Bitmap by lazy {
        val n = 96; val px = IntArray(n * n)
        for (y in 0 until n) for (x in 0 until n) { val d = min(1f, hypot(x - 47.5f, y - 47.5f) / 47.5f); val a = (1 - d) * (1 - d) * (1 + 2 * d); px[y * n + x] = (a * 255).toInt() shl 24 or 0xFFFFFF }
        Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888)
    }
    val grain: Shader by lazy {
        val n = 128; val r = java.util.Random(9); val a = FloatArray(n * n) { r.nextFloat() }; val px = IntArray(n * n)
        for (y in 0 until n) for (x in 0 until n) {
            var s = 0f; for (dy in 0..1) for (dx in 0..1) s += a[((y + dy) % n) * n + (x + dx) % n]
            val v = ((s / 4 - .30f) * 3.2f).coerceIn(.06f, 1f); px[y * n + x] = (v * 255).toInt() shl 24 or 0xFFFFFF
        }
        BitmapShader(Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
}

/** One pen stroke being drawn into a layer. Size is in drawing pixels. */
class Stroke(private val doc: Doc, private val layer: Layer, val tool: Tool, private val color: Int, private val size: Float, private val partner: Boolean = false) {   // partner: the mirrored half of another stroke
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var n = 0; private var ax = 0f; private var ay = 0f; private var ap = 0f; private var bx = 0f; private var by = 0f; private var bp = 0f
    private var mx = 0f; private var my = 0f; private var mp = 0f
    private var lx = 0f; private var ly = 0f; private var carry = 0f; private var lw = 0f
    private val dst = RectF()
    private var buf: Bitmap? = null; private var bc: Canvas? = null; private var tmp: Bitmap? = null; private var tc: Canvas? = null

    private var run = 0f; private val hsv = floatArrayOf(0f, .85f, 1f); private val rnd = java.util.Random(7)
    private val line = tool == Tool.FELT || tool == Tool.RUBBER || tool == Tool.RAINBOW
    init {
        if (!partner) doc.begin(layer)
        when (tool) {
            Tool.PENCIL -> { p.shader = Tex.grain; p.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN) }
            Tool.RUBBER -> { p.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR); p.strokeCap = Paint.Cap.ROUND; p.style = Paint.Style.STROKE }
            Tool.FELT, Tool.RAINBOW -> { p.color = color; p.strokeCap = Paint.Cap.ROUND; p.style = Paint.Style.STROKE }
            else -> p.color = color
        }
    }
    private fun width(pr: Float) = max(2f, when (tool) {
        Tool.PENCIL -> size * (.5f + .6f * pr); Tool.FELT -> size * (.65f + .7f * pr); Tool.RAINBOW -> size * (1.1f + 1.1f * pr); Tool.GLITTER -> size * (1.4f + 1.6f * pr)
        Tool.PAINT -> size * (.5f + 2.2f * pr); Tool.RUBBER -> size * (1.6f + 1.6f * pr); else -> size * 2.6f })
    private val gap get() = when (tool) { Tool.PENCIL -> max(1f, lw * .22f); Tool.PAINT -> max(1f, lw * .09f); Tool.BLEND -> max(2f, lw * .1f); Tool.GLITTER -> max(2f, lw * .16f); else -> max(1.5f, lw * .12f) }

    fun add(x: Float, y: Float, pr0: Float) {
        val pr = if (n == 0) pr0 * .6f else bp * .55f + pr0 * .45f     // calm the pressure so lines don't wobble
        if (n == 0) { ax = x; ay = y; ap = pr; bx = x; by = y; bp = pr; mx = x; my = y; mp = pr; lx = x; ly = y; lw = width(pr); dab(x, y, pr, true); n = 1; return }
        if (hypot(x - bx, y - by) < .7f) return
        ax = bx; ay = by; ap = bp; bx = x; by = y; bp = pr; n++
        val ex = (ax + bx) / 2; val ey = (ay + by) / 2; val ep = (ap + bp) / 2
        val steps = max(1, (hypot(ax - mx, ay - my) + hypot(ex - ax, ey - ay)).toInt() / 3)
        val sx = mx; val sy = my; val sp = mp
        for (i in 1..steps) { val t = i / steps.toFloat(); val u = 1 - t; walk(u * u * sx + 2 * u * t * ax + t * t * ex, u * u * sy + 2 * u * t * ay + t * t * ey, lerp(sp, ep, t)) }
        mx = ex; my = ey; mp = ep
    }
    fun end(): Boolean { if (n > 1) walk(bx, by, bp); return if (partner) true else doc.commit() }
    private fun hue() { hsv[0] = (run / (320f + size * 9) * 360f) % 360f; p.color = Color.HSVToColor(hsv) }

    private fun walk(x: Float, y: Float, pr: Float) {
        val d = hypot(x - lx, y - ly)
        if (line) {
            if (d < 1f) return
            run += d; if (tool == Tool.RAINBOW) hue()
            val w = width(pr); val r = max(w, lw) / 2 + 2
            doc.touch(min(x, lx) - r, min(y, ly) - r, max(x, lx) + r, max(y, ly) + r)
            p.strokeWidth = (w + lw) / 2; layer.canvas.drawLine(lx, ly, x, y, p); lw = w; lx = x; ly = y; return
        }
        var left = d + carry; if (d == 0f) return
        var at = gap - carry
        while (at <= d) { val t = at / d; dab(lerp(lx, x, t), lerp(ly, y, t), pr, false); left -= gap; at += gap }
        carry = max(0f, left); if (carry >= gap) carry = 0f
        lx = x; ly = y; lw = width(pr)
    }
    private fun dab(x: Float, y: Float, pr: Float, first: Boolean) {
        val w = width(pr); val r = w / 2 + 2; doc.touch(x - r, y - r, x + r, y + r)
        when (tool) {
            Tool.FELT, Tool.RUBBER, Tool.RAINBOW -> { if (tool == Tool.RAINBOW) hue(); p.strokeWidth = w; layer.canvas.drawLine(x, y, x + .1f, y, p) }
            Tool.PENCIL -> { p.alpha = (55 + 150 * pr).toInt().coerceIn(0, 255); layer.canvas.drawCircle(x, y, w / 2, p) }
            Tool.PAINT -> { p.alpha = (45 + 90 * pr).toInt().coerceIn(0, 255); dst.set(x - w / 2, y - w / 2, x + w / 2, y + w / 2); layer.canvas.drawBitmap(Tex.soft, null, dst, p) }
            Tool.BLEND -> smudge(x, y, w, first)
            Tool.GLITTER -> glitter(x, y, w)
            else -> {}
        }
    }
    private fun glitter(x: Float, y: Float, w: Float) {
        val e = w * .72f; doc.touch(x - e, y - e, x + e, y + e); val c = layer.canvas
        p.color = color; p.alpha = 70; dst.set(x - w / 2, y - w / 2, x + w / 2, y + w / 2); c.drawBitmap(Tex.soft, null, dst, p)
        fun mix(t: Float) = Color.rgb(lerp(Color.red(color).toFloat(), 255f, t).toInt(), lerp(Color.green(color).toFloat(), 255f, t).toInt(), lerp(Color.blue(color).toFloat(), 255f, t).toInt())
        repeat(3) { val a = rnd.nextFloat() * 6.283f; val r = sqrt(rnd.nextFloat()) * w * .55f; val s = 1.6f + rnd.nextFloat() * (1.6f + w * .035f)
            p.color = when (rnd.nextInt(5)) { 0 -> Color.WHITE; 1 -> Color.rgb(0xFF, 0xD9, 0x5A); 2 -> mix(.6f); 3 -> mix(.3f); else -> color }; c.drawCircle(x + r * cos(a), y + r * sin(a), s, p) }
        if (rnd.nextInt(9) == 0) { val a = rnd.nextFloat() * 6.283f; val r = rnd.nextFloat() * w * .4f; val s = 5f + w * (.09f + .12f * rnd.nextFloat()); val sx = x + r * cos(a); val sy = y + r * sin(a); star.reset()
            for (i in 0..7) { val q = i * PI.toFloat() / 4; val k = if (i % 2 == 0) s else s * .28f; if (i == 0) star.moveTo(sx + k * cos(q), sy + k * sin(q)) else star.lineTo(sx + k * cos(q), sy + k * sin(q)) }
            star.close(); p.color = if (rnd.nextBoolean()) Color.WHITE else Color.rgb(0xFF, 0xD9, 0x5A); c.drawPath(star, p) }
    }
    private val star = Path()
    private fun smudge(x: Float, y: Float, w: Float, first: Boolean) {
        val s = ceil(w).toInt().coerceAtLeast(8)
        if (first) { buf = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888); bc = Canvas(buf!!); tmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888); tc = Canvas(tmp!!) }
        val b = buf!!; val c = bc!!; val t = tmp!!; val k = tc!!; val ox = x - s / 2f; val oy = y - s / 2f
        val q = Paint(Paint.FILTER_BITMAP_FLAG)
        if (!first) {
            q.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC); k.drawBitmap(b, 0f, 0f, q)
            q.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN); k.drawBitmap(Tex.smooth, null, RectF(0f, 0f, s.toFloat(), s.toFloat()), q)
            q.xfermode = null; q.alpha = 150; layer.canvas.drawBitmap(t, ox, oy, q); q.alpha = 70
        }
        c.drawBitmap(layer.bmp, -ox, -oy, q)
    }
}

/** Flood fill that forgives small gaps in the outline. Works at half size, then paints under existing lines. */
/** Filling for detailed pages: goes only by the printed lines, right up to them, and a near miss still counts. */
class PageFill(lines: Layer) {
    private val wall: BooleanArray = run { val px = IntArray(DW * DH); lines.bmp.getPixels(px, 0, DW, 0, 0, DW, DH); BooleanArray(DW * DH) { px[it] ushr 24 > 110 } }
    fun run(doc: Doc, layer: Layer, fx: Float, fy: Float, color: Int): Boolean {
        val at = near(fx.toInt(), fy.toInt()); if (at < 0) return false
        val got = BooleanArray(DW * DH); var st = IntArray(4096); var n = 0; var x0 = DW; var x1 = 0; var y0 = DH; var y1 = 0
        st[n++] = at; got[at] = true
        while (n > 0) {
            val i = st[--n]; val x = i % DW; val y = i / DW; if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y
            if (n + 4 > st.size) st = st.copyOf(st.size * 2)
            if (x > 0 && !got[i - 1] && !wall[i - 1]) { got[i - 1] = true; st[n++] = i - 1 }
            if (x < DW - 1 && !got[i + 1] && !wall[i + 1]) { got[i + 1] = true; st[n++] = i + 1 }
            if (y > 0 && !got[i - DW] && !wall[i - DW]) { got[i - DW] = true; st[n++] = i - DW }
            if (y < DH - 1 && !got[i + DW] && !wall[i + DW]) { got[i + DW] = true; st[n++] = i + DW }
        }
        x0 = max(0, x0 - 3); y0 = max(0, y0 - 3); x1 = min(DW - 1, x1 + 3); y1 = min(DH - 1, y1 + 3); val w = x1 - x0 + 1; val h = y1 - y0 + 1
        val px = IntArray(w * h); layer.bmp.getPixels(px, 0, w, x0, y0, w, h); var changed = false
        for (y in y0..y1) for (x in x0..x1) { val i = y * DW + x
            // the colour also goes three dots under the line, so that no white shows at the edge
            if (got[i] || wall[i] && under(got, x, y)) { val k = (y - y0) * w + x - x0; if (px[k] != color) { px[k] = color; if (got[i]) changed = true } } }
        if (!changed) return false
        doc.begin(layer); doc.touch(x0.toFloat(), y0.toFloat(), x1 + 1f, y1 + 1f); layer.bmp.setPixels(px, 0, w, x0, y0, w, h); return doc.commit()
    }
    private fun under(got: BooleanArray, x: Int, y: Int): Boolean {
        for (dy in -3..3) for (dx in -3..3) { if (dx * dx + dy * dy > 10) continue; val a = x + dx; val b = y + dy; if (a in 0 until DW && b in 0 until DH && got[b * DW + a]) return true }
        return false
    }
    /** The spot itself, or the closest one beside the line that was touched. */
    private fun near(x: Int, y: Int): Int {
        var best = -1; var far = 26 * 26
        for (dy in -25..25) for (dx in -25..25) { val d = dx * dx + dy * dy; if (d >= far) continue; val a = x + dx; val b = y + dy; if (a in 0 until DW && b in 0 until DH && !wall[b * DW + a]) { best = b * DW + a; far = d } }
        return best
    }
}

object Fill {
    fun run(doc: Doc, layer: Layer, fx: Float, fy: Float, color: Int): Boolean {
        val w = DW / 2; val h = DH / 2; val sx = (fx / 2).toInt(); val sy = (fy / 2).toInt()
        if (sx !in 0 until w || sy !in 0 until h) return false
        val flat = doc.flatten(w, h); val px = IntArray(w * h); flat.getPixels(px, 0, w, 0, 0, w, h); flat.recycle()
        val seed = px[sy * w + sx]; val wall = BooleanArray(w * h) { diff(px[it], seed) > 90 }
        val at = sy * w + sx
        // Close gaps of up to about 3 mm, but only as much as is needed so that corners still fill.
        var r = 7; while (r > 0 && grow(wall, w, h, r)[at]) r--
        var got = flood(grow(wall, w, h, r), w, h, at)
        if (r > 0) { val safe = grow(got, w, h, r + 2)
            for (t in intArrayOf(0, 2, 4)) if (t < r) { val g = flood(grow(wall, w, h, t), w, h, at); var extra = 0; for (i in g.indices) if (g[i] && !safe[i]) extra++; if (extra < 900) { got = g; r = t; break } } }
        val near = grow(got, w, h, r + 1); val far = grow(got, w, h, r + 3)
        val a = IntArray(w * h) { if (far[it]) color else 0 }; val b = IntArray(w * h) { if (near[it] && !wall[it]) color else 0 }
        val p = Paint(Paint.FILTER_BITMAP_FLAG); val full = Rect(0, 0, DW, DH)
        doc.begin(layer); var x0 = w; var x1 = 0; var y0 = h; var y1 = 0
        for (i in far.indices) if (far[i]) { val x = i % w; val y = i / w; if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y }
        doc.touch(x0 * 2f - 2, y0 * 2f - 2, x1 * 2f + 4, y1 * 2f + 4)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER); layer.canvas.drawBitmap(Bitmap.createBitmap(a, w, h, Bitmap.Config.ARGB_8888), null, full, p)
        p.xfermode = null; layer.canvas.drawBitmap(Bitmap.createBitmap(b, w, h, Bitmap.Config.ARGB_8888), null, full, p)
        return doc.commit()
    }
    private fun flood(block: BooleanArray, w: Int, h: Int, at: Int): BooleanArray {
        val got = BooleanArray(w * h); val st = IntArray(w * h); var n = 0; st[n++] = at; got[at] = true
        while (n > 0) {
            val i = st[--n]; val x = i % w
            if (x > 0 && !got[i - 1] && !block[i - 1]) { got[i - 1] = true; st[n++] = i - 1 }
            if (x < w - 1 && !got[i + 1] && !block[i + 1]) { got[i + 1] = true; st[n++] = i + 1 }
            if (i >= w && !got[i - w] && !block[i - w]) { got[i - w] = true; st[n++] = i - w }
            if (i < w * (h - 1) && !got[i + w] && !block[i + w]) { got[i + w] = true; st[n++] = i + w }
        }
        return got
    }
    private fun diff(a: Int, b: Int) = abs((a shr 16 and 255) - (b shr 16 and 255)) + abs((a shr 8 and 255) - (b shr 8 and 255)) + abs((a and 255) - (b and 255))
    fun grow(m: BooleanArray, w: Int, h: Int, r: Int): BooleanArray {
        if (r <= 0) return m
        val t = BooleanArray(w * h); val o = BooleanArray(w * h)
        for (y in 0 until h) { var last = -99999; for (x in 0 until w) { if (m[y * w + x]) last = x; if (x - last <= r) t[y * w + x] = true }; last = 99999; for (x in w - 1 downTo 0) { if (m[y * w + x]) last = x; if (last - x <= r) t[y * w + x] = true } }
        for (x in 0 until w) { var last = -99999; for (y in 0 until h) { if (t[y * w + x]) last = y; if (y - last <= r) o[y * w + x] = true }; last = 99999; for (y in h - 1 downTo 0) { if (t[y * w + x]) last = y; if (last - y <= r) o[y * w + x] = true } }
        return o
    }
}
