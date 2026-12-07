package com.ulysses.ingles

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var progress: Progress
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var recognizer: SpeechRecognizer? = null
    private var listening = false

    // estado da aula
    private var onHome = true
    private var lessonTitle = ""
    private var lesson: List<Phrase> = emptyList()
    private var lessonFactory: () -> List<Phrase> = { emptyList() }
    private var translateMode = false
    private var index = 0
    private var attempted = false
    private val hits = HashSet<String>()

    // views da aula
    private lateinit var mainText: TextView
    private lateinit var subText: TextView
    private lateinit var heardText: TextView
    private lateinit var scoreText: TextView
    private lateinit var micButton: TextView
    private lateinit var micLabel: TextView
    private lateinit var revealButton: TextView

    companion object {
        private val BG = 0xFF0F1115.toInt()
        private val PANEL = 0xFF1C1F27.toInt()
        private val BTN = 0xFF282C37.toInt()
        private val ACCENT = 0xFF3D7BFF.toInt()
        private val GREEN = 0xFF2ECC71.toInt()
        private val RED = 0xFFFF5A5A.toInt()
        private val YELLOW = 0xFFF5B942.toInt()
        private val MUTED = 0xFF9AA0AE.toInt()
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        private const val LESSON_SIZE = 8
        private const val REQ_MIC = 7
    }

    // ---------------- ciclo de vida ----------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        progress = Progress(this)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        tts = TextToSpeech(this, this)
        showHome()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val r = tts?.setLanguage(Locale.US) ?: -2
            ttsReady = r >= 0
            if (ttsReady && !onHome && !translateMode && lesson.isNotEmpty()) speak(lesson[index].en, false)
        }
    }

    override fun onRestart() {
        super.onRestart()
        if (onHome) showHome()
    }

    override fun onPause() {
        super.onPause()
        stopListening()
        tts?.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.shutdown()
        recognizer?.destroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!onHome) showHome() else super.onBackPressed()
    }

    // ---------------- início ----------------

    private fun showHome() {
        onHome = true
        stopListening()
        tts?.stop()
        val root = column()

        root.addView(TextView(this).apply {
            text = "Inglês"
            setTextColor(Color.WHITE)
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = if (progress.studiedToday()) "Treino de hoje feito. Mandou bem!" else "Bora treinar hoje? Uns 10 minutos já ajudam."
            setTextColor(MUTED)
            textSize = 15f
        })

        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stats.addView(statCard("🔥 ${progress.streak()}", "dias seguidos"), LinearLayout.LayoutParams(0, WRAP, 1f))
        stats.addView(
            statCard("✅ ${progress.masteredCount(Content.all)}", "de ${Content.all.size} frases"),
            LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(10) }
        )
        add(root, stats, 18)

        add(root, bigButton("📖  Ler histórias", 0xFF8E5CF6.toInt()) {
            startActivity(Intent(this, ReaderActivity::class.java))
        }, 18)

        val next = Content.categories.firstOrNull { progress.masteredCount(it.phrases) < it.phrases.size }
            ?: Content.categories.first()
        add(root, bigButton("▶  Continuar: ${next.title}", ACCENT) {
            startLesson(next.title, false) { pick(next) }
        }, 18)

        val weak = progress.weak()
        if (weak.isNotEmpty()) {
            add(root, bigButton("🔁  Revisar o que errei (${weak.size})", BTN) {
                startLesson("Revisão", false) { progress.weak().take(LESSON_SIZE) }
            })
        }
        add(root, bigButton("🇧🇷 → 🇺🇸  Desafio: fale em inglês", BTN) {
            startLesson("Desafio", true) {
                val pool = progress.practiced()
                (if (pool.size >= 5) pool else Content.categories.first().phrases).shuffled().take(LESSON_SIZE)
            }
        })

        root.addView(section("Aulas"))
        for (cat in Content.categories) add(root, categoryCard(cat), 10)

        root.addView(TextView(this).apply {
            text = "Uma frase fica dominada quando você acerta 80% ou mais duas vezes."
            setTextColor(MUTED)
            textSize = 12f
            setPadding(0, dp(18), 0, 0)
        })
        setScreen(root)
    }

    private fun pick(cat: Category): List<Phrase> {
        val open = cat.phrases.filter { !progress.mastered(it.id) }
        val done = cat.phrases.filter { progress.mastered(it.id) }.shuffled()
        return (open + done).take(LESSON_SIZE)
    }

    private fun statCard(big: String, small: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(PANEL)
        setPadding(dp(16), dp(14), dp(16), dp(14))
        addView(TextView(context).apply {
            text = big; setTextColor(Color.WHITE); textSize = 24f; typeface = Typeface.DEFAULT_BOLD
        })
        addView(TextView(context).apply { text = small; setTextColor(MUTED); textSize = 13f })
    }

    private fun categoryCard(cat: Category): View {
        val done = progress.masteredCount(cat.phrases)
        val total = cat.phrases.size
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pressable(PANEL)
            setPadding(dp(16), dp(14), dp(12), dp(14))
            isClickable = true
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                startLesson(cat.title, false) { pick(cat) }
            }
        }
        card.addView(TextView(this).apply { text = cat.emoji; textSize = 26f },
            LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(14) })
        val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        info.addView(TextView(this).apply {
            text = cat.title; setTextColor(Color.WHITE); textSize = 17f; typeface = Typeface.DEFAULT_BOLD
        })
        info.addView(TextView(this).apply {
            text = if (done == total) "Tudo dominado! 🏆" else "$done de $total dominadas"
            setTextColor(MUTED); textSize = 13f
        })
        info.addView(progressBar(done, total), LinearLayout.LayoutParams(MATCH, dp(5)).apply { topMargin = dp(8) })
        card.addView(info, LinearLayout.LayoutParams(0, WRAP, 1f))
        card.addView(smallButton("🇧🇷→🇺🇸") {
            startLesson("${cat.title}: fale em inglês", true) { cat.phrases.shuffled().take(LESSON_SIZE) }
        }, LinearLayout.LayoutParams(dp(78), dp(40)).apply { leftMargin = dp(10) })
        return card
    }

    private fun progressBar(done: Int, total: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        background = rounded(BTN, 3)
        val filled = View(context).apply { background = rounded(GREEN, 3) }
        addView(filled, LinearLayout.LayoutParams(0, MATCH, done.toFloat()))
        addView(View(context), LinearLayout.LayoutParams(0, MATCH, (total - done).toFloat()))
    }

    // ---------------- aula ----------------

    private fun startLesson(title: String, translate: Boolean, factory: () -> List<Phrase>) {
        val list = factory()
        if (list.isEmpty()) return
        lessonTitle = title
        lessonFactory = factory
        translateMode = translate
        lesson = list
        index = 0
        hits.clear()
        onHome = false
        showPhrase()
    }

    private fun showPhrase() {
        stopListening()
        attempted = false
        val p = lesson[index]
        val root = column()

        // topo
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(smallButton("✕") { showHome() }, LinearLayout.LayoutParams(dp(44), dp(40)))
        top.addView(TextView(this).apply {
            text = lessonTitle; setTextColor(Color.WHITE); textSize = 16f; typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, WRAP, 1f))
        top.addView(TextView(this).apply {
            text = "${index + 1} / ${lesson.size}"; setTextColor(MUTED); textSize = 15f
        })
        root.addView(top)
        root.addView(progressBar(index, lesson.size), LinearLayout.LayoutParams(MATCH, dp(5)).apply { topMargin = dp(12) })

        // cartão
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(PANEL)
            setPadding(dp(20), dp(20), dp(20), dp(22))
        }
        card.addView(TextView(this).apply {
            text = if (translateMode) "COMO SE DIZ EM INGLÊS?" else "OUÇA E REPITA"
            setTextColor(ACCENT); textSize = 12f; typeface = Typeface.DEFAULT_BOLD; letterSpacing = 0.08f
        })
        mainText = TextView(this).apply {
            setTextColor(Color.WHITE); textSize = 27f; typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(10), 0, 0)
            text = if (translateMode) p.pt else p.en
        }
        card.addView(mainText)
        subText = TextView(this).apply {
            setTextColor(MUTED); textSize = 17f
            setPadding(0, dp(8), 0, 0)
            text = if (translateMode) "Toque no microfone e fale em inglês." else p.pt
        }
        card.addView(subText)
        add(root, card, 16)

        // ouvir
        add(root, row(50,
            button("🔊 Ouvir", BTN, 16f) { if (!translateMode || attempted) speak(p.en, false) else hintFirst() },
            button("🐢 Devagar", BTN, 16f) { if (!translateMode || attempted) speak(p.en, true) else hintFirst() }
        ), 14)

        // microfone
        val micBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        micButton = TextView(this).apply {
            text = "🎤"; textSize = 38f; gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(ACCENT) }
            isClickable = true
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                if (listening) recognizer?.stopListening() else startListening()
            }
        }
        val holder = FrameLayout(this)
        holder.addView(micButton, FrameLayout.LayoutParams(dp(96), dp(96), Gravity.CENTER))
        micBox.addView(holder, LinearLayout.LayoutParams(dp(120), dp(120)))
        micLabel = TextView(this).apply { text = "Toque e fale"; setTextColor(MUTED); textSize = 14f }
        micBox.addView(micLabel)
        add(root, micBox, 18)

        heardText = TextView(this).apply {
            setTextColor(MUTED); textSize = 15f; gravity = Gravity.CENTER
        }
        add(root, heardText, 12)
        scoreText = TextView(this).apply {
            textSize = 20f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        }
        add(root, scoreText, 6)

        // navegação
        revealButton = button(if (translateMode) "Ver resposta" else "Pular", BTN, 16f) {
            if (translateMode && !attempted) reveal() else nextPhrase()
        }
        add(root, row(54,
            revealButton,
            button(if (index == lesson.size - 1) "Terminar ✓" else "Próxima →", ACCENT, 16f) { nextPhrase() }
        ), 22)

        setScreen(root)
        if (!translateMode) speak(p.en, false)
    }

    private fun hintFirst() {
        scoreText.setTextColor(MUTED)
        scoreText.text = "Tente falar primeiro 😉"
    }

    private fun reveal() {
        attempted = true
        val p = lesson[index]
        subText.text = p.en
        subText.setTextColor(Color.WHITE)
        revealButton.text = "Pular"
        speak(p.en, false)
    }

    private fun nextPhrase() {
        if (index < lesson.size - 1) {
            index++
            showPhrase()
        } else {
            showSummary()
        }
    }

    private fun onSpeechResult(alternatives: List<String>) {
        val p = lesson[index]
        val r = Matcher.compare(p.en, alternatives)
        progress.record(p.id, r.score)
        if (r.score >= Progress.PASS) hits.add(p.id)

        heardText.text = if (r.heard.isBlank()) "" else "Você disse: \"${r.heard}\""
        val (msg, color) = when {
            r.score >= 90 -> "Perfeito! ${r.score}% 🎉" to GREEN
            r.score >= Progress.PASS -> "Muito bem! ${r.score}% 👏" to GREEN
            r.score >= 50 -> "Quase! ${r.score}% — treine as palavras em vermelho" to YELLOW
            else -> "${r.score}% — ouça de novo e repita devagar" to RED
        }
        scoreText.setTextColor(color)
        scoreText.text = msg

        val colored = colorize(p.en, r.wordOk)
        if (translateMode) {
            subText.text = colored
            if (!attempted) speak(p.en, false)
        } else {
            mainText.text = colored
        }
        attempted = true
        revealButton.text = "Pular"
    }

    private fun colorize(sentence: String, ok: BooleanArray): CharSequence {
        val words = Matcher.displayWords(sentence)
        val sb = SpannableStringBuilder()
        words.forEachIndexed { i, w ->
            if (i > 0) sb.append(" ")
            val start = sb.length
            sb.append(w)
            val c = if (i < ok.size && ok[i]) GREEN else RED
            sb.setSpan(ForegroundColorSpan(c), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return sb
    }

    private fun showSummary() {
        onHome = false
        val root = column()
        root.gravity = Gravity.CENTER_HORIZONTAL
        val n = lesson.size
        val h = hits.size
        root.addView(TextView(this).apply {
            text = if (h == n) "🏆" else if (h * 2 >= n) "🎉" else "💪"
            textSize = 64f; gravity = Gravity.CENTER
            setPadding(0, dp(40), 0, 0)
        })
        root.addView(TextView(this).apply {
            text = "Aula concluída!"; setTextColor(Color.WHITE); textSize = 26f
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Você acertou $h de $n frases.\n🔥 ${progress.streak()} dia(s) seguidos de treino."
            setTextColor(MUTED); textSize = 17f; gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        })
        add(root, bigButton("Fazer outra rodada", ACCENT) {
            startLesson(lessonTitle, translateMode, lessonFactory)
        }, 32)
        add(root, bigButton("Voltar ao início", BTN) { showHome() })
        setScreen(root)
    }

    // ---------------- voz ----------------

    private fun speak(text: String, slow: Boolean) {
        val t = tts
        if (t == null || !ttsReady) {
            scoreText.setTextColor(MUTED)
            scoreText.text = "A voz em inglês ainda não está pronta. Confira em Configurações → Saída de texto para fala."
            return
        }
        t.setSpeechRate(if (slow) 0.55f else 0.9f)
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "frase")
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            alert("Este celular não tem reconhecimento de voz disponível. Instale ou atualize o app Google pela Play Store.")
            return
        }
        tts?.stop()
        val rec = recognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also {
            it.setRecognitionListener(listener)
            recognizer = it
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        heardText.text = ""
        scoreText.text = ""
        setListening(true)
        rec.startListening(intent)
    }

    private fun stopListening() {
        if (listening) {
            try { recognizer?.cancel() } catch (_: Exception) {}
        }
        setListening(false)
    }

    private fun setListening(on: Boolean) {
        listening = on
        if (!::micButton.isInitialized) return
        (micButton.background as GradientDrawable).setColor(if (on) RED else ACCENT)
        micButton.scaleX = 1f
        micButton.scaleY = 1f
        micLabel.text = if (on) "Ouvindo… fale agora" else "Toque e fale"
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_MIC) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (!onHome) startListening()
            } else {
                alert("Sem o microfone o app não consegue ouvir você. Libere em Configurações → Apps → Inglês → Permissões.")
            }
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {
            if (!listening) return
            val s = 1f + (rmsdB.coerceIn(0f, 10f) / 40f)
            micButton.scaleX = s
            micButton.scaleY = s
        }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {
            micLabel.text = "Analisando…"
        }
        override fun onError(error: Int) {
            setListening(false)
            scoreText.setTextColor(MUTED)
            scoreText.text = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "Não consegui entender. Toque no microfone e tente de novo."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Sem internet. O reconhecimento de voz precisa de conexão (ou do pacote offline de inglês)."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Libere o microfone para o app."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "O microfone está ocupado. Tente de novo."
                else -> "Deu um erro no microfone ($error). Tente de novo."
            }
        }
        override fun onResults(results: Bundle?) {
            setListening(false)
            val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: arrayListOf()
            if (list.isEmpty()) {
                scoreText.setTextColor(MUTED)
                scoreText.text = "Não consegui entender. Tente de novo."
            } else {
                onSpeechResult(list)
            }
        }
        override fun onPartialResults(partialResults: Bundle?) {
            val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!t.isNullOrBlank()) heardText.text = "…$t"
        }
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    // ---------------- componentes ----------------

    private fun column(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(18), dp(18), dp(32))
    }

    private fun setScreen(root: View) {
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
        setPadding(dp(2), dp(26), 0, 0)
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

    private fun bigButton(label: String, color: Int, onClick: () -> Unit): View =
        button(label, color, 17f, onClick).apply {
            typeface = Typeface.DEFAULT_BOLD
            minHeight = dp(58)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }

    private fun smallButton(label: String, onClick: () -> Unit) = button(label, BTN, 14f, onClick)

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

    private fun alert(msg: String) {
        AlertDialog.Builder(this).setMessage(msg).setPositiveButton("OK", null).show()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
}
