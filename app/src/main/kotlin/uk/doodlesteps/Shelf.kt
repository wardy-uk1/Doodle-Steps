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

    fun list(): List<Item> {
        // finish any save that was interrupted
        root.listFiles()?.forEach { f -> if (f.name.endsWith(".old")) { val real = File(root, f.name.dropLast(4)); if (real.exists()) f.deleteRecursively() else f.renameTo(real) } else if (f.name.endsWith(".tmp")) f.deleteRecursively() }
        return (root.listFiles() ?: emptyArray()).filter { File(it, "meta.txt").exists() }.map { d -> val m = meta(d); Triple(Item(d.name, d, m.containsKey("trace")), m["saved"]?.toLongOrNull() ?: 0L, d.name) }
            .sortedWith(compareByDescending<Triple<Item, Long, String>> { it.second }.thenByDescending { it.third }).map { it.first }
    }
    fun delete(i: Item) = app.host.background { i.dir.deleteRecursively() }

    /** Copies the pixels now, writes them in the background, and swaps the finished folder in at the end. */
    fun save(id: String, doc: Doc, extra: Map<String, String>) {
        val copies = doc.layers.map { it.bmp.copy(Bitmap.Config.ARGB_8888, false) }; val thumb = doc.flatten(480, 360)
        val m = LinkedHashMap(extra); m["saved"] = app.host.now().toString(); m["layers"] = copies.size.toString(); m["active"] = doc.active.toString()
        doc.layers.forEachIndexed { i, l -> m["vis$i"] = if (l.visible) "1" else "0"; m["name$i"] = l.name }
        doc.dirty = false
        app.host.background {
            try {
                val tmp = File(root, "$id.tmp"); tmp.deleteRecursively(); tmp.mkdirs()
                copies.forEachIndexed { i, b -> png(b, File(tmp, "layer$i.png")); b.recycle() }; png(thumb, File(tmp, "thumb.png"))
                File(tmp, "meta.txt").writeText(m.entries.joinToString("\n") { "${it.key}=${it.value}" })
                val real = File(root, id); val old = File(root, "$id.old"); old.deleteRecursively(); if (real.exists()) real.renameTo(old); if (tmp.renameTo(real)) old.deleteRecursively() else old.renameTo(real)
            } catch (e: Exception) { app.host.ui { doc.dirty = true } }
        }
    }
    private fun png(b: Bitmap, f: File) { FileOutputStream(f).use { if (!b.compress(Bitmap.CompressFormat.PNG, 100, it)) throw java.io.IOException("not saved") } }
    private fun read(d: File): Doc? {
        val m = meta(d); val n = m["layers"]?.toIntOrNull() ?: return null; val doc = Doc()
        for (i in 0 until n) { val l = Layer(name = m["name$i"] ?: "Layer ${i + 1}"); l.visible = m["vis$i"] != "0"; val b = BitmapFactory.decodeFile(File(d, "layer$i.png").path) ?: return null; l.canvas.drawBitmap(b, 0f, 0f, null); b.recycle(); doc.layers.add(l) }
        doc.active = (m["active"]?.toIntOrNull() ?: 0).coerceIn(0, n - 1); return doc
    }
    fun open(i: Item, done: (Screen?) -> Unit) = app.host.background {
        val m = meta(i.dir); val doc = read(i.dir); val pic = m["trace"]?.let { t -> app.pics.find { it.id == t } ?: photos().find { it.id == t } }
        app.host.ui { done(when { doc == null -> null; pic != null -> Trace(app, pic, i.id, doc, m["step"]?.toIntOrNull() ?: 0, m["help"]?.toIntOrNull() ?: 0); else -> Editor(app, doc, i.id, m["lines"] == "1") }) }
    }
    fun exportAll(): List<File> { val out = File(app.host.dir, "copies").apply { deleteRecursively(); mkdirs() }
        return list().mapNotNull { i -> read(i.dir)?.let { d -> val f = File(out, "Doodle ${i.id}.png"); val b = d.flatten(DW, DH); png(b, f); b.recycle(); d.layers.forEach { l -> l.bmp.recycle() }; f } } }

    fun savePhoto(p: Pic) = app.host.background { File(photoDir, p.id + ".txt").writeText(picText(p)) }
    fun photos(): List<Pic> = (photoDir.listFiles() ?: emptyArray()).filter { it.name.endsWith(".txt") }.sortedByDescending { it.name }.flatMap { try { parsePics(it.readText()) } catch (e: Exception) { emptyList() } }
    fun deletePhotos() = app.host.background { photoDir.listFiles()?.forEach { it.delete() } }
}
