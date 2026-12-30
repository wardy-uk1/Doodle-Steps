import android.graphics.*
import uk.doodlesteps.*
import java.io.File
import kotlin.math.*

class TH : Host {
    var clock = 1_800_000_000_000L; class J(val at: Long, val f: () -> Unit); val q = ArrayList<J>(); var left = false; val flags = HashMap<String, Boolean>(); var photo: Bitmap? = null; var copied = 0
    override val dir = File("/tmp/data").apply { mkdirs() }
    override val font = Typeface.createFromFile("/tmp/assets/Andika-Regular.ttf"); override val bold = Typeface.createFromFile("/tmp/assets/Andika-Bold.ttf")
    override fun asset(name: String) = File("/tmp/assets/$name").readText()
    override fun invalidate() {}
    override fun later(ms: Long, f: () -> Unit) { q.add(J(clock + ms, f)) }
    override fun background(work: () -> Unit) = work()
    override fun ui(f: () -> Unit) = f()
    override fun now() = clock
    override fun getFlag(k: String, d: Boolean) = flags[k] ?: d
    override fun setFlag(k: String, v: Boolean) { flags[k] = v }
    override fun pickPhoto(done: (Bitmap?) -> Unit) = done(photo)
    val kept = HashMap<String, Bitmap>(); var full = false; var size = 0; override fun keep(id: String, png: File): Boolean { if (full) return false; copied++; val b = BitmapFactory.decodeFile(png.path)!!; size = b.width; kept[id] = Bitmap.createScaledBitmap(b, 90, 67, true); b.recycle(); return true }
    override fun leave() { left = true }
    val said = ArrayList<String>(); override var hasVoice = true; override fun say(text: String) { said.add(text) }
    override fun hush() {}; var spoken = ""; var voices = setOf("en", "fr", "es", "de", "it", "pl", "pt", "ro", "tr"); override fun speakIn(code: String) { spoken = code; hasVoice = code in voices }; var opened = 0; override fun voiceSettings(): Boolean { opened++; return opened < 2 }
    override val version = "1.2"; var offer: Update? = null; var trouble: String? = null; var installed: Update? = null
    override fun findUpdate(done: (Update?, String?) -> Unit) = done(offer, trouble)
    override fun install(u: Update, progress: (Int) -> Unit, done: (String) -> Unit) { installed = u; progress(45); Play.shot("40down"); done("Press Update when Android asks.") }
    fun run(ms: Long) { val end = clock + ms; while (true) { val j = q.filter { it.at <= end }.minByOrNull { it.at } ?: break; q.remove(j); clock = max(clock, j.at); j.f() }; clock = end }
}
object Play {
    lateinit var h: TH; lateinit var a: App; val W = 2400; val H = 1600; var fails = 0
    fun shot(n: String, w: Int = W, hh: Int = H) { val b = Bitmap.createBitmap(w, hh, Bitmap.Config.ARGB_8888); a.draw(Canvas(b)); val s = Bitmap.createScaledBitmap(b, w / 2, hh / 2, true); java.io.FileOutputStream("/tmp/$n.png").use { s.compress(Bitmap.CompressFormat.PNG, 90, it) }; println("shot $n ${a.screen.javaClass.simpleName}") }
    fun check(n: String, ok: Boolean) { println((if (ok) "PASS " else "FAIL ") + n); if (!ok) fails++ }
    val S get() = H / 800f
    fun tap(x: Float, y: Float, k: Kind = Kind.PEN) { a.ptr(Act.DOWN, 9, x * S, y * S, .5f, k); h.run(30); a.ptr(Act.UP, 9, x * S, y * S, .5f, k); h.run(30) }
    fun line(pts: List<PointF>, k: Kind = Kind.PEN, id: Int = 1, pr: (Float) -> Float = { .3f + .4f * sin(it * 3.14f) }, end: Act = Act.UP) { pts.forEachIndexed { i, p -> a.ptr(if (i == 0) Act.DOWN else Act.MOVE, id, p.x * S, p.y * S, pr(i / pts.size.toFloat()), k); h.run(4) }; a.ptr(end, id, pts.last().x * S, pts.last().y * S, 0f, k); h.run(20) }
    fun board() = a.screen as Board
    fun wave(x: Float, y: Float, l: Float) = (0..60).map { PointF(x + l * it / 60, y + 16 * sin(it / 6f)) }
    fun circle(x: Float, y: Float, r: Float, to: Int = 72) = (0..to).map { PointF(x + r * cos(it * PI.toFloat() / 36), y + r * sin(it * PI.toFloat() / 36)) }
    fun tracePts(p: Path): List<List<PointF>> { val m = PathMeasure(p, false); val out = ArrayList<List<PointF>>(); val r = board().paper; val s = r.width() / PW; val rnd = java.util.Random(3); val xy = FloatArray(2)
        do { val n = max(3, (m.length / 7).toInt()); out.add((0..n).map { m.getPosTan(m.length * it / n, xy, null); PointF(r.left + xy[0] * s + (2.2f * sin(it / 3f)) + rnd.nextFloat(), r.top + xy[1] * s + 2 * cos(it / 4f)) }) } while (m.nextContour()); return out }
    val early = ArrayList<String>()
    fun doStep(t: Trace) { val s0 = t.step; val all = t.pic.steps[s0].paths.flatMap { tracePts(it) }; all.forEachIndexed { i, l -> if (!t.canDraw || t.step != s0) early.add("${t.pic.id}/$s0 ${i}of${all.size}"); line(l) } }

