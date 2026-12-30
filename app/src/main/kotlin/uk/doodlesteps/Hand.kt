package uk.doodlesteps

import android.graphics.*
import java.text.Normalizer
import kotlin.math.*

/**
 * School handwriting, drawn the way it is written. Sizes: 0 is the line, 1 the top of small letters, 1.75 the top of tall ones, -.75 the bottom of tails.
 * Letters start normally, without a lead-in, and finish with a flick. When joined, the flick runs on into the next letter.
 */
object Hand {
    const val TALL = 1.75f; const val TAIL = -.75f
    /** One movement of the pen, from pen down to pen up. */
    class Move(val pts: FloatArray) { val n get() = pts.size / 2
        val path: Path by lazy { Path().also { p -> for (i in 0 until n) if (i == 0) p.moveTo(pts[0], pts[1]) else p.lineTo(pts[i * 2], pts[i * 2 + 1]) } } }
    class Word(val moves: List<Move>, val width: Float, val boxes: List<RectF>)

    // Each letter: curves separated by "/" run on from one another without lifting; "|" lifts the pen. "~" marks where the flick begins; the last point is its end.
    private class Glyph(val w: Float, val main: List<List<FloatArray>>, val late: List<FloatArray>, val out: Char)     // out: l = joins from the line, t = joins from the top, - = doesn't join
    private const val ROUND = ".76 .82 .62 .95 .39 1 .114 .854 0 .5 .114 .146 .38 0 .62 .14 .75 .5 .78 1"
    private val src = mapOf(
        'a' to "l .78 $ROUND / .78 1 .78 .6 .78 .3 .81 .08 .91 0 1.02 .06 1.12 .22",
        'b' to "- .78 0 1.75 0 0 / 0 0 .0 .3 .08 .76 .39 1 .666 .854 .78 .5 .666 .146 .39 0 .13 .09 .0 .3",
        'c' to "l .7 .7 .82 .58 .95 .4 1 .114 .854 0 .5 .114 .146 .39 0 .62 .05 .86 .24",
        'd' to "l .78 $ROUND / .78 1 .78 1.75 / .78 1.75 .78 1 .78 .3 .81 .08 .91 0 1.02 .06 1.12 .22",
        'e' to "l .72 .0 .5 .75 .5 / .75 .5 .66 .84 .39 1 .114 .854 0 .5 .114 .146 .39 0 .63 .05 .88 .24",
        'f' to "t .5 .64 1.6 .52 1.72 .38 1.75 .22 1.6 .18 1.25 .18 0 | -.12 1 .5 1",
        'g' to "- .78 $ROUND / .78 1 .78 .2 .77 -.35 .66 -.66 .42 -.75 .08 -.6",
        'h' to "l .66 0 1.75 0 0 / 0 0 0 .45 .08 .82 .35 1 .59 .85 .66 .5 .66 .3 .69 .08 .79 0 .9 .06 1 .22",
        'i' to "l 0 0 1 0 .6 0 .3 .03 .08 .13 0 .24 .06 .34 .22 ! 0 1.4 0 1.44",
        'j' to "- .3 .3 1 .3 .2 .29 -.4 .18 -.68 -.02 -.75 -.28 -.6 ! .3 1.4 .3 1.44",
        'k' to "l .6 0 1.75 0 0 / 0 0 0 .42 .08 .82 .33 1 .54 .9 .53 .66 .35 .52 .05 .48 / .05 .48 .28 .4 .46 .12 .6 0 .8 .22",
        'l' to "l 0 0 1.75 0 1 0 .3 .03 .08 .13 0 .24 .06 .34 .22",
        'm' to "l 1.08 0 1 0 0 / 0 0 0 .45 .07 .82 .3 1 .49 .84 .54 .5 .54 0 / .54 0 .54 .45 .61 .82 .84 1 1.02 .85 1.08 .5 1.08 .3 1.11 .08 1.21 0 1.32 .06 1.42 .22",
        'n' to "l .66 0 1 0 0 / 0 0 0 .45 .08 .82 .35 1 .59 .85 .66 .5 .66 .3 .69 .08 .79 0 .9 .06 1 .22",
        'o' to "t .78 .6 .94 .39 1 .114 .854 0 .5 .114 .146 .39 0 .666 .146 .78 .5 .68 .84 .46 1",
        'p' to "- .78 0 1 0 -.75 / 0 -.75 .0 .3 .08 .76 .39 1 .666 .854 .78 .5 .666 .146 .39 0 .13 .09 .0 .3",
        'q' to "- .78 $ROUND / .78 1 .78 -.75 / .78 -.75 .96 -.55",
        'r' to "t .5 0 1 0 0 / 0 0 0 .45 .08 .82 .3 .99 .54 .92",
        's' to "- .6 .6 .84 .48 .97 .32 1 .12 .92 .07 .75 .2 .59 .44 .45 .58 .27 .49 .07 .28 0 .02 .14",
        't' to "l .1 0 1.4 0 .8 0 .3 .03 .08 .13 0 .24 .06 .34 .22 ! -.2 1 .26 1",
        'u' to "l .66 0 1 0 .5 .07 .16 .3 0 .56 .15 .66 .5 .66 1 / .66 1 .66 .6 .66 .3 .69 .08 .79 0 .9 .06 1 .22",
        'v' to "t .66 0 1 .33 0 / .33 0 .66 1",
        'w' to "t 1.06 0 1 .27 0 / .27 0 .53 .86 / .53 .86 .79 0 / .79 0 1.06 1",
        'x' to "- .62 0 1 .62 0 ! .62 1 0 0",
        'y' to "- .66 0 1 0 .5 .07 .16 .3 0 .56 .15 .66 .5 .66 1 / .66 1 .66 .2 .65 -.35 .54 -.66 .32 -.75 -.02 -.6",
        'z' to "- .62 0 1 .62 1 / .62 1 0 0 / 0 0 .64 0",
        'A' to "- 1.1 .55 1.75 0 0 | .55 1.75 1.1 0 | .2 .62 .9 .62", 'B' to "- .92 0 1.75 0 0 | 0 1.75 .42 1.75 .72 1.6 .77 1.35 .68 1.06 .4 .94 0 .94 / 0 .94 .48 .94 .82 .78 .92 .47 .8 .14 .48 0 0 0", 'C' to "- 1.1 1.1 1.42 .92 1.67 .66 1.75 .19 1.5 0 .875 .19 .25 .66 0 .94 .09 1.1 .34",
        'D' to "- 1.05 0 1.75 0 0 | 0 1.75 .35 1.75 .85 1.5 1.05 .875 .85 .25 .35 0 0 0", 'E' to "- .8 0 1.75 0 0 / 0 0 .8 0 | 0 1.75 .8 1.75 | 0 .92 .68 .92", 'F' to "- .8 0 1.75 0 0 | 0 1.75 .8 1.75 | 0 .92 .66 .92",
        'G' to "- 1.12 1.1 1.42 .92 1.67 .66 1.75 .19 1.5 0 .875 .19 .25 .64 0 .96 .12 1.1 .42 / 1.1 .42 1.1 .8 / 1.1 .8 .7 .8", 'H' to "- 1 0 1.75 0 0 | 1 1.75 1 0 | 0 .92 1 .92", 'I' to "- .5 .25 1.75 .25 0 | 0 1.75 .5 1.75 | 0 0 .5 0", 'J' to "- .7 .7 1.75 .7 .5 .62 .13 .36 0 .02 .3 | .35 1.75 1.05 1.75",
        'K' to "- .95 0 1.75 0 0 | .9 1.75 0 .8 / 0 .8 .95 0", 'L' to "- .8 0 1.75 0 0 / 0 0 .8 0", 'M' to "- 1.2 0 0 0 1.75 / 0 1.75 .6 .6 / .6 .6 1.2 1.75 / 1.2 1.75 1.2 0", 'N' to "- 1 0 0 0 1.75 / 0 1.75 1 0 / 1 0 1 1.75",
        'O' to "- 1.2 .9 1.67 .64 1.75 .19 1.5 0 .875 .19 .25 .6 0 1.01 .25 1.2 .875 1.02 1.5 .66 1.75", 'P' to "- .85 0 1.75 0 0 | 0 1.75 .45 1.75 .77 1.6 .86 1.3 .76 .96 .45 .82 0 .82", 'Q' to "- 1.2 .9 1.67 .64 1.75 .19 1.5 0 .875 .19 .25 .6 0 1.01 .25 1.2 .875 1.02 1.5 .66 1.75 | .75 .4 1.25 -.1", 'R' to "- .95 0 1.75 0 0 | 0 1.75 .45 1.75 .77 1.62 .86 1.33 .76 1.0 .45 .88 0 .88 / .4 .88 .95 0",
        'S' to "- .86 .84 1.45 .68 1.68 .45 1.75 .18 1.65 .08 1.36 .2 1.08 .5 .88 .78 .68 .86 .42 .72 .1 .42 0 .16 .08 .02 .3", 'T' to "- 1 .5 1.75 .5 0 | 0 1.75 1 1.75", 'U' to "- 1 0 1.75 0 .6 .13 .17 .5 0 .87 .17 1 .6 1 1.75", 'V' to "- 1.05 0 1.75 .52 0 / .52 0 1.05 1.75", 'W' to "- 1.5 0 1.75 .4 0 / .4 0 .75 1.4 / .75 1.4 1.1 0 / 1.1 0 1.5 1.75",
        'X' to "- 1 0 1.75 1 0 | 1 1.75 0 0", 'Y' to "- 1 0 1.75 .5 .9 | 1 1.75 .5 .9 / .5 .9 .5 0", 'Z' to "- .95 0 1.75 .95 1.75 / .95 1.75 0 0 / 0 0 .95 0",
        '0' to "- .9 .66 1.66 .45 1.75 .12 1.5 0 .875 .12 .25 .45 0 .78 .25 .9 .875 .78 1.5 .48 1.75", '1' to "- .3 0 1.4 .3 1.75 / .3 1.75 .3 0", '2' to "- .85 .04 1.35 .16 1.65 .42 1.75 .7 1.64 .8 1.35 .66 .95 .35 .48 0 0 / 0 0 .85 0", '3' to "- .82 .04 1.5 .2 1.7 .42 1.75 .7 1.62 .75 1.36 .6 1.05 .32 .95 / .32 .95 .68 .84 .82 .5 .7 .14 .4 0 .16 .06 .02 .25", '4' to "- .95 .6 1.75 0 .55 / 0 .55 .95 .55 | .66 1.1 .66 0",
        '5' to "- .82 .1 1.75 .06 1.02 / .06 1.02 .4 1.12 .72 .95 .82 .58 .7 .18 .4 0 .14 .06 .02 .2 | .1 1.75 .76 1.75", '6' to "- .8 .66 1.75 .3 1.35 .06 .8 .04 .4 .17 .09 .42 0 .7 .14 .8 .48 .7 .82 .42 .96 .15 .82 .04 .45", '7' to "- .8 0 1.75 .82 1.75 / .82 1.75 .3 0", '8' to "- .85 .72 1.5 .6 1.7 .42 1.75 .17 1.62 .12 1.34 .42 .94 .76 .66 .85 .4 .72 .1 .42 0 .12 .1 .0 .4 .1 .66 .42 .94 .68 1.2 .75 1.38 .72 1.5", '9' to "- .78 .76 1.35 .64 1.67 .38 1.75 .1 1.6 0 1.28 .12 .98 .38 .88 .64 1 .76 1.35 / .76 1.35 .74 0",
        '.' to "- 0 0 .02 0 .06", ',' to "- .05 .05 .08 -.05 -.22", '!' to "- 0 0 1.75 0 .45 | 0 .02 0 .06", '?' to "- .7 .04 1.4 .16 1.66 .38 1.75 .64 1.62 .7 1.35 .56 1.05 .36 .8 .34 .45 | .34 .02 .34 .06", '\'' to "- .05 .05 1.75 0 1.4", '-' to "- .5 0 .6 .5 .6",
        'ß' to "- .8 0 0 0 1.3 .36 1.75 .66 1.38 .34 1 / .34 1 .8 .6 .5 0 .2 .06", 'ı' to "l 0 0 1 0 .6 0 .3 .03 .08 .13 0 .24 .06 .34 .22")
    // tails with loops, for schools that teach them: these join on
    private val loops = mapOf(
        'g' to "l .78 $ROUND / .78 1 .78 .3 .74 -.45 .4 -.75 .3 -.45 .78 -.05 1.08 .2",
        'j' to "l .3 .3 1 .3 .3 .26 -.45 -.06 -.75 -.16 -.45 .3 -.05 .6 .2 ! .3 1.4 .3 1.44",
        'y' to "l .66 0 1 0 .5 .07 .16 .3 0 .56 .15 .66 .5 .66 1 / .66 1 .66 .3 .62 -.45 .28 -.75 .18 -.45 .66 -.05 .96 .2",
        'f' to "l .5 .1 .3 .5 1 .46 1.6 .3 1.75 .16 1.3 .16 .3 .16 -.4 .28 -.75 .42 -.45 .22 .04 / .22 .04 .5 .04 .7 .2")
    private fun nums(s: String) = s.trim().split(Regex("\\s+")).map { it.toFloat() }.toFloatArray()
    private fun read(s: String): Glyph { val a = s.split(" ", limit = 3); val parts = a[2].split("!"); return Glyph(a[1].toFloat(), parts[0].split("|").map { m -> m.split("/").map { nums(it) } }, parts.drop(1).map { nums(it) }, a[0][0]) }
    private val glyphs = HashMap<Char, Glyph>(); private val looped = HashMap<Char, Glyph>()
    private fun glyph(ch: Char, lp: Boolean): Glyph? = (if (lp && ch in loops) looped.getOrPut(ch) { read(loops[ch]!!) } else src[ch]?.let { s -> glyphs.getOrPut(ch) { read(s) } })

