package uk.doodlesteps

import android.graphics.*
import java.io.File
import java.util.Random
import kotlin.math.*

/** One closed shape of a colour-by-numbers picture. num 0 means it is coloured from the start. */
class Shape(val num: Int, val color: Int, val x: Float, val y: Float, val r: Float, val path: Path) {
    val box = RectF().also { path.computeBounds(it, true) }
    private val area by lazy { val m = Matrix(); m.setScale(8f, 8f); val p = Path(path); p.transform(m); Region().apply { setPath(p, Region(0, 0, 6400, 4800)) } }
    fun has(px: Float, py: Float) = box.contains(px, py) && area.contains((px * 8).toInt(), (py * 8).toInt())
}
class NumPic(val id: String, val pal: IntArray, val shapes: List<Shape>, private val art: List<Path>) {
    /** Detailed pictures have thin lines, drawn round the shapes themselves. */
    val fine = art.isEmpty(); val line = if (fine) 2.4f else 5f
    fun drawLines(c: Canvas) { val q = Kit.pagePen(line); if (fine) for (s in shapes) c.drawPath(s.path, q) else for (p in art) c.drawPath(p, q) }
    /** The colour goes a little way under the line, so no white shows. */
    fun paint(c: Canvas, s: Shape, col: Int, p: Paint) { p.reset(); p.isAntiAlias = true; p.color = col; p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = line * .7f; p.strokeJoin = Paint.Join.ROUND; c.drawPath(s.path, p) }
    companion object {
        fun read(app: App, id: String): NumPic {
            val l = app.host.asset("n_$id.txt").lines(); val pal = l[0].split(" ").map { Color.parseColor("#$it") }.toIntArray(); val shapes = ArrayList<Shape>(); val art = ArrayList<Path>()
            for (t in l.drop(1)) { if (t.isEmpty()) continue
                if (t[0] == '-') art.add(parsePath(t.substring(2)))
                else if (t.startsWith("0 ")) shapes.add(Shape(0, Color.parseColor("#" + t.substring(2, 8)), 0f, 0f, 0f, even(t.substring(9))))
                else { val a = t.split(" ", limit = 5); val n = a[0].toInt(); shapes.add(Shape(n, pal[n - 1], a[1].toFloat(), a[2].toFloat(), a[3].toFloat(), even(a[4]))) } }
            return NumPic(id, pal, shapes, art)
        }
        private fun even(s: String) = parsePath(s).also { it.fillType = Path.FillType.EVEN_ODD }
    }
}
class DotPic(val id: String, val name: String, val level: Int, val pts: List<PointF>, val inside: List<Path>)

/** What the puzzles are made of. */
class Puzzles(private val app: App) {
    class Item(val id: String, val name: String, val level: Int)
    val numbers by lazy { app.host.asset("numbers.txt").lines().filter { it.isNotEmpty() }.map { val a = it.split("|"); Item(a[0], a[1], a[2].toInt()) } }
    val dots by lazy { val out = ArrayList<DotPic>(); var h: List<String>? = null; var pts: List<PointF> = emptyList(); var art = ArrayList<Path>()
        fun end() { h?.let { out.add(DotPic(it[0], it[1], it[2].toInt(), pts, art)) }; art = ArrayList() }
        for (l in app.host.asset("dots.txt").lines()) if (l.isNotEmpty()) when (l[0]) { '#' -> { end(); h = l.substring(1).split("|") }; 'D' -> { val v = l.substring(2).split(" ").map { it.toFloat() }; pts = v.chunked(2).map { PointF(it[0], it[1]) } }; else -> art.add(parsePath(l)) }
        end(); out }
    private fun pick(s: String, level: Int) = s.split(" ").map { id -> app.allPics.first { it.id == id }.let { Item(it.id, it.name, level) } }
    val half by lazy { pick("s_heart s_star tree mushroom ladybird e_happy h_snowman rocket butterfly crown", 1) + pick("e_alienf penguin h_gingerbread h_tree e_bearf e_catf owl frog cupcake balloonride", 2) + pick("lion panda castle lighthouse dress e_clownf e_robotf snowflake x_basil x_taj", 3) }
    val copy by lazy { pick("s_star boat fish house s_heart mushroom f_icelolly car tulip duck", 1) + pick("cat snail rocket whale teacup cupcake rabbit chick crown sp_trophy", 2) + pick("dolphin penguin castle longneck lighthouse turtle tractor flamingo h_robin plane", 3) }
    val spot by lazy { numbers.filter { it.id.let { i -> i !in FINE } } }
    companion object { val FINE = setOf("grand", "lotus", "star", "hearts", "leaves", "many", "tiles", "cubes", "fans", "quilt") }

    /** The numbers on the pots, and a sum for each shape. With Learning off they are just 1, 2, 3. */
    class Sums(id: String, level: Int, n: Int, on: Boolean) {
        private val rnd = Random(id.hashCode().toLong()); private val lvl = level; private val on = on
        val values: IntArray = if (!on) IntArray(n) { it + 1 } else when (level) {
            1 -> IntArray(n) { it + 2 }
            2 -> (6..24).shuffled(rnd).take(n).sorted().toIntArray()
            else -> listOf(12, 15, 16, 18, 20, 21, 24, 27, 28, 30, 32, 35, 36, 40, 42, 45, 48, 49, 54, 56, 63, 64, 72, 81).shuffled(rnd).take(n).sorted().toIntArray() }
        fun ask(num: Int): String { val v = values[num - 1]; if (!on) return "$v"
            return when (lvl) {
                1 -> if (rnd.nextInt(3) > 0 || v >= 10) { val a = 1 + rnd.nextInt(v - 1); "$a+${v - a}" } else { val a = v + 1 + rnd.nextInt(10 - v); "$a−${a - v}" }
                2 -> if (rnd.nextBoolean()) { val a = 2 + rnd.nextInt(v - 3); "$a+${v - a}" } else { val b = 2 + rnd.nextInt(8); "${v + b}−$b" }
                else -> { val f = (2..12).filter { v % it == 0 && v / it in 2..12 }; val a = f[rnd.nextInt(f.size)]; "$a×${v / a}" } } }
    }
}

/** A page of big buttons. */
class Menu(app: App, private val title: String, private val kinds: List<Chooser.Kind>) : Screen(app) {
    companion object { fun colour(app: App) = Menu(app, "Colour", listOf(Chooser.Kind.NUMBERS, Chooser.Kind.PAGES)); fun puzzles(app: App) = Menu(app, "Puzzles", listOf(Chooser.Kind.DOTS, Chooser.Kind.MAZE, Chooser.Kind.HALF, Chooser.Kind.COPY, Chooser.Kind.SPOT)) }
    private val art = HashMap<Chooser.Kind, Bitmap>()
    override fun shown() { app.host.background { for (kd in kinds) { val b = Chooser.sample(app, kd); app.host.ui { art[kd] = b; redraw() } } } }
    override fun layout() {
        btns.add(plate(20f, 20f, 180f, 62f, "back", "Back") { back() })
        val two = kinds.size <= 2; val cols = if (two) 2 else 3; val g = 32f; val top = 116f; val rows = (kinds.size + cols - 1) / cols
        val h = min((H - top - 40 - g * (rows - 1)) / rows, if (two) 520f else 330f); val w = min((W - 100 - g * (cols - 1)) / cols, (h - 76) * 4 / 3 + 24); val y0 = top + (H - top - 30 - rows * h - (rows - 1) * g) / 2
        kinds.forEachIndexed { i, kd -> val r = i / cols; val n = min(cols, kinds.size - r * cols); val x = (W - n * w - (n - 1) * g) / 2 + (i - r * cols) * (w + g); val y = y0 + r * (h + g); val tilt = floatArrayOf(-1.4f, .9f, -.7f, 1.1f, -1f)[i]
            btns.add(Btn(RectF(x, y, x + w, y + h), draw = { c, a, d -> c.save(); c.rotate(if (d) 0f else tilt, a.centerX(), a.centerY()); if (d) c.scale(.97f, .97f, a.centerX(), a.centerY()); k.sheet(c, a)
                art[kd]?.let { b -> val iw = a.width() - 24; val ih = iw * .75f; val q = a.top + 12 + (a.height() - 76 - 12 - ih) / 2; c.drawBitmap(b, null, RectF(a.left + 12, q, a.right - 12, q + ih), k.fill(Color.WHITE)) }
                k.text(c, kd.title, a.centerX(), a.bottom - 38, if (two) 36f else 30f, Pal.ink, true, maxW = a.width() - 30); c.restore() }) { app.go(if (kd == Chooser.Kind.MAZE) Maze(app) else Chooser(app, kd)) }) }
    }
    override fun draw(c: Canvas) { k.mat(c, W, H); k.text(c, title, W / 2, 52f, 46f, Color.WHITE, true); drawBtns(c) }
}

