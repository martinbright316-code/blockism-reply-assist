package app.blockism.replyassist

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.k2fsa.sherpa.onnx.GeneratedAudio
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Offline playback and WAV export for downloaded Piper voices, via sherpa-onnx. Call off the main thread. */
object PiperPlayer {
    private var loadedKey: String? = null
    private var tts: OfflineTts? = null
    private var track: AudioTrack? = null

    fun installed(c: Context): List<String> =
        File(c.filesDir, "piper").listFiles { f -> f.isDirectory && (f.listFiles { x -> x.name.endsWith(".onnx") }?.isNotEmpty() == true) }
            ?.map { it.name }?.sorted().orEmpty()

    @Synchronized
    private fun synth(c: Context, key: String, text: String): GeneratedAudio {
        if (loadedKey != key) {
            tts?.free(); tts = null; loadedKey = null
            val dir = File(c.filesDir, "piper/$key")
            val onnx = dir.listFiles { f -> f.name.endsWith(".onnx") }!!.first()
            val cfg = OfflineTtsConfig(
                model = OfflineTtsModelConfig(
                    vits = OfflineTtsVitsModelConfig(
                        model = onnx.path,
                        tokens = File(dir, "tokens.txt").path,
                        dataDir = File(dir, "espeak-ng-data").path
                    ),
                    numThreads = 2, debug = false, provider = "cpu"
                )
            )
            tts = OfflineTts(assetManager = null, config = cfg)
            loadedKey = key
        }
        return tts!!.generate(text = text, sid = 0, speed = 1.0f)
    }

    fun speak(c: Context, key: String, text: String) {
        val a = synth(c, key, text)
        val s = a.samples
        track?.release()
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setSampleRate(a.sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(s.size * 4).setTransferMode(AudioTrack.MODE_STATIC).build()
        t.write(s, 0, s.size, AudioTrack.WRITE_BLOCKING)
        t.play()
        track = t
    }

    fun toWav(c: Context, key: String, text: String, out: File) {
        val a = synth(c, key, text)
        val len = a.samples.size * 2
        val b = ByteBuffer.allocate(44 + len).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + len).put("WAVE".toByteArray()).put("fmt ".toByteArray())
            .putInt(16).putShort(1).putShort(1).putInt(a.sampleRate).putInt(a.sampleRate * 2).putShort(2).putShort(16)
            .put("data".toByteArray()).putInt(len)
        for (f in a.samples) b.putShort((f.coerceIn(-1f, 1f) * 32767).toInt().toShort())
        out.writeBytes(b.array())
    }
}