    /** A smooth line through the points. Two points make a straight line. */
    private fun curve(p: FloatArray, out: ArrayList<Float>) {
        val n = p.size / 2
        fun x(i: Int) = p[i.coerceIn(0, n - 1) * 2]
        fun y(i: Int) = p[i.coerceIn(0, n - 1) * 2 + 1]
        if (out.isEmpty()) { out.add(p[0]); out.add(p[1]) }
        fun knot(a: Int, b: Int) = max(.02f, hypot(x(b) - x(a), y(b) - y(a)).pow(.5f))
        for (i in 0 until n - 1) { val k = if (n == 2) max(2, (hypot(x(1) - x(0), y(1) - y(0)) / .05f).toInt()) else max(6, (hypot(x(i + 1) - x(i), y(i + 1) - y(i)) / .05f).toInt()); val d1 = knot(i, i + 1); val d0 = if (i == 0) d1 else knot(i - 1, i); val d2 = if (i == n - 2) d1 else knot(i + 1, i + 2)
            // centripetal curve: goes through every point without overshooting
            fun tan(v0: Float, v1: Float, v2: Float, a: Float, b: Float) = (v1 - v0) / a - (v2 - v0) / (a + b) + (v2 - v1) / b
            val mx1 = if (i == 0) x(1) - x(0) else tan(x(i - 1), x(i), x(i + 1), d0, d1) * d1; val my1 = if (i == 0) y(1) - y(0) else tan(y(i - 1), y(i), y(i + 1), d0, d1) * d1
            val mx2 = if (i == n - 2) x(i + 1) - x(i) else tan(x(i), x(i + 1), x(i + 2), d1, d2) * d1; val my2 = if (i == n - 2) y(i + 1) - y(i) else tan(y(i), y(i + 1), y(i + 2), d1, d2) * d1
            for (j in 1..k) { val t = j / k.toFloat(); val t2 = t * t; val t3 = t2 * t; val h0 = 2 * t3 - 3 * t2 + 1; val h1 = t3 - 2 * t2 + t; val h2 = -2 * t3 + 3 * t2; val h3 = t3 - t2
                out.add(h0 * x(i) + h1 * mx1 + h2 * x(i + 1) + h3 * mx2); out.add(h0 * y(i) + h1 * my1 + h2 * y(i + 1) + h3 * my2) } }
    }
    private fun marks(m: Char, x: Float, top: Float): List<FloatArray> = when (m) {
        '\u0301' -> listOf(floatArrayOf(x + .16f, top + .3f, x - .06f, top)); '\u0300' -> listOf(floatArrayOf(x - .16f, top + .3f, x + .06f, top)); '\u0302' -> listOf(floatArrayOf(x - .2f, top, x, top + .28f), floatArrayOf(x, top + .28f, x + .2f, top))
        '\u0308' -> listOf(floatArrayOf(x - .16f, top + .1f, x - .16f, top + .15f), floatArrayOf(x + .16f, top + .1f, x + .16f, top + .15f)); '\u0303' -> listOf(floatArrayOf(x - .24f, top + .04f, x - .1f, top + .2f, x + .1f, top + .06f, x + .24f, top + .2f)); '\u0306' -> listOf(floatArrayOf(x - .2f, top + .26f, x, top + .06f, x + .2f, top + .26f))
        '\u0307' -> listOf(floatArrayOf(x, top + .1f, x, top + .15f)); '\u030A' -> listOf(floatArrayOf(x, top + .3f, x - .13f, top + .16f, x, top + .02f, x + .13f, top + .16f, x, top + .3f)); '\u0327', '\u0326' -> listOf(floatArrayOf(x + .02f, 0f, x + .1f, -.22f, x - .12f, -.32f)); '\u0328' -> listOf(floatArrayOf(x + .3f, .02f, x + .2f, -.2f, x + .38f, -.28f)); else -> emptyList() }

