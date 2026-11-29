package com.music.lyrics

/**
 * Script romanization, written for this module.
 *
 * The public surface is the one lyrics consumers already call: a per-script
 * [Options] filter, the detection helpers, and one romanizer per script family
 * (`romanizeJapanese`, `romanizeKorean`, `romanizeCyrillic`) plus the generic
 * [romanize] entry point.
 *
 * The tables below are the standard readings of each script (Hepburn for kana,
 * the Revised Romanization syllable arithmetic for Hangul, one table per
 * Cyrillic orthography, and IAST-style readings for Devanagari and Gurmukhi).
 * They are data, not logic: the logic is a longest-match walk that keeps
 * punctuation, spacing and anything it does not know untouched.
 *
 * Nothing here throws: a line that cannot be converted is returned as it came.
 */
object LyricsRomanizer {

    /** Which script families the lyrics view may convert. */
    data class Options(
        val japanese: Boolean = true,
        val korean: Boolean = true,
        val chinese: Boolean = true,
        val russian: Boolean = true,
        val ukrainian: Boolean = true,
        val serbian: Boolean = true,
        val bulgarian: Boolean = true,
        val belarusian: Boolean = true,
        val kyrgyz: Boolean = true,
        val macedonian: Boolean = true,
        val hindi: Boolean = true,
        val punjabi: Boolean = true,
    ) {
        fun enabled(language: CyrillicLanguage): Boolean = when (language) {
            CyrillicLanguage.RUSSIAN -> russian
            CyrillicLanguage.UKRAINIAN -> ukrainian
            CyrillicLanguage.SERBIAN -> serbian
            CyrillicLanguage.BULGARIAN -> bulgarian
            CyrillicLanguage.BELARUSIAN -> belarusian
            CyrillicLanguage.KYRGYZ -> kyrgyz
            CyrillicLanguage.MACEDONIAN -> macedonian
        }
    }

    /** The Cyrillic orthographies this module can tell apart. */
    enum class CyrillicLanguage { RUSSIAN, UKRAINIAN, SERBIAN, BULGARIAN, BELARUSIAN, KYRGYZ, MACEDONIAN }

    /**
     * Converts [text] when it is written in a script [options] allows, and
     * returns it unchanged otherwise. The first script that matches wins, so a
     * mixed line is converted by the script it leads with.
     */
    fun romanize(text: String, options: Options = Options()): String {
        if (text.isBlank()) return text
        return try {
            when {
                options.korean && containsHangul(text) -> romanizeKorean(text)
                options.japanese && containsKana(text) -> romanizeJapanese(text)
                // No dictionary is bundled: hanzi stays as written.
                options.chinese && containsHan(text) -> text
                options.hindi && containsDevanagari(text) -> indic(text, DEVANAGARI)
                options.punjabi && containsGurmukhi(text) -> indic(text, GURMUKHI)
                containsCyrillic(text) -> {
                    val language = detectCyrillicLanguage(text)
                    val allowed = language != null && options.enabled(language)
                    val converted = romanizeCyrillic(text)
                    if (allowed && converted != null) converted else text
                }
                else -> text
            }
        } catch (_: RuntimeException) {
            text
        }
    }

    // --- detection -----------------------------------------------------------

    fun containsHangul(text: String) = text.any { it in '\uAC00'..'\uD7A3' || it in '\u1100'..'\u11FF' }

    fun containsKana(text: String) = text.any { it in '\u3040'..'\u309F' || it in '\u30A0'..'\u30FF' }

    fun containsHan(text: String) = text.any { it in '\u4E00'..'\u9FFF' }

    fun containsDevanagari(text: String) = text.any { it in '\u0900'..'\u097F' }

    fun containsGurmukhi(text: String) = text.any { it in '\u0A00'..'\u0A7F' }

    fun containsCyrillic(text: String) = text.any { it in '\u0400'..'\u04FF' }

