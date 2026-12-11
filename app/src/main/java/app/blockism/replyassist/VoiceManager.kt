package app.blockism.replyassist

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.core.content.FileProvider
import java.io.File

/** Free voices already on the phone (Android text-to-speech). Add more via Settings > Text-to-speech. */
class VoiceManager(private val c: Context, ready: () -> Unit) {
    private var tts: TextToSpeech? = TextToSpeech(c) { ready() }

    fun voices(): List<Voice> =
        tts?.voices.orEmpty().filter { !it.features.contains("notInstalled") }.sortedBy { it.locale.displayName }

    fun select(v: Voice) { tts?.voice = v }
    fun speak(t: String) { tts?.speak(t, TextToSpeech.QUEUE_FLUSH, null, "u") }

    fun toFile(t: String, done: (File?) -> Unit) {
        val f = File(c.cacheDir, "voices/reply.wav").also { it.parentFile!!.mkdirs() }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) = done(f)
            override fun onError(id: String?) = done(null)
        })
        tts?.synthesizeToFile(t, null, f, "f")
    }

    fun shareIntent(f: File): Intent {
        val uri = FileProvider.getUriForFile(c, c.packageName + ".files", f)
        return Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun shutdown() { tts?.shutdown() }
}