    private const val ROUNDS = "acdgoqs"
    /** Joining up to a round letter: up its left side, over the top, and then back the same way. */
    private fun over(ch: Char, x: Float, sx: Float, sy: Float) = if (ch !in ROUNDS) floatArrayOf(sx, sy) else if (ch == 's') floatArrayOf(x + .1f, .7f, x + .32f, 1f, sx, sy) else floatArrayOf(x + .06f, .76f, x + .36f, 1f, x + .6f, .96f, sx, sy)
    /** Can this be written with the letters we have? */
    fun knows(s: String) = s.isNotBlank() && s.all { ch -> ch == ' ' || Normalizer.normalize(swap(ch), Normalizer.Form.NFD).let { d -> d.isNotEmpty() && d.all { c -> glyph(c, false) != null || marks(c, 0f, 0f).isNotEmpty() } } }
    private fun swap(ch: Char) = when (ch) { 'œ' -> "oe"; 'Œ' -> "OE"; 'ł' -> "l"; 'Ł' -> "L"; '’' -> "'"; else -> ch.toString() }

    fun write(text: String, joined: Boolean, loop: Boolean, gap: Float = .4f, space: Float = .95f): Word {
        val done = ArrayList<Move>(); val boxes = ArrayList<RectF>(); var x = 0f; var open: ArrayList<Float>? = null; var late = ArrayList<FloatArray>()
        // `open` is a stroke still waiting to run into the next letter
        fun close(tail: FloatArray?) { open?.let { o -> if (tail != null) curve(tail, o); done.add(Move(o.toFloatArray())) }; open = null }
        var hang: FloatArray? = null                                      // the end of the last letter: the points its flick or join carries on from
        fun endWord() { close(hang); hang = null; for (l in late) { val o = ArrayList<Float>(); curve(l, o); done.add(Move(o.toFloatArray())) }; late = ArrayList() }
        val chars = ArrayList<Pair<Char, List<Char>>>(); for (ch in text) { val slash = ch == 'ł' || ch == 'Ł'; for (p in Normalizer.normalize(swap(ch), Normalizer.Form.NFD)) if (glyph(p, false) != null || p == ' ') chars.add(p to (if (slash) listOf('/') else emptyList())) else if (chars.isNotEmpty()) chars[chars.size - 1] = chars.last().let { it.first to it.second + p } }
        chars.forEachIndexed { i, (ch, ms) ->
            if (ch == ' ') { endWord(); x += space - gap; return@forEachIndexed }
            val g = glyph(ch, loop && joined)!!; val from = hang; val prev = if (i > 0) chars[i - 1].first else ' '; val pg = if (prev == ' ') null else glyph(prev, loop && joined)
            val joins = joined && from != null && pg != null && pg.out != '-' && ch.isLetter() && ch.isLowerCase()
            if (!joins && i > 0 && prev != ' ' && joined && pg?.out == '-') x += .02f
            if (joins && ch in ROUNDS) x += if (pg!!.out == 'l') .1f else .08f
            fun at(p: FloatArray) = FloatArray(p.size) { if (it % 2 == 0) p[it] + x else p[it] }
            val first = at(g.main[0][0]); val lead = if (first[0] - x < -.02f) x - first[0] else 0f
            if (joins) { // run the flick on to where this letter begins
                val sx = first[0]; val sy = first[1]; val f = from!!; val keep = f.size - 2
                val run = if (pg!!.out == 't') floatArrayOf(f[keep], f[keep + 1], (f[keep] + sx) / 2, min(f[keep + 1], sy) - (if (ch == 'e') .02f else .07f)) + (if (ch in ROUNDS) floatArrayOf(x + .36f, 1f, sx, sy) else floatArrayOf(sx, sy)) else f.copyOf(keep) + over(ch, x, sx, sy)
                if (pg.out == 't') { curve(f, open!!); curve(run, open!!) } else curve(run, open!!)
            } else close(from)
            hang = null
            g.main.forEachIndexed { mi, m -> if (mi > 0) close(null); if (open == null) open = ArrayList(); m.forEachIndexed { si, s -> val last = mi == g.main.size - 1 && si == m.size - 1
                if (last && g.out != '-') hang = at(s) else curve(at(s), open!!) } }
            if (g.out == '-') close(null) else if (!joined) { close(hang); hang = null }
            val accents = ms.filter { it != '/' }; if (!joined) endWord()
            if (accents.none { it != '\u0327' && it != '\u0326' && it != '\u0328' } ) for (l in g.late) late.add(at(l)) else if (ch != 'i' && ch != 'j') for (l in g.late) late.add(at(l))
            val mid = x + (if (ch == 'i') 0f else g.w / 2); val top = if (ch.isUpperCase()) 1.95f else if (ch in "bdfhklt") 1.85f else 1.25f; for (a in accents) late.addAll(marks(a, mid, top)); if ('/' in ms) late.add(floatArrayOf(x - .18f, .7f, x + .24f, 1.05f))
            if (!joined) { for (l in late) { val o = ArrayList<Float>(); curve(l, o); done.add(Move(o.toFloatArray())) }; late = ArrayList() }
            boxes.add(RectF(x - .1f, TAIL, x + g.w + .1f, TALL)); x += g.w + gap + (if (joined && g.out == 't' && ch != 'f') .06f else 0f) + (if (!joined && g.out == 'l') .1f else 0f) + lead
        }
        endWord(); var lo = 1e9f; var hi = -1e9f; for (m in done) for (i in 0 until m.n) { lo = min(lo, m.pts[i * 2]); hi = max(hi, m.pts[i * 2]) }
        if (done.isEmpty()) return Word(done, 0f, boxes)
        val s = done.map { m -> Move(FloatArray(m.pts.size) { if (it % 2 == 0) m.pts[it] - lo else m.pts[it] }) }; boxes.forEach { it.offset(-lo, 0f) }; return Word(s, hi - lo, boxes)
    }
}