/** Little pictures to choose from, easy ones first. */
class Chooser(app: App, val kind: Kind) : Scroller(app) {
    enum class Kind(val title: String, val mark: String) { NUMBERS("Colour by numbers", "n"), PAGES("Detailed Colouring", ""), DOTS("Dot to dot", "d"), MAZE("Mazes", "m"), HALF("Finish the half", "h"), COPY("Copy the grid", "c"), SPOT("Spot the difference", "s") }
    companion object {
        private val thumbs = HashMap<String, Bitmap>(); private var of: Kind? = null; private val at = HashMap<Kind, Float>()
        fun forget() { thumbs.clear(); of = null }
        fun key(kd: Kind, id: String) = "done_${kd.mark}_$id"
        private fun blank(): Pair<Bitmap, Canvas> { val b = Bitmap.createBitmap(400, 300, Bitmap.Config.RGB_565); val c = Canvas(b); c.drawColor(Color.WHITE); c.scale(.5f, .5f); return b to c }
        fun sample(app: App, kd: Kind): Bitmap = when (kd) {
            Kind.MAZE -> { val (b, c) = blank(); val m = Maze.Grid(8, 6, Random(5)); c.translate(120f, 90f); m.draw(c, 70f, Paint(), 9f); m.route(c, 70f, m.solve().let { it.take(it.size * 2 / 3) }, Paint()); b }
            Kind.NUMBERS -> thumb(app, kd, "parrot", "", 2, false, true); Kind.PAGES -> thumb(app, kd, "z_owl", "", 3, false); Kind.DOTS -> thumb(app, kd, "fish", "", 1, false); Kind.HALF -> thumb(app, kd, "butterfly", "", 1, false); Kind.COPY -> thumb(app, kd, "boat", "", 1, false); Kind.SPOT -> { val (b, c) = blank(); val p = NumPic.read(app, "castle"); val q = Paint()
                for (j in 0..1) { c.save(); c.translate(12f + j * 396f, 155f); c.scale(.475f, .475f); for (s in p.shapes) p.paint(c, s, if (j == 1 && s.num > 0 && s.box.height() < 100 && s.box.top < 100 && s.box.left > 480) Pal.simple[7] else s.color, q); p.drawLines(c); c.restore() }; b } }
        /** Halfway: some shapes filled, for the menu. */
        fun thumb(app: App, kd: Kind, id: String, name: String, level: Int, done: Boolean, some: Boolean = false): Bitmap {
            val (b, c) = blank(); val q = Paint()
            when (kd) {
                Kind.NUMBERS, Kind.SPOT -> { val p = NumPic.read(app, id); for (s in p.shapes) if (s.num == 0 || done || kd == Kind.SPOT || some && s.x < 430) p.paint(c, s, s.color, q); p.drawLines(c)
                    if (some) { q.reset(); q.isAntiAlias = true; q.color = Pal.ink; q.textAlign = Paint.Align.CENTER; q.typeface = app.host.bold; for (s in p.shapes) if (s.num > 0 && s.x >= 430 && s.r > 14) { q.textSize = min(46f, s.r * 1.3f); c.drawText("${s.num}", s.x, s.y + q.textSize * .34f, q) } } }
                Kind.PAGES -> { val l = Kit.pagePen(2.4f); for (p in app.host.asset("$id.txt").lines()) if (p.isNotEmpty()) c.drawPath(parsePath(p), l) }
                Kind.DOTS -> { val p = app.puzzles.dots.first { it.id == id }; val l = Kit.pagePen(6f)
                    if (done) for (s in app.allPics.first { it.id == id }.steps) for (r in s.paths) c.drawPath(r, l) else { for (r in p.inside) c.drawPath(r, l); q.isAntiAlias = true; q.color = Pal.tomato; for (d in p.pts) c.drawCircle(d.x, d.y, floatArrayOf(10f, 7f, 5f)[p.level - 1], q) } }
                Kind.HALF -> { val p = app.allPics.first { it.id == id }; val l = Kit.pagePen(8f); if (!done) { c.save(); c.clipRect(0f, 0f, 400f, 600f) }; for (s in p.steps) for (r in s.paths) c.drawPath(r, l); if (!done) c.restore(); l.color = Color.rgb(0x2B, 0x8F, 0x86); l.strokeWidth = 5f; l.pathEffect = DashPathEffect(floatArrayOf(14f, 16f), 0f); c.drawLine(400f, 10f, 400f, 590f, l) }
                Kind.COPY -> { val g = Copy.Fit(app.allPics.first { it.id == id }, level); val l = Kit.pagePen(5f); g.grid(c, l); l.color = Pal.ink; l.strokeWidth = 5f; c.save(); c.concat(g.left); l.strokeWidth = 5f / g.scale; for (s in g.pic.steps) for (r in s.paths) c.drawPath(r, l); c.restore() }
                Kind.MAZE -> {}
            }
            return b
        }
    }
    private val items: List<Puzzles.Item> = when (kind) { Kind.NUMBERS -> app.puzzles.numbers; Kind.PAGES -> app.pics.filter { it.page }.map { Puzzles.Item(it.id, it.name, it.level) }; Kind.DOTS -> app.puzzles.dots.map { Puzzles.Item(it.id, it.name, it.level) }; Kind.HALF -> app.puzzles.half; Kind.COPY -> app.puzzles.copy; else -> app.puzzles.spot }
    private val drawing = HashSet<String>(); private val cols = 4; private val gap = 22f
    override val view get() = RectF(40f, 104f, W - 40, H - 10)
    private val cw get() = (view.width() - gap * (cols - 1)) / cols; private val ch get() = cw * .75f + 68
    init { if (of != kind) { thumbs.clear(); of = kind } }
    override fun layout() { btns.add(plate(20f, 20f, 180f, 62f, "back", "Back") { back() }); tall = ((items.size + cols - 1) / cols) * (ch + gap) + 20; top = (at[kind] ?: 0f).coerceIn(0f, max(0f, tall - view.height())) }
    private fun want(i: Puzzles.Item): Bitmap? { val done = app.host.getFlag(key(kind, i.id), false); val n = i.id + done; thumbs[n]?.let { return it }
        if (drawing.add(n)) app.host.background { if (app.screen !== this) return@background; val b = thumb(app, kind, i.id, i.name, i.level, done && kind != Kind.SPOT); app.host.ui { thumbs[n] = b; redraw() } }; return null }
    override fun draw(c: Canvas) {
        k.mat(c, W, H); k.text(c, kind.title, W / 2, 50f, 40f, Color.WHITE, true, maxW = W - 440); at[kind] = top; val v = view; c.save(); c.clipRect(0f, 94f, W, H)
        items.forEachIndexed { i, it -> val x = v.left + (i % cols) * (cw + gap); val y = v.top + (i / cols) * (ch + gap) - top; if (y < H && y + ch > 90) {
            val r = RectF(x, y, x + cw, y + ch); k.sheet(c, r); val y1 = y + 6 + (cw - 12) * .75f; want(it)?.let { b -> c.drawBitmap(b, null, RectF(x + 6, y + 6, x + cw - 6, y1), k.fill(Color.WHITE)) }
            val done = kind != Kind.PAGES && app.host.getFlag(key(kind, it.id), false)
            if (done) { c.drawCircle(r.left + 25, r.top + 25, 17f, k.fill(Pal.leaf)); k.icon(c, "tick", r.left + 25, r.top + 25, 19f, Color.WHITE) }
            if (kind == Kind.PAGES) { k.icon(c, if (app.isFav(it.id)) "loved" else "heart", r.right - 25, r.top + 25, 25f, Color.rgb(0xB4, 0xC0, 0xCC)); k.text(c, it.name, r.centerX(), (y1 + r.bottom) / 2 - 2, 23f, Pal.ink, true, maxW = cw - 20) }
            else { if (kind == Kind.DOTS && !done) k.text(c, Lang.t("{0} dots", "${app.puzzles.dots[i].pts.size}"), r.centerX(), y1 + 20, 23f, Pal.ink, true, maxW = cw - 20, raw = true) else k.text(c, it.name, r.centerX(), y1 + 20, 23f, Pal.ink, true, maxW = cw - 20)
                k.text(c, arrayOf("Easy", "Medium", "Tricky")[it.level - 1], r.centerX(), y1 + 47, 17f, Pal.grey) } } }
        c.restore(); bar(c); drawBtns(c)
    }
    override fun tapAt(x: Float, y: Float) {
        val v = view; val cx = ((x - v.left) / (cw + gap)).toInt(); val i = ((y - v.top) / (ch + gap)).toInt() * cols + cx; if (cx !in 0 until cols || i !in items.indices) return
        val lx = (x - v.left) % (cw + gap); val ly = (y - v.top) % (ch + gap); if (lx > cw || ly > ch) return; val it = items[i]
        if (kind == Kind.PAGES && lx > cw - 54 && ly < 54) { app.setFav(it.id, !app.isFav(it.id)); redraw(); return }
        app.go(open(app, kind, it))
    }
    override fun back() { at.remove(kind); app.go(if (kind == Kind.NUMBERS || kind == Kind.PAGES) Menu.colour(app) else Menu.puzzles(app)) }
}
fun open(app: App, kind: Chooser.Kind, i: Puzzles.Item): Screen = when (kind) { Chooser.Kind.NUMBERS -> Numbers(app, i); Chooser.Kind.PAGES -> Editor.page(app, app.allPics.first { it.id == i.id }); Chooser.Kind.DOTS -> Dots(app, app.puzzles.dots.first { it.id == i.id }); Chooser.Kind.HALF, Chooser.Kind.COPY -> Copy(app, i, kind); Chooser.Kind.SPOT -> Spot(app, i); Chooser.Kind.MAZE -> Maze(app) }

