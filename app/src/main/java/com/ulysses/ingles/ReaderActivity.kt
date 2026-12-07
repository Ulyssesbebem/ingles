package com.ulysses.ingles

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.BackgroundColorSpan
import android.text.style.ClickableSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import java.util.Locale

class ReaderActivity : Activity(), TextToSpeech.OnInitListener {

    private enum class Screen { LIBRARY, STORY, VOCAB, CARDS }

    private lateinit var vocab: Vocab
    private lateinit var progress: Progress
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var translator: Translator? = null
    private var modelReady = false
    private var screen = Screen.LIBRARY

    // história aberta
    private var story: Story? = null
    private var paragraphs: List<ParsedParagraph> = emptyList()
    private val glossary = HashMap<String, String>()
    private val paraViews = ArrayList<TextView>()
    private var scroll: ScrollView? = null
    private var reading = false
    private var slow = false
    private var readBtn: TextView? = null
    private var slowBtn: TextView? = null
    private var selPara = -1
    private var selStart = -1
    private var selEnd = -1
    private var lookupToken = 0
    private var currentWord = ""
    private var currentTranslation = ""

    // painel da palavra
    private lateinit var panel: LinearLayout
    private lateinit var panelWord: TextView
    private lateinit var panelTr: TextView
    private lateinit var panelSentence: TextView
    private lateinit var learnBtn: TextView

    companion object {
        private val BG = 0xFF0F1115.toInt()
        private val PANEL = 0xFF1C1F27.toInt()
        private val BTN = 0xFF282C37.toInt()
        private val ACCENT = 0xFF3D7BFF.toInt()
        private val PURPLE = 0xFF8E5CF6.toInt()
        private val GREEN = 0xFF2ECC71.toInt()
        private val YELLOW = 0xFFF5B942.toInt()
        private val TEXT = 0xFFE9EBF0.toInt()
        private val MUTED = 0xFF9AA0AE.toInt()
        private val LEARN_BG = 0x55F5B942
        private val SEL_BG = 0xAAE07B39.toInt()
        private val READING_BG = 0xFF181C26.toInt()
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }

