package uk.doodlesteps

import android.graphics.*
import kotlin.math.*

/** Turns a photo into lines to trace: find edges, join them into long strokes, biggest first. */
object PhotoLines {
    /** detail: 0 few lines, 1 some, 2 lots */
    fun trace(photo: Bitmap, detail: Int, id: String, name: String): Pic? {
        val k = min(400f / photo.width, 300f / photo.height); val w = max(8, (photo.width * k).toInt()); val h = max(8, (photo.height * k).toInt())
        var small = photo; while (small.width > w * 2) small = Bitmap.createScaledBitmap(small, small.width / 2, max(1, small.height / 2), true)
        small = Bitmap.createScaledBitmap(small, w, h, true).copy(Bitmap.Config.ARGB_8888, false)
        val px = IntArray(w * h); small.getPixels(px, 0, w, 0, 0, w, h)
        val ch = Array(3) { c -> FloatArray(w * h) { (px[it] shr (16 - 8 * c) and 255).toFloat() } }
        repeat(3 - detail) { smooth(ch, w, h) }
        val sigma = floatArrayOf(2.6f, 1.9f, 1.3f)[detail]; for (c in 0..2) ch[c] = blur(ch[c], w, h, sigma)
        // strongest colour change at each point
        val mag = FloatArray(w * h); val dir = IntArray(w * h)
        for (y in 1 until h - 1) for (x in 1 until w - 1) {
            val i = y * w + x; var best = 0f; var bx = 0f; var by = 0f
            for (a in ch) {
                val gx = a[i - w + 1] + 2 * a[i + 1] + a[i + w + 1] - a[i - w - 1] - 2 * a[i - 1] - a[i + w - 1]
                val gy = a[i + w - 1] + 2 * a[i + w] + a[i + w + 1] - a[i - w - 1] - 2 * a[i - w] - a[i - w + 1]
                val m = hypot(gx, gy); if (m > best) { best = m; bx = gx; by = gy }
            }
            mag[i] = best; dir[i] = ((atan2(by, bx) / PI.toFloat() * 4).roundToInt() + 8) % 4
        }
        val off = intArrayOf(1, w + 1, w, w - 1); val thin = FloatArray(w * h)
        for (y in 2 until h - 2) for (x in 2 until w - 2) { val i = y * w + x; val o = off[dir[i]]; if (mag[i] >= mag[i - o] && mag[i] > mag[i + o]) thin[i] = mag[i] }
        val s = thin.filter { it > 4f }.sorted(); if (s.size < 30) return null
        val hi = max(18f, s[(s.size * floatArrayOf(.86f, .78f, .68f)[detail]).toInt()]); val lo = hi * .4f
        val on = BooleanArray(w * h); val st = ArrayDeque<Int>()
        for (i in thin.indices) if (thin[i] >= hi && !on[i]) { on[i] = true; st.addLast(i); while (st.isNotEmpty()) { val j = st.removeLast(); for (o in intArrayOf(-w - 1, -w, -w + 1, -1, 1, w - 1, w, w + 1)) { val q = j + o; if (q in on.indices && !on[q] && thin[q] >= lo) { on[q] = true; st.addLast(q) } } } }
        // follow edges into strokes
        val used = BooleanArray(w * h); val lines = ArrayList<MutableList<PointF>>()
        fun next(i: Int, px0: Int, py0: Int): Int {
            var b = -1; var bs = -9f; val x = i % w; val y = i / w
            for (rad in 1..2) { for (dy in -rad..rad) for (dx in -rad..rad) if (max(abs(dx), abs(dy)) == rad) {
                val nx = x + dx; val ny = y + dy; if (nx !in 0 until w || ny !in 0 until h) continue; val q = ny * w + nx
                if (on[q] && !used[q]) { val c = (dx * px0 + dy * py0) / (hypot(dx.toFloat(), dy.toFloat()) * max(1f, hypot(px0.toFloat(), py0.toFloat()))); if (c > bs) { bs = c; b = q } }
            }; if (b >= 0) return if (bs > -.3f || (px0 == 0 && py0 == 0)) b else -1 }
            return -1
        }
        for (i in on.indices.sortedByDescending { thin[it] }) {
            if (!on[i] || thin[i] < hi || used[i]) continue
            used[i] = true; val f = ArrayDeque<Int>(); f.add(i)
            for (front in 0..1) while (true) {
                val a = if (front == 0) f.last() else f.first(); val m = min(4, f.size - 1); val b = if (front == 0) f[f.size - 1 - m] else f[m]
                val q = next(a, a % w - b % w, a / w - b / w); if (q < 0) break
                used[q] = true; if (front == 0) f.addLast(q) else f.addFirst(q)
            }
            for (j in f) for (dy in -1..1) for (dx in -1..1) { val q = j + dy * w + dx; if (q in used.indices) used[q] = true }
            if (f.size >= intArrayOf(34, 22, 14)[detail]) lines.add(f.map { PointF((it % w).toFloat(), (it / w).toFloat()) }.toMutableList())
        }
        if (lines.isEmpty()) return null
        fun size(l: List<PointF>): Float { var a = 1e9f; var b = -1e9f; var c = 1e9f; var d = -1e9f; for (p in l) { a = min(a, p.x); b = max(b, p.x); c = min(c, p.y); d = max(d, p.y) }; return hypot(b - a, d - c) + l.size * .35f }
        lines.sortByDescending { size(it) }; val keep = lines.take(intArrayOf(18, 34, 60)[detail])
        val sc = min(720f / w, 540f / h); val ox = (PW - w * sc) / 2; val oy = (PH - h * sc) / 2
        val raw = keep.map { l ->
            val closed = l.size > 30 && hypot(l[0].x - l.last().x, l[0].y - l.last().y) < 5
            val e = simplify(relax(l), floatArrayOf(1.1f, .9f, .8f)[detail]).map { PointF(ox + it.x * sc, oy + it.y * sc) }
            spline(if (closed && e.size > 3) e.dropLast(1) else e, closed && e.size > 3)
        }
        val per = intArrayOf(3, 5, 8, 12, 16, 16); val steps = ArrayList<Step>(); var at = 0
        val caps = listOf("The biggest shapes", "More big shapes", "Medium lines", "Smaller lines", "Little details", "The last bits")
        for (n in per) { if (at >= raw.size) break; val r = raw.subList(at, min(raw.size, at + n)); at += n; steps.add(Step(caps[steps.size], r.map { parsePath(it) }, ArrayList(r))) }
        return Pic(id, name, "My photos", detail + 1, steps)
    }
    /** Smooths flat areas but keeps edges. */
    private fun smooth(ch: Array<FloatArray>, w: Int, h: Int) {
        val o = Array(3) { FloatArray(w * h) }
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x; var sw = 0f; var a = 0f; var b = 0f; var c = 0f
            for (dy in -3..3 step 1) { val yy = y + dy; if (yy !in 0 until h) continue; for (dx in -3..3) { val xx = x + dx; if (xx !in 0 until w) continue; val j = yy * w + xx
                val d = abs(ch[0][i] - ch[0][j]) + abs(ch[1][i] - ch[1][j]) + abs(ch[2][i] - ch[2][j]); val t = 1f / (1f + (d / 34f) * (d / 34f) * (d / 34f)); sw += t; a += t * ch[0][j]; b += t * ch[1][j]; c += t * ch[2][j] } }
            o[0][i] = a / sw; o[1][i] = b / sw; o[2][i] = c / sw
        }
        for (k in 0..2) ch[k] = o[k]
    }
    private fun blur(a: FloatArray, w: Int, h: Int, s: Float): FloatArray {
        val r = ceil(s * 2.5f).toInt(); val k = FloatArray(r + 1) { exp(-it * it / (2 * s * s)) }; val sum = k[0] + 2 * k.drop(1).sum(); val t = FloatArray(w * h); val o = FloatArray(w * h)
        for (y in 0 until h) for (x in 0 until w) { var v = 0f; for (d in -r..r) v += k[abs(d)] * a[y * w + (x + d).coerceIn(0, w - 1)]; t[y * w + x] = v / sum }
        for (y in 0 until h) for (x in 0 until w) { var v = 0f; for (d in -r..r) v += k[abs(d)] * t[(y + d).coerceIn(0, h - 1) * w + x]; o[y * w + x] = v / sum }
        return o
    }
    private fun relax(l: List<PointF>): List<PointF> { var a = l; repeat(3) { a = a.mapIndexed { i, p -> if (i == 0 || i == a.size - 1) p else PointF((a[i - 1].x + 2 * p.x + a[i + 1].x) / 4, (a[i - 1].y + 2 * p.y + a[i + 1].y) / 4) } }; return a }
    private fun simplify(l: List<PointF>, e: Float): List<PointF> {
        if (l.size < 3) return l; val a = l.first(); val b = l.last(); val d = hypot(b.x - a.x, b.y - a.y); var m = 0f; var k = 0
        for (i in 1 until l.size - 1) { val q = if (d < .01f) hypot(l[i].x - a.x, l[i].y - a.y) else abs((b.x - a.x) * (a.y - l[i].y) - (a.x - l[i].x) * (b.y - a.y)) / d; if (q > m) { m = q; k = i } }
        return if (m <= e) listOf(a, b) else simplify(l.subList(0, k + 1), e).dropLast(1) + simplify(l.subList(k, l.size), e)
    }
    private fun spline(p: List<PointF>, closed: Boolean): String = buildString {
        fun f(v: Float) = ((v * 10).roundToInt() / 10f).toString()
        val n = p.size
        fun g(i: Int) = if (closed) p[(i + n) % n] else p[i.coerceIn(0, n - 1)]
        append("M${f(p[0].x)} ${f(p[0].y)}")
        for (i in 0 until if (closed) n else n - 1) { val a = g(i - 1); val b = g(i); val c = g(i + 1); val d = g(i + 2)
            append(" C${f(b.x + (c.x - a.x) / 7)} ${f(b.y + (c.y - a.y) / 7)} ${f(c.x - (d.x - b.x) / 7)} ${f(c.y - (d.y - b.y) / 7)} ${f(c.x)} ${f(c.y)}") }
        if (closed) append(" Z")
    }
}