/** What the paper puzzles share: the size of the sheet and the buttons at the end. */
abstract class Task(app: App, d: Doc, val kind: Chooser.Kind, val item: Puzzles.Item, protected val id: String) : Board(app, d) {
    protected var changed = false; abstract val done: Boolean
    protected open val left get() = 24f
    override val paper: RectF get() { val top = 84f; val h = H - top - 96; val w = min(W - left - 160, h * 4 / 3); val hh = w * .75f; val x = left + (W - left - 156 - w) / 2; return RectF(x, top + (h - hh) / 2, x + w, top + (h - hh) / 2 + hh) }
    protected fun corner() { val rx = W - 148; btns.add(plate(rx, 20f, 60f, 60f, "back", null) { back() }); btns.add(plate(rx + 68, 20f, 60f, 60f, "home", null) { app.go(Home(app)) }) }
    protected fun ending() { val w = 250f; val m = paper.centerX(); val y = H - 82
        btns.add(plate(m - w - 8, y, w, 64f, "drop", if (kind == Chooser.Kind.NUMBERS) "Change colours" else "Colour it in", true, true) { doc.active = 0; app.go(Editor(app, doc, id, true).also { it.tool = Tool.FILL; it.color = Pal.simple[3]; it.touched = true; it.from = from ?: { Chooser(app, kind) } }) })
        btns.add(plate(m + 8, y, w, 64f, "next", "Pick another") { back() }) }
    protected fun win() { zoom = 1f; panX = 0f; panY = 0f; app.host.setFlag(Chooser.key(kind, item.id), true); changed = true; app.sayRaw(Lang.t("{0}. Well done!", Lang.t(item.name))); refresh() }
    protected fun title(c: Canvas, s: String, more: String = "") { val m = paper.centerX(); if (more.isEmpty()) k.text(c, s, m, 44f, 36f, Color.WHITE, true, maxW = paper.width() - 20, raw = true) else { k.text(c, s, m, 32f, 32f, Color.WHITE, true, maxW = paper.width() - 20, raw = true); k.text(c, more, m, 66f, 20f, Color.WHITE, raw = true) } }
    override fun back() { app.go(from?.invoke() ?: Chooser(app, kind)) }
}
private fun sheets() = Doc().apply { layers.add(Layer(name = "Colours")); layers.add(Layer(name = "Lines")) }

/** Colour by numbers. */
class Numbers(app: App, item: Puzzles.Item, id: String? = null, d: Doc? = null, had: Set<Int>? = null) : Task(app, d ?: sheets(), Chooser.Kind.NUMBERS, item, id ?: app.host.now().toString()) {
    val pic = NumPic.read(app, item.id); val got = BooleanArray(pic.shapes.size) { pic.shapes[it].num == 0 || had?.contains(it) == true }; val learn = app.learning
    val sums = Puzzles.Sums(item.id, item.level, pic.pal.size, learn); private val asks = pic.shapes.map { if (it.num > 0) sums.ask(it.num) else "" }
    var chosen = 1; private var wrong = -1; private var wrongAt = 0L; private val ink = Paint(); private var lastAt = -1
    override val done get() = got.all { it }; override val inks get() = false; override val canDraw get() = !done
    init { if (d == null) { doc.layers[0].canvas.let { c -> c.save(); c.scale(P2D, P2D); for (s in pic.shapes) if (s.num == 0) pic.paint(c, s, s.color, ink); c.restore() }; doc.layers[1].canvas.let { c -> c.save(); c.scale(P2D, P2D); pic.drawLines(c); c.restore() } } }
    override fun shown() { app.say(if (learn) "Work out the sum, then pick that colour." else "Pick a colour, then press its number.") }
    private fun left(n: Int) = pic.shapes.indices.count { !got[it] && pic.shapes[it].num == n }
    override fun strokeBegan() { lastAt = -1; first = true }
    private var first = false
    override fun strokeMoved(x: Float, y: Float) {
        if (done) return; val px = x / P2D; val py = y / P2D; val down = first; first = false
        var i = pic.shapes.indexOfLast { it.has(px, py) }
        // a press on a line, or just outside a tiny shape, still counts
        if (down && (i < 0 || got[i])) { val near = 13f / zoom; i = pic.shapes.indices.filter { !got[it] }.minByOrNull { val s = pic.shapes[it]; hypot(s.x - px, s.y - py) - s.r }?.takeIf { val s = pic.shapes[it]; hypot(s.x - px, s.y - py) - s.r < near } ?: i }
        if (i < 0 || i == lastAt || got[i]) return; lastAt = i; val s = pic.shapes[i]
        if (s.num == chosen) { fill(i); if (left(chosen) == 0 && !done) { val n = (1..pic.pal.size).firstOrNull { it > chosen && left(it) > 0 } ?: (1..pic.pal.size).first { left(it) > 0 }; chosen = n; lastAt = -1 }; if (done) win() else refresh() }
        else if (down) { wrong = i; wrongAt = app.host.now(); app.sayRaw(Lang.t("This one is {0}.", "${sums.values[s.num - 1]}")); shake() }
    }
    private fun fill(i: Int) { got[i] = true; changed = true; val c = doc.layers[0].canvas; c.save(); c.scale(P2D, P2D); pic.paint(c, pic.shapes[i], pic.shapes[i].color, ink); c.restore() }
    private val isWrong get() = wrong >= 0 && app.host.now() - wrongAt < 2400
    private fun shake() { redraw(); if (app.screen === this && isWrong) app.host.later(if (app.host.now() - wrongAt < 600) 16 else 200) { shake() } }
    override fun layout() {
        corner(); if (done) { ending(); return }
        val n = pic.pal.size; val a = paper.left; val step = min(92f, paper.width() / n); val x0 = paper.centerX() - step * n / 2; val y = H - 48
        btns.add(plate(W - 148, 116f, 128f, 76f, "eye", "Show me", hot = true) { val i = pic.shapes.indices.filter { !got[it] && pic.shapes[it].num == chosen }.maxByOrNull { pic.shapes[it].r }; if (i != null) { hint1 = i; hintAt = app.host.now(); redraw(); app.host.later(1700) { redraw() } } })
        for (i in 1..n) { val x = x0 + step * (i - .5f); val rad = min(33f, step / 2 - 4)
            btns.add(Btn(RectF(x - step / 2, y - 42, x + step / 2, y + 42), draw = { c, _, d -> val col = pic.pal[i - 1]; val on = i == chosen; val none = left(i) == 0
                if (isWrong && pic.shapes[wrong].num == i) { c.drawCircle(x, y, rad + 9, k.fill(Color.rgb(0xE0, 0x20, 0x20))); c.drawCircle(x, y, rad + 2, k.fill(Color.WHITE)) } else if (on) { c.drawCircle(x, y, rad + 6, k.fill(Color.WHITE)); c.drawCircle(x, y, rad + 2, k.fill(Pal.mat)) }
                c.drawCircle(x, y, if (d) rad - 4 else rad - 1, k.fill(col)); val dark = (Color.red(col) * 3 + Color.green(col) * 6 + Color.blue(col)) / 10 < 140; val tc = if (dark) Color.WHITE else Pal.ink
                if (none) k.icon(c, "tick", x, y, 30f, tc) else k.text(c, "${sums.values[i - 1]}", x, y, rad * .95f, tc, true, raw = true) }) { chosen = i; refresh() }) }
    }
    private var hint1 = -1; private var hintAt = -9999L
    override fun draw(c: Canvas) { k.mat(c, W, H); drawPaper(c); if (done) title(c, Lang.t("{0}. Well done!", Lang.t(item.name))) else title(c, Lang.t(item.name), "${got.indices.count { got[it] && pic.shapes[it].num > 0 }} / ${pic.shapes.count { it.num > 0 }}"); drawBtns(c) }
    override fun under(c: Canvas) {
        if (done || learn) return; c.save(); c.scale(P2D, P2D); val p = k.fill(Color.rgb(0xDD, 0xE5, 0xE8)); for (i in got.indices) if (!got[i] && pic.shapes[i].num == chosen) c.drawPath(pic.shapes[i].path, p); c.restore() }
    override fun over(c: Canvas) {
        if (done) return; c.save(); c.scale(P2D, P2D); val now = app.host.now(); val scale = paper.width() / PW * zoom
        val vx0 = -panX / scale; val vy0 = -panY / scale; val vx1 = vx0 + paper.width() / scale; val vy1 = vy0 + paper.height() / scale; val q = k.fill(Pal.grey); q.typeface = app.host.bold; q.textAlign = Paint.Align.CENTER
        for (i in got.indices) if (!got[i] && !(isWrong && i == wrong)) { val s = pic.shapes[i]; if (s.x < vx0 || s.x > vx1 || s.y < vy0 || s.y > vy1) continue
            val t = asks[i]; val z = min(26f, s.r * (if (t.length < 3) 1.25f else 2.6f / t.length)); if (z * scale < 7) continue; q.textSize = z; c.drawText(t, s.x, s.y + z * .34f, q) }
        if (hint1 >= 0 && now - hintAt < 1600 && !got[hint1]) { val s = pic.shapes[hint1]; k.line(Pal.sun, 8f / sqrt(zoom)); c.drawPath(s.path, k.p) }
        if (isWrong) { val s = pic.shapes[wrong]; val t = (now - wrongAt) / 600f; val dx = if (t < 1) 7 * sin(t * 25) * (1 - t) else 0f; c.translate(dx, 0f); val red = Color.rgb(0xE0, 0x20, 0x20); k.line(red, (if (pic.fine) 3.5f else 6f)); c.drawPath(s.path, k.p)
            val z = max(16f / zoom, min(40f, s.r * 1.4f)); k.fill(Color.WHITE); c.drawCircle(s.x, s.y, z * .8f, k.p); k.text(c, "${sums.values[s.num - 1]}", s.x, s.y, z, red, true, raw = true) }
        c.restore()
    }
    override fun save(leaving: Boolean) { if (!changed) return; changed = false; app.shelf.save(id, doc, if (done) mapOf("lines" to "1") else mapOf("num" to item.id, "got" to got.indices.filter { got[it] && pic.shapes[it].num > 0 }.joinToString(","))) }
}