    /**
     * The orthography [text] appears to be written in, or null when it carries
     * no Cyrillic (or only the one letter that also reads as Latin).
     */
    fun detectCyrillicLanguage(text: String): CyrillicLanguage? {
        val letters = text.filter { it in '\u0400'..'\u04FF' }
        if (letters.isEmpty()) return null
        if (letters.length == 1 && letters[0].lowercaseChar() == 'е') return null

        val lower = text.lowercase()
        return when {
            has(lower, UKRAINIAN_MARKERS) -> CyrillicLanguage.UKRAINIAN
            has(lower, SERBIAN_MARKERS) -> CyrillicLanguage.SERBIAN
            has(lower, MACEDONIAN_MARKERS) -> CyrillicLanguage.MACEDONIAN
            has(lower, KYRGYZ_MARKERS) -> CyrillicLanguage.KYRGYZ
            has(lower, BELARUSIAN_MARKERS) -> CyrillicLanguage.BELARUSIAN
            has(lower, BULGARIAN_MARKERS) -> CyrillicLanguage.BULGARIAN
            else -> CyrillicLanguage.RUSSIAN
        }
    }

    fun isRussian(text: String) = text.any { it in '\u0400'..'\u04FF' }

    private fun has(text: String, markers: Set<Char>) = text.any { it in markers }

    // --- Japanese ------------------------------------------------------------

    /** Kana to Hepburn romaji, lowercased. Unknown characters are kept. */
    fun romanizeJapanese(text: String): String {
        val out = StringBuilder(text.length * 2)
        var index = 0
        while (index < text.length) {
            val pair = if (index + 1 < text.length) text.substring(index, index + 2) else null
            val pairReading = pair?.let { KANA[it] }

            when {
                pairReading != null -> {
                    out.append(pairReading)
                    index += 2
                }

                text[index] == SOKUON -> {
                    // A small tsu doubles the consonant that starts the next kana.
                    val next = text.getOrNull(index + 1)
                    val reading = next?.let { KANA[it.toString()] } ?: next?.toString()
                    val consonant = reading?.firstOrNull { it.isLetter() }
                    if (consonant != null) out.append(consonant)
                    index += 1
                }

                text[index] == CHOONPU -> {
                    // Long-vowel mark: repeat the vowel the previous kana ended on.
                    val last = out.lastOrNull { it in VOWELS }
                    if (last != null) out.append(last)
                    index += 1
                }

                else -> {
                    out.append(KANA[text[index].toString()] ?: text[index])
                    index += 1
                }
            }
        }
        return out.toString().lowercase()
    }

    /** Katakana to romaji; an absent string converts to an empty one. */
    fun katakanaToRomaji(katakana: String?): String = katakana?.let(::romanizeJapanese).orEmpty()

    // --- Korean --------------------------------------------------------------

    /**
     * Hangul syllables to their Revised Romanization reading. A syllable is a
     * code point offset into three tables (initial, medial, final), so the walk
     * is arithmetic rather than a lookup of every block.
     */
    fun romanizeKorean(text: String): String {
        val out = StringBuilder(text.length * 2)
        for (char in text) {
            val offset = char.code - HANGUL_FIRST
            if (offset !in 0 until HANGUL_COUNT) {
                out.append(char)
                continue
            }
            val initial = offset / (MEDIALS * FINALS)
            val medial = (offset % (MEDIALS * FINALS)) / FINALS
            val final = offset % FINALS
            out.append(INITIALS[initial])
            out.append(MEDIALS_TABLE[medial])
            if (final != 0) out.append(FINALS_TABLE[final])
        }
        return out.toString()
    }

    // --- Cyrillic ------------------------------------------------------------

