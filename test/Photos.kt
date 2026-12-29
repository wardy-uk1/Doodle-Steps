import android.graphics.*
import uk.doodlesteps.*
object Photos { @JvmStatic fun main(v: Array<String>) {
    com.android.internal.util.WithFramework.registerNatives(); Class.forName("android.graphics.Typeface")
    val fs = java.io.File("/tmp/ph").listFiles()!!.filter { it.name.endsWith(".png") }.sortedBy { it.name }; val b = Bitmap.createBitmap(1600, fs.size * 300, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.drawColor(-1)
    fs.forEachIndexed { i, f -> val o = BitmapFactory.decodeFile(f.path); c.drawBitmap(o, null, RectF(0f, i * 300f, 300f * o.width / o.height, i * 300f + 300), null)
        for (d in 0..2) { val t = System.nanoTime(); val p = PhotoLines.trace(o, d, "x", "x"); println("${f.name} detail $d ${(System.nanoTime() - t) / 1000000}ms steps=${p?.steps?.map { it.paths.size }}")
            if (p != null) { check(parsePics(picText(p))[0].steps.size == p.steps.size); c.save(); c.translate(400f + d * 400, i * 300f); c.scale(.5f, .5f); val q = Paint(1); q.style = Paint.Style.STROKE; q.strokeWidth = 5f; p.steps.forEachIndexed { k, s -> q.color = intArrayOf(-0x33cccd, -0x1177ff, -0xdd55de, -0xff7734, -0x99cc34, -0x333334)[k]; s.paths.forEach { c.drawPath(it, q) } }; c.restore() } } }
    java.io.FileOutputStream("/tmp/photos.png").use { b.compress(Bitmap.CompressFormat.PNG, 90, it) }
    val h = TH(); h.photo = BitmapFactory.decodeFile("/tmp/ph/coffee.png"); val a = App(h); Play.h = h; Play.a = a; a.size(2400, 1600); Picker.group = "My photos"; a.go(Picker(a)); Play.tap(380f, 150f); Play.shot("30photo"); Play.tap(600f, 740f); println(a.screen.javaClass.simpleName); val t = a.screen as Trace; Play.shot("31phototrace"); var g = 0; while (!t.done && g++ < 12) { Play.doStep(t); h.run(700) }; Play.shot("32photodone"); println("photo tracing done=${t.done}")
} }