/** Dot to dot. */
class Dots(app: App, val pic: DotPic, id: String? = null, start: Int = 0, by: Int = 0) : Task(app, sheets(), Chooser.Kind.DOTS, Puzzles.Item(pic.id, pic.name, pic.level), id ?: app.host.now().toString()) {
    /** Counting in ones, or in twos, fives and tens when Learning is on. */
    val by = if (by > 0) by else if (!app.learning) 1 else { val i = app.puzzles.dots.indexOf(pic); when (pic.level) { 1 -> if (i % 2 == 0) 2 else 10; 2 -> if (i % 2 == 0) 5 else 10; else -> 2 + i % 3 } }
    var n = start; private val pts = pic.pts; private var hx = -1f; private var hy = 0f; private var showAt = -9999L; private var bad = -1; private var badAt = 0L; private var wonAt = 0L; private var first = false
    override val done get() = n >= pts.size; override val inks get() = false; override val canDraw get() = !done
    private val txt = floatArrayOf(24f, 17f, 13f)[pic.level - 1]; private val rad = floatArrayOf(8f, 5.5f, 4f)[pic.level - 1]
    init { doc.layers[1].canvas.let { c -> c.save(); c.scale(P2D, P2D); val q = Kit.pagePen(7f); for (p in pic.inside) c.drawPath(p, q); c.restore() } }
    /** Where each number goes: the clearest spot beside its dot. */
    private val spots: List<PointF> by lazy { val out = ArrayList<PointF>(); val f = txt / 2
        pts.forEachIndexed { i, p -> val w = "${(i + 1) * this.by}".length * f * .6f; val a = pts[(i + pts.size - 1) % pts.size]; val b = pts[(i + 1) % pts.size]; val ox = b.y - a.y; val oy = a.x - b.x; val ol = max(1f, hypot(ox, oy)); var best = p; var bs = -1e9f
            for (j in 0 until 16) { val q = j * PI.toFloat() / 8; val e = rad + 4 + abs(cos(q)) * w + abs(sin(q)) * f * .8f; val x = p.x + cos(q) * e; val y = p.y + sin(q) * e; var s = (cos(q) * ox + sin(q) * oy) / ol * 7
                if (x < w + 4 || x > 796 - w || y < f || y > 600 - f) s -= 200
                for (o in pts) if (o !== p) s -= max(0f, 1 - max(abs(o.x - x) / (w + rad + 2), abs(o.y - y) / (f * .8f + rad + 2))) * 90
                for (o in out) s -= max(0f, 1 - max(abs(o.x - x) / (2 * w + 3), abs(o.y - y) / (txt * .8f))) * 110
                for (o in ink1) if (abs(o.x - x) < w + 4 && abs(o.y - y) < f * .8f + 4) s -= 9
                if (s > bs) { bs = s; best = PointF(x, y) } }
            out.add(best) }; out }
    /** Points along the lines already drawn, to keep the numbers off them. */
    private val ink1: List<PointF> by lazy { val out = ArrayList<PointF>(); val xy = FloatArray(2); for (p in pic.inside) { val m = PathMeasure(p, false); do { val k = (m.length / 7).toInt() + 1; for (i in 0..k) { m.getPosTan(m.length * i / k, xy, null); out.add(PointF(xy[0], xy[1])) } } while (m.nextContour()) }; out }
    private val next get() = "${(n + 1) * by}"
    override fun shown() { if (!done) app.sayRaw(Lang.t(if (n == 0) "Join the dots. Start at {0}." else "Now find {0}.", next)) }
    override fun strokeBegan() { first = true }
    override fun strokeMoved(x: Float, y: Float) {
        if (done) return; val x1 = x / P2D; val y1 = y / P2D; val x0 = if (hx < 0) x1 else hx; val y0 = if (hx < 0) y1 else hy; val m = max(1, (hypot(x1 - x0, y1 - y0) / 4).toInt()); val was = n
        for (i in 1..m) { val a = lerp(x0, x1, i / m.toFloat()); val b = lerp(y0, y1, i / m.toFloat()); if (n < pts.size) { val t = pts[n]; if (hypot(t.x - a, t.y - b) < reach(n)) { n++; changed = true } } }
        if (first && was == n) { val i = pts.indices.filter { it > n }.minByOrNull { hypot(pts[it].x - x1, pts[it].y - y1) }; if (i != null && hypot(pts[i].x - x1, pts[i].y - y1) < reach(i)) { bad = i; badAt = app.host.now(); app.sayRaw(Lang.t("Now find {0}.", next)); wobble() } }
        first = false; hx = x1; hy = y1; if (done) finish1()
    }
    private fun reach(i: Int): Float { val p = pts[i]; var d = 60f; for (o in pts) if (o !== p) d = min(d, hypot(o.x - p.x, o.y - p.y)); return (d * .55f).coerceIn(9f, 26f) }
    private fun wobble() { redraw(); if (app.screen === this && app.host.now() - badAt < 500) app.host.later(16) { wobble() } }
    override fun strokeDone(changed: Boolean) { hx = -1f }
    override fun strokeDropped() { hx = -1f }
    private fun finish1() { val l = doc.layers[1]; l.bmp.eraseColor(0); l.canvas.let { c -> c.save(); c.scale(P2D, P2D); val q = Kit.pagePen(8f); for (s in app.allPics.first { it.id == pic.id }.steps) for (p in s.paths) c.drawPath(p, q); c.restore() }; wonAt = app.host.now(); win(); glow() }
    private fun glow() { redraw(); if (app.screen === this && app.host.now() - wonAt < 900) app.host.later(16) { glow() } }
    override fun layout() {
        corner(); if (done) { ending(); return }
        btns.add(plate(W - 148, 116f, 128f, 76f, "eye", "Show me", hot = true) { showAt = app.host.now(); app.sayRaw(next); redraw(); app.host.later(2100) { redraw() } })
        btns.add(plate(W - 148, 206f, 128f, 76f, "undo", "Undo", n > 0) { n--; changed = true; refresh() })
    }
    override fun draw(c: Canvas) { k.mat(c, W, H); drawPaper(c); if (done) title(c, Lang.t("{0}. Well done!", Lang.t(pic.name))) else title(c, if (by == 1) Lang.t("Join the dots") else Lang.t("Count in {0}s", "$by"), "$n / ${pts.size}"); drawBtns(c) }
    override fun over(c: Canvas) {
        c.save(); c.scale(P2D, P2D); val now = app.host.now()
        if (done) { val t = (now - wonAt) / 900f; if (t in 0f..1f) { k.line(Color.argb(((1 - t) * 230).toInt(), 0xFF, 0xC9, 0x3C), 12f + 40 * t); val q = Path(); pts.forEachIndexed { i, p -> if (i == 0) q.moveTo(p.x, p.y) else q.lineTo(p.x, p.y) }; q.close(); c.drawPath(q, k.p) }; c.restore(); return }
        k.line(Color.rgb(0x2B, 0x62, 0xC9), 7f); for (i in 1 until n) c.drawLine(pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y, k.p)
        if (n > 0 && hx >= 0) { k.line(Color.argb(150, 0x2B, 0x62, 0xC9), 5f); c.drawLine(pts[n - 1].x, pts[n - 1].y, hx, hy, k.p) }
        val z = 1 / zoom.pow(.45f)
        for (i in pts.indices) { val p = pts[i]; val hit = i < n; val dx = if (i == bad && now - badAt < 500) 6 * sin((now - badAt) / 25f) else 0f
            if (i == n && now - showAt < 2000) c.drawCircle(p.x, p.y, (rad + 13) * z, k.fill(Pal.sun))
            c.drawCircle(p.x + dx, p.y, (if (i == 0 && n == 0) rad + 3 else rad) * z, k.fill(if (hit) Color.rgb(0x2B, 0x62, 0xC9) else if (i == 0) Pal.leaf else Pal.tomato))
            if (!hit) { val s = spots[i]; k.p.reset(); k.halo(c, "${(i + 1) * by}", p.x + (s.x - p.x) * z + dx, p.y + (s.y - p.y) * z, txt * z, i == 0); k.text(c, "${(i + 1) * by}", p.x + (s.x - p.x) * z + dx, p.y + (s.y - p.y) * z, txt * z, Pal.ink, i == 0, raw = true) } }
        c.restore()
    }
    override fun save(leaving: Boolean) { if (!changed || n == 0) return; changed = false; if (done) { app.shelf.save(id, doc, mapOf("lines" to "1")); return }
        // so far, on the little picture in My Pictures too
        val l = doc.layers[0]; l.canvas.let { c -> c.save(); c.scale(P2D, P2D); val q = Kit.pagePen(9f); q.color = Color.rgb(0x2B, 0x62, 0xC9); for (i in 1 until n) c.drawLine(pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y, q); q.style = Paint.Style.FILL; q.color = Pal.tomato; for (i in n until pts.size) c.drawCircle(pts[i].x, pts[i].y, rad + 2, q); c.restore() }
        app.shelf.save(id, doc, mapOf("dots" to pic.id, "at" to "$n", "by" to "$by")); l.bmp.eraseColor(0) }
}

