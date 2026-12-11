package app.blockism.replyassist

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    private var cat = listOf<PiperCatalog.V>()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = Store.p(this)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad, pad, pad) }
        fun txt(t: String) = TextView(this).apply { text = t; setPadding(0, pad / 2, 0, 0) }.also { col.addView(it) }
        fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; isAllCaps = false; setOnClickListener { f() } }.also { col.addView(it) }
        fun edit(h: String, k: String) = EditText(this).apply { hint = h; setText(p.getString(k, "")) }.also { col.addView(it) }

        txt("Blockism Reply Assist\nFree. No server. Messages never leave your phone unless you add your own AI key.")
        btn("1. Enable the keyboard") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        btn("2. Allow message notifications (auto-detect)") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        txt("3. Optional: smarter replies with your own free AI key (OpenAI-compatible)")
        val url = edit("Base URL, e.g. https://…/v1", "url")
        val model = edit("Model name", "model")
        val key = edit("API key", "key")
        btn("Save") {
            p.edit().putString("url", url.text.toString().trim().trimEnd('/'))
                .putString("model", model.text.toString().trim()).putString("key", key.text.toString().trim()).apply()
        }
        txt("4. Free offline voices (Piper): pick a language, download once, then use it in the keyboard")
        val spin = Spinner(this).also { col.addView(it) }
        val st = txt("Installed: " + PiperPlayer.installed(this).joinToString().ifBlank { "none" })
        fun status(t: String) = runOnUiThread { st.text = t }
        btn("Load voice list") {
            status("Loading…")
            Thread {
                try {
                    cat = PiperCatalog.fetch()
                    runOnUiThread {
                        spin.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, cat.map { it.label })
                        st.text = cat.size.toString() + " voices available"
                    }
                } catch (e: Exception) { status("Could not load list: " + e.message) }
            }.start()
        }
        btn("Download selected voice") {
            val v = cat.getOrNull(spin.selectedItemPosition) ?: return@btn
            Thread {
                try {
                    PiperCatalog.download(this, v) { status(it) }
                    status("Installed: " + PiperPlayer.installed(this).joinToString())
                } catch (e: Exception) { status("Failed: " + e.message) }
            }.start()
        }
        btn("Test the downloaded voice") {
            val k = PiperPlayer.installed(this).lastOrNull() ?: return@btn status("Download a voice first")
            Thread {
                try { PiperPlayer.speak(this, k, "Hello, this is Blockism Reply Assist.") }
                catch (e: Throwable) { status("Playback failed: " + e.message) }
            }.start()
        }
        setContentView(ScrollView(this).apply { addView(col) })
    }
}
