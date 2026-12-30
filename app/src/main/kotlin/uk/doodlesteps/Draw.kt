package uk.doodlesteps

import android.graphics.*
import kotlin.math.*

/** The sheet of paper: pen strokes, two-finger zoom, and palm blocking. */
abstract class Board(app: App, val doc: Doc) : Screen(app) {
    var tool = Tool.FELT; var color = Pal.simple[0]; var size = 1
    val sizes = floatArrayOf(9f, 20f, 42f); var exact = 0f                       // exact: Artist view slider
    val px get() = if (exact > 0) exact else sizes[size]
    var sticker = 0; var hint = 0L; private var hintText = ""
    fun tell(t: String) { hintText = t; hint = app.host.now() + 3500; redraw(); app.host.later(3600) { redraw() } }
    abstract val paper: RectF
    var zoom = 1f; var panX = 0f; var panY = 0f
    var mirror = false                                                           // draws both sides at once
    private var twin: Stroke? = null; private var stroke: Stroke? = null; private var strokeId = -1; private var strokePen = false
    private val touch = LinkedHashMap<Int, PointF>(); private var pinch = false; private var zooming = false; private var d0 = 1f; private var z0 = 1f; private var c0 = PointF(); private var p0 = PointF(); private var ignore = false
    private var fx = 0f; private var fy = 0f; private var wait: Ptr? = null; private val soft = HashSet<Int>()   // soft: fingers that came down while the pen was close
    fun fit() { zoom = 1f; panX = 0f; panY = 0f; refresh() }
    override fun refresh() { super.refresh(); if (zoom > 1.05f && canDraw) whole(paper) { fit() } }
    val drawing get() = stroke != null

    fun toDoc(x: Float, y: Float): PointF { val r = paper; val s = r.width() / DW * zoom; return PointF((x - r.left - panX) / s, (y - r.top - panY) / s) }
    private fun clampPan() { val r = paper; panX = panX.coerceIn(r.width() * (1 - zoom), 0f); panY = panY.coerceIn(r.height() * (1 - zoom), 0f) }
    open fun strokeBegan() {}
    open fun strokeMoved(x: Float, y: Float) {}
    open fun strokeDone(changed: Boolean) {}
    open fun strokeDropped() {}
    open val canDraw get() = true
    /** False when the pen points at things instead of leaving ink. */
    open val inks get() = true
    open val target get() = doc.layer
    open fun fillAt(q: PointF) = Fill.run(doc, target, q.x, q.y, color)

    override fun canvasPtr(e: Ptr) {
        val pen = e.kind != Kind.FINGER
        if (e.act == Act.DOWN) {
            if (pen) { wait = null; if (strokeId >= 0) drop(); touch.clear(); soft.clear(); pinch = false; ignore = true; if (paper.contains(e.x, e.y)) start(e, true); return }
            if (strokePen && strokeId >= 0 || (ignore && penDown)) return
            ignore = false; touch[e.id] = PointF(e.x, e.y); if (e.palm) soft.add(e.id) else soft.remove(e.id)
            if (touch.size == 1) { fx = e.x; fy = e.y; if (app.fingers && !e.palm && paper.contains(e.x, e.y)) wait = e }   // a second finger may be on its way
            else { wait = null; if (strokeId >= 0) drop(); beginPinch() }
            return
        }
        wait?.let { w -> if (w.id == e.id) { if (e.act == Act.CANCEL) wait = null else if (e.act == Act.UP || hypot(e.x - w.x, e.y - w.y) > 7) { wait = null; start(w, false) } } }
        if (e.id == strokeId) {
            val s = stroke
            when (e.act) {
                Act.MOVE -> { val q = toDoc(e.x, e.y); s?.add(q.x, q.y, e.pressure); twin?.add(DW - q.x, q.y, e.pressure); strokeMoved(q.x, q.y); if (!pen) touch[e.id]?.set(e.x, e.y); redraw() }
                Act.UP -> finish()
                Act.CANCEL -> if (strokePen) finish() else drop()
                else -> {}
            }
            if (e.act != Act.MOVE) touch.remove(e.id)
            return
        }
        if (pen) { if (e.act != Act.MOVE) penDown = false; return }
        val t = touch[e.id] ?: return
        when (e.act) {
            Act.MOVE -> { t.set(e.x, e.y); if (pinch) movePinch() else if (!e.palm && !app.fingers && touch.size == 1 && canDraw && paper.contains(e.x, e.y) && hypot(e.x - fx, e.y - fy) > 60 && hint < app.host.now()) tell("Use the pen, or pick finger on the home screen") }
            else -> { touch.remove(e.id); soft.remove(e.id); val was = pinch && zooming; if (touch.size < 2) pinch = false; if (zoom < 1.06f) { zoom = 1f; panX = 0f; panY = 0f }; if (was) refresh() }
        }
    }
    private var penDown = false
    private fun start(e: Ptr, pen: Boolean) {
        penDown = pen; hint = 0; if (!canDraw) return
        val q = toDoc(e.x, e.y); val t = if (e.kind == Kind.ERASER) Tool.RUBBER else tool
        if (!inks) { strokeId = e.id; strokePen = pen; strokeBegan(); strokeMoved(q.x, q.y); redraw(); return }
        if (t == Tool.FILL) { if (fillAt(q)) strokeDone(true); refresh(); return }
        if (t == Tool.STICKER) { val s = 130f + px * 5; doc.begin(target); doc.touch(q.x - s / 2, q.y - s / 2, q.x + s / 2, q.y + s / 2); app.stickers[sticker].draw(target.canvas, q.x, q.y, s, Paint())
            if (mirror) { val m = DW - q.x; doc.touch(m - s / 2, q.y - s / 2, m + s / 2, q.y + s / 2); app.stickers[sticker].draw(target.canvas, m, q.y, s, Paint()) }; strokeDone(doc.commit()); refresh(); return }
        strokeId = e.id; strokePen = pen; strokeBegan(); stroke = Stroke(doc, target, t, color, px / sqrt(zoom)).also { it.add(q.x, q.y, e.pressure) }
        twin = if (mirror) Stroke(doc, target, t, color, px / sqrt(zoom), true).also { it.add(DW - q.x, q.y, e.pressure) } else null; strokeMoved(q.x, q.y); redraw()
    }
    private fun finish() { val s = stroke ?: run { strokeId = -1; penDown = false; strokePen = false; strokeDone(false); refresh(); return }; stroke = null; strokeId = -1; penDown = false; strokePen = false; twin?.end(); twin = null; strokeDone(s.end()); refresh() }
    private fun drop() { if (stroke == null) { strokeId = -1; strokePen = false; strokeDropped(); redraw(); return }; stroke = null; twin = null; strokeId = -1; strokePen = false; doc.rollback(); strokeDropped(); redraw() }
    private fun mid(): PointF { val v = touch.values.toList().takeLast(2); return PointF((v[0].x + v[1].x) / 2, (v[0].y + v[1].y) / 2) }
    private fun gap(): Float { val v = touch.values.toList().takeLast(2); return max(20f, hypot(v[0].x - v[1].x, v[0].y - v[1].y)) }
    private fun beginPinch() { pinch = true; zooming = false; d0 = gap(); z0 = zoom; c0 = mid(); p0 = PointF(panX, panY) }
    private fun movePinch() { if (touch.size < 2) return; val m = mid(); if (!zooming) { val slack = if (soft.isEmpty()) 16f else 34f; if (abs(gap() - d0) < slack && hypot(m.x - c0.x, m.y - c0.y) < slack) return; zooming = true; d0 = gap(); c0 = m }; val r = paper; zoom = (z0 * gap() / d0).coerceIn(1f, 6f); val f = zoom / z0
        panX = m.x - r.left - (c0.x - r.left - p0.x) * f; panY = m.y - r.top - (c0.y - r.top - p0.y) * f; clampPan(); redraw() }