/** Finish the half, and copy the grid: drawing without lines to follow, then stars for how close it is. */
class Copy(app: App, item: Puzzles.Item, kind: Chooser.Kind) : Task(app, Doc().apply { layers.add(Layer(name = "Colours")); layers.add(Layer(name = "Lines")); layers.add(Layer(name = "Drawing")); active = 2 }, kind, item, app.host.now().toString()) {
    /** Two grids side by side, with the picture fitted into the first. */
    class Fit(val pic: Pic, level: Int) {
        val n = intArrayOf(4, 6, 8)[level - 1]; val cell = 368f / n; private val b = RectF().also { b -> val t = RectF(); var one = true; for (s in pic.steps) for (p in s.paths) { p.computeBounds(t, true); if (one) { b.set(t); one = false } else { b.left = min(b.left, t.left); b.top = min(b.top, t.top); b.right = max(b.right, t.right); b.bottom = max(b.bottom, t.bottom) } } }
        val scale = min(350f / b.width(), 540f / b.height()); val rows = min((580 / cell).toInt(), ceil((b.height() * scale + 12) / cell).toInt()); val y0 = 300 - rows * cell / 2
        val left = Matrix().apply { setTranslate(-b.centerX(), -b.centerY()); postScale(scale, scale); postTranslate(16f + 184, 300f) }
        fun grid(c: Canvas, q: Paint) { for (x0 in floatArrayOf(16f, 416f)) for (i in 0..n) { q.color = Color.rgb(0x9C, 0xC4, 0xBF); q.strokeWidth = if (i == 0 || i == n) 3.5f else 2f; c.drawLine(x0 + i * cell, y0, x0 + i * cell, y0 + rows * cell, q) }
            for (x0 in floatArrayOf(16f, 416f)) for (i in 0..rows) { q.strokeWidth = if (i == 0 || i == rows) 3.5f else 2f; c.drawLine(x0, y0 + i * cell, x0 + 368, y0 + i * cell, q) } }
    }
    private val pic = app.allPics.first { it.id == item.id }; private val half = kind == Chooser.Kind.HALF; val fit = if (half) null else Fit(pic, item.level)
    var stars = 0; private var peekAt = -9999L; override val done get() = stars > 0; override val canDraw get() = !done; override val left get() = 176f
    init { tool = Tool.FELT; size = 1; exact = if (half) 0f else 12f; doc.layers[1].canvas.let { c -> c.save(); c.scale(P2D, P2D); val q = Kit.pagePen(8f)
        if (half) { c.clipRect(0f, 0f, 400f, 600f) } else { c.concat(fit!!.left); q.strokeWidth = 5.5f / fit.scale }; for (s in pic.steps) for (p in s.paths) c.drawPath(p, q); c.restore() } }
    /** The lines they are aiming for. */
    private val aim: List<PointF> by lazy { val out = ArrayList<PointF>(); val xy = FloatArray(2)
        for (s in pic.steps) for (p in s.paths) { val m = PathMeasure(p, false); do { val st = (m.length / 6).toInt().coerceAtLeast(1); for (i in 0..st) { m.getPosTan(m.length * i / st, xy, null); if (half) { if (xy[0] < 398) out.add(PointF(800 - xy[0], xy[1])) } else { fit!!.left.mapPoints(xy); out.add(PointF(xy[0] + 400, xy[1])) } } } while (m.nextContour()) }; out }
    override fun shown() { app.say(if (half) "Draw the other half to match." else "Copy the picture, one square at a time.") }
    override fun strokeDone(changed: Boolean) { if (changed) this.changed = true }
    /** One to three stars: how much of the picture is there, less a bit for scribbles. */
    fun score(): Int {
        val b = Bitmap.createScaledBitmap(doc.layers[2].bmp, 400, 300, true); val px = IntArray(400 * 300); b.getPixels(px, 0, 400, 0, 0, 400, 300); val tol = if (half) floatArrayOf(34f, 30f, 28f)[item.level - 1] else min(26f, fit!!.cell * .42f); val r = (tol / 2).toInt()
        val near = BooleanArray(400 * 300); var got = 0
        for (p in aim) { val cx = (p.x / 2).toInt(); val cy = (p.y / 2).toInt(); var hit = false
            for (y in max(0, cy - 2 * r)..min(299, cy + 2 * r)) for (x in max(0, cx - 2 * r)..min(399, cx + 2 * r)) { val d = (x - cx) * (x - cx) + (y - cy) * (y - cy); if (d <= 4 * r * r) near[y * 400 + x] = true; if (!hit && d <= r * r && px[y * 400 + x] ushr 24 > 90) hit = true }
            if (hit) got++ }
        var ink = 0; var stray = 0; for (i in px.indices) if (px[i] ushr 24 > 90) { ink++; if (!near[i]) stray++ }
        val s = got / max(1f, aim.size.toFloat()) - max(0f, stray / max(1f, ink.toFloat()) - .25f); return if (s >= .8f) 3 else if (s >= .5f) 2 else 1
    }
    override fun layout() {
        corner(); if (done) { ending(); return }
        pens(listOf(Tool.FELT, Tool.PENCIL, Tool.PAINT, Tool.RUBBER)) {}
        btns.add(plate(W - 148, 116f, 128f, 76f, "undo", "Undo", doc.canUndo) { doc.undo(); refresh() })
        btns.add(plate(W - 148, H / 2 - 30, 128f, 92f, "eye", "Peek", hot = true) { peekAt = app.host.now(); redraw(); app.host.later(2300) { redraw() } })
        btns.add(plate(W - 148, H / 2 + 82, 128f, 92f, "tick", "Finished") { if (doc.layers[2].bmp.let { b -> Bitmap.createScaledBitmap(b, 60, 45, true).let { t -> val p = IntArray(2700); t.getPixels(p, 0, 60, 0, 0, 60, 45); p.all { it ushr 24 < 4 } } }) tell("Draw something first") else { stars = score(); win() } })
        colours(paper.left, paper.right, H - 48, false) {}
    }
    override fun draw(c: Canvas) { k.mat(c, W, H); drawPaper(c)
        if (done) { val m = paper.centerX(); for (i in 0..2) { val x = m + (i - 1) * 74; if (i < stars) k.icon(c, "star", x, 42f, 62f, Pal.sun) else k.icon(c, "star", x, 42f, 46f, Pal.matDark) } } else title(c, Lang.t(if (half) "Draw the other half to match" else "Copy the picture, one square at a time")); drawBtns(c) }
    override fun under(c: Canvas) { if (done) return; c.save(); c.scale(P2D, P2D); if (half) { k.line(Color.rgb(0x2B, 0x8F, 0x86), 4f); k.p.pathEffect = DashPathEffect(floatArrayOf(14f, 16f), 0f); c.drawLine(400f, 4f, 400f, 596f, k.p); k.p.pathEffect = null } else { fit!!.grid(c, k.line(Pal.ink, 2f)) }; c.restore() }
    override fun over(c: Canvas) { if (done || app.host.now() - peekAt > 2200) return; c.save(); c.scale(P2D, P2D); k.line(Color.argb(170, 0xFF, 0xA0, 0x20), 5f)
        if (half) { c.clipRect(400f, 0f, 800f, 600f); c.scale(-1f, 1f, 400f, 0f) } else { c.translate(400f, 0f); c.concat(fit!!.left); k.p.strokeWidth = 4f / fit.scale }; for (s in pic.steps) for (p in s.paths) c.drawPath(p, k.p); c.restore() }
    override fun save(leaving: Boolean) { if (!changed || drawing && !leaving) return; if (doc.layers[2].bmp.let { Bitmap.createScaledBitmap(it, 60, 45, true) }.let { t -> val p = IntArray(2700); t.getPixels(p, 0, 60, 0, 0, 60, 45); p.all { it ushr 24 < 4 } }) return; changed = false; app.shelf.save(id, doc, mapOf("lines" to "1")) }
}

