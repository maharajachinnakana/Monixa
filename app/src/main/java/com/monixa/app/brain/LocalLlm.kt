package com.monixa.app.brain

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** A downloadable offline model (Apache-2.0, from the litert-community page on Hugging Face). */
data class LocalModel(val id: String, val label: String, val file: String, val url: String, val approxMb: Int)

/**
 * Offline "brain": a small language model that runs on the phone with LiteRT-LM.
 * No internet needed after the one-time download.
 *
 * Honest limits: small models (0.6B–1.7B) are far weaker than GPT/Gemini, Tamil is weak,
 * the phone gets warm, and answers take several seconds. It is used only when there is
 * no internet (or the cloud fails), and the packs / commands are always tried first.
 */
object LocalLlm {
    val MODELS = listOf(
        LocalModel(
            "qwen3-0.6b", "Small and fast (Qwen3 0.6B)", "qwen3_0.6b_nothink_q4_block32_ekv1280.litertlm",
            "https://huggingface.co/litert-community/Qwen3-0.6B-int4/resolve/main/qwen3_0.6b_nothink_q4_block32_ekv1280.litertlm", 332
        ),
        LocalModel(
            "qwen3-1.7b", "Smarter, slower (Qwen3 1.7B)", "Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm",
            "https://huggingface.co/litert-community/Qwen3-1.7B/resolve/main/Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm", 932
        )
    )

    @Volatile var progress: Int = -1          // -1 idle, 0..100 downloading
    @Volatile var status: String = ""
    @Volatile private var engine: Engine? = null
    @Volatile private var loadedFile: String? = null
    private val lock = Any()

    private fun dir(c: Context) = File(c.filesDir, "models").apply { mkdirs() }

    fun installed(c: Context): LocalModel? =
        MODELS.firstOrNull { File(dir(c), it.file).let { f -> f.exists() && f.length() > 1_000_000 } }

    fun isReady(c: Context): Boolean = installed(c) != null

    fun delete(c: Context) {
        synchronized(lock) {
            try { engine?.close() } catch (e: Exception) { }
            engine = null; loadedFile = null
        }
        dir(c).listFiles()?.forEach { if (!it.name.endsWith(".part")) it.delete() }
    }

    /** Blocking download with progress (run on a background thread). Returns true if finished. */
    fun download(c: Context, m: LocalModel): Boolean {
        val dest = File(dir(c), m.file)
        val tmp = File(dir(c), m.file + ".part")
        progress = 0; status = "Downloading..."
        var conn: HttpURLConnection? = null
        return try {
            // Resume: if an earlier download was cut (5G drop, app closed), continue from the same byte.
            val have = if (tmp.exists()) tmp.length() else 0L
            conn = URL(m.url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            conn.instanceFollowRedirects = true
            if (have > 0) conn.setRequestProperty("Range", "bytes=$have-")
            val code = conn.responseCode
            val resumed = code == 206
            if (code != 200 && !resumed) {
                if (code == 416) tmp.delete() // stale partial file
                status = "Download failed ($code), try again"; progress = -1; return false
            }
            val start = if (resumed) have else 0L
            val total = if (conn.contentLengthLong > 0) conn.contentLengthLong + start else -1L
            var done = start
            conn.inputStream.use { ins ->
                java.io.FileOutputStream(tmp, resumed).use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0) progress = (done * 100 / total).toInt().coerceIn(0, 99)
                    }
                }
            }
            if (total > 0 && done != total) { status = "Connection cut. Tap download again — it continues from where it stopped."; progress = -1; return false }
            delete(c)
            if (!tmp.renameTo(dest)) { tmp.delete(); status = "Could not save model"; progress = -1; return false }
            progress = 100; status = "Ready"
            true
        } catch (e: Exception) {
            status = "Connection cut. Tap download again — it continues from where it stopped."; progress = -1
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun engineFor(c: Context, m: LocalModel): Engine? {
        synchronized(lock) {
            if (engine != null && loadedFile == m.file) return engine
            try { engine?.close() } catch (e: Exception) { }
            engine = null
            val path = File(dir(c), m.file).absolutePath
            val cache = c.cacheDir.absolutePath
            val e = try {
                Engine(EngineConfig(modelPath = path, backend = Backend.CPU(), cacheDir = cache)).also { it.initialize() }
            } catch (ex: Exception) {
                return null
            }
            engine = e; loadedFile = m.file
            return e
        }
    }

    /** Blocking. Returns null if no model / failure. A fresh conversation per question (memory is given in [system]). */
    fun generate(c: Context, system: String, question: String): String? {
        val m = installed(c) ?: return null
        val e = engineFor(c, m) ?: return null
        return try {
            synchronized(lock) {
                e.createConversation(ConversationConfig(systemInstruction = Contents.of(system))).use { conv ->
                    conv.sendMessage(question).toString().trim().ifBlank { null }
                }
            }
        } catch (ex: Exception) {
            null
        }
    }
}