    open fun under(c: Canvas) {}
    open fun over(c: Canvas) {}
    fun drawPaper(c: Canvas) {
        val r = paper; k.sheet(c, r); c.save(); c.clipRect(r); c.translate(r.left + panX, r.top + panY); val s = r.width() / DW * zoom; c.scale(s, s)
        under(c); val p = k.fill(Color.BLACK); for (l in doc.layers) if (l.visible) c.drawBitmap(l.bmp, 0f, 0f, p); over(c); c.restore()
        if (hint > app.host.now()) { val b = RectF(r.centerX() - 310, r.top + 24, r.centerX() + 310, r.top + 84); k.box(c, b, 30f, Pal.ink); k.text(c, hintText, b.centerX(), b.centerY(), 25f, Color.WHITE, true, maxW = 590f) }
    }
    fun pens(tools: List<Tool>, pick: (Tool) -> Unit) {
        val h = min(94f, (H - 30) / tools.size); val y0 = (H - h * tools.size) / 2
        tools.forEachIndexed { i, t -> btns.add(Btn(RectF(0f, y0 + i * h, 174f, y0 + (i + 1) * h), draw = { c, r, d -> val on = tool == t; val x = if (on) 170f else if (d) 156f else 146f
            k.pen(c, t, x, r.centerY(), if (t == Tool.FILL || t == Tool.PENCIL || t == Tool.FELT || t == Tool.PAINT || t == Tool.GLITTER) color else Pal.ink, on)
            if (t == Tool.STICKER) app.stickers[sticker].draw(c, x - 22, r.centerY(), 40f, Paint()) }) { tool = t; pick(t); refresh() }) }
    }
    fun colours(left: Float, right: Float, y: Float, extra: Boolean, more: () -> Unit) {
        val sw = 150f; val n = Pal.simple.size + if (extra) 1 else 0; val step = (right - left - sw - 16) / n; val rad = min(25f, step / 2 - 2)
        for (i in 0 until n) { val x = left + step * (i + .5f)
            btns.add(Btn(RectF(x - step / 2, y - 34, x + step / 2, y + 34), draw = { c, _, d ->
                val col = if (i < Pal.simple.size) Pal.simple[i] else color; val on = i < Pal.simple.size && col == color
                if (on) c.drawCircle(x, y, rad + 5, k.fill(Color.WHITE)); if (on) c.drawCircle(x, y, rad + 1.5f, k.fill(Pal.mat))
                if (i < Pal.simple.size) c.drawCircle(x, y, if (on) rad - 2 else if (d) rad - 3 else rad - 1, k.fill(col))
                else { k.fill(Color.WHITE); k.p.shader = SweepGradient(x, y, intArrayOf(Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED), null); c.drawCircle(x, y, rad - 1, k.p); c.drawCircle(x, y, rad - 10, k.fill(Color.WHITE)); k.icon(c, "plus", x, y, 16f, Pal.ink) }
            }) { if (i < Pal.simple.size) { color = Pal.simple[i]; if (tool in setOf(Tool.RUBBER, Tool.BLEND, Tool.STICKER, Tool.RAINBOW)) tool = Tool.FELT; refresh() } else more() }) }
        for (i in 0..2) { val x = right - sw + i * 50 + 25
            btns.add(Btn(RectF(x - 25, y - 34, x + 25, y + 34), draw = { c, _, _ -> val on = exact == 0f && size == i; if (on) c.drawCircle(x, y, 24f, k.fill(Color.WHITE)); k.line(if (on) Pal.ink else Color.WHITE, floatArrayOf(4f, 9f, 16f)[i]); c.drawLine(x - 9, y + 5, x + 9, y - 5, k.p) }) { size = i; exact = 0f; refresh() }) }
    }
}