/** Two-finger zoom for the puzzles that aren't drawings. */
class Zoomer {
    var zoom = 1f; var x = 0f; var y = 0f; private val t = LinkedHashMap<Int, PointF>(); private var on = false; private var moving = false; private var d0 = 1f; private var z0 = 1f; private var cx = 0f; private var cy = 0f; private var x0 = 0f; private var y0 = 0f; private var r = RectF()
    fun reset() { zoom = 1f; x = 0f; y = 0f }
    private fun two() = t.values.toList().takeLast(2)
    private fun gap() = two().let { max(20f, hypot(it[0].x - it[1].x, it[0].y - it[1].y)) }
    private fun begin() { val v = two(); d0 = gap(); z0 = zoom; cx = (v[0].x + v[1].x) / 2; cy = (v[0].y + v[1].y) / 2; x0 = x; y0 = y }
    /** True while two fingers are in charge, until both are lifted. */
    fun touch(e: Ptr, area: RectF): Boolean {
        if (e.kind != Kind.FINGER) return false
        when (e.act) {
            Act.DOWN -> { t[e.id] = PointF(e.x, e.y); if (t.size >= 2) { on = true; moving = false; r = RectF(area); begin() } }
            Act.MOVE -> { t[e.id]?.set(e.x, e.y); if (on && t.size >= 2) { val v = two(); val mx = (v[0].x + v[1].x) / 2; val my = (v[0].y + v[1].y) / 2
                if (!moving) { if (abs(gap() - d0) < 16 && hypot(mx - cx, my - cy) < 16) return true; moving = true; begin() }
                zoom = (z0 * gap() / d0).coerceIn(1f, 6f); val f = zoom / z0; x = (mx - r.left - (cx - r.left - x0) * f).coerceIn(r.width() * (1 - zoom), 0f); y = (my - r.top - (cy - r.top - y0) * f).coerceIn(r.height() * (1 - zoom), 0f) } }
            else -> { t.remove(e.id); if (on && t.size >= 2) begin(); if (t.isEmpty()) { val was = on; on = false; if (zoom < 1.06f) reset(); return was } }
        }
        return on
    }
}