    /**
     * Cyrillic to Latin for the orthography the text appears to use, or null
     * when there is no Cyrillic to convert.
     */
    fun romanizeCyrillic(text: String): String? {
        val language = detectCyrillicLanguage(text) ?: return null
        val table = when (language) {
            CyrillicLanguage.RUSSIAN -> RUSSIAN
            CyrillicLanguage.UKRAINIAN -> UKRAINIAN
            CyrillicLanguage.SERBIAN -> SERBIAN
            CyrillicLanguage.BULGARIAN -> BULGARIAN
            CyrillicLanguage.BELARUSIAN -> BELARUSIAN
            CyrillicLanguage.KYRGYZ -> KYRGYZ
            CyrillicLanguage.MACEDONIAN -> MACEDONIAN
        }
        return words(text) { word ->
            when (language) {
                CyrillicLanguage.RUSSIAN -> russianWord(word, table)
                CyrillicLanguage.UKRAINIAN -> ukrainianWord(word, table)
                else -> walk(word, table)
            }
        }
    }

    /** Applies [convert] to each word and leaves the separators alone. */
    private fun words(text: String, convert: (String) -> String): String {
        val out = StringBuilder(text.length + 8)
        val buffer = StringBuilder()
        for (char in text) {
            if (char.isLetterOrDigit() || char == '\'' || char == '\u2019') {
                buffer.append(char)
            } else {
                if (buffer.isNotEmpty()) {
                    out.append(convert(buffer.toString()))
                    buffer.clear()
                }
                out.append(char)
            }
        }
        if (buffer.isNotEmpty()) out.append(convert(buffer.toString()))
        return out.toString()
    }

    /** Longest-match conversion: three characters first, then one. */
    private fun walk(word: String, table: Map<String, String>): String {
        val out = StringBuilder(word.length + 4)
        var index = 0
        while (index < word.length) {
            val three = if (index + 2 < word.length) word.substring(index, index + 3) else null
            val two = if (index + 1 < word.length) word.substring(index, index + 2) else null
            when {
                three != null && table.containsKey(three) -> {
                    out.append(table[three])
                    index += 3
                }
                two != null && table.containsKey(two) -> {
                    out.append(table[two])
                    index += 2
                }
                else -> {
                    val single = word[index].toString()
                    out.append(table[single] ?: single)
                    index += 1
                }
            }
        }
        return out.toString()
    }

    /** Russian: word-initial е reads "ye" unless the word is an -его form. */
    private fun russianWord(word: String, table: Map<String, String>): String {
        val first = word.first()
        val startsWithE = first == 'е' || first == 'Е'
        val ending = word.length >= 3 && (word.endsWith("его") || word.endsWith("ЕГО") ||
            word.endsWith("ого") || word.endsWith("ОГО"))
        if (!startsWithE || ending) return walk(word, table)
        val head = if (first == 'Е') "Ye" else "ye"
        return head + walk(word.drop(1), table)
    }

    /** Ukrainian: ю and я after a consonant read "iu" and "ia". */
    private fun ukrainianWord(word: String, table: Map<String, String>): String {
        val out = StringBuilder(word.length + 4)
        for ((index, char) in word.withIndex()) {
            val afterConsonant = index > 0 && word[index - 1].isLetter() && word[index - 1].lowercaseChar() !in CYRILLIC_VOWELS
            val contextual = if (afterConsonant) when (char) {
                'ю' -> "iu"
                'Ю' -> "Iu"
                'я' -> "ia"
                'Я' -> "Ia"
                else -> null
            } else {
                null
            }
            out.append(contextual ?: table[char.toString()] ?: char)
        }
        return out.toString()
    }

    // --- Devanagari / Gurmukhi ----------------------------------------------

    /**
     * Indic syllables: a consonant carries an inherent "a" unless a vowel sign
     * follows it, and the virama or a vowel sign replaces that "a".
     */
    private fun indic(text: String, table: Map<String, String>): String {
        val keys = table.keys.sortedByDescending { it.length }
        val out = StringBuilder(text.length + 8)
        var index = 0
        while (index < text.length) {
            val key = keys.firstOrNull { text.startsWith(it, index) }
            if (key == null) {
                out.append(text[index])
                index += 1
                continue
            }
            out.append(table.getValue(key))
            index += key.length
            val next = text.getOrNull(index)
            if (key[0].isIndicConsonant() && (next == null || !next.isIndicMark())) out.append('a')
        }
        return out.toString()
    }