class Trace(app: App, val pic: Pic, id: String? = null, d: Doc? = null, start: Int = 0, help: Int = 0) : Board(app, d ?: Doc().apply { layers.add(Layer(name = "Colours")); layers.add(Layer(name = "Lines")); active = 1 }) {
    private val id = id ?: app.host.now().toString()
    override val paper: RectF get() { val top = 84f; val h = H - top - 96; val w = min(W - 180 - 160, h * 4 / 3); val hh = w * .75f; val x = 176 + (W - 176 - 156 - w) / 2; return RectF(x, top + (h - hh) / 2, x + w, top + (h - hh) / 2 + hh) }
    var step = start.coerceIn(0, pic.steps.size); private var changed = false
    private class Guide(val pts: FloatArray, val long: Float, val path: Path, val tol: Float) {
        /** Where the dots go: both ends, the corners, and evenly in between. */
        val dots: List<Int> by lazy {
            val m = pts.size / 2; val key = sortedSetOf(0, m - 1); var last = -9
            fun turn(i: Int): Float { val a = 3; if (i < a || i >= m - a) return 0f
                val x1 = pts[i * 2] - pts[(i - a) * 2]; val y1 = pts[i * 2 + 1] - pts[(i - a) * 2 + 1]; val x2 = pts[(i + a) * 2] - pts[i * 2]; val y2 = pts[(i + a) * 2 + 1] - pts[i * 2 + 1]
                return abs(atan2(x1 * y2 - y1 * x2, x1 * x2 + y1 * y2)) }
            for (i in 3 until m - 3) if (turn(i) > .7f && turn(i) >= turn(i - 1) && turn(i) > turn(i + 1) && i - last > 5 && i > 4 && i < m - 5) { key.add(i); last = i }
            val k = key.toList(); val out = ArrayList<Int>()
            for (j in 0 until k.size - 1) { val round = k.size == 2 && hypot(pts[0] - pts[m * 2 - 2], pts[1] - pts[m * 2 - 1]) < 8; val parts = max(if (round) 4 else 1, ((k[j + 1] - k[j]) * 5 / 75f).roundToInt()); for (p in 0 until parts) out.add(k[j] + (k[j + 1] - k[j]) * p / parts) }
            out.add(m - 1); out
        }
        val n = pts.size / 2; var hit = BooleanArray(n); val share get() = hit.count { it } / n.toFloat() }
    private var guides: List<Guide> = emptyList(); private val tol = floatArrayOf(30f, 25f, 21f)[pic.level - 1]
    private class Snap(val step: Int, val hits: List<BooleanArray>)
    private val past = ArrayList<Snap>(); private var before: Snap? = null; private var lx = 0f; private var ly = 0f; private var fresh = true
    /** 0: trace the lines. 1: join a few dots. 2: from memory. */
    var help = help.coerceIn(0, 2); private set
    private var peekEnd = 0L; val peeking get() = peekEnd > app.host.now()
    private var show = 0L; private var moving = false; private var popAt = 0L; private var pop: List<Guide> = emptyList()
    val done get() = step >= pic.steps.size; private val letters = pic.group in listOf("Letters", "Words", "Numbers")
    override val canDraw get() = !done && !moving && !peeking