/** Two pictures with a few things changed. Different every time. */
class Spot(app: App, val item: Puzzles.Item) : Screen(app) {
    class Change(val x: Float, val y: Float, val r: Float) { var found = false }
    val changes = ArrayList<Change>(); private var a: Bitmap? = null; private var b: Bitmap? = null; private var missX = 0f; private var missY = 0f; private var missAt = -9999L; private var tipAt = -9999L; private var wonAt = 0L
    val done get() = changes.isNotEmpty() && changes.all { it.found }
    private val pw get() = min((W - 60) / 2, (H - 230) * 4 / 3); private val top get() = 100f + (H - 200 - pw * .75f) / 2
    fun side(j: Int) = (W / 2 + (if (j == 0) -pw - 10 else 10f)).let { RectF(it, top, it + pw, top + pw * .75f) }
    override fun shown() { if (a == null) app.host.background { make() }; app.sayRaw(Lang.t("Find {0} differences.", "${count()}")) }
    private fun count() = intArrayOf(5, 6, 8)[item.level - 1]
    private fun make() {
        val pic = NumPic.read(app, item.id); val rnd = Random(app.host.now()); val list = ArrayList<Change>(); val recolour = HashMap<Int, Int>(); class St(val x: Float, val y: Float, val kindA: Int, val kindB: Int, val za: Float, val zb: Float); val st = ArrayList<St>(); val want = count(); val used = ArrayList<PointF>()
        fun free(x: Float, y: Float, d: Float) = used.all { hypot(it.x - x, it.y - y) > d }
        val fit = pic.shapes.indices.filter { val s = pic.shapes[it]; s.num > 0 && s.r > 13 && s.box.width() < 260 && s.box.height() < 260 }.shuffled(rnd)
        for (i in fit) { if (list.size >= want / 2) break; val s = pic.shapes[i]; if (!free(s.x, s.y, 105f)) continue; val others = pic.pal.filter { diff(it, s.color) > 170 }; if (others.isEmpty()) continue; recolour[i] = others[rnd.nextInt(others.size)]; list.add(Change(s.x, s.y, max(34f, min(70f, s.r + 16)))); used.add(PointF(s.x, s.y)) }
        val stk = app.stickers.filter { it.name != "Cloud" }; val n = stk.size; var tries = 0
        while (list.size < want && tries++ < 3000) { val x = 55 + rnd.nextFloat() * 690; val y = 55 + rnd.nextFloat() * 490; if (!free(x, y, if (tries < 2000) 105f else 80f)) continue; used.add(PointF(x, y)); val p = rnd.nextInt(n); val z = 66f
            st.add(when (list.size % 3) { 0 -> St(x, y, p, -1, z, z); 1 -> St(x, y, p, (p + 1 + rnd.nextInt(n - 1)) % n, z, z); else -> St(x, y, p, p, z, 38f) }); list.add(Change(x, y, 46f)) }
        // some that match, so that a sticker isn't always the answer
        var same = 0; tries = 0; while (same < 4 && tries++ < 600) { val x = 55 + rnd.nextFloat() * 690; val y = 55 + rnd.nextFloat() * 490; if (!free(x, y, 95f)) continue; used.add(PointF(x, y)); val p = rnd.nextInt(n); st.add(St(x, y, p, p, 66f, 66f)); same++ }
        val q = Paint(); val out = (0..1).map { j -> val m = Bitmap.createBitmap(1080, 810, Bitmap.Config.RGB_565); val c = Canvas(m); c.drawColor(Color.WHITE); c.scale(1.35f, 1.35f); pic.shapes.forEachIndexed { i, s -> pic.paint(c, s, if (j == 1) recolour[i] ?: s.color else s.color, q) }; pic.drawLines(c)
            for (s in st) { val kd = if (j == 0) s.kindA else s.kindB; if (kd >= 0) stk[kd].draw(c, s.x, s.y, if (j == 0) s.za else s.zb, q) }; m }
        val flip = rnd.nextBoolean(); app.host.ui { changes.clear(); changes.addAll(list); a = out[if (flip) 1 else 0]; b = out[if (flip) 0 else 1]; refresh() }
    }
    private fun diff(p: Int, q: Int) = abs(Color.red(p) - Color.red(q)) + abs(Color.green(p) - Color.green(q)) + abs(Color.blue(p) - Color.blue(q))
    val z = Zoomer(); private var held: Ptr? = null
    override fun canvasPtr(e: Ptr) {
        if (z.touch(e, side(if (e.x < W / 2) 0 else 1))) { held = null; if (e.act == Act.MOVE) redraw() else refresh(); return }
        // a finger counts when it is lifted, in case a second one is on its way
        if (e.kind == Kind.FINGER) { if (e.act == Act.DOWN) held = e else if (e.act == Act.UP) { val h = held; held = null; if (h != null && h.id == e.id && hypot(h.x - e.x, h.y - e.y) < 24) press(h) }; return }
        if (e.act == Act.DOWN) press(e)
    }
    private fun press(e: Ptr) {
        if (done || changes.isEmpty()) return
        for (j in 0..1) { val r = side(j); if (!r.contains(e.x, e.y)) continue; val s = pw / PW * z.zoom; val x = (e.x - r.left - z.x) / s; val y = (e.y - r.top - z.y) / s
            val f = changes.filter { !it.found && hypot(it.x - x, it.y - y) < it.r + 12 }.minByOrNull { hypot(it.x - x, it.y - y) }
            if (f != null) { f.found = true; if (done) { z.reset(); app.host.setFlag(Chooser.key(Chooser.Kind.SPOT, item.id), true); app.say("You found them all!") }; refresh() }
            else if (changes.none { hypot(it.x - x, it.y - y) < it.r + 12 }) { missX = e.x; missY = e.y; missAt = app.host.now(); redraw(); app.host.later(700) { redraw() } } }
    }
    override fun layout() {
        btns.add(plate(20f, 20f, 180f, 62f, "back", "Back") { back() }); val y = H - 86
        if (done) { btns.add(plate(W / 2 - 308, y, 300f, 66f, "redo", "Play again", true, true) { app.go(Spot(app, item).also { it.from = from }) }); btns.add(plate(W / 2 + 8, y, 300f, 66f, "next", "Pick another") { back() }) }
        else btns.add(plate(W - 200, 20f, 180f, 62f, "eye", "Show me") { z.reset(); refresh(); tipAt = app.host.now(); redraw(); app.host.later(1600) { redraw() } })
        if (z.zoom > 1.05f) whole(side(0)) { z.reset(); refresh() }
    }
    override fun draw(c: Canvas) {
        k.mat(c, W, H); k.text(c, if (done) Lang.t("You found them all!") else Lang.t("Find {0} differences", "${count()}"), W / 2, 50f, 38f, Color.WHITE, true, maxW = W - 440, raw = true)
        listOf(a, b).forEachIndexed { j, m -> val r = side(j); val o = RectF(r); o.inset(-8f, -8f); k.sheet(c, o); c.save(); c.clipRect(r); c.translate(r.left + z.x, r.top + z.y); c.scale(z.zoom, z.zoom); c.translate(-r.left, -r.top); if (m != null) c.drawBitmap(m, null, r, k.fill(Color.WHITE)); val s = pw / PW
            for (f in changes) if (f.found) { k.line(Color.WHITE, 11f); c.drawCircle(r.left + f.x * s, r.top + f.y * s, f.r * s, k.p); k.line(Pal.leaf, 6f); c.drawCircle(r.left + f.x * s, r.top + f.y * s, f.r * s, k.p) }
            if (app.host.now() - tipAt < 1500) changes.firstOrNull { !it.found }?.let { f -> k.line(Color.WHITE, 13f); c.drawCircle(r.left + f.x * s, r.top + f.y * s, (f.r + 30) * s, k.p); k.line(Pal.sun, 8f); c.drawCircle(r.left + f.x * s, r.top + f.y * s, (f.r + 30) * s, k.p) }; c.restore() }
        if (app.host.now() - missAt < 600) { k.line(Pal.tomato, 9f); c.drawLine(missX - 17, missY - 17, missX + 17, missY + 17, k.p); c.drawLine(missX + 17, missY - 17, missX - 17, missY + 17, k.p) }
        if (!done) { val n = changes.size; for (i in 0 until n) { val x = W / 2 + (i - (n - 1) / 2f) * 56; val on = i < changes.count { it.found }; k.icon(c, "star", x, H - 52, 42f, if (on) Pal.sun else Pal.matDark) } }
        drawBtns(c)
    }
    override fun back() { app.go(from?.invoke() ?: Chooser(app, Chooser.Kind.SPOT)) }
}