    private fun Char.isIndicConsonant(): Boolean =
        this in '\u0915'..'\u0939' || this in '\u0958'..'\u095F' ||
            this in '\u0A15'..'\u0A39' || this in '\u0A59'..'\u0A5E'

    private fun Char.isIndicMark(): Boolean =
        this in '\u0900'..'\u0903' || this in '\u093A'..'\u094D' ||
            this in '\u0A00'..'\u0A03' || this in '\u0A3C'..'\u0A4D'

    // --- tables --------------------------------------------------------------

    /** Pairs of `glyph=reading` separated by spaces; `#` starts a comment. */
    private fun table(rows: String): Map<String, String> {
        val entries = LinkedHashMap<String, String>()
        for (line in rows.lineSequence()) {
            for (token in line.substringBefore('#').trim().split(' ')) {
                if (token.isEmpty() || !token.contains('=')) continue
                entries[token.substringBefore('=')] = token.substringAfter('=')
            }
        }
        return entries
    }

    private const val SOKUON = 'ッ'
    private const val CHOONPU = 'ー'
    private const val VOWELS = "aeiou"

    private val KANA: Map<String, String> = table(
        """
        # digraphs first (matched before the single kana they start with)
        キャ=kya キュ=kyu キョ=kyo
        シャ=sha シュ=shu ショ=sho
        チャ=cha チュ=chu チョ=cho
        ニャ=nya ニュ=nyu ニョ=nyo
        ヒャ=hya ヒュ=hyu ヒョ=hyo
        ミャ=mya ミュ=myu ミョ=myo
        リャ=rya リュ=ryu リョ=ryo
        ギャ=gya ギュ=gyu ギョ=gyo
        ジャ=ja ジュ=ju ジョ=jo
        ヂャ=ja ヂュ=ju ヂョ=jo
        ビャ=bya ビュ=byu ビョ=byo
        ピャ=pya ピュ=pyu ピョ=pyo
        ファ=fa フィ=fi フェ=fe フォ=fo フュ=fyu
        ティ=ti ディ=di トゥ=tu ドゥ=du
        ツァ=tsa ツィ=tsi ツェ=tse ツォ=tso
        ウィ=wi ウェ=we ウォ=wo
        ヴァ=va ヴィ=vi ヴェ=ve ヴォ=vo ヴ=vu
        シェ=she ジェ=je チェ=che ニェ=nye ヒェ=hye
        # singles
        ア=a イ=i ウ=u エ=e オ=o
        カ=ka キ=ki ク=ku ケ=ke コ=ko
        サ=sa シ=shi ス=su セ=se ソ=so
        タ=ta チ=chi ツ=tsu テ=te ト=to
        ナ=na ニ=ni ヌ=nu ネ=ne ノ=no
        ハ=ha ヒ=hi フ=fu ヘ=he ホ=ho
        マ=ma ミ=mi ム=mu メ=me モ=mo
        ヤ=ya ユ=yu ヨ=yo
        ラ=ra リ=ri ル=ru レ=re ロ=ro
        ワ=wa ヲ=o ン=n
        ガ=ga ギ=gi グ=gu ゲ=ge ゴ=go
        ザ=za ジ=ji ズ=zu ゼ=ze ゾ=zo
        ダ=da ヂ=ji ヅ=zu デ=de ド=do
        バ=ba ビ=bi ブ=bu ベ=be ボ=bo
        パ=pa ピ=pi プ=pu ペ=pe ポ=po
        ァ=a ィ=i ゥ=u ェ=e ォ=o ャ=ya ュ=yu ョ=yo ヮ=wa
        # hiragana
        あ=a い=i う=u え=e お=o
        か=ka き=ki く=ku け=ke こ=ko
        さ=sa し=shi す=su せ=se そ=so
        た=ta ち=chi つ=tsu て=te と=to
        な=na に=ni ぬ=nu ね=ne の=no
        は=ha ひ=hi ふ=fu へ=he ほ=ho
        ま=ma み=mi む=mu め=me も=mo
        や=ya ゆ=yu よ=yo
        ら=ra り=ri る=ru れ=re ろ=ro
        わ=wa を=o ん=n
        が=ga ぎ=gi ぐ=gu げ=ge ご=go
        ざ=za じ=ji ず=zu ぜ=ze ぞ=zo
        だ=da ぢ=ji づ=zu で=de ど=do
        ば=ba び=bi ぶ=bu べ=be ぼ=bo
        ぱ=pa ぴ=pi ぷ=pu ぺ=pe ぽ=po
        ぁ=a ぃ=i ぅ=u ぇ=e ぉ=o ゃ=ya ゅ=yu ょ=yo
        きゃ=kya きゅ=kyu きょ=kyo しゃ=sha しゅ=shu しょ=sho
        ちゃ=cha ちゅ=chu ちょ=cho にゃ=nya にゅ=nyu にょ=nyo
        ひゃ=hya ひゅ=hyu ひょ=hyo みゃ=mya みゅ=myu みょ=myo
        りゃ=rya りゅ=ryu りょ=ryo ぎゃ=gya ぎゅ=gyu ぎょ=gyo
        じゃ=ja じゅ=ju じょ=jo びゃ=bya びゅ=byu びょ=byo
        ぴゃ=pya ぴゅ=pyu ぴょ=pyo ゔ=vu
        """
    )