    init { tool = Tool.FELT; size = if (pic.group == "My photos") 0 else 1; doc.active = 1; loadStep() }
    private fun loadStep() { guides = if (done) emptyList() else pic.steps[step].paths.flatMap { p ->
        val m = PathMeasure(p, false); val out = ArrayList<Guide>()
        do { val n = max(2, (m.length / 5).toInt()); val a = FloatArray(n * 2); val xy = FloatArray(2); for (i in 0 until n) { m.getPosTan(m.length * i / (n - 1), xy, null); a[i * 2] = xy[0]; a[i * 2 + 1] = xy[1] }; val q = Path(); m.getSegment(0f, m.length, q, true); val b = RectF(); q.computeBounds(b, true); out.add(Guide(a, m.length, q, (hypot(b.width(), b.height()) * .15f).coerceIn(10f, tol) * (if (help == 1) 1.7f else 1f))) } while (m.nextContour()); out } }
    override fun strokeBegan() { before = Snap(step, guides.map { it.hit.clone() }); fresh = true; show = 0 }
    override fun strokeMoved(x: Float, y: Float) {
        if (tool == Tool.RUBBER || help == 2) return
        val x1 = x / P2D; val y1 = y / P2D; if (fresh) { lx = x1; ly = y1; fresh = false }
        val n = max(1, (hypot(x1 - lx, y1 - ly) / 5).toInt())
        for (s in 1..n) { val a = lerp(lx, x1, s / n.toFloat()); val b = lerp(ly, y1, s / n.toFloat()); mark(a, b) }
        lx = x1; ly = y1
    }
    /** Only the line nearest the pen counts, so lines close together each need their own stroke. */
    private fun mark(x: Float, y: Float) {
        val near = FloatArray(guides.size) { k -> val g = guides[k]; var m = 1e9f; for (i in 0 until g.n) { val dx = g.pts[i * 2] - x; val dy = g.pts[i * 2 + 1] - y; m = min(m, dx * dx + dy * dy) }; sqrt(m) }
        val best = near.minOrNull() ?: return
        guides.forEachIndexed { k, g -> if (near[k] <= best + 5) for (i in 0 until g.n) if (!g.hit[i]) { val dx = g.pts[i * 2] - x; val dy = g.pts[i * 2 + 1] - y; if (dx * dx + dy * dy < g.tol * g.tol) g.hit[i] = true } }
    }
    override fun strokeDropped() { before?.let { b -> guides.forEachIndexed { i, g -> g.hit = b.hits[i] } }; before = null }
    override fun strokeDone(changed: Boolean) {
        val b = before; before = null; if (!changed) { b?.let { s -> guides.forEachIndexed { i, g -> g.hit = s.hits[i] } }; return }
        this.changed = true; past.add(b ?: Snap(step, guides.map { it.hit.clone() })); while (past.size > doc.undoDepth) past.removeAt(0)
        val all = guides.sumOf { it.n }; val got = guides.sumOf { g -> g.hit.count { it } }
        if (help == 2) return
        if (guides.isNotEmpty() && got >= all * (if (help == 1) .75f else .86f) && guides.all { it.share >= (if (help == 1) .66f else .8f) }) advance()
    }
    private fun advance() { moving = true; pop = guides; popAt = app.host.now(); tick(); app.host.later(450) { moving = false; nextStep() } }
    private fun nextStep() { step++; show = 0; changed = true; if (done) { zoom = 1f; panX = 0f; panY = 0f; doc.active = 0; app.host.setFlag("done_${pic.id}_$help", true) }; loadStep(); if (app.screen === this) { speak(); refresh() } }
    private fun tick() { redraw(); if (app.screen === this && (moving || show > 0)) app.host.later(16) { tick() } }
    // ---- voice and levels
    private val finished get() = if (Lang.code != "en") when { pic.group == "My photos" -> Lang.t("You drew your photo!"); letters -> Lang.t("You wrote {0}!", pic.name); help == 2 -> Lang.t("{0}, from memory. Well done!", Lang.t(pic.name)); else -> Lang.t("{0}. Well done!", Lang.t(pic.name)) }
        else if (pic.group == "My photos") "You drew your photo!" else if (letters) "You wrote ${pic.name}!" else "You drew ${named(pic.name)}${if (help == 2) " from memory" else ""}!"
    private fun speak() = app.sayRaw(if (done) finished else if (peeking) Lang.t("Have a good look.") else Lang.step(pic, pic.steps[step]))
    override fun shown() { if (help == 2 && step == 0 && !changed && doc.isBlank()) peek(4500) else if (step == 0 && !done && pic.group != "My photos" && !letters) app.sayRaw("${Lang.t(pic.name)}. ${Lang.step(pic, pic.steps[0])}") else speak() }
    private fun peek(ms: Long) { peekEnd = app.host.now() + ms; show = 0; speak(); refresh(); app.host.later(ms + 20) { if (app.screen === this && !peeking) { if (!done && help == 2) speak(); refresh() } } }
    private fun setHelp(h: Int) { if (h == help || moving) return; help = h; peekEnd = 0; show = 0; if (step > 0 || !doc.isBlank()) changed = true
        val old = guides.map { it.hit }; loadStep(); guides.forEachIndexed { i, g -> if (i < old.size) g.hit = old[i] }
        if (h == 2 && step == 0 && doc.isBlank()) peek(4500) else refresh() }
    private fun undo() { if (moving || !doc.canUndo) return; doc.undo(); if (past.isNotEmpty()) { val s = past.removeAt(past.size - 1); step = s.step; loadStep(); guides.forEachIndexed { i, g -> if (i < s.hits.size) g.hit = s.hits[i] } }; changed = true; refresh() }
    private fun doIt() {
        if (moving || done) return; past.add(Snap(step, guides.map { it.hit.clone() })); val l = doc.layers[1]; doc.begin(l); val b = RectF(); k.line(color, px); val sv = l.canvas.save(); l.canvas.scale(P2D, P2D); k.p.strokeWidth = px / P2D
        for (g in guides) { if (g.share < .86f) { g.path.computeBounds(b, true); doc.touch(b.left * P2D - px, b.top * P2D - px, b.right * P2D + px, b.bottom * P2D + px); l.canvas.drawPath(g.path, k.p) }; g.hit.fill(true) }
        l.canvas.restoreToCount(sv); if (!doc.commit()) past.removeAt(past.size - 1); changed = true; advance()
    }
    override fun layout() {
        val rx = W - 148; btns.add(plate(rx, 20f, 60f, 60f, "back", null) { back() }); btns.add(plate(rx + 68, 20f, 60f, 60f, "home", null) { app.go(Home(app)) })
        val fav = app.isFav(pic.id); btns.add(plate(paper.right - 56, 14f, 56f, 52f, if (fav) "loved" else "heart", null) { app.setFav(pic.id, !fav); refresh() })
        if (done) {
            val y = H - 82; val m = paper.centerX()
            val n = if (help < 2) 4 else 3; val w = 212f; var x = m - (n * w + (n - 1) * 12) / 2
            fun add(icon: String, label: String, on: Boolean, hot: Boolean, f: () -> Unit) { btns.add(plate(x, y, w, 64f, icon, label, on, hot, tap = f)); x += w + 12 }
            add("undo", "Change it", past.isNotEmpty(), false) { undo() }
            add("drop", "Colour it in", true, true) { app.go(colouring()) }
            if (help < 2) add(if (help == 0) "dots" else "eye", if (help == 0) "Try with dots" else "From memory", true, false) { val f = from; app.go(Trace(app, pic, help = help + 1).also { it.from = f }) }
            add("next", "Draw another", true, false) { app.go(Picker(app)) }; return
        }
        pens(listOf(Tool.FELT, Tool.PENCIL, Tool.PAINT, Tool.RUBBER)) {}
        btns.add(plate(rx, 116f, 128f, 76f, "undo", "Undo", doc.canUndo) { undo() })
        btns.add(plate(rx, 206f, 128f, 76f, if (app.voice) "voice" else "mute", if (app.voice) "Voice on" else "Voice off") { app.voice = !app.voice; app.host.setFlag("voice", app.voice)
            if (!app.voice) app.host.hush() else if (!app.host.hasVoice) tell(Lang.t("This tablet has no {0} voice yet", Lang.name)) else speak(); refresh() })
        if (help == 2) { btns.add(plate(rx, H / 2 - 30, 128f, 92f, "eye", "Peek", !peeking, true) { peek(2500) }); btns.add(plate(rx, H / 2 + 82, 128f, 92f, "next", if (step == pic.steps.size - 1) "Finished" else "Next bit", !peeking) { if (!moving && !peeking) { if (step == pic.steps.size - 1 && doc.isBlank()) tell("Draw something first") else nextStep() } }) }
        else { btns.add(plate(rx, H / 2 - 30, 128f, 92f, "play", "Show me", hot = true) { show = app.host.now(); tick() }); btns.add(plate(rx, H / 2 + 82, 128f, 92f, "next", "Do it for me") { doIt() }) }
        listOf("Trace", "Dots", "Memory").forEachIndexed { i, t -> btns.add(Btn(RectF(0f, 20f + i * 56, 160f, 70f + i * 56), draw = { c, r, d -> val on = i == help
            k.box(c, RectF(-10f, r.top, if (on) 156f else if (d) 146f else 136f, r.bottom), 12f, if (on) Color.WHITE else Pal.matDark); k.text(c, t, 18f, r.centerY(), 23f, if (on) Pal.ink else Color.WHITE, on, Paint.Align.LEFT, 112f) }) { setHelp(i) }) }
        if (app.voice && app.host.hasVoice) btns.add(plate(paper.left, 14f, 56f, 52f, "voice", null) { speak() })
        colours(paper.left, paper.right, H - 48, false) {}
    }
    private fun colouring(): Editor { doc.active = 0; return Editor(app, doc, id, true).also { it.tool = Tool.FILL; it.color = Pal.simple[3]; it.touched = true; it.from = from ?: { Picker(app) } } }
    override fun draw(c: Canvas) {
        k.mat(c, W, H); drawPaper(c); val m = paper.centerX()
        if (done) { k.text(c, finished, m, 44f, 40f, Color.WHITE, true, maxW = W - 420, raw = true) }
        else { k.text(c, if (peeking) Lang.t("Have a good look") else Lang.step(pic, pic.steps[step]), m, 34f, 34f, Color.WHITE, true, maxW = paper.width() - 140, raw = true)
            val n = pic.steps.size; for (i in 0 until n) { val x = m + (i - (n - 1) / 2f) * 26; if (i == step) c.drawCircle(x, 68f, 8f, k.fill(Pal.sun)) else if (i < step) c.drawCircle(x, 68f, 6f, k.fill(Color.WHITE)) else { k.line(Color.WHITE, 2f); c.drawCircle(x, 68f, 5f, k.p) } } }
        drawBtns(c)
    }
    override fun under(c: Canvas) {
        if (done || moving || help > 0) return; c.save(); c.scale(P2D, P2D)
        for (g in guides) { k.line(Color.rgb(0xFF, 0xEE, 0xB0), if (pic.group == "My photos") 13f else 20f); c.drawPath(g.path, k.p) }
        c.restore()
    }
    override fun over(c: Canvas) {
        c.save(); c.scale(P2D, P2D); val now = app.host.now()
        if (moving) { val t = ((now - popAt) / 450f).coerceIn(0f, 1f); for (g in pop) { k.line(Color.argb(((1 - t) * 230).toInt(), 0xFF, 0xC9, 0x3C), 12f + 40 * t); c.drawPath(g.path, k.p) } }
        else if (!done && help == 2) { if (peeking) { val left = peekEnd - now; k.line(Color.argb((left * 255 / 400).toInt().coerceIn(0, 235), 0x2B, 0x8F, 0x86), 6f); for (s in pic.steps) for (q in s.paths) c.drawPath(q, k.p); if (left < 420) app.host.later(30) { redraw() } else app.host.later(left - 400) { redraw() } } }
        else if (!done && help == 1) {
            for (g in guides) for (i in g.dots) if (!g.hit[i]) c.drawCircle(g.pts[i * 2], g.pts[i * 2 + 1], if (g.long < 60) 4.5f else 6.5f, k.fill(Color.rgb(0x2B, 0x8F, 0x86)))
            for (i in guides.indices.reversed()) { val g = guides[i]; if (g.share < .3f && (g.long > 60 || letters)) { c.drawCircle(g.pts[0], g.pts[1], if (letters) 15f else 11f, k.fill(Pal.leaf)); if (letters && guides.size in 2..4) k.text(c, "${i + 1}", g.pts[0], g.pts[1], 20f, Color.WHITE, true) } }
            if (show > 0) ghost(c, now)
        }
        else if (!done) {
            // dashes disappear as they are traced
            k.line(Color.rgb(0x2B, 0x8F, 0x86), 4.5f)
            for (g in guides) { val on = 3; val per = 5; var i = 0; while (i < g.n) { val e = min(g.n - 1, i + on - 1); if (!g.hit[(i + e) / 2]) for (j in i until e) c.drawLine(g.pts[j * 2], g.pts[j * 2 + 1], g.pts[j * 2 + 2], g.pts[j * 2 + 3], k.p); i += per } }
            for (i in guides.indices.reversed()) { val g = guides[i]; if (g.share < .3f && (g.long > 60 || letters)) { c.drawCircle(g.pts[0], g.pts[1], if (letters) 15f else 10f, k.fill(Pal.leaf)); if (letters && guides.size in 2..4) k.text(c, "${i + 1}", g.pts[0], g.pts[1], 20f, Color.WHITE, true) } }
            if (show > 0) ghost(c, now)
        }
        c.restore()
    }
    /** "Show me": a pencil draws the lines, then they fade so the child can have a go. */
    private fun ghost(c: Canvas, now: Long) {
        val total = guides.sumOf { it.n }; val time = (total * 5 / 330f * 1000).coerceIn(700f, 7000f); val t = (now - show) / time; if (t > 1.25f) { show = 0; return }
        var left = (min(1f, t) * total).toInt(); val a = if (t > 1) ((1.25f - t) * 4 * 255).toInt().coerceIn(0, 255) else 255; var tipX = -1f; var tipY = 0f
        k.line(Color.argb(a, 0xD9, 0x3F, 0x2B), 7f)
        for (g in guides) { val n = min(left, g.n); for (i in 0 until n - 1) c.drawLine(g.pts[i * 2], g.pts[i * 2 + 1], g.pts[i * 2 + 2], g.pts[i * 2 + 3], k.p); if (n > 0) { tipX = g.pts[n * 2 - 2]; tipY = g.pts[n * 2 - 1] }; left -= n; if (left <= 0) break }
        if (tipX >= 0 && t <= 1) { c.save(); c.translate(tipX, tipY); c.rotate(-50f); val b = Path(); b.moveTo(0f, 0f); b.lineTo(24f, -10f); b.lineTo(110f, -10f); b.lineTo(110f, 10f); b.lineTo(24f, 10f); b.close(); c.drawPath(b, k.fill(Color.rgb(0xF6, 0xB9, 0x2E))); val w = Path(); w.moveTo(0f, 0f); w.lineTo(24f, -10f); w.lineTo(24f, 10f); w.close(); c.drawPath(w, k.fill(Color.rgb(0xF0, 0xD2, 0xA8))); c.drawCircle(2f, 0f, 4f, k.fill(Pal.tomato)); c.restore() }
    }
    override fun save(leaving: Boolean) { if (!changed || drawing && !leaving) return; if (doc.isBlank()) return; changed = false; val s = if (moving) step + 1 else step; app.shelf.save(id, doc, if (s >= pic.steps.size) mapOf("lines" to "1") else mapOf("trace" to pic.id, "step" to s.toString(), "help" to help.toString())) }
    override fun back() { app.go(from?.invoke() ?: Picker(app)) }
}