/** Mazes, made fresh each time so they never run out. */
class Maze(app: App) : Screen(app) {
    companion object { private var level = 0 }
    class Grid(val w: Int, val h: Int, rnd: Random) {
        val right = BooleanArray(w * h) { true }; val down = BooleanArray(w * h) { true }               // walls on those sides
        init { val seen = BooleanArray(w * h); val st = ArrayList<Int>(); st.add(0); seen[0] = true
            while (st.isNotEmpty()) { val i = st.last(); val x = i % w; val y = i / w; val o = ArrayList<Int>(4); if (x > 0 && !seen[i - 1]) o.add(i - 1); if (x < w - 1 && !seen[i + 1]) o.add(i + 1); if (y > 0 && !seen[i - w]) o.add(i - w); if (y < h - 1 && !seen[i + w]) o.add(i + w)
                if (o.isEmpty()) { st.removeAt(st.size - 1); continue }; val j = o[rnd.nextInt(o.size)]; open(i, j); seen[j] = true; st.add(j) } }
        private fun open(i: Int, j: Int) { when (j - i) { 1 -> right[i] = false; -1 -> right[j] = false; else -> down[min(i, j)] = false } }
        fun joined(i: Int, j: Int): Boolean = if (j - i == 1 && j % w != 0) !right[i] else if (i - j == 1 && i % w != 0) !right[j] else if (j - i == w) !down[i] else if (i - j == w) !down[j] else false
        fun solve(): List<Int> { val from = IntArray(w * h) { -1 }; val q = ArrayDeque<Int>(); q.add(0); from[0] = 0; while (q.isNotEmpty()) { val i = q.removeFirst(); for (j in intArrayOf(i - 1, i + 1, i - w, i + w)) if (j in 0 until w * h && from[j] < 0 && joined(i, j)) { from[j] = i; q.add(j) } }; val out = ArrayList<Int>(); var i = w * h - 1; while (i != 0) { out.add(i); i = from[i] }; out.add(0); return out.reversed() }
        fun draw(c: Canvas, s: Float, p: Paint, t: Float) { p.reset(); p.isAntiAlias = true; p.color = Pal.ink; p.strokeWidth = t; p.strokeCap = Paint.Cap.ROUND
            c.drawLine(0f, 0f, w * s, 0f, p); c.drawLine(0f, 0f, 0f, h * s, p); for (i in 0 until w * h) { val x = i % w; val y = i / w; if (right[i]) c.drawLine((x + 1) * s, y * s, (x + 1) * s, (y + 1) * s, p); if (down[i]) c.drawLine(x * s, (y + 1) * s, (x + 1) * s, (y + 1) * s, p) } }
        fun route(c: Canvas, s: Float, l: List<Int>, p: Paint) { p.reset(); p.isAntiAlias = true; p.color = Color.rgb(0xFF, 0x8A, 0x1F); p.style = Paint.Style.STROKE; p.strokeWidth = s * .34f; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; val q = Path(); l.forEachIndexed { n, i -> val x = (i % w + .5f) * s; val y = (i / w + .5f) * s; if (n == 0) { q.moveTo(x, y); q.lineTo(x + .1f, y) } else q.lineTo(x, y) }; c.drawPath(q, p) }
    }
    var grid = fresh(); private set; val trail = arrayListOf(0); private var id = -1; private var on = false; private var lx = 0f; private var ly = 0f; private var tipAt = -9999L; private val pair = Random(app.host.now()).nextInt(4); private val pen = Paint(); private var pic: Bitmap? = null
    val done get() = trail.last() == grid.w * grid.h - 1
    private fun fresh() = intArrayOf(7, 12, 20, 30)[level].let { Grid(it, it * 3 / 4, Random(app.host.now())) }
    val paper: RectF get() { val h = H - 110 - 100; val w = min(W - 230 - 170, h * 4 / 3); val x = 200 + (W - 200 - 160 - w) / 2; val hh = w * grid.h / grid.w; return RectF(x, 104 + (h - hh) / 2, x + w, 104 + (h - hh) / 2 + hh) }
    val z = Zoomer(); private var before: List<Int>? = null; val cell get() = paper.width() / grid.w * z.zoom; private val ox get() = paper.left + z.x; private val oy get() = paper.top + z.y
    override fun shown() { app.say("Find the way through the maze.") }
    private fun at(x: Float, y: Float): Int { val cx = floor((x - ox) / cell).toInt(); val cy = floor((y - oy) / cell).toInt(); return if (cx in 0 until grid.w && cy in 0 until grid.h) cy * grid.w + cx else -1 }
    override fun canvasPtr(e: Ptr) {
        if (z.touch(e, paper)) { before?.let { trail.clear(); trail.addAll(it) }; before = null; id = -1; on = false; if (e.act == Act.MOVE) redraw() else refresh(); return }
        if (done) return
        if (e.act == Act.DOWN && (e.x < paper.left - 20 || e.x > paper.right + 20)) return
        if (e.act == Act.DOWN) { if (id >= 0 && e.kind == Kind.FINGER) return; if (e.kind == Kind.FINGER && !app.fingers && app.penRecent()) return; id = e.id; before = if (e.kind == Kind.FINGER) trail.toList() else null; val i = at(e.x, e.y); val n = trail.lastIndexOf(i)
            on = n >= 0 || trail.last().let { l -> hypot(ox + (l % grid.w + .5f) * cell - e.x, oy + (l / grid.w + .5f) * cell - e.y) < max(40f, cell * 1.5f) }; if (n >= 0) while (trail.size > n + 1) trail.removeAt(trail.size - 1); lx = e.x; ly = e.y; if (on) step(e.x, e.y); redraw(); return }
        if (e.id != id) return
        if (e.act == Act.MOVE && on) { val m = max(1, (hypot(e.x - lx, e.y - ly) / (cell * .3f)).toInt()); for (i in 1..m) if (!done) step(lerp(lx, e.x, i / m.toFloat()), lerp(ly, e.y, i / m.toFloat())); lx = e.x; ly = e.y; redraw() }
        if (e.act == Act.UP || e.act == Act.CANCEL) { id = -1; on = false; before = null }
        if (done) { before = null; z.reset(); on = false; id = -1; app.say("You did it!"); app.host.setFlag("done_m_$level", true); refresh() }
    }
    /** The trail only goes where there is no wall. Going back rubs it out again. */
    private fun step(x: Float, y: Float) { val i = at(x, y); val l = trail.last(); if (i < 0 || i == l) return; if (trail.size > 1 && trail[trail.size - 2] == i) trail.removeAt(trail.size - 1) else if (grid.joined(l, i)) trail.add(i) else {
        // cutting a corner: step round it if there's a way
        for (j in intArrayOf(l - 1, l + 1, l - grid.w, l + grid.w)) if (j in 0 until grid.w * grid.h && grid.joined(l, j) && grid.joined(j, i)) { if (trail.size > 1 && trail[trail.size - 2] == j) trail.removeAt(trail.size - 1) else trail.add(j); if (trail.size > 1 && trail[trail.size - 2] == i) trail.removeAt(trail.size - 1) else trail.add(i); break } } }
    private fun again() { grid = fresh(); trail.clear(); trail.add(0); pic = null; z.reset(); refresh() }
    override fun layout() {
        btns.add(plate(20f, 20f, 160f, 62f, "back", "Back") { back() })
        listOf("Small", "Medium", "Big", "Giant").forEachIndexed { i, t -> val y = 116f + i * 74; btns.add(Btn(RectF(0f, y, 186f, y + 64), draw = { c, r, d -> val s = i == level; k.box(c, RectF(-10f, r.top, if (s) 182f else if (d) 170f else 160f, r.bottom), 12f, if (s) Color.WHITE else Pal.matDark); k.text(c, t, 22f, r.centerY(), 27f, if (s) Pal.ink else Color.WHITE, s, Paint.Align.LEFT, 128f) }) { level = i; again() }) }
        if (!done) { btns.add(plate(W - 148, 116f, 128f, 76f, "eye", "Show me", hot = true) { tipAt = app.host.now(); redraw(); app.host.later(1600) { redraw() } }); btns.add(plate(W - 148, 206f, 128f, 76f, "undo", "Start again") { trail.clear(); trail.add(0); refresh() }) }
        if (z.zoom > 1.05f) whole(paper) { z.reset(); refresh() }
        btns.add(plate(paper.centerX() - 150, H - 82, 300f, 64f, "next", "New maze", hot = done) { again() })
    }
    override fun draw(c: Canvas) {
        k.mat(c, W, H); val r = paper; val o = RectF(r); o.inset(-16f, -16f); k.sheet(c, o); k.text(c, if (done) "You did it!" else "Find the way through", r.centerX(), 50f, 38f, Color.WHITE, true, maxW = r.width()); val s = cell
        c.save(); if (z.zoom > 1) c.clipRect(r.left - 4, r.top - 4, r.right + 4, r.bottom + 4); c.translate(ox, oy); if (trail.size > 1) grid.route(c, s, trail, pen)
        if (app.host.now() - tipAt < 1500 && !done) { val w = grid.solve(); val f = trail.indices.last { trail[it] in w }; val n = w.indexOf(trail[f]); pen.reset(); val l = w.subList(n, min(w.size, n + max(5, w.size / 6))); pen.isAntiAlias = true; for (i in l) { pen.color = Pal.sun; c.drawCircle((i % grid.w + .5f) * s, (i / grid.w + .5f) * s, s * .26f, pen) } }
        grid.draw(c, s, pen, max(3f, s * .09f)); val sz = s * .86f; fun st(n: String) = app.stickers.first { it.name == n }
        st(arrayOf("Rocket", "Butterfly", "Fish", "Paw")[pair]).draw(c, s / 2, s / 2, sz, pen); st(arrayOf("Star", "Flower", "Heart", "Crown")[pair]).draw(c, (grid.w - .5f) * s, (grid.h - .5f) * s, sz, pen); c.restore(); drawBtns(c)
    }
    override fun back() = app.go(Menu.puzzles(app))
}