    private const val HANGUL_FIRST = 0xAC00
    private const val HANGUL_COUNT = 11172
    private const val MEDIALS = 21
    private const val FINALS = 28

    private val INITIALS = arrayOf(
        "g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "",
        "j", "jj", "ch", "k", "t", "p", "h"
    )

    private val MEDIALS_TABLE = arrayOf(
        "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae",
        "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i"
    )

    private val FINALS_TABLE = arrayOf(
        "", "k", "k", "k", "n", "n", "n", "t", "l", "l", "l", "l", "l",
        "l", "l", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k",
        "t", "p", "t"
    )

    private val CYRILLIC_VOWELS = "аеёиоуыэюяіїєАЕЁИОУЫЭЮЯІЇЄ"

    private const val SHARED_CYRILLIC = """
        # letters every orthography shares
        а=a б=b в=v г=g д=d е=e ж=zh з=z и=i й=y к=k л=l м=m н=n
        о=o п=p р=r с=s т=t у=u ф=f х=kh ц=ts ч=ch ш=sh щ=shch ъ=' ы=y ь='
        э=e ю=yu я=ya
        А=A Б=B В=V Г=G Д=D Е=E Ж=Zh З=Z И=I Й=Y К=K Л=L М=M Н=N
        О=O П=P Р=R С=S Т=T У=U Ф=F Х=Kh Ц=Ts Ч=Ch Ш=Sh Щ=Shch Ъ=' Ы=Y Ь='
        Э=E Ю=Yu Я=Ya
    """

    // е is the only Russian letter that changes with position, and the -его and
    // -ого endings change with the word: the three-letter readings win because
    // the walk tries the longest key first.
    private val RUSSIAN: Map<String, String> = table("$SHARED_CYRILLIC\nё=yo Ё=Yo его=evo ЕГО=Evo ого=ovo ОГО=Ovo")

    private val UKRAINIAN: Map<String, String> = table(
        """
        $SHARED_CYRILLIC
        ґ=g Ґ=G г=h Г=H і=i І=I ї=yi Ї=Yi є=ye Є=Ye
        """
    )

    private val SERBIAN: Map<String, String> = table(
        """
        # Serbian writes j, lj, nj and dž as single letters
        а=a б=b в=v г=g д=d ђ=đ е=e ж=ž з=z и=i ј=j к=k л=l љ=lj м=m
        н=n њ=nj о=o п=p р=r с=s т=t ћ=ć у=u ф=f х=h ц=c ч=č џ=dž ш=š
        А=A Б=B В=V Г=G Д=D Ђ=Đ Е=E Ж=Ž З=Z И=I Ј=J К=K Л=L Љ=Lj М=M
        Н=N Њ=Nj О=O П=P Р=R С=S Т=T Ћ=Ć У=U Ф=F Х=H Ц=C Ч=Č Џ=Dž Ш=Š
        """
    )