class Editor(app: App, d: Doc, private val id: String, private val lines: Boolean, private val page: Boolean = false) : Board(app, d) {
    companion object {
        fun blank(app: App) = Editor(app, Doc().apply { layers.add(Layer(name = "Layer 1")) }, app.host.now().toString(), false)
        /** A detailed page with all its lines already drawn, on a layer the colours can't touch. */
        fun page(app: App, p: Pic): Editor {
            val d = Doc(); d.layers.add(Layer(name = "Colours")); val l = Layer(name = "Lines"); d.layers.add(l); d.active = 0
            l.canvas.save(); l.canvas.scale(P2D, P2D); val q = Kit.pagePen(6f / P2D); for (x in app.pageLines(p)) l.canvas.drawPath(x, q); l.canvas.restore()
            return Editor(app, d, app.host.now().toString(), true, true).also { it.tool = Tool.FILL; it.color = Pal.simple[3]; it.from = { Chooser(app, Chooser.Kind.PAGES) }; it.tell("Press a shape to fill it. Two fingers zoom in.") }
        }
    }
    var touched = false; private var panel = ""; private var hsv = floatArrayOf(0f, 1f, 1f); private var drag = ""
    override val paper: RectF get() { val h = H - 24 - 96; val w = min(W - 180 - 170, h * 4 / 3); val hh = w * .75f; val x = 176 + (W - 176 - 166 - w) / 2; return RectF(x, 24 + (h - hh) / 2, x + w, 24 + (h - hh) / 2 + hh) }
    override fun strokeDone(changed: Boolean) { if (changed) touched = true }
    private val exactly by lazy { doc.layers.find { page && it.name == "Lines" }?.let { PageFill(it) } }
    override fun fillAt(q: PointF) = exactly.let { if (it != null && doc.layers.any { l -> l.name == "Lines" }) it.run(doc, target, q.x, q.y, color) else super.fillAt(q) }
    override fun over(c: Canvas) { if (mirror) { k.line(Color.rgb(0x2B, 0x8F, 0x86), 4f); k.p.pathEffect = DashPathEffect(floatArrayOf(18f, 20f), 0f); c.drawLine(DW / 2f, 0f, DW / 2f, DH.toFloat(), k.p); k.p.pathEffect = null } }
    override val canDraw get() = panel.isEmpty()
    private val rx get() = W - 158