    // ---------------- ciclo de vida ----------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vocab = Vocab(this)
        progress = Progress(this)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        tts = TextToSpeech(this, this)
        showLibrary()
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        ttsReady = (tts?.setLanguage(Locale.US) ?: -2) >= 0
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == null || !utteranceId.startsWith("p")) return
                val i = utteranceId.substring(1).toIntOrNull() ?: return
                runOnUiThread { highlightPara(i) }
            }
            override fun onDone(utteranceId: String?) {
                if (utteranceId == "p${paragraphs.size - 1}") runOnUiThread { stopReading() }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {}
        })
    }

    override fun onPause() {
        super.onPause()
        stopReading()
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.shutdown()
        translator?.close()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when (screen) {
            Screen.STORY, Screen.VOCAB -> showLibrary()
            Screen.CARDS -> showVocab()
            Screen.LIBRARY -> super.onBackPressed()
        }
    }

    // ---------------- biblioteca ----------------

    private fun showLibrary() {
        screen = Screen.LIBRARY
        stopReading()
        val root = column()
        root.addView(topBar("Histórias") { finish() })
        root.addView(TextView(this).apply {
            text = "Leia, ouça e toque em qualquer palavra para ver a tradução."
            setTextColor(MUTED); textSize = 15f
            setPadding(0, dp(6), 0, 0)
        })
        add(root, bigButton("⭐  Minhas palavras (${vocab.words.size})", BTN) { showVocab() }, 16)

        root.addView(section("Fácil"))
        for (s in Stories.all.filter { it.level == "Fácil" }) add(root, storyCard(s), 10)
        root.addView(section("Médio"))
        for (s in Stories.all.filter { it.level == "Médio" }) add(root, storyCard(s), 10)
        setScreen(root)
    }

    private fun storyCard(s: Story): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = pressable(PANEL)
        setPadding(dp(16), dp(14), dp(16), dp(14))
        isClickable = true
        setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            openStory(s)
        }
        addView(TextView(context).apply {
            text = (if (vocab.isFinished(s.id)) "✓ " else "") + s.title
            setTextColor(if (vocab.isFinished(s.id)) GREEN else Color.WHITE)
            textSize = 18f; typeface = Typeface.DEFAULT_BOLD
        })
        addView(TextView(context).apply {
            text = "${s.titlePt} · ${s.author}"
            setTextColor(MUTED); textSize = 13f
        })
        addView(TextView(context).apply {
            text = "📖 ${Stories.minutes(s)} min   ·   ✨ ${Stories.keywordCount(s)} palavras-chave"
            setTextColor(MUTED); textSize = 13f
            setPadding(0, dp(6), 0, 0)
        })
    }

    // ---------------- leitura ----------------

    private fun openStory(s: Story) {
        screen = Screen.STORY
        story = s
        glossary.clear()
        paragraphs = s.paragraphs.map { Stories.parse(it, glossary) }
        selPara = -1
        paraViews.clear()

        val content = column()
        content.addView(topBar(s.title) { showLibrary() })
        content.addView(TextView(this).apply {
            text = "${s.titlePt} · ${s.author}"
            setTextColor(MUTED); textSize = 14f
            setPadding(0, dp(4), 0, 0)
        })
        readBtn = button("▶ Ouvir a história", PURPLE, 15f) { toggleReading() }
        slowBtn = button("🐢 Devagar", BTN, 15f) { toggleSlow() }
        add(content, row(46, readBtn!!, slowBtn!!), 14)
        content.addView(TextView(this).apply {
            text = "Toque em qualquer palavra para traduzir. As palavras em negrito são as principais."
            setTextColor(MUTED); textSize = 13f
            setPadding(0, dp(12), 0, dp(4))
        })

        paragraphs.forEachIndexed { i, _ ->
            val tv = TextView(this).apply {
                setTextColor(TEXT)
                textSize = 20f
                typeface = Typeface.SERIF
                setLineSpacing(0f, 1.35f)
                setPadding(dp(8), dp(10), dp(8), dp(10))
                movementMethod = LinkMovementMethod.getInstance()
                highlightColor = Color.TRANSPARENT
                background = rounded(Color.TRANSPARENT, 12)
            }
            paraViews.add(tv)
            content.addView(tv, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4) })
            render(i)
        }

        add(content, bigButton(if (vocab.isFinished(s.id)) "✓ História lida" else "✓ Terminei a história", GREEN) {
            vocab.finish(s.id)
            progress.markToday()
            toast("Boa! História concluída 🎉")
            showLibrary()
        }, 24)
        content.addView(View(this), LinearLayout.LayoutParams(MATCH, dp(260)))

        // painel da palavra, preso embaixo
        panel = buildPanel()
        val sv = ScrollView(this).apply {
            setBackgroundColor(BG)
            isFillViewport = true
            addView(content)
        }
        scroll = sv
        val frame = FrameLayout(this).apply { setBackgroundColor(BG) }
        frame.addView(sv, FrameLayout.LayoutParams(MATCH, MATCH))
        frame.addView(panel, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
        setContentView(frame)
    }

    private fun render(i: Int) {
        val p = paragraphs[i]
        val span = SpannableString(p.text)
        for (k in p.keys) {
            span.setSpan(StyleSpan(Typeface.BOLD), k.first, k.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        for (m in Stories.wordRegex.findAll(p.text)) {
            val start = m.range.first
            val end = m.range.last + 1
            val word = m.value.lowercase()
            if (vocab.isLearning(word)) {
                span.setSpan(BackgroundColorSpan(LEARN_BG), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (i == selPara && start == selStart) {
                span.setSpan(BackgroundColorSpan(SEL_BG), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            span.setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) = onWordTap(i, start, end)
                override fun updateDrawState(ds: TextPaint) {
                    ds.isUnderlineText = false
                    ds.color = TEXT
                }
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        paraViews[i].text = span
    }

    private fun onWordTap(i: Int, start: Int, end: Int) {
        val old = selPara
        selPara = i; selStart = start; selEnd = end
        if (old >= 0 && old != i) render(old)
        render(i)

        val word = paragraphs[i].text.substring(start, end)
        val key = word.lowercase()
        currentWord = key
        currentTranslation = ""
        panelWord.text = word
        panelSentence.visibility = View.GONE
        learnBtn.text = if (vocab.isLearning(key)) "⭐ Salva" else "⭐ Aprender"
        panel.visibility = View.VISIBLE
        if (!reading) speak(word, "w")

        val known = glossary[key] ?: vocab.words[key]?.takeIf { it.isNotBlank() }
        if (known != null) {
            showTranslation(known)
        } else {
            val token = ++lookupToken
            panelTr.setTextColor(MUTED)
            panelTr.text = if (modelReady) "Traduzindo…" else "Preparando o dicionário… (só na primeira vez, precisa de internet)"
            translate(word) { tr ->
                if (token != lookupToken) return@translate
                if (tr == null) {
                    panelTr.setTextColor(MUTED)
                    panelTr.text = "Não consegui traduzir agora. Confira a internet e toque de novo."
                } else showTranslation(tr)
            }
        }
    }

    private fun showTranslation(tr: String) {
        currentTranslation = tr
        panelTr.setTextColor(Color.WHITE)
        panelTr.text = tr
    }

    private fun translateSentence() {
        if (selPara < 0) return
        val text = paragraphs[selPara].text
        var a = selStart
        while (a > 0 && text[a - 1] !in ".!?") a--
        var b = selEnd
        while (b < text.length && text[b] !in ".!?") b++
        if (b < text.length) b++
        while (b < text.length && text[b] == '"') b++
        val sentence = text.substring(a, b).trim().trim('"').trim()
        panelSentence.visibility = View.VISIBLE
        panelSentence.text = "Traduzindo a frase…"
        val token = ++lookupToken
        translate(sentence) { tr ->
            if (token != lookupToken) return@translate
            panelSentence.text = if (tr == null) "Não consegui traduzir a frase agora." else "“$sentence”\n→ $tr"
        }
    }

    private fun buildPanel(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.GONE
        elevation = dp(12).toFloat()
        background = GradientDrawable().apply {
            setColor(PANEL)
            cornerRadii = FloatArray(8) { i -> if (i < 4) dp(22).toFloat() else 0f }
        }
        setPadding(dp(20), dp(16), dp(20), dp(22))
        isClickable = true

        val top = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        panelWord = TextView(context).apply {
            setTextColor(Color.WHITE); textSize = 26f; typeface = Typeface.DEFAULT_BOLD
        }
        top.addView(panelWord, LinearLayout.LayoutParams(0, WRAP, 1f))
        top.addView(button("🔊", BTN, 20f) {
            stopReading()
            speak(panelWord.text.toString(), "w")
        }, LinearLayout.LayoutParams(dp(52), dp(44)))
        top.addView(button("✕", BTN, 16f) { closePanel() },
            LinearLayout.LayoutParams(dp(44), dp(44)).apply { leftMargin = dp(8) })
        addView(top)

        panelTr = TextView(context).apply { setTextColor(Color.WHITE); textSize = 20f; setPadding(0, dp(6), 0, 0) }
        addView(panelTr)
        panelSentence = TextView(context).apply {
            setTextColor(MUTED); textSize = 15f; setPadding(0, dp(10), 0, 0); visibility = View.GONE
        }
        addView(panelSentence)

        learnBtn = button("⭐ Aprender", YELLOW, 15f) { learnCurrent() }.apply { setTextColor(Color.BLACK) }
        val buttons = row(48,
            button("Traduzir frase", BTN, 14f) { translateSentence() },
            button("Sei ✓", GREEN, 15f) { knowCurrent() },
            learnBtn
        )
        addView(buttons, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14) })
    }

    private fun closePanel() {
        panel.visibility = View.GONE
        val old = selPara
        selPara = -1
        if (old >= 0) render(old)
    }

    private fun learnCurrent() {
        if (currentWord.isEmpty()) return
        vocab.add(currentWord, currentTranslation)
        progress.markToday()
        learnBtn.text = "⭐ Salva"
        toast("\"$currentWord\" foi para Minhas palavras")
        for (i in paragraphs.indices) render(i)
    }

    private fun knowCurrent() {
        if (currentWord.isEmpty()) return
        vocab.markKnown(currentWord)
        progress.markToday()
        closePanel()
        for (i in paragraphs.indices) render(i)
    }

    // ---------------- ouvir ----------------

    private fun toggleReading() {
        if (reading) { stopReading(); return }
        val t = tts
        if (t == null || !ttsReady) {
            toast("A voz em inglês não está disponível neste celular.")
            return
        }
        reading = true
        readBtn?.text = "⏸ Parar"
        t.setSpeechRate(if (slow) 0.6f else 0.85f)
        paragraphs.forEachIndexed { i, p ->
            t.speak(p.text, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "p$i")
        }
    }

    private fun toggleSlow() {
        slow = !slow
        slowBtn?.text = if (slow) "🐢 Devagar ✓" else "🐢 Devagar"
        if (reading) { stopReading(); toggleReading() }
    }

    private fun stopReading() {
        if (reading) tts?.stop()
        reading = false
        readBtn?.text = "▶ Ouvir a história"
        highlightPara(-1)
    }

    private fun highlightPara(index: Int) {
        paraViews.forEachIndexed { i, v ->
            (v.background as? GradientDrawable)?.setColor(if (i == index) READING_BG else Color.TRANSPARENT)
        }
        if (index >= 0 && index < paraViews.size) {
            val v = paraViews[index]
            scroll?.post { scroll?.smoothScrollTo(0, maxOf(0, v.top - dp(60))) }
        }
    }

    private fun speak(text: String, id: String) {
        val t = tts ?: return
        if (!ttsReady) return
        t.setSpeechRate(if (slow) 0.6f else 0.85f)
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    // ---------------- tradução (ML Kit, funciona offline depois de baixar) ----------------

    private fun translate(text: String, cb: (String?) -> Unit) {
        val tr = translator ?: Translation.getClient(
            TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.PORTUGUESE)
                .build()
        ).also { translator = it }

        val run = {
            tr.translate(text)
                .addOnSuccessListener { cb(it) }
                .addOnFailureListener { cb(null) }
        }
        if (modelReady) {
            run()
        } else {
            tr.downloadModelIfNeeded(DownloadConditions.Builder().build())
                .addOnSuccessListener { modelReady = true; run() }
                .addOnFailureListener { cb(null) }
        }
    }

    // ---------------- minhas palavras ----------------

    private fun showVocab() {
        screen = Screen.VOCAB
        stopReading()
        val root = column()
        root.addView(topBar("Minhas palavras") { showLibrary() })
        root.addView(TextView(this).apply {
            text = "${vocab.words.size} para aprender · ${vocab.knownCount()} que você já sabe"
            setTextColor(MUTED); textSize = 14f
            setPadding(0, dp(6), 0, 0)
        })
        if (vocab.words.isEmpty()) {
            root.addView(TextView(this).apply {
                text = "Nenhuma palavra ainda.\n\nNas histórias, toque numa palavra e depois em ⭐ Aprender para guardar aqui."
                setTextColor(MUTED); textSize = 16f; gravity = Gravity.CENTER
                setPadding(dp(10), dp(60), dp(10), 0)
            })
        } else {
            add(root, bigButton("🃏  Treinar com cartões", PURPLE) { startCards() }, 16)
            for ((word, tr) in vocab.words.entries.reversed()) {
                val line = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = rounded(PANEL)
                    setPadding(dp(16), dp(10), dp(10), dp(10))
                }
                val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                texts.addView(TextView(this).apply {
                    text = word; setTextColor(Color.WHITE); textSize = 18f; typeface = Typeface.DEFAULT_BOLD
                })
                texts.addView(TextView(this).apply {
                    text = tr.ifBlank { "—" }; setTextColor(MUTED); textSize = 15f
                })
                line.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f))
                line.addView(button("🔊", BTN, 18f) { speak(word, "w") }, LinearLayout.LayoutParams(dp(48), dp(42)))
                line.addView(button("✕", BTN, 15f) {
                    vocab.remove(word)
                    showVocab()
                }, LinearLayout.LayoutParams(dp(42), dp(42)).apply { leftMargin = dp(8) })
                add(root, line, 8)
            }
        }
        setScreen(root)
    }

    // ---------------- cartões ----------------

    private var cards: List<Pair<String, String>> = emptyList()
    private var cardIndex = 0

    private fun startCards() {
        cards = vocab.words.entries.map { it.key to it.value }.shuffled()
        cardIndex = 0
        showCard()
    }

    private fun showCard() {
        screen = Screen.CARDS
        if (cardIndex >= cards.size) {
            toast("Rodada concluída! 👏")
            showVocab()
            return
        }
        val (word, tr) = cards[cardIndex]
        val root = column()
        root.addView(topBar("Cartão ${cardIndex + 1} de ${cards.size}") { showVocab() })

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = rounded(PANEL)
            setPadding(dp(20), dp(40), dp(20), dp(40))
        }
        card.addView(TextView(this).apply {
            text = word; setTextColor(Color.WHITE); textSize = 34f
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        })
        val answer = TextView(this).apply {
            text = tr.ifBlank { "(sem tradução salva)" }
            setTextColor(YELLOW); textSize = 22f; gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, 0)
            visibility = View.INVISIBLE
        }
        card.addView(answer)
        add(root, card, 18)
        add(root, row(50, button("🔊 Ouvir", BTN, 16f) { speak(word, "w") }), 12)

        val actions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val showBtn = bigButton("Mostrar tradução", ACCENT) {}
        val judge = row(56,
            button("Ainda não", BTN, 16f) { cardIndex++; showCard() },
            button("Já sei ✓", GREEN, 16f) {
                vocab.markKnown(word)
                progress.markToday()
                cardIndex++
                showCard()
            }
        )
        judge.visibility = View.GONE
        showBtn.setOnClickListener {
            answer.visibility = View.VISIBLE
            showBtn.visibility = View.GONE
            judge.visibility = View.VISIBLE
        }
        actions.addView(showBtn)
        actions.addView(judge)
        add(root, actions, 22)
        setScreen(root)
        speak(word, "w")
    }

    // ---------------- componentes ----------------

    private fun topBar(title: String, onBack: () -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(button("←", BTN, 18f, onBack), LinearLayout.LayoutParams(dp(44), dp(40)))
        addView(TextView(context).apply {
            text = title; setTextColor(Color.WHITE); textSize = 20f; typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, WRAP, 1f))
    }

    private fun column(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(18), dp(18), dp(32))
    }

    private fun setScreen(root: View) {
        scroll = null
        paraViews.clear()
        setContentView(ScrollView(this).apply {
            setBackgroundColor(BG)
            isFillViewport = true
            addView(root)
        })
    }

    private fun add(root: LinearLayout, v: View, top: Int = 10) {
        root.addView(v, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(top) })
    }

    private fun section(title: String) = TextView(this).apply {
        text = title.uppercase()
        setTextColor(MUTED)
        textSize = 12f
        letterSpacing = 0.08f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(2), dp(24), 0, 0)
    }

    private fun button(label: String, color: Int, size: Float, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            textSize = size
            background = pressable(color)
            isClickable = true
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                onClick()
            }
        }

    private fun bigButton(label: String, color: Int, onClick: () -> Unit): TextView =
        button(label, color, 17f, onClick).apply {
            typeface = Typeface.DEFAULT_BOLD
            minHeight = dp(56)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }

    private fun row(height: Int, vararg views: View): LinearLayout {
        val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        views.forEachIndexed { i, v ->
            r.addView(v, LinearLayout.LayoutParams(0, dp(height), 1f).apply { if (i > 0) leftMargin = dp(10) })
        }
        return r
    }

    private fun rounded(color: Int, radiusDp: Int = 16) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
    }

    private fun pressable(color: Int): StateListDrawable {
        fun mix(x: Int) = x + ((255 - x) * 0.2f).toInt()
        val light = Color.rgb(mix(Color.red(color)), mix(Color.green(color)), mix(Color.blue(color)))
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), rounded(light))
            addState(intArrayOf(), rounded(color))
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
}
