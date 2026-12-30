package uk.doodlesteps

import java.io.File

/** What there is to write. English has its own lists by age; the other languages use the names of our pictures. */
class Words(private val app: App) {
    private val young = "the and was you they said have like come some one once ask friend school put push full house our cat dog sun run hop big red bed ten six fish ship chip shop thin that this ring song duck back sock rain boat moon book food feet tree green play day night light star park bird girl boy snow blow cake make time home blue".split(" ")
    private val middle = "because every great break pretty beautiful after father many clothes money parents people water again half could would should who sure sugar eye hour move prove improve busy answer appear arrive believe bicycle breath build circle caught centre century decide describe different difficult early earth eight enough exercise famous favourite forward fruit group guard guide heard heart height history imagine important island learn length minute natural notice often opposite ordinary perhaps popular possible potatoes promise purpose quarter question regular remember sentence special straight strange strength surprise though through weight woman".split(" ")
    private val older = "accompany achieve aggressive amateur ancient apparent attached available average awkward bargain bruise category cemetery committee communicate community competition conscience controversy convenience criticise curiosity definite desperate determined develop dictionary disastrous embarrass environment equipment especially excellent existence explanation familiar foreign forty frequently government guarantee harass hindrance identity immediate individual interfere interrupt language leisure lightning marvellous mischievous muscle necessary neighbour nuisance occupy occur opportunity parliament persuade physical prejudice privilege profession programme pronunciation queue recognise recommend restaurant rhyme rhythm sacrifice secretary shoulder signature sincere soldier stomach sufficient suggest symbol system temperature thorough twelfth variety vegetable vehicle yacht".split(" ")
    private val lines1 = listOf("The dog ran fast.", "I can see a ship.", "We had a big cake.", "The sun is hot.", "A fish can swim.", "My cat is black.", "The bus is red.", "I like my school.", "Dad made some tea.", "The moon is bright.")
    private val lines2 = listOf("The bird built a nest.", "We heard a strange noise.", "My bicycle is bright red.", "It snowed all night long.", "The island was very quiet.", "A dolphin jumped up high.", "I believe in dragons.", "She found a golden key.", "The baker made warm bread.", "We walked to the beach.")
    private val lines3 = listOf("The knight rode at dawn.", "Lightning lit up the sky.", "My neighbour has a parrot.", "The yacht sailed away.", "An ancient castle stood here.", "The soldier stood so still.", "Thunder rumbled far away.", "We explored a hidden cave.", "The queue was very long.", "He recognised the old map.")
    private val bd = "bad bed bird dab bud band bend bold bread board body baby double bubble badge bridge birthday blood build cupboard dad dab did daddy odd desk dog rabbit ribbon robot rubber web tub cub crab bib bob dig lid red mud shed hidden middle".split(" ").distinct()
    val joins = "in un mi ai ch th sh ck ll tt ee ed ea an on ou oo oa wh wi ri ru ve re fa fr fl we ow or".split(" ")
    /** 0: five to seven. 1: seven to nine. 2: nine to eleven. */
    private fun names(from: Int, to: Int) = app.pics.asSequence().filter { it.group !in listOf("Letters", "Words", "Numbers", "My photos") }.map { Lang.t(it.name) }.filter { n -> n.all { it.isLetter() } }.map { if (Lang.code == "de") it else it.lowercase(java.util.Locale(Lang.code)) }.filter { it.length in from..to && Hand.knows(it) }.distinct().toList()
    fun words(age: Int) = if (Lang.code == "en") listOf(young, middle, older)[age] else names(intArrayOf(3, 4, 6)[age], intArrayOf(5, 7, 11)[age])
    fun sentences(age: Int) = if (Lang.code == "en") listOf(lines1, lines2, lines3)[age] else emptyList()
    fun mixed() = if (Lang.code == "en") bd else names(3, 7).filter { w -> w.any { it in "bdBD" } }
    private val file get() = File(app.host.dir, "spellings.txt")
    /** This week's spellings, typed in by a grown-up. */
    var spellings: List<String>
        get() = try { file.readLines().filter { Hand.knows(it) } } catch (e: Exception) { emptyList() }
        set(v) { file.writeText(v.joinToString("\n")) }
    /** Takes words however they are typed: with commas, on separate lines, or numbered. */
    fun read(s: String) = s.split(Regex("[,;\\n\\t]+")).map { it.trim().replace(Regex("^\\d+[.)]?\\s*"), "").replace(Regex("\\s+"), " ").take(26) }.filter { it.isNotEmpty() && Hand.knows(it) }.distinct().take(40)
    /** Pictures whose name starts with one of these letters, for the listening game. */
    fun starting(ch: Char) = app.pics.filter { it.group !in listOf("Letters", "Words", "Numbers", "My photos", "Patterns", "Shapes", "Faces") && !it.page && Lang.t(it.name).let { n -> !n.contains(' ') && n.lowercase().startsWith(ch) } }
}
