package app.blockism.replyassist

import android.content.Context
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** Free Piper voices, pre-packaged for sherpa-onnx by the k2-fsa project (public GitHub release "tts-models"). */
object PiperCatalog {
    private const val API = "https://api.github.com/repos/k2-fsa/sherpa-onnx/releases"
    data class V(val key: String, val url: String, val mb: Long) {
        val lang: String get() = langOf(key)
        val label: String get() = lang + " · " + key.removePrefix("vits-piper-") + " (" + mb + " MB)"
    }

    fun langOf(key: String): String =
        Locale.forLanguageTag(key.removePrefix("vits-piper-").substringBefore('-').replace('_', '-')).displayName

    private fun get(u: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "BlockismReplyAssist")
        return c.inputStream.bufferedReader().readText()
    }

    fun fetch(): List<V> {
        val id = JSONObject(get("$API/tags/tts-models")).getLong("id")
        val out = mutableListOf<V>()
        var page = 1
        while (true) {
            val a = JSONArray(get("$API/$id/assets?per_page=100&page=$page"))
            if (a.length() == 0) break
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val n = o.getString("name")
                if (n.startsWith("vits-piper-") && n.endsWith(".tar.bz2"))
                    out += V(n.removeSuffix(".tar.bz2"), o.getString("browser_download_url"), o.getLong("size") / 1_000_000)
            }
            page++
        }
        return out.sortedBy { it.label }
    }

    fun download(c: Context, v: V, progress: (String) -> Unit) {
        val root = File(c.filesDir, "piper").apply { mkdirs() }
        val arc = File(root, v.key + ".tar.bz2")
        val con = URL(v.url).openConnection() as HttpURLConnection
        con.setRequestProperty("User-Agent", "BlockismReplyAssist")
        con.inputStream.use { i ->
            arc.outputStream().use { o ->
                val buf = ByteArray(65536); var n: Int; var tot = 0L; var last = -1L
                while (i.read(buf).also { n = it } >= 0) {
                    o.write(buf, 0, n); tot += n
                    if (tot / 1_000_000 != last) { last = tot / 1_000_000; progress("Downloading $last / ${v.mb} MB") }
                }
            }
        }
        progress("Unpacking…")
        val base = root.canonicalPath
        TarArchiveInputStream(BZip2CompressorInputStream(BufferedInputStream(arc.inputStream()))).use { t ->
            var e: TarArchiveEntry? = t.nextEntry
            while (e != null) {
                val ent = e
                val f = File(root, ent.name).canonicalFile
                if (!f.path.startsWith(base)) throw SecurityException("Bad path in archive")
                if (ent.isDirectory) f.mkdirs() else { f.parentFile!!.mkdirs(); f.outputStream().use { t.copyTo(it) } }
                e = t.nextEntry
            }
        }
        arc.delete()
    }
}
