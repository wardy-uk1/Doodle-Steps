package uk.doodlesteps

import android.graphics.*
import java.io.File
import java.io.FileOutputStream

/** Saved drawings and photo tracings, kept in the app's own folder. */
class Shelf(private val app: App) {
    class Item(val id: String, val dir: File, val unfinished: Boolean)
    private val root get() = File(app.host.dir, "pictures").apply { mkdirs() }
    private val photoDir get() = File(app.host.dir, "photos").apply { mkdirs() }
    private fun meta(d: File): Map<String, String> = try { File(d, "meta.txt").readLines().filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') } } catch (e: Exception) { emptyMap() }

    private fun todo(m: Map<String, String>) = "trace" in m || "num" in m || "dots" in m
    fun list(): List<Item> {
        // finish any save that was interrupted
        root.listFiles()?.forEach { f -> if (f.name.endsWith(".old")) { val real = File(root, f.name.dropLast(4)); if (real.exists()) f.deleteRecursively() else f.renameTo(real) } else if (f.name.endsWith(".tmp")) f.deleteRecursively() }
        return (root.listFiles() ?: emptyArray()).filter { File(it, "meta.txt").exists() }.map { d -> val m = meta(d); Triple(Item(d.name, d, todo(m)), m["saved"]?.toLongOrNull() ?: 0L, d.name) }
            .sortedWith(compareByDescending<Triple<Item, Long, String>> { it.second }.thenByDescending { it.third }).map { it.first }
    }
    fun delete(i: Item) = app.host.background { i.dir.deleteRecursively() }

    /** Copies the pixels now, writes them in the background, and swaps the finished folder in at the end. */
    fun save(id: String, doc: Doc, extra: Map<String, String>) {
        val copies = doc.layers.map { it.bmp.copy(Bitmap.Config.ARGB_8888, false) }; val thumb = doc.flatten(480, 360)
        val m = LinkedHashMap(extra); m["saved"] = app.host.now().toString(); m["layers"] = copies.size.toString(); m["active"] = doc.active.toString()
        doc.layers.forEachIndexed { i, l -> m["vis$i"] = if (l.visible) "1" else "0"; m["name$i"] = l.name }
        doc.dirty = false; val shown = doc.layers.map { it.visible }
        app.host.background {
            try {
                val tmp = File(root, "$id.tmp"); tmp.deleteRecursively(); tmp.mkdirs()
                copies.forEachIndexed { i, b -> png(b, File(tmp, "layer$i.png")) }; png(thumb, File(tmp, "thumb.png"))
                File(tmp, "meta.txt").writeText(m.entries.joinToString("\n") { "${it.key}=${it.value}" })
                val real = File(root, id); val old = File(root, "$id.old"); old.deleteRecursively(); if (real.exists()) real.renameTo(old); if (tmp.renameTo(real)) old.deleteRecursively() else old.renameTo(real)
                if (app.keepCopies && !todo(m)) copy(id, copies, shown) else app.host.setFlag("kept_$id", false)
            } catch (e: Exception) { app.host.ui { doc.dirty = true } } finally { copies.forEach { it.recycle() } }
        }
    }
    private fun png(b: Bitmap, f: File) { FileOutputStream(f).use { if (!b.compress(Bitmap.CompressFormat.PNG, 100, it)) throw java.io.IOException("not saved") } }
    private fun read(d: File): Doc? {
        val m = meta(d); val n = m["layers"]?.toIntOrNull() ?: return null; val doc = Doc()
        for (i in 0 until n) { val l = Layer(name = m["name$i"] ?: "Layer ${i + 1}"); l.visible = m["vis$i"] != "0"; val b = BitmapFactory.decodeFile(File(d, "layer$i.png").path) ?: return null; l.canvas.drawBitmap(b, 0f, 0f, null); b.recycle(); doc.layers.add(l) }
        doc.active = (m["active"]?.toIntOrNull() ?: 0).coerceIn(0, n - 1); return doc
    }
    fun open(i: Item, done: (Screen?) -> Unit) = app.host.background {
        val m = meta(i.dir); val doc = read(i.dir); val pic = m["trace"]?.let { t -> app.allPics.find { it.id == t } ?: photos().find { it.id == t } }
        app.host.ui { done(when { doc == null -> null
            m["num"] != null -> app.puzzles.numbers.find { it.id == m["num"] }?.let { n -> Numbers(app, n, i.id, doc, m["got"].orEmpty().split(",").mapNotNull { it.toIntOrNull() }.toSet()) }
            m["dots"] != null -> app.puzzles.dots.find { it.id == m["dots"] }?.let { p -> Dots(app, p, i.id, (m["at"]?.toIntOrNull() ?: 0).coerceIn(0, p.pts.size - 1), m["by"]?.toIntOrNull() ?: 0) }
            pic != null -> Trace(app, pic, i.id, doc, m["step"]?.toIntOrNull() ?: 0, m["help"]?.toIntOrNull() ?: 0); else -> Editor(app, doc, i.id, m["lines"] == "1", m["page"] == "1").also { if (m["page"] == "1") it.tool = Tool.FILL } }) }
    }
    /** Set when the last copy to Photos didn't work. */
    var copyFailed = false; private set
    private fun copy(id: String, layers: List<Bitmap>, shown: List<Boolean>) {
        app.host.setFlag("kept_$id", false); val b = Bitmap.createBitmap(DW, DH, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.drawColor(Color.WHITE)
        layers.forEachIndexed { i, l -> if (shown[i]) c.drawBitmap(l, 0f, 0f, null) }
        val f = File(app.host.dir, "copy.png"); val ok = try { png(b, f); app.host.keep(id, f) } catch (e: Exception) { false } finally { b.recycle(); f.delete() }
        copyFailed = !ok; if (ok) app.host.setFlag("kept_$id", true)
    }
    /** Copies any finished drawings that aren't in Photos yet, one at a time so saving never has to wait long. */
    fun catchUp(done: () -> Unit = {}) {
        if (!app.keepCopies) return
        app.host.background { val todo = ArrayDeque(list().filter { !it.unfinished && !app.host.getFlag("kept_${it.id}", false) })
            fun next() { val i = todo.removeFirstOrNull(); if (i == null || !app.keepCopies) { app.host.ui(done); return }
                app.host.background { if (i.dir.exists() && !app.host.getFlag("kept_${i.id}", false)) read(i.dir)?.let { d -> copy(i.id, d.layers.map { it.bmp }, d.layers.map { it.visible }); d.layers.forEach { it.bmp.recycle() } }; if (copyFailed) app.host.ui(done) else next() } }
            next() }
    }

    fun savePhoto(p: Pic) = app.host.background { File(photoDir, p.id + ".txt").writeText(picText(p)) }
    fun photos(): List<Pic> = (photoDir.listFiles() ?: emptyArray()).filter { it.name.endsWith(".txt") }.sortedByDescending { it.name }.flatMap { try { parsePics(it.readText()) } catch (e: Exception) { emptyList() } }
    fun deletePhotos() = app.host.background { photoDir.listFiles()?.forEach { it.delete() } }
}