    override fun layout() {
        val art = app.artist
        if (!art && (tool == Tool.BLEND)) tool = Tool.FELT; if (!art) exact = 0f
        pens(if (art) listOf(Tool.PENCIL, Tool.FELT, Tool.PAINT, Tool.RAINBOW, Tool.GLITTER, Tool.BLEND, Tool.RUBBER, Tool.FILL, Tool.STICKER) else listOf(Tool.PENCIL, Tool.FELT, Tool.PAINT, Tool.RAINBOW, Tool.GLITTER, Tool.RUBBER, Tool.FILL, Tool.STICKER)) { panel = if (it == Tool.STICKER) "stickers" else "" }
        btns.add(plate(rx, 20f, 64f, 64f, "back", null) { back() }); btns.add(plate(rx + 74, 20f, 64f, 64f, "home", null) { app.go(Home(app)) })
        btns.add(plate(rx, 104f, 64f, 58f, "undo", null, doc.canUndo) { doc.undo(); touched = true; refresh() }); btns.add(plate(rx + 74, 104f, 64f, 58f, "redo", null, doc.canRedo) { doc.redo(); touched = true; refresh() })
        btns.add(plate(rx, 176f, 138f, 70f, "bin", "Rub all out") { panel = "clear"; refresh() })
        if (art) layersUi()
        btns.add(plate(rx, H - 138, 138f, 54f, "mirror", "Mirror", hot = mirror) { mirror = !mirror; refresh() })
        val sy = H - 74; btns.add(Btn(RectF(rx, sy, rx + 138, sy + 54), draw = { c, r, _ -> k.box(c, r, 27f, Pal.matDark); val half = RectF(if (art) r.centerX() + 1 else r.left + 4, r.top + 4, if (art) r.right - 4 else r.centerX() + 4, r.bottom - 4); k.box(c, half, 23f, Color.WHITE)
            k.text(c, "Simple", r.left + 37, r.centerY(), 17f, if (art) Color.WHITE else Pal.ink, true, maxW = 54f); k.text(c, "Artist", r.right - 36, r.centerY(), 18f, if (art) Pal.ink else Color.WHITE, true, maxW = 58f) }) { app.artist = !art; app.host.setFlag("artist", app.artist); panel = ""; refresh() })
        colours(paper.left, paper.right, H - 48, art) { panel = "colour"; Color.colorToHSV(color, hsv); refresh() }
        panelUi()
    }
    private fun layersUi() {
        val n = doc.layers.size; val h = min(76f, (H - 74 - 262 - 70) / 4 - 8)
        for (i in 0 until n) { val y = 262 + (n - 1 - i) * (h + 8); val l = doc.layers[i]
            btns.add(Btn(RectF(rx, y, rx + 138, y + h), draw = { c, r, _ -> val on = i == doc.active; if (on) { val o = RectF(r); o.inset(-4f, -4f); k.box(c, o, 8f, Pal.sun) }; k.box(c, r, 4f, Color.WHITE)
                val t = RectF(r.left + 5, r.top + 5, r.left + 5 + (h - 10) * 4 / 3, r.bottom - 5); k.box(c, t, 0f, Pal.soft); c.drawBitmap(l.bmp, null, t, k.fill(Color.argb(if (l.visible) 255 else 70, 0, 0, 0))) }) { doc.active = i; l.visible = true; refresh() })
            btns.add(Btn(RectF(rx + 98, y, rx + 138, y + h), draw = { c, r, _ -> k.icon(c, if (l.visible) "eye" else "shut", r.centerX() - 2, r.centerY(), 22f, Pal.ink) }) { l.visible = !l.visible; touched = true; refresh() }) }
        val y = 262 + 4 * (h + 8) + 2; btns.add(plate(rx, y, 64f, 50f, "plus", null, n < 4) { doc.addLayer("Layer ${n + 1}"); touched = true; refresh() }); btns.add(plate(rx + 74, y, 64f, 50f, "bin", null, n > 1) { doc.removeLayer(); touched = true; refresh() })
    }
    private fun box(): RectF = when (panel) { "stickers" -> RectF(180f, 110f, 180f + 500, 110f + 500); "colour" -> RectF(paper.centerX() - 250, H - 96 - 470, paper.centerX() + 250, H - 106); else -> RectF(paper.centerX() - 270, H / 2 - 110, paper.centerX() + 270, H / 2 + 110) }
    private fun sv(): RectF { val b = box(); return RectF(b.left + 28, b.top + 28, b.right - 100, b.bottom - 100) }
    private fun hue(): RectF { val b = box(); return RectF(b.right - 76, b.top + 28, b.right - 28, b.bottom - 100) }
    private fun thick(): RectF { val b = box(); return RectF(b.left + 40, b.bottom - 72, b.right - 180, b.bottom - 28) }
    private fun panelUi() {
        if (panel.isEmpty()) return; val b = box()
        btns.add(Btn(RectF(0f, 0f, W, H), draw = { c, _, _ -> if (panel == "clear") c.drawRect(0f, 0f, W, H, k.fill(Color.argb(120, 0, 20, 20))) }) { panel = ""; refresh() })
        when (panel) {
            "stickers" -> { btns.add(Btn(b, draw = { c, r, _ -> k.sheet(c, r); k.line(Color.rgb(0xC5, 0xD6, 0xD3), 2f); c.drawRect(r, k.p) }) {}); val s = (b.width() - 40) / 4
                app.stickers.forEachIndexed { i, st -> val x = b.left + 20 + (i % 4) * s; val y = b.top + 20 + (i / 4) * s
                    btns.add(Btn(RectF(x, y, x + s, y + s), draw = { c, r, d -> if (i == sticker) k.box(c, r, 14f, Pal.soft); st.draw(c, r.centerX(), r.centerY(), if (d) 78f else 88f, Paint()) }) { sticker = i; panel = ""; refresh() }) } }
            "clear" -> { btns.add(Btn(b, draw = { c, r, _ -> k.sheet(c, r); k.text(c, "Rub out the whole picture?", r.centerX(), r.top + 62, 32f, Pal.ink, true, maxW = 500f) }) {})
                btns.add(plate(b.left + 20, b.bottom - 90, 240f, 66f, "back", "Keep it", paper = true) { panel = ""; refresh() }); btns.add(plate(b.right - 260, b.bottom - 90, 240f, 66f, "bin", "Rub all out", hot = true) { panel = ""; doc.clearAll(if (page) "Lines" else null); touched = true; refresh() }) }
            "colour" -> { // the picker itself is handled in canvasPtr so it can be dragged
                btns.removeAt(btns.size - 1); btns.add(plate(b.right - 158, b.bottom - 80, 130f, 60f, "tick", "Done", hot = true) { panel = ""; refresh() }) }
        }
    }
    override fun canvasPtr(e: Ptr) {
        if (panel != "colour") { super.canvasPtr(e); return }
        if (e.act == Act.DOWN) { val m = -12f; fun hit(r: RectF): Boolean { val q = RectF(r); q.inset(m, m); return q.contains(e.x, e.y) }; drag = if (hit(sv())) "sv" else if (hit(hue())) "hue" else if (hit(thick())) "thick" else ""; if (drag.isEmpty() && !box().contains(e.x, e.y)) { panel = ""; refresh(); return } }
        when (drag) {
            "sv" -> { val r = sv(); hsv[1] = ((e.x - r.left) / r.width()).coerceIn(0f, 1f); hsv[2] = 1 - ((e.y - r.top) / r.height()).coerceIn(0f, 1f) }
            "hue" -> { val r = hue(); hsv[0] = ((e.y - r.top) / r.height()).coerceIn(0f, .999f) * 360 }
            "thick" -> { val r = thick(); val t = ((e.x - r.left) / r.width()).coerceIn(0f, 1f); exact = 3 + 97 * t * t }
        }
        if (drag == "sv" || drag == "hue") { color = Color.HSVToColor(hsv); if (tool in setOf(Tool.RUBBER, Tool.BLEND, Tool.STICKER, Tool.RAINBOW)) tool = Tool.FELT }
        if (e.act == Act.UP || e.act == Act.CANCEL) drag = ""; redraw()
    }
    override fun draw(c: Canvas) {
        k.mat(c, W, H); drawPaper(c)
        if (panel == "colour") { drawBtnsExceptPanel(c) } else drawBtns(c)
    }
    private fun drawBtnsExceptPanel(c: Canvas) {
        val done = btns.last(); for (b in btns) if (b !== done) b.draw(c, b.r, b === pressed); k.sheet(c, box())
        val s = sv(); k.fill(Color.WHITE); k.p.shader = LinearGradient(s.left, 0f, s.right, 0f, Color.WHITE, Color.HSVToColor(floatArrayOf(hsv[0], 1f, 1f)), Shader.TileMode.CLAMP); c.drawRect(s, k.p)
        k.fill(Color.BLACK); k.p.shader = LinearGradient(0f, s.top, 0f, s.bottom, 0, Color.BLACK, Shader.TileMode.CLAMP); c.drawRect(s, k.p)
        val x = s.left + hsv[1] * s.width(); val y = s.top + (1 - hsv[2]) * s.height(); c.drawCircle(x, y, 17f, k.fill(Color.WHITE)); c.drawCircle(x, y, 13f, k.fill(Color.HSVToColor(hsv)))
        val h = hue(); k.fill(Color.WHITE); k.p.shader = LinearGradient(0f, h.top, 0f, h.bottom, IntArray(7) { Color.HSVToColor(floatArrayOf(it * 60f % 360, 1f, 1f)) }, null, Shader.TileMode.CLAMP); c.drawRoundRect(h, 8f, 8f, k.p)
        val hy = h.top + hsv[0] / 360 * h.height(); k.line(Color.WHITE, 5f); c.drawRoundRect(RectF(h.left - 5, hy - 9, h.right + 5, hy + 9), 9f, 9f, k.p); k.line(Pal.ink, 2f); c.drawRoundRect(RectF(h.left - 8, hy - 12, h.right + 8, hy + 12), 11f, 11f, k.p)
        val t = thick(); val q = Path(); q.moveTo(t.left, t.centerY() - 2); q.lineTo(t.right, t.centerY() - 18); q.lineTo(t.right, t.centerY() + 18); q.lineTo(t.left, t.centerY() + 2); q.close(); c.drawPath(q, k.fill(Pal.soft))
        val tx = t.left + sqrt(((px - 3) / 97).coerceIn(0f, 1f)) * t.width(); c.drawCircle(tx, t.centerY(), 20f, k.fill(Pal.ink)); c.drawCircle(tx, t.centerY(), 15f, k.fill(color)); done.draw(c, done.r, done === pressed)
    }
    override fun save(leaving: Boolean) { if (!touched || drawing && !leaving) return; if (doc.isBlank()) { if (leaving) app.shelf.delete(Shelf.Item(id, java.io.File(java.io.File(app.host.dir, "pictures"), id), false)); return }; touched = false; app.shelf.save(id, doc, if (page) mapOf("lines" to "1", "page" to "1") else if (lines) mapOf("lines" to "1") else emptyMap()) }
    override fun back() { if (panel.isNotEmpty()) { panel = ""; refresh() } else super.back() }
}
