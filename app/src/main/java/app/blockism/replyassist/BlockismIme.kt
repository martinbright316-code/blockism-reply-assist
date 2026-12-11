package app.blockism.replyassist

import android.content.ClipboardManager
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.speech.tts.Voice
import android.view.View
import android.widget.*
import java.io.File

class BlockismIme : InputMethodService() {
    private var vm: VoiceManager? = null
    private lateinit var list: LinearLayout
    private lateinit var spin: Spinner
    private var voices = listOf<Voice>()
    private var piper = listOf<String>()
    private val ui = Handler(Looper.getMainLooper())

    override fun onCreateInputView(): View {
        val pad = (8 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(pad, pad, pad, pad); setBackgroundColor(0xFFF2F0EA.toInt())
        }
        val head = LinearLayout(this)
        spin = Spinner(this)
        head.addView(Button(this).apply { text = "Suggest"; isAllCaps = false; setOnClickListener { suggest() } })
        head.addView(spin, LinearLayout.LayoutParams(0, -2, 1f))
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(head); root.addView(list)
        vm?.shutdown()
        vm = VoiceManager(this) { ui.post { fillVoices() } }
        return root
    }

    private fun fillVoices() {
        voices = vm?.voices().orEmpty()
        piper = PiperPlayer.installed(this)
        val names = listOf("Match message language") +
            voices.map { "Phone · " + it.locale.displayName + " · " + it.name } +
            piper.map { "Piper · " + PiperCatalog.langOf(it) + " · " + it.removePrefix("vits-piper-") }
        spin.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
        spin.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos in 1..voices.size) vm?.select(voices[pos - 1])
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
    }

    private fun selPiper(): String? = piper.getOrNull(spin.selectedItemPosition - 1 - voices.size)

    private fun suggest() {
        val cm = getSystemService(ClipboardManager::class.java)
        val clip = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        val fresh = System.currentTimeMillis() - Store.lastAt < 600_000
        val msg = if (fresh && Store.lastMessage.isNotBlank()) Store.lastMessage else clip
        if (msg.isBlank()) { toast("Copy a message first"); return }
        val i = spin.selectedItemPosition
        val lang = when {
            i in 1..voices.size -> voices[i - 1].locale.displayLanguage
            selPiper() != null -> PiperCatalog.langOf(selPiper()!!)
            else -> "the same language as the message"
        }
        ReplyEngine.suggest(this, msg, lang) { r -> ui.post { show(r) } }
    }

    private fun toast(t: String) = ui.post { Toast.makeText(this, t, Toast.LENGTH_SHORT).show() }

    private fun speak(t: String) {
        val k = selPiper()
        if (k == null) { vm?.speak(t); return }
        Thread { try { PiperPlayer.speak(this, k, t) } catch (e: Throwable) { toast("Voice failed: " + e.message) } }.start()
    }

    private fun voiceFile(t: String) {
        val k = selPiper()
        if (k == null) { vm?.toFile(t) { f -> ui.post { share(f) } }; return }
        Thread {
            try {
                val f = File(cacheDir, "voices/reply.wav").also { it.parentFile!!.mkdirs() }
                PiperPlayer.toWav(this, k, t, f)
                ui.post { share(f) }
            } catch (e: Throwable) { toast("Voice failed: " + e.message) }
        }.start()
    }

    private fun share(f: File?) {
        if (f == null) { toast("Could not make the audio"); return }
        startActivity(Intent.createChooser(vm!!.shareIntent(f), "Send voice reply").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun show(replies: List<String>) {
        list.removeAllViews()
        for (t in replies) {
            val row = LinearLayout(this)
            row.addView(Button(this).apply {
                text = t; isAllCaps = false; setOnClickListener { currentInputConnection?.commitText(t, 1) }
            }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(Button(this).apply { text = "🔊"; setOnClickListener { speak(t) } })
            row.addView(Button(this).apply { text = "🎤"; setOnClickListener { voiceFile(t) } })
            list.addView(row)
        }
    }

    override fun onDestroy() { vm?.shutdown(); super.onDestroy() }
}