    private val BULGARIAN: Map<String, String> = table(
        """
        $SHARED_CYRILLIC
        ъ=a Ъ=A
        """
    )

    private val BELARUSIAN: Map<String, String> = table(
        """
        $SHARED_CYRILLIC
        і=i І=I ў=u Ў=U
        """
    )

    private val KYRGYZ: Map<String, String> = table(
        """
        $SHARED_CYRILLIC
        ң=ng Ң=Ng ө=ö Ө=Ö ү=ü Ү=Ü
        """
    )

    private val MACEDONIAN: Map<String, String> = table(
        """
        $SHARED_CYRILLIC
        ѓ=gj Ѓ=Gj ќ=kj Ќ=Kj ѕ=dz Ѕ=Dz џ=dž Џ=Dž ј=j Ј=J
        """
    )

    private val UKRAINIAN_MARKERS = setOf('і', 'ї', 'є', 'ґ')
    private val SERBIAN_MARKERS = setOf('љ', 'њ', 'ђ', 'ћ', 'џ', 'ј')
    private val MACEDONIAN_MARKERS = setOf('ѓ', 'ќ', 'ѕ')
    private val KYRGYZ_MARKERS = setOf('ң', 'ө', 'ү')
    private val BELARUSIAN_MARKERS = setOf('ў')
    private val BULGARIAN_MARKERS = setOf('ъ', 'щ')

    private val DEVANAGARI: Map<String, String> = table(
        """
        # vowels
        अ=a आ=aa इ=i ई=ii उ=u ऊ=uu ऋ=ri ए=e ऐ=ai ओ=o औ=au
        # vowel signs
        ा=aa ि=i ी=ii ु=u ू=uu ृ=ri े=e ै=ai ो=o ौ=au
        # consonants
        क=k ख=kh ग=g घ=gh ङ=ng
        च=ch छ=chh ज=j झ=jh ञ=ny
        ट=t ठ=th ड=d ढ=dh ण=n
        त=t थ=th द=d ध=dh न=n
        प=p फ=ph ब=b भ=bh म=m
        य=y र=r ल=l व=v श=sh ष=sh स=s ह=h
        # marks
        ं=n ः=h ्= ़= ॅ= ॉ=o
        # punctuation and digits
        ०=0 १=1 २=2 ३=3 ४=4 ५=5 ६=6 ७=7 ८=8 ९=9
        """
    )

    private val GURMUKHI: Map<String, String> = table(
        """
        # vowels
        ਅ=a ਆ=aa ਇ=i ਈ=ii ਉ=u ਊ=uu ਏ=e ਐ=ai ਓ=o ਔ=au
        # vowel signs
        ਾ=aa ਿ=i ੀ=ii ੁ=u ੂ=uu ੇ=e ੈ=ai ੋ=o ੌ=au
        # consonants
        ਕ=k ਖ=kh ਗ=g ਘ=gh ਙ=ng
        ਚ=ch ਛ=chh ਜ=j ਝ=jh ਞ=ny
        ਟ=t ਠ=th ਡ=d ਢ=dh ਣ=n
        ਤ=t ਥ=th ਦ=d ਧ=dh ਨ=n
        ਪ=p ਫ=ph ਬ=b ਭ=bh ਮ=m
        ਯ=y ਰ=r ਲ=l ਵ=v ਸ਼=sh ਸ=s ਹ=h
        # marks
        ਂ=n ੍= ਼=
        # digits
        ੦=0 ੧=1 ੨=2 ੩=3 ੪=4 ੫=5 ੬=6 ੭=7 ੮=8 ੯=9
        """
    )
}
