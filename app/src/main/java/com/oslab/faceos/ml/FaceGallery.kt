package com.oslab.faceos.ml

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * 本地人脸特征库（注册模板管理）。
 *
 * 存储：SharedPreferences 中的 JSON，每条 = 姓名 + 512 维归一化特征。
 * 匹配：与所有模板计算余弦相似度（= 归一化向量点积），取最大且超过阈值者。
 *
 * 用本地内存库替代数据库，够教学实验用；后续如要支持多人多样本可换 Room。
 */
class FaceGallery(context: Context) {

    data class Entry(val name: String, val embedding: FloatArray)

    data class Match(val name: String, val similarity: Float)

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /**
     * 内存缓存。识别是逐帧调用的，如果每帧都从 SharedPreferences 解析 JSON，
     * 会把解析时间算进“识别耗时”，并随模板数量线性变慢。
     */
    @Volatile
    private var cache: List<Entry>? = null

    @Volatile
    private var storageCorrupted = false

    @Synchronized
    fun entries(): List<Entry> {
        cache?.let { return it }
        val raw = prefs.getString(KEY_ENTRIES, null)
        if (raw == null) {
            storageCorrupted = false
            cache = emptyList()
            return emptyList()
        }
        val parsed = parseEntries(raw)
        storageCorrupted = parsed.hasMalformedEntries
        cache = parsed.entries
        return parsed.entries
    }

    @Synchronized
    fun size(): Int = entries().size

    @Synchronized
    fun names(): List<String> = entries().map { it.name }

    /** 注册/覆盖一个姓名的模板 */
    @Synchronized
    fun register(name: String, embedding: FloatArray): Boolean {
        if (name.isBlank() || !isValidEmbedding(embedding)) return false
        val list = entries()
        if (storageCorrupted) return false
        val updated = list.filter { it.name != name }.toMutableList()
        updated.add(Entry(name, embedding.copyOf()))
        save(updated)
        return true
    }

    @Synchronized
    fun remove(name: String): Boolean {
        if (name.isBlank()) return false
        val list = entries()
        if (storageCorrupted) return false
        val updated = list.filter { it.name != name }
        if (updated.isEmpty()) {
            prefs.edit().remove(KEY_ENTRIES).apply()
            cache = emptyList()
        } else {
            save(updated)
        }
        return true
    }

    @Synchronized
    fun clear() {
        prefs.edit().remove(KEY_ENTRIES).apply()
        storageCorrupted = false
        cache = emptyList()
    }

    private fun save(entries: List<Entry>) {
        val arr = JSONArray()
        for (entry in entries) {
            val obj = JSONObject()
            obj.put("name", entry.name)
            obj.put("embedding", JSONArray(entry.embedding.map { it.toDouble() }))
            arr.put(obj)
        }
        prefs.edit().putString(KEY_ENTRIES, arr.toString()).apply()
        storageCorrupted = false
        cache = entries
    }

    /** 1:1 匹配：返回最相似且超过阈值的模板 */
    fun match(embedding: FloatArray, threshold: Float = Config.RECOGNITION_THRESHOLD): Match? {
        if (!isValidEmbedding(embedding) || !threshold.isFinite()) return null
        var best: Entry? = null
        var bestSim = -1f
        for (e in entries()) {
            var sim = 0f
            for (i in embedding.indices) sim += embedding[i] * e.embedding[i]
            if (sim > bestSim) {
                bestSim = sim
                best = e
            }
        }
        return if (best != null && bestSim >= threshold) Match(best.name, bestSim) else null
    }

    companion object {
        internal data class ParseResult<T>(val entries: List<T>, val hasMalformedEntries: Boolean)

        internal fun parseEntries(raw: String): ParseResult<Entry> {
            val arr = try {
                JSONArray(raw)
            } catch (e: Exception) {
                return ParseResult(emptyList(), hasMalformedEntries = true)
            }
            return parseRecords(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                val name = obj.getString("name")
                val embArr = obj.getJSONArray("embedding")
                if (name.isBlank() || embArr.length() != EdgeFaceRecognizer.EMBEDDING_SIZE) return@parseRecords null
                val emb = FloatArray(EdgeFaceRecognizer.EMBEDDING_SIZE) { index ->
                    embArr.getDouble(index).toFloat()
                }
                if (isValidEmbedding(emb)) Entry(name, emb) else null
            }
        }

        internal fun <T> parseRecords(count: Int, parse: (Int) -> T?): ParseResult<T> {
            var malformed = false
            val entries = (0 until count).mapNotNull { index ->
                try {
                    parse(index) ?: run {
                        malformed = true
                        null
                    }
                } catch (e: Exception) {
                    malformed = true
                    null
                }
            }
            return ParseResult(entries, hasMalformedEntries = malformed)
        }

        internal fun isValidEmbedding(embedding: FloatArray): Boolean =
            embedding.size == EdgeFaceRecognizer.EMBEDDING_SIZE && embedding.all { it.isFinite() }

        private const val PREFS = "face_gallery"
        private const val KEY_ENTRIES = "entries"
    }
}