    @JvmStatic fun main(v: Array<String>) {
        com.android.internal.util.WithFramework.registerNatives(); Class.forName("android.graphics.Typeface"); File("/tmp/data").deleteRecursively()
        h = TH(); a = App(h); a.size(W, H); a.screen.shown(); shot("01home")
        tap(W / S - 110, 53f); check("one tap opens grown-ups", a.screen is GrownUps); a.back()
        for (kind in listOf(Kind.FINGER, Kind.PEN)) { a.fingers = false; h.run(500); tap(130f, 60f, kind); check("$kind tap switches to finger", a.fingers && h.flags["fingers"] == true); if (kind == Kind.FINGER) shot("01b"); a.go(Editor.blank(a)); h.run(1000)
            line(wave(400f, 300f, 300f), Kind.FINGER); check("finger draws", !(a.screen as Editor).doc.isBlank()); a.go(Home(a)); tap(130f, 60f, kind); check("$kind tap switches back to pen", !a.fingers && h.flags["fingers"] == false); h.run(3500); a.go(Editor.blank(a)); h.run(1000); line(wave(400f, 300f, 300f), Kind.FINGER); check("finger no longer draws", (a.screen as Editor).doc.isBlank()); line(wave(400f, 300f, 300f)); check("pen draws", !(a.screen as Editor).doc.isBlank()); a.go(Home(a)) }
        a.shelf.savePhoto(a.pics[0]); a.go(GrownUps(a)); tap(830f, 358f); check("remove asks first", a.shelf.photos().size == 1); shot("23b"); tap(830f, 358f); check("then removes", a.shelf.photos().isEmpty())
        File("/tmp/data").deleteRecursively(); a.go(Home(a)); h.run(4000)
        fun backTap() { val b = a.screen; if (b is Trace) tap(W / S - 118, 50f) else if (b is Editor) tap(W / S - 126, 50f) else tap(80f, 50f) }
        a.go(Picker(a)); backTap(); check("back: picker to home", a.screen is Home); a.go(GrownUps(a)); backTap(); check("back: grown-ups to home", a.screen is Home); a.go(Gallery(a)); backTap(); check("back: gallery to home", a.screen is Home)
        a.go(Trace(a, a.pics.first { it.id == "s_circle" })); backTap(); check("back: trace to picker", a.screen is Picker); a.go(Editor.blank(a)); h.run(1000); line(wave(400f, 300f, 300f)); backTap(); check("back: free draw to home, saved", a.screen is Home && a.shelf.list().size == 1)
        a.go(Gallery(a)); tap(180f, 200f); check("opened from gallery", a.screen is Editor); backTap(); check("back: drawing to gallery", a.screen is Gallery)
        Trace(a, a.pics.first { it.id == "s_circle" }).let { t -> a.go(t); h.run(1000); doStep(t); h.run(700); tap(board().paper.centerX() - 112, 750f); check("colouring", a.screen is Editor); backTap(); check("back: colouring to picker, saved", a.screen is Picker && a.shelf.list().size == 2) }
        a.go(Trace(a, a.pics.first { it.id == "cat" })); tap(W / S - 50, 50f); check("home button still works", a.screen is Home); File("/tmp/data").deleteRecursively(); a.go(Home(a)); h.run(1000)
        fun rel(tag: String, name: String = "DoodleSteps.apk", host: String = "https://github.com/wardy-uk1/Doodle-Steps/releases/download/", pre: Boolean = false) = """{"tag_name":"$tag","draft":false,"prerelease":$pre,"assets":[{"name":"notes.txt","browser_download_url":"${host}x/notes.txt","size":3},{"name":"$name","browser_download_url":"$host$tag/$name","size":99,"digest":"sha256:ab12"}]}"""
        check("newer release found", Updates.read(rel("v1.10"), "1.9")?.let { it.version == "1.10" && it.sha256 == "ab12" && it.size == 99L } == true); check("same, older, test and foreign ignored", listOf(rel("v1.2"), rel("v1.1.9"), rel("v2.0", pre = true), rel("v2.0", name = "other.apk"), rel("v2.0", host = "https://evil.example/")).all { Updates.read(it, "1.2") == null })
        File("/tmp/assets/real.json").takeIf { it.exists() }?.readText()?.let { j -> check("reads GitHub's real answer", Updates.read(j, "1.1")?.let { it.version == "1.2" && it.size > 1000000 && it.sha256?.length == 64 } == true && Updates.read(j, "1.2") == null) }
        a.go(GrownUps(a)); tap(830f, 574f); check("no update", a.update == null); shot("41none"); h.trouble = "No internet. Check the wifi and try again."; tap(830f, 574f); h.trouble = null; h.offer = Update("1.3", "u", 9, null); a.lookForUpdate(); shot("42ready"); a.go(Home(a)); shot("43dot"); a.go(GrownUps(a)); tap(830f, 574f); check("update installs", h.installed?.version == "1.3"); a.update = null; h.offer = null; a.go(Home(a))
        // --- voice and levels
        a.go(Trace(a, a.pics.first { it.id == "cat" })); check("says name and step", h.said.last() == "Cat. A big round head"); var v0 = a.screen as Trace; h.run(500); doStep(v0); h.run(700); check("says next step", h.said.last() == "Two pointy ears"); shot("60")
        val sn = h.said.size; tap(W / S - 80, 244f); check("voice off", !a.voice && h.flags["voice"] == false); doStep(v0); h.run(700); check("quiet when off", h.said.size == sn); tap(W / S - 80, 244f); check("voice on again speaks", a.voice && h.said.size == sn + 1)
        tap(60f, 100f); check("dots mode keeps the step", v0.help == 1 && v0.step == 2); shot("61"); while (!v0.done) { doStep(v0); h.run(700) }; check("dots can be finished", h.flags["done_cat_1"] == true); shot("62")
        a.go(Trace(a, a.pics.first { it.id == "cat" }, help = 1)); shot("63"); v0 = a.screen as Trace; val hl = tracePts(v0.pic.steps[0].paths[0])[0]; line(hl.take(hl.size / 2)); h.run(700); check("half a circle is not enough", v0.step == 0); a.pause(); val sv = a.shelf.list().first { it.unfinished }; a.shelf.open(sv) { s -> check("level is saved", (s as Trace).help == 1) }
        a.go(Trace(a, a.pics.first { it.id == "house" }, help = 2)); v0 = a.screen as Trace; check("memory starts with a look", v0.peeking && h.said.last() == "Have a good look."); shot("64"); val u0 = v0.doc.undoDepth; h.run(500); line(wave(500f, 400f, 100f)); check("no drawing while peeking", v0.doc.undoDepth == u0); h.run(5000); check("then says the step", !v0.peeking && h.said.last() == "A big square"); shot("65")
        for (z in 0 until v0.pic.steps.size) { check("still step $z", v0.step == z); doStep(v0); h.run(500); if (z == 1) { tap(W / S - 80, 410f); check("peek", v0.peeking); h.run(3000) }; tap(W / S - 80, 526f); h.run(100) }; check("memory finished", v0.done && h.said.last() == "You drew a house from memory!" && h.flags["done_house_2"] == true); shot("66")
        a.go(Home(a)); a.shelf.list().forEach { a.shelf.delete(it) }; h.run(5000)
        // --- ticks, favourites, fun brushes
        h.flags.keys.removeAll { it.startsWith("done_") }; Picker.group = "Favourites"; a.go(Picker(a)); shot("70"); Picker.group = "Animals"; a.go(Picker(a))
        fun cell(i: Int) = PointF(290f + (i % 4) * ((W / S - 320 - 60) / 4 + 20), 20f + (i / 4) * ((W / S - 320 - 60) / 4 * .75f + 88))
        val cwT = (W / S - 380) / 4
        cell(1).let { tap(it.x + cwT - 25, it.y + 25) }; cell(5).let { tap(it.x + cwT - 25, it.y + 25) }; check("hearts work and do not open the picture", a.screen is Picker && a.isFav(a.pics[1].id) && a.isFav(a.pics[5].id) && h.flags["fav_dog"] == true)
        for ((i, l) in listOf(0 to 0, 2 to 0, 2 to 1, 3 to 0, 3 to 1, 3 to 2)) h.flags["done_${a.pics[i].id}_$l"] = true; shot("71"); Picker.group = "Favourites"; a.go(Picker(a)); shot("72"); cell(0).let { tap(it.x + cwT - 25, it.y + 25) }; check("unheart", !a.isFav("dog")); cell(0).let { tap(it.x + 80, it.y + 90) }; check("opens from favourites", (a.screen as Trace).pic.id == a.pics[5].id); tap(board().paper.right - 28, 40f); check("heart on drawing screen", !a.isFav(a.pics[5].id)); Picker.group = "Animals"
        a.go(Editor.blank(a)); val fb = a.screen as Editor; h.run(1000); val bx = fb.paper.left; val by = fb.paper.top
        fb.tool = Tool.RAINBOW; fb.size = 1; line(wave(bx + 30, by + 60, 800f)); fb.size = 2; line(wave(bx + 30, by + 130, 800f)); fb.tool = Tool.GLITTER; fb.size = 1; fb.color = Pal.simple[9]; line(wave(bx + 30, by + 210, 800f)); fb.size = 2; fb.color = Pal.simple[7]; line(wave(bx + 30, by + 290, 800f))
        tap(W / S - 90, H / S - 111); check("mirror on", fb.mirror); fb.size = 1; fb.tool = Tool.FELT; fb.color = Pal.simple[1]; val m0 = fb.doc.undoDepth; line(circle(bx + 250, by + 480, 90f)); fb.tool = Tool.RAINBOW; line(circle(bx + 250, by + 480, 50f)); fb.tool = Tool.STICKER; tap(bx + 60, by + 560)
        val fl = fb.doc.flatten(900, 675); var same = 0; var ink = 0; for (yy in 380 until 670 step 3) for (xx in 0 until 450 step 3) { val p1 = fl.getPixel(xx, yy); val p2 = fl.getPixel(899 - xx, yy); if (p1 != -1) ink++; if ((p1 != -1) == (p2 != -1)) same++ }; check("mirror is symmetrical", ink > 300 && same > 97 * 150 * .985); check("one undo per mirrored stroke", fb.doc.undoDepth == m0 + 3)
        shot("73"); val pre = fb.doc.flatten(450, 337); fb.doc.undo(); fb.doc.undo(); fb.doc.undo(); fb.doc.redo(); fb.doc.redo(); fb.doc.redo(); check("undo and redo with mirror", fb.doc.flatten(450, 337).sameAs(pre)); fb.mirror = false; a.artist = true; fb.refresh(); shot("74"); a.artist = false; a.go(Home(a)); a.shelf.list().forEach { a.shelf.delete(it) }; h.flags.keys.removeAll { it.startsWith("done_") }; h.run(3000)
        // --- automatic copies
        h.kept.clear(); h.copied = 0; a.go(Editor.blank(a)); val ke = a.screen as Editor; h.run(1000); line(wave(400f, 300f, 300f)); val kid = { a.shelf.list().first().id }; a.go(Home(a)); val k1 = kid(); check("a drawing is copied when they leave it", h.copied == 1 && k1 in h.kept && h.size == DW); val was = h.kept[k1]!!
        a.shelf.open(a.shelf.list().first()) { s -> a.go(s!!) }; h.run(1000); line(wave(400f, 400f, 300f)); a.go(Home(a)); check("same drawing keeps one copy, updated", h.kept.size == 1 && h.copied == 2 && !h.kept[k1]!!.sameAs(was))
        a.go(Trace(a, a.pics.first { it.id == "cat" })); h.run(500); doStep(a.screen as Trace); h.run(700); a.go(Home(a)); check("unfinished tracing is not copied", h.copied == 2); h.run(1000)
        h.full = true; a.go(Editor.blank(a)); h.run(1000); line(wave(400f, 300f, 300f)); a.go(Home(a)); check("tablet full is noticed", a.shelf.copyFailed && a.shelf.list().size == 3); a.go(GrownUps(a)); shot("80"); h.full = false; a.shelf.catchUp(); check("tried again later", h.kept.size == 2 && !a.shelf.copyFailed); a.shelf.catchUp(); check("nothing copied twice", h.copied == 3)
        tap(600f, 250f); check("switch off", !a.keepCopies && h.flags["copies"] == false); shot("81"); a.go(Editor.blank(a)); h.run(1000); line(wave(400f, 300f, 300f)); a.go(Home(a)); check("off means no copy", h.copied == 3); a.go(GrownUps(a)); tap(600f, 250f); check("switching on catches up", h.copied == 4 && a.keepCopies); shot("82")
        val gone = a.shelf.list().first { !it.unfinished }.id; a.shelf.delete(a.shelf.list().first { it.id == gone }); check("throwing away keeps the Photos copy", gone in h.kept); a.go(Home(a)); a.shelf.list().forEach { a.shelf.delete(it) }; h.run(3000)
        // --- languages
        a.go(Home(a)); tap(W / S - 290, 53f); shot("90"); tap(W / S / 2, 350f); check("tap picks French... or its neighbour", Lang.code != "en"); println("picked ${Lang.code} ${h.said.last()}")
        val used = HashSet<String>(); val miss = java.util.TreeSet<String>(); val squash = java.util.TreeMap<String, Float>(); val pic0 = setOf("cat", "elephant", "octagon", "astronaut")
        for ((code, name) in Lang.all.drop(1)) {
            a.setLang(code); check("$code remembered", App(h).let { Lang.code == code } && h.spoken == code); a.setLang(code)
            Lang.missing = { s -> if (s.length > 1 && s !in listOf("Doodle Steps", "English") && !s.matches(Regex("[0-9% ]+|.* 1\\.2")) ) miss.add("$code: $s") }
            a.kit.tight = { s, f -> if (f < .8f) squash["$code: $s"] = min(f, squash["$code: $s"] ?: 1f) }
            a.go(Home(a)); shot("91$code"); a.go(GrownUps(a)); shot("92$code")
            for (g in listOf("Favourites", "Letters", "Words", "Fairies and Magic")) { Picker.group = g; Picker.thumbs.clear(); a.go(Picker(a)); shot("93$code${g[0]}") }
            check("$code has its own words", a.pics.filter { it.group == "Words" }.let { it.size == 16 && it.all { p -> p.langs == code } }); println("$code letters: " + a.pics.filter { it.group == "Letters" }.joinToString(" ") { it.name })
            for (p in a.pics) { Lang.t(p.name).let { if (p.group !in listOf("Letters", "Words", "Numbers") && p.name.length < 2) println(it) }; for (s in p.steps) Lang.step(p, s) }
            miss.removeAll { m -> a.pics.any { (it.group == "Letters" || it.group == "Words" || it.group == "Numbers") && m == "$code: ${it.name}" } }
            Trace(a, a.pics.first { it.id == "cat" }).let { t -> a.go(t); h.run(500); if (code == "fr") check("speaks French", h.said.last() == "Chat. Une grosse tête ronde"); shot("94$code"); while (!t.done) { doStep(t); h.run(600) }; shot("95$code"); println("$code: " + h.said.last()) }
            Trace(a, a.pics.first { it.id == "cat" }, help = 2).let { t -> a.go(t); h.run(300); shot("96$code") }; a.go(Editor.blank(a)); shot("97$code"); tap(W / S - 60, 210f); shot("98$code"); a.go(Gallery(a)); shot("99$code"); tap(W / S - 100, 50f); tap(180f, 200f); shot("9a$code"); a.go(Home(a)); a.shelf.list().forEach { a.shelf.delete(it) }
            val stuck = a.pics.filter { it.langs.isNotEmpty() && !it.langs.startsWith("-") && used.add(it.id) }.filter { q -> var bad = false; for (hl in 0..1) { val s = Trace(a, q, help = hl); a.go(s); var g = 0; while (!s.done && g++ < 12) { doStep(s); h.run(600) }; if (!s.done) { println("stuck ${q.id} help $hl step ${s.step}"); bad = true } }; a.go(Home(a)); a.shelf.list().forEach { a.shelf.delete(it) }; bad }; check("$code letters and words can all be finished", stuck.isEmpty())
        }
        Lang.missing = null; a.kit.tight = null; println("SQUASHED " + squash.entries.sortedBy { it.value }.joinToString(" | ") { "${it.key} ${"%.2f".format(it.value)}" }); check("nothing left in English: $miss", miss.isEmpty())
        h.voices = setOf("en"); a.setLang("en"); a.go(Home(a)); val sq = h.said.size; tap(W / S - 290, 53f); tap(W / S / 2 - 260, 400f); shot("9b"); check("says so when there is no voice", !h.hasVoice && h.said.size == sq && Lang.code != "en"); a.go(GrownUps(a)); shot("9c"); tap(830f, 466f); check("opens voice settings", h.opened == 1); tap(830f, 466f); shot("9d"); h.voices = setOf("en", "fr"); a.setLang("en"); a.go(Home(a)); check("back to English", a.pics.size > 450 && Lang.t("Cat") == "Cat"); h.flags.keys.removeAll { it.startsWith("done_") }; Picker.group = "Animals"; Picker.thumbs.clear(); h.run(4000)
        // --- two fingers, everywhere
        run { a.setLang("en"); a.shelf.list().forEach { a.shelf.delete(it) }; a.go(Home(a)); h.run(4000)
            fun two(x0: Float, y0: Float, g0: Float, x1: Float, y1: Float, g1: Float) { a.ptr(Act.DOWN, 1, (x0 - g0) * S, y0 * S, .5f, Kind.FINGER); h.run(20); a.ptr(Act.DOWN, 2, (x0 + g0) * S, y0 * S, .5f, Kind.FINGER)
                for (i in 1..20) { val t = i / 20f; val x = lerp(x0, x1, t); val y = lerp(y0, y1, t); val g = lerp(g0, g1, t); a.ptr(Act.MOVE, 1, (x - g) * S, y * S, .5f, Kind.FINGER); a.ptr(Act.MOVE, 2, (x + g) * S, y * S, .5f, Kind.FINGER); h.run(8) }
                a.ptr(Act.UP, 1, (x1 - g1) * S, y1 * S, 0f, Kind.FINGER); h.run(10); a.ptr(Act.UP, 2, (x1 + g1) * S, y1 * S, 0f, Kind.FINGER); h.run(10) }
            val it0 = a.puzzles.numbers.first { it.id == "castle" }
            val make = listOf<Pair<String, () -> Screen>>("trace" to { Trace(a, a.pics.first { it.id == "cat" }) }, "free" to { Editor.blank(a) }, "detailed" to { Editor.page(a, a.pics.first { it.page }) }, "numbers" to { Numbers(a, it0) }, "dots" to { Dots(a, a.puzzles.dots[20]) }, "half" to { Copy(a, a.puzzles.half[3], Chooser.Kind.HALF) }, "copy" to { Copy(a, a.puzzles.copy[3], Chooser.Kind.COPY) })
            for (fg in listOf(false, true)) for (near in listOf(false, true)) for ((n, mk) in make) { a.fingers = fg; a.go(mk()); h.run(2000); val b = board(); val m = b.paper; val u = b.doc.undoDepth; if (near) a.penNear()
                two(m.centerX(), m.centerY(), 60f, m.centerX(), m.centerY(), 170f); val z1 = b.zoom; val p1 = PointF(b.panX, b.panY); if (near) a.penNear(); two(m.centerX(), m.centerY(), 90f, m.centerX() + 80, m.centerY() + 60, 90f)
                val clean = b.doc.undoDepth == u && (b !is Numbers || b.got.count { it } == b.pic.shapes.count { it.num == 0 }) && (b !is Dots || b.n == 0); val ok = z1 > 2f && b.panX - p1.x in 35f..90f && b.panY - p1.y in 25f..70f && abs(b.zoom - z1) < .1f && clean; check("$n zooms and moves, finger mode $fg, pen close $near", ok); if (!ok) println("z $z1 -> ${b.zoom} pan ${p1.x},${p1.y} -> ${b.panX},${b.panY} clean $clean")
                if (n == "numbers" && !fg && !near) shot("q_num"); tap(m.left + 40, m.bottom - 40); check("$n whole picture button", b.zoom == 1f && b.doc.undoDepth == u); h.run(500) }
            // finger mode still draws, fills and joins
            a.fingers = true; h.run(1000); Editor.blank(a).let { e -> a.go(e); line(wave(500f, 300f, 200f), Kind.FINGER); check("finger still draws", !e.doc.isBlank()); e.tool = Tool.FILL; val d = e.doc.undoDepth; tap(600f, 500f, Kind.FINGER); check("finger still fills", e.doc.undoDepth == d + 1) }
            Numbers(a, it0).let { n -> a.go(n); val i = n.pic.shapes.indices.first { n.pic.shapes[it].num == 1 }; val s = n.pic.shapes[i]; val r = n.paper; tap(r.left + s.x * r.width() / PW, r.top + s.y * r.height() / PH, Kind.FINGER); check("finger still colours by number", n.got[i])
                a.go(n); two(r.centerX(), r.centerY(), 60f, r.centerX(), r.centerY(), 150f); val j = n.pic.shapes.indices.first { k -> !n.got[k] && n.pic.shapes[k].let { it.num > 0 && (it.x - 400) * n.zoom in -350f..350f && (it.y - 300) * n.zoom in -250f..250f } }; n.chosen = n.pic.shapes[j].num; val q = r.width() / PW * n.zoom; val t = n.pic.shapes[j]; tap(r.left + n.panX + t.x * q, r.top + n.panY + t.y * q); check("colours the right shape when zoomed", n.got[j]) }
            a.fingers = false; h.run(4000)
            Spot(a, a.puzzles.spot[1]).let { p -> a.go(p); val r = p.side(1); val c = p.changes[0]; val s = r.width() / PW; two(r.left + c.x * s, r.top + c.y * s, 20f, r.left + c.x * s, r.top + c.y * s, 60f); check("spot zooms, nothing pressed", p.z.zoom > 2f && p.changes.none { it.found }); shot("q_spot"); val o = p.z.x; two(r.centerX(), r.centerY(), 50f, r.centerX() + 30, r.centerY(), 50f); val at1 = p.z.x; two(r.centerX(), r.centerY(), 50f, r.centerX() - 40, r.centerY(), 50f); check("spot moves", p.z.x != o || p.z.x != at1)
                for (j in 0..1) { val c1 = p.changes[j]; val r1 = p.side(j); val x = r1.left + p.z.x + c1.x * s * p.z.zoom; val y = r1.top + p.z.y + c1.y * s * p.z.zoom; if (r1.contains(x, y)) { tap(x, y, if (j == 0) Kind.FINGER else Kind.PEN); check("spot found when zoomed $j", c1.found) } }; tap(p.side(0).left + 38, p.side(0).bottom - 38); check("spot whole", p.z.zoom == 1f) }
            Maze(a).let { m -> a.go(m); tap(80f, 116f + 3 * 74 + 30); h.run(4000); val r = m.paper; two(r.left + 30, r.top + 12, 25f, r.left + 30, r.top + 12, 75f); check("maze zooms, no trail", m.z.zoom > 2f && m.trail.size == 1); shot("q_maze"); val w = m.grid.solve(); fun pt(i: Int) = PointF(r.left + m.z.x + (i % m.grid.w + .5f) * m.cell, r.top + m.z.y + (i / m.grid.w + .5f) * m.cell)
                line(w.take(4).map { pt(it) }); check("maze trail when zoomed", m.trail == w.take(4)); two(r.centerX(), r.centerY(), 60f, r.centerX() - 90, r.centerY(), 60f); check("maze moves, trail kept", m.z.x < -50 && m.trail == w.take(4)); tap(r.left + 38, r.bottom - 38); check("maze whole", m.z.zoom == 1f); line(w.drop(3).map { pt(it) }); check("maze finished", m.done) }
            h.flags.remove("tip_zoom"); a.go(Editor.blank(a)); shot("q_tip"); a.go(Home(a)); a.shelf.list().forEach { a.shelf.delete(it) }; h.flags.keys.removeAll { it.startsWith("done_") }; h.run(4000) }
        // --- puzzles
        run { a.setLang("en"); a.shelf.list().forEach { a.shelf.delete(it) }; a.go(Home(a)); shot("p0")
            tap(420f, 400f); check("colour menu", a.screen is Menu); shot("p1"); tap(350f, 450f); check("numbers list", a.screen is Chooser); shot("p2"); a.back(); check("back to colour menu", a.screen is Menu); a.go(Menu.puzzles(a)); shot("p3")
            for (kd in Chooser.Kind.values()) if (kd != Chooser.Kind.MAZE) { a.go(Chooser(a, kd)); shot("pc_${kd.name}") }
            fun at(x: Float, y: Float) = board().let { b -> val r = b.paper; val s = r.width() / PW * b.zoom; PointF(r.left + b.panX + x * s, r.top + b.panY + y * s) }
            fun pot(n: Numbers, i: Int) { val m = n.pic.pal.size; val st = min(92f, n.paper.width() / m); tap(n.paper.centerX() - st * m / 2 + st * (i - .5f), H / S - 48) }
            fun solve(n: Numbers, stop: Int = 99999): Int { var c = 0; for (i in 1..n.pic.pal.size) { if (n.done) break; for ((j, s) in n.pic.shapes.withIndex()) if (s.num == i && !n.got[j] && c < stop) { if (n.chosen != i) pot(n, i); at(s.x, s.y).let { tap(it.x, it.y) }; c++ } }; return c }
            for (lr in listOf(false, true)) { a.learning = lr
                for (id in listOf("parrot", "castle", "fireengine", "lotus")) { val it0 = a.puzzles.numbers.first { it.id == id }; val n = Numbers(a, it0); a.go(n); shot("pn_$id$lr"); val w = n.pic.shapes.indices.first { n.pic.shapes[it].num == 2 }; val s = n.pic.shapes[w]; n.chosen = 1; at(s.x, s.y).let { tap(it.x, it.y) }; check("$id wrong does not fill", !n.got[w]); shot("pw_$id$lr"); println("said ${h.said.last()}"); h.run(3000)
                    solve(n, 9); shot("pm_$id$lr"); if (id == "castle") { a.back(); val sv = a.shelf.list(); check("half done number picture kept", sv.size == 1 && sv[0].unfinished); a.shelf.open(sv[0]) { q -> a.go(q!!) }; val m = a.screen as Numbers; check("carries on where it was", m.got.count { it } == n.got.count { it }); solve(m); check("$id finished", m.done); shot("pd_$id"); tap(m.paper.centerX() - 130, H / S - 50); check("then into the editor", a.screen is Editor); a.back() } else if (!lr || id == "parrot") { val t0 = System.currentTimeMillis(); solve(n); println("solve ${System.currentTimeMillis() - t0} ms"); check("$id finished", n.done); shot("pd_$id") }; a.go(Home(a)); a.shelf.list().forEach { a.shelf.delete(it) } } }
            for (lr in listOf(false, true)) { a.learning = lr; val ds = a.puzzles.dots; for (p in listOf(ds[1], ds[3], ds[15], ds[20], ds[30], ds[33])) { val d = Dots(a, p); a.go(d); println("${p.id} by ${d.by} said ${h.said.last()}"); shot("po_${p.id}$lr") } }
            a.learning = false
            for (kd in listOf(Chooser.Kind.HALF, Chooser.Kind.COPY)) for (i in listOf(0, 8, 14, 25)) { val it0 = (if (kd == Chooser.Kind.HALF) a.puzzles.half else a.puzzles.copy)[i]; val q = Copy(a, it0, kd); a.go(q); shot("ph_${kd.name}$i"); tap(W / S - 80, H / S / 2 + 10); shot("ph_${kd.name}${i}peek") }
            for (i in listOf(1, 13, 20, 27)) { a.go(Spot(a, a.puzzles.spot[i])); shot("ps_$i") }
            a.go(Maze(a)); shot("pz0"); for (i in 1..3) { tap(80f, 116f + i * 74 + 30); shot("pz$i") }; tap(80f, 146f)
            // everything can be finished
            fun fresh() { a.go(Home(a)); a.shelf.list().forEach { a.shelf.delete(it) } }
            for (lr in listOf(true, false)) { a.learning = lr
                val nb = a.puzzles.numbers.filter { i -> val n = Numbers(a, i); a.go(n); solve(n); val ok = n.done && (!lr || n.sums.values.toSet().size == n.pic.pal.size); if (!ok) println("num stuck ${i.id} left ${n.got.count { !it }}"); fresh(); !ok }; check("40 number pictures can be finished, learning $lr", a.puzzles.numbers.size == 40 && nb.isEmpty())
                val db = a.puzzles.dots.filter { p -> val d = Dots(a, p); a.go(d); for (c in p.pts.chunked(9)) line(c.zipWithNext().flatMap { (u, w) -> (0..5).map { at(u.x + (w.x - u.x) * it / 5, u.y + (w.y - u.y) * it / 5) } } + at(c.last().x, c.last().y)); if (!d.done) println("dots stuck ${p.id} ${d.n}"); val ok = d.done; if (p.id == "dragon") { h.run(1500); shot("po_done") }; fresh(); !ok }; check("40 dot to dots can be finished, learning $lr", a.puzzles.dots.size == 40 && db.isEmpty()) }
            for (v1 in 2..12) for (lv in 1..3) { val sm = Puzzles.Sums("x$v1", lv, 11, true); for (j in 1..11) repeat(4) { val t = sm.ask(j); val m = Regex("(\\d+)([+−×])(\\d+)").matchEntire(t)!!.groupValues; val r = m[1].toInt().let { l -> val q = m[3].toInt(); if (m[2] == "+") l + q else if (m[2] == "−") l - q else l * q }; if (r != sm.values[j - 1]) check("sum $t is ${sm.values[j - 1]}", false) } }; check("sums are right", true)
            Dots(a, a.puzzles.dots[20]).let { d -> a.go(d); at(d.pic.pts[5].x, d.pic.pts[5].y).let { tap(it.x, it.y) }; check("wrong dot does nothing", d.n == 0 && h.said.last() == "Now find 1."); line(d.pic.pts.take(7).map { at(it.x, it.y) }); check("seven dots", d.n == 7); shot("po_mid"); tap(W / S - 80, 244f); check("dot undo", d.n == 6); d.back(); val l = a.shelf.list(); a.shelf.open(l[0]) { q -> a.go(q!!) }; check("dots carry on", l[0].unfinished && (a.screen as Dots).n == 6); a.go(Home(a)); shot("p0b"); tap(330f, 660f); check("opens from the strip", a.screen is Dots); fresh() }
            for (kd in listOf(Chooser.Kind.HALF, Chooser.Kind.COPY)) { val l = if (kd == Chooser.Kind.HALF) a.puzzles.half else a.puzzles.copy
                val low = l.filter { i -> val q = Copy(a, i, kd); a.go(q); for (s in a.allPics.first { it.id == i.id }.steps) for (p0 in s.paths) { val p1 = Path(p0); if (kd == Chooser.Kind.HALF) p1.transform(Matrix().apply { setScale(-1f, 1f, 400f, 0f) }) else p1.transform(Matrix(q.fit!!.left).apply { postTranslate(400f, 0f) }); for (t in tracePts(p1)) line(t) }; tap(W / S - 80, H / S / 2 + 128); val z = q.stars; if (i == l[7]) shot("ph_done${kd.name}"); if (z != 3) println("${kd.name} ${i.id} stars $z"); fresh(); z != 3 }; check("30 $kd, a good copy gets three stars", l.size == 30 && low.isEmpty())
                Copy(a, l[3], kd).let { q -> a.go(q); tap(W / S - 80, H / S / 2 + 128); check("needs a drawing first", !q.done); line(wave(q.paper.centerX() + 60, 200f, 200f)); tap(W / S - 80, H / S / 2 + 128); check("a squiggle gets one star", q.stars == 1); tap(q.paper.centerX() - 130, H / S - 50); check("colour it in after", a.screen is Editor); fresh() } }
            val sb = a.puzzles.spot.filter { i -> h.run(77); val q = Spot(a, i); a.go(q); val want = intArrayOf(5, 6, 8)[i.level - 1]; val n = q.changes.size; q.changes.toList().forEachIndexed { j, c -> val r = q.side(j % 2); val s = r.width() / PW; tap(r.left + c.x * s, r.top + c.y * s) }; val ok = q.done && n == want; if (!ok) println("spot ${i.id} $n of $want"); if (i.id == "castle") shot("ps_done"); fresh(); !ok }; check("30 spot the differences", a.puzzles.spot.size == 30 && sb.isEmpty())
            for (lv in 0..3) { val m = Maze(a); a.go(m); tap(80f, 116f + lv * 74 + 30); val w = m.grid.solve(); fun pt(i: Int) = PointF(m.paper.left + (i % m.grid.w + .5f) * m.cell, m.paper.top + (i / m.grid.w + .5f) * m.cell)
                line(listOf(pt(0), pt(m.grid.w * m.grid.h - 1))); check("no jumping walls $lv", !m.done); tap(W / S - 80, 244f); line(w.take(w.size / 2).map { pt(it) }); shot("pz_half$lv"); line(w.drop(w.size / 2 - 1).map { pt(it) }); check("maze $lv done", m.done); if (lv == 1) shot("pz_done") }
            a.go(Maze(a)); tap(80f, 146f); h.run(4000); a.fingers = false; val mz = a.screen as Maze; fun pq(i: Int) = PointF(mz.paper.left + (i % mz.grid.w + .5f) * mz.cell, mz.paper.top + (i / mz.grid.w + .5f) * mz.cell)
            line(mz.grid.solve().map { pq(it) }, Kind.FINGER); check("maze works with a finger", mz.done)
            a.go(GrownUps(a)); tap(830f, 682f); check("learning switch", a.learning && h.flags["learning"] == true); shot("pg"); tap(830f, 682f); check("off again", !a.learning)
            for (kd in listOf(Chooser.Kind.NUMBERS, Chooser.Kind.PAGES, Chooser.Kind.DOTS, Chooser.Kind.HALF, Chooser.Kind.COPY, Chooser.Kind.SPOT)) { val ch = Chooser(a, kd); a.go(ch); shot("pc_${kd.name}"); shot("pc_${kd.name}"); tap(120f, 200f); check("$kd opens", a.screen !is Chooser); a.screen.back(); check("$kd goes back to its list", (a.screen as? Chooser)?.kind == kd) }
            // the other languages
            val miss = java.util.TreeSet<String>(); val sq = java.util.TreeMap<String, Float>()
            for ((code, _) in Lang.all.drop(1)) { a.setLang(code); Lang.missing = { s -> if (s.length > 1 && s != "Doodle Steps" && !s.endsWith(" 1.2")) miss.add("$code: $s") }; a.kit.tight = { s, f -> if (f < .75f) sq["$code: $s"] = f }
                for (lr in listOf(true, false)) { a.learning = lr; a.go(Home(a)); shot("pl0$code"); a.go(GrownUps(a)); shot("pl1$code"); a.go(Menu.colour(a)); shot("pl2$code"); a.go(Menu.puzzles(a)); shot("pl3$code")
                    for (kd in Chooser.Kind.values()) if (kd != Chooser.Kind.MAZE) a.go(Chooser(a, kd).also { it.draw(Canvas(Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888))) })
                    val n = Numbers(a, a.puzzles.numbers[0]); a.go(n); shot("pl4$code"); val w = n.pic.shapes.indices.first { n.pic.shapes[it].num == 2 }; n.pic.shapes[w].let { s -> at(s.x, s.y).let { tap(it.x, it.y) } }; h.run(3000); solve(n); shot("pl5$code")
                    val d = Dots(a, a.puzzles.dots[2]); a.go(d); shot("pl6$code"); d.n = 3; d.shown(); for (kd in listOf(Chooser.Kind.HALF, Chooser.Kind.COPY)) { a.go(Copy(a, a.puzzles.half[1], kd)); shot("pl7$code") }
                    val q = Spot(a, a.puzzles.spot[2]); a.go(q); shot("pl8$code"); q.changes.forEach { it.found = true }; q.refresh(); shot("pl9$code"); a.say("You found them all!"); a.go(Maze(a)); shot("pla$code"); a.say("You did it!") } }
            Lang.missing = null; a.kit.tight = null; println("TIGHT " + sq.entries.joinToString(" | ") { "${it.key} ${"%.2f".format(it.value)}" }); check("puzzles translated: $miss", miss.isEmpty()); a.setLang("en"); fresh(); a.learning = false; h.flags.keys.removeAll { it.startsWith("done_") }; Picker.group = "Animals" }
        println("fails $fails"); if (v.isNotEmpty()) return
        // --- detailed pages open ready to colour
        run { a.setLang("en"); a.shelf.list().forEach { a.shelf.delete(it) }; Picker.group = "Detailed Colouring"; Picker.thumbs.clear(); a.go(Picker(a)); shot("e0"); shot("e0"); val ps = a.pics.filter { it.page }; check("36 detailed pages", ps.size == 36 && ps.all { it.group == "Detailed Colouring" })
            val v = Picker(a).view; tap(v.left + 90, v.top + 90); check("opens ready to colour", a.screen is Editor && (a.screen as Editor).tool == Tool.FILL && board().doc.active == 0); shot("e1"); h.run(4000)
            fun back() = tap(W / S - 126, 50f)
            back(); check("just looking keeps nothing", a.screen is Picker && a.shelf.list().isEmpty())
            val bad = ps.filter { q -> val e = Editor.page(a, q); a.go(e); h.run(4000); val rnd = java.util.Random(q.id.hashCode().toLong()); val r = e.paper; var ok = 0
                val before = e.doc.layers[1].bmp.copy(Bitmap.Config.ARGB_8888, false); val t0 = System.currentTimeMillis()
                repeat(if (q.id in listOf("z_grand", "z_owl", "z_street")) 60 else 12) { i -> e.color = Pal.simple[2 + i % (Pal.simple.size - 2)]; val n = e.doc.undoDepth; val x = r.left + 12 + rnd.nextFloat() * (r.width() - 24); val y = r.top + 12 + rnd.nextFloat() * (r.height() - 24); tap(x, y); if (e.doc.undoDepth > n || n >= 60 || e.doc.undoDepth >= 29) ok++ }
                val t = System.currentTimeMillis() - t0; if (q.id in listOf("z_grand", "z_owl", "z_street", "z_quilt", "z_garden")) shot("e_" + q.id)
                val same = before.sameAs(e.doc.layers[1].bmp); println("${q.id} fills $ok in $t ms, lines untouched $same"); a.go(Picker(a)); a.shelf.list().forEach { a.shelf.delete(it) }; !same || ok < 8 }
            check("every detailed page fills and its lines stay", bad.isEmpty())
            val e = Editor.page(a, ps[6]); a.go(e); h.run(4000); tap(e.paper.centerX(), e.paper.centerY()); e.back(); check("back to the pictures, saved", (a.screen as? Chooser)?.kind == Chooser.Kind.PAGES && a.shelf.list().size == 1)
            a.shelf.open(a.shelf.list()[0]) { q -> a.go(q!!) }; val f = a.screen as Editor; h.run(100); val ln = f.doc.layers[1].bmp.copy(Bitmap.Config.ARGB_8888, false); check("reopens ready to fill", f.tool == Tool.FILL && f.doc.layers.size == 2)
            f.doc.clearAll("Lines"); check("rub all out keeps the lines", ln.sameAs(f.doc.layers[1].bmp)); f.doc.undo(); a.go(Editor.page(a, ps[0])); h.run(4000); val g = a.screen as Editor; tap(g.paper.centerX() + 60, g.paper.centerY() + 200); tap(W / S - 90, 211f); shot("e2"); tap(g.paper.centerX() + 140, H / S / 2 + 53); shot("e3")
            Picker.group = "Food"; a.go(Picker(a)); shot("e4"); a.go(Home(a)); a.shelf.list().forEach { a.shelf.delete(it) }; Picker.group = "Animals" }
        // --- the list of groups slides
        a.go(Home(a)); Picker.group = "Animals"; a.go(Picker(a)); shot("a0"); tap(100f, 98f + 47 * 3 + 20); println("group " + Picker.group); check("tap picks a group", Picker.group != "Animals" && a.screen is Picker); val g0 = Picker.group
        line((0..20).map { PointF(100f, 700f - it * 28) }, Kind.FINGER); check("sliding does not pick", Picker.group == g0); shot("a1"); repeat(3) { line((0..20).map { PointF(100f, 700f - it * 28) }, Kind.FINGER) }; tap(100f, 700f, Kind.FINGER); println("group " + Picker.group); check("last groups can be reached", Picker.group in listOf("Numbers", "My photos", "Words")); shot("a2")
        for (g in listOf("Food", "Sports", "Under the Sea", "Holidays", "People and Jobs", "Jungle and Safari", "Monsters and Robots", "Toys and Games", "Famous Places", "3D Drawing")) { Picker.group = g; a.go(Picker(a)); shot("a_${g[0]}") }; Picker.group = "Animals"
        // --- picker
        tap(250f, 400f); check("home opens picker", a.screen is Picker); shot("02picker"); Picker.group = "Fairies and Magic"; a.go(Picker(a)); shot("03fairies"); Picker.group = "Sparkly Things"; a.go(Picker(a)); shot("04b"); Picker.group = "Horses"; a.go(Picker(a)); shot("04c"); Picker.group = "Letters"; a.go(Picker(a)); shot("04letters")
        line((0..20).map { PointF(700f, 700f - it * 25) }, Kind.FINGER); shot("05scrolled"); check("scrolls", (a.screen as Scroller).top > 100)
        // --- trace a cat with the pen
        a.go(Trace(a, a.pics.first { it.id == "cat" })); var t = a.screen as Trace; shot("06trace0"); doStep(t); check("step 1 finishes when traced", t.step == 0 || t.step == 1); h.run(200); shot("07pop"); h.run(600); check("moves to step 2", t.step == 1)
        val l1 = tracePts(t.pic.steps[1].paths[0])[0]; line(l1); check("half a step does not finish it", t.step == 1); h.run(700); check("still step 2", t.step == 1); shot("08half")
        a.pause(); check("unfinished picture is saved", a.shelf.list().let { it.size == 1 && it[0].unfinished })
        // undo steps back
        tap(1115f, 155f); tap(1115f, 155f); h.run(600); check("undo returns to step 1", t.step == 0); doStep(t); h.run(700)
        tap(1115f, H / S / 2); h.run(900); shot("09showme"); h.run(9000)
        tap(1115f, H / S / 2 + 120); h.run(700); check("do it for me moves on", t.step == 2)
        a.go(Home(a)); h.run(50); shot("10home_after"); a.go(Gallery(a)); shot("11gallery1"); tap(180f, 200f); h.run(50); check("gallery reopens tracing at same step", a.screen is Trace && (a.screen as Trace).step == 2)
        t = a.screen as Trace; while (!t.done) { doStep(t); h.run(700) }; shot("12done"); tap(board().paper.centerX() - 112, 750f); check("colour it in opens editor", a.screen is Editor)
        val r = board().paper; fun p(x: Float, y: Float) = PointF(r.left + x / PW * r.width(), r.top + y / PH * r.height())
        val e = a.screen as Editor; e.tool = Tool.FILL; e.color = Pal.simple[2]; p(400f, 160f).let { tap(it.x, it.y) }; p(400f, 420f).let { tap(it.x, it.y) }; e.color = Pal.simple[9]; p(302f, 100f).let { tap(it.x, it.y) }; e.color = Pal.simple[6]; p(100f, 100f).let { tap(it.x, it.y) }; shot("13coloured")
        check("fill stays inside the lines", e.doc.flatten(800, 600).let { it.getPixel(400, 160) == Pal.simple[2] && it.getPixel(60, 300) == Pal.simple[6] && it.getPixel(302, 100) == Pal.simple[9] })
        // --- free draw, simple
        a.go(Editor.blank(a)); var f = a.screen as Editor; check("editor pen area", f.paper.width() > 700)
        val y0 = f.paper.top; val x0 = f.paper.left
        f.size = 1; f.tool = Tool.PENCIL; line(wave(x0 + 40, y0 + 60, 380f)); f.tool = Tool.FELT; f.color = Pal.simple[1]; line(wave(x0 + 40, y0 + 130, 380f)); f.tool = Tool.PAINT; f.color = Pal.simple[7]; line(wave(x0 + 40, y0 + 210, 380f)); f.size = 2; f.color = Pal.simple[3]; line(wave(x0 + 40, y0 + 300, 380f)); f.tool = Tool.PENCIL; f.color = Pal.simple[5]; line(wave(x0 + 40, y0 + 390, 380f))
        f.size = 1; f.tool = Tool.FELT; f.color = Pal.simple[0]; line(circle(x0 + 620, y0 + 180, 110f, 71)); f.tool = Tool.FILL; f.color = Pal.simple[9]; tap(x0 + 620, y0 + 180); f.tool = Tool.RUBBER; line(wave(x0 + 480, y0 + 180, 280f))
        val d = f.doc; check("fill does not leak through a small gap", (Color.alpha(d.layer.bmp.getPixel(1700, 100)) == 0))
        f.tool = Tool.STICKER; for (i in 0..4) { f.sticker = i * 3; tap(x0 + 80 + i * 160, y0 + 520) }; f.refresh(); shot("14simple")
        // palm and fingers
        f.tool = Tool.FELT; val dep = d.undoDepth; h.run(1000); line(wave(x0 + 40, y0 + 450, 300f), Kind.FINGER); check("finger does not draw", d.undoDepth == dep); shot("15hint"); h.run(4000)
        a.ptr(Act.DOWN, 1, (x0 + 100) * S, (y0 + 450) * S, .4f, Kind.PEN); a.ptr(Act.DOWN, 2, (x0 + 200) * S, 760 * S, .5f, Kind.FINGER); a.ptr(Act.DOWN, 3, (x0 + 260) * S, (y0 + 600) * S, .5f, Kind.FINGER); val col = f.color
        for (i in 1..30) { a.ptr(Act.MOVE, 1, (x0 + 100 + i * 8) * S, (y0 + 450) * S, .4f, Kind.PEN); a.ptr(Act.MOVE, 3, (x0 + 260 + i * 5) * S, (y0 + 600) * S, .5f, Kind.FINGER); h.run(5) }; a.ptr(Act.UP, 1, (x0 + 340) * S, (y0 + 450) * S, 0f, Kind.PEN); a.ptr(Act.UP, 2, (x0 + 200) * S, 760 * S, 0f, Kind.FINGER); a.ptr(Act.UP, 3, (x0 + 400) * S, (y0 + 600) * S, 0f, Kind.FINGER)
        check("palm ignored while drawing", f.color == col && f.zoom == 1f && d.undoDepth == dep + 1)
        h.run(1000); a.ptr(Act.DOWN, 1, 500 * S, 400 * S, .5f, Kind.FINGER); a.ptr(Act.DOWN, 2, 600 * S, 400 * S, .5f, Kind.FINGER); for (i in 1..20) { a.ptr(Act.MOVE, 1, (500 - i * 5) * S, 400 * S, .5f, Kind.FINGER); a.ptr(Act.MOVE, 2, (600 + i * 5) * S, 400 * S, .5f, Kind.FINGER) }; a.ptr(Act.UP, 1, 400 * S, 400 * S, 0f, Kind.FINGER); a.ptr(Act.UP, 2, 700 * S, 400 * S, 0f, Kind.FINGER)
        check("two fingers zoom", f.zoom > 2.2f); shot("16zoom"); f.zoom = 1f; f.panX = 0f; f.panY = 0f; h.run(1000)
        // undo everything gives a clean page, redo restores
        val full = d.flatten(450, 337); var n = 0; while (d.canUndo) { d.undo(); n++ }; check("undo $n steps leaves a blank page", d.isBlank()); while (d.canRedo) d.redo(); check("redo restores exactly", d.flatten(450, 337).sameAs(full))
        // rubber button on pen, clear
        f.tool = Tool.FELT; val a0 = d.flatten(450, 337); line(wave(x0 + 40, y0 + 130, 200f), Kind.ERASER); check("pen's rubber end rubs out", !d.flatten(450, 337).sameAs(a0)); tap(1110f, 210f); shot("17clear"); tap(f.paper.centerX() + 130, 400f + 50); check("rub all out", d.isBlank()); d.undo(); check("rub all out can be undone", !d.isBlank())
        tap(60f, 740f); f.refresh(); shot("18stickers"); a.back()
        // --- artist
        tap(1170f, H / S - 46); check("artist view on", a.artist); f.tool = Tool.FELT; val b4 = d.layers.size; d.addLayer("Layer 2"); f.refresh(); f.color = Color.rgb(20, 120, 200); f.size = 2; line(wave(x0 + 460, y0 + 330, 300f)); f.color = Pal.simple[3]; line(wave(x0 + 460, y0 + 360, 300f)); f.tool = Tool.BLEND; for (i in 0..5) line((0..20).map { PointF(x0 + 480 + i * 46f, y0 + 300 + it * 5f) }); shot("19artist")
        tap(840f, 752f); shot("20colour")
        val c0 = f.color; line(listOf(PointF(f.paper.centerX() - 100, 420f), PointF(f.paper.centerX(), 350f))); shot("20colour"); check("colour picker changes colour", f.color != c0); a.back()
        d.removeLayer(); check("layer removed", d.layers.size == b4); d.undo(); check("layer removal undone", d.layers.size == b4 + 1); f.touched = true
        val before = d.flatten(450, 337); a.go(Gallery(a)); shot("21gallery"); val it0 = a.shelf.list(); check("two pictures saved", it0.size == 2); tap(180f, 200f); check("reopened drawing is identical", (a.screen as Editor).doc.let { it.layers.size == b4 + 1 && it.flatten(450, 337).sameAs(before) })
        a.go(Gallery(a)); tap(1090f, 50f); tap(180f, 200f); shot("22bin"); tap(700f, 520f); check("thrown away", a.shelf.list().size == 1)
        a.go(GrownUps(a)); h.run(10); shot("23grown"); tap(600f, 140f); check("finger drawing on", a.fingers); a.go(Editor.blank(a)); f = a.screen as Editor; h.run(1000); line(wave(f.paper.left + 50, 300f, 300f), Kind.FINGER); check("finger draws when allowed", !f.doc.isBlank()); a.fingers = false
        a.go(Home(a)); a.go(Editor.blank(a)); a.go(Home(a)); check("blank page is not saved", a.shelf.list().size == 2)
        // letters and an awkward screen shape
        a.go(Trace(a, a.pics.first { it.id == "l_a" })); shot("24letter"); a.go(Trace(a, a.pics.first { it.id == "fairy" })); shot("25fairy")
        a.size(1280, 800); shot("26small", 1280, 800); a.size(1600, 1600); shot("27square", 1600, 1600); a.go(Editor.blank(a)); shot("28square", 1600, 1600); a.size(W, H)
        val gs = a.pics.groupBy { it.group }; check("${gs.size} groups of 23 or more", gs.size >= 13 && gs.values.all { it.size >= 23 })
        check("names read well", listOf("Owl" to "an owl", "Cat" to "a cat", "Unicorn" to "a unicorn", "Cactus" to "a cactus", "Triceratops" to "a triceratops", "Cherries" to "cherries", "The Moon" to "the moon", "Earth" to "Earth", "Princess" to "a princess", "Double Decker Bus" to "a double decker bus", "Ballet Shoes" to "ballet shoes", "Eiffel Tower" to "the Eiffel Tower", "Big Ben" to "Big Ben", "3D House" to "a 3D house", "Father Christmas" to "Father Christmas", "Popcorn" to "some popcorn", "One-Eyed Monster" to "a one-eyed monster").all { (n, w) -> named(n) == w }); println("NAMES " + a.pics.filter { it.group !in listOf("Letters", "Words", "Numbers") }.map { named(it.name) }.drop(300).joinToString(" / "))
        for ((i, g) in listOf("Space", "Words", "Vehicles").withIndex()) { Picker.group = g; a.go(Picker(a)); shot("5$i") }; a.go(Trace(a, a.pics.first { it.id == "astronaut" })); shot("53"); a.go(Trace(a, a.pics.first { it.id == "w_happy" })); shot("54"); Trace(a, a.pics.first { it.id == "rocketship" }).let { t -> a.go(t); while (!t.done) { doStep(t); h.run(600) }; shot("55") }; a.shelf.list().forEach { a.shelf.delete(it) }
        // every picture can be finished by tracing it
        val badDots = a.pics.filter { q -> if (q.page) return@filter false; val s = Trace(a, q, help = 1); a.go(s); var g = 0; while (!s.done && g++ < 12) { doStep(s); h.run(600) }; a.shelf.list().forEach { a.shelf.delete(it) }; if (!s.done) println("dots stuck ${q.id} ${s.step}"); !s.done }; check("all can be done with dots", badDots.isEmpty()); early.clear()
        val bad = a.pics.filter { q -> if (q.page) return@filter false; val s = Trace(a, q); a.go(s); var g = 0; while (!s.done && g++ < 12) { doStep(s); h.run(600) }; a.shelf.list().filter { i -> i.unfinished }.forEach { a.shelf.delete(it) }; if (!s.done) println("stuck ${q.id} step ${s.step}"); val ok = s.done; for (l in s.doc.layers) if (ok) {}; ok.not() }; check("all ${a.pics.size} pictures can be completed", bad.isEmpty())
        println("finished early: ${early.size} $early")
        println(if (fails == 0) "ALL GOOD" else "$fails FAILED")
    }
}
