package com.example.test0.network

import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 英文单词在线查询工具。
 *
 * 演示功能：
 * 输入英文单词 -> 访问公共词典 API -> 解析音标、词性、释义和例句。
 */
object DictionaryApi {

    private const val BASE_URL =
        "https://api.dictionaryapi.dev/api/v2/entries/en/"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    /**
     * 同步查询单词。
     *
     * 注意：这个方法会执行网络请求，不能在主线程直接调用。
     * 调用方需要使用 Thread、Executor 或 Kotlin 协程切换到子线程。
     */
    @Throws(IOException::class)
    fun queryWord(word: String): String {
        val cleanWord = word.trim().lowercase()

        if (cleanWord.isEmpty()) {
            return "请输入要查询的英文单词。"
        }

        val url = BASE_URL + cleanWord

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string()

            if (!response.isSuccessful) {
                if (response.code == 404) {
                    return "没有找到单词：$cleanWord"
                }

                return "网络请求失败，HTTP 状态码：${response.code}"
            }

            if (body.isNullOrBlank()) {
                return "服务器返回内容为空。"
            }

            return try {
                val result = gson.fromJson(
                    body,
                    Array<DictionaryDto>::class.java
                )

                formatResult(cleanWord, result)
            } catch (e: Exception) {
                "数据解析失败：${e.message ?: "未知错误"}"
            }
        }
    }

    /**
     * 将 API 数据整理成适合显示的文本。
     */
    private fun formatResult(
        word: String,
        results: Array<DictionaryDto>?
    ): String {
        if (results.isNullOrEmpty()) {
            return "没有找到单词：$word"
        }

        val data = results[0]
        val sb = StringBuilder()

        sb.append("单词：")
        sb.append(data.word ?: word)
        sb.append("\n")

        val phonetic = pickPhonetic(data)
        if (phonetic.isNotBlank()) {
            sb.append("音标：")
            sb.append(phonetic)
            sb.append("\n")
        }

        val meanings = data.meanings
        if (meanings.isNullOrEmpty()) {
            sb.append("\n未返回词性和释义。")
            return sb.toString()
        }

        var shownCount = 0

        for (meaning in meanings) {
            val partOfSpeech = meaning.partOfSpeech.orEmpty()
            val definitions = meaning.definitions

            if (definitions.isNullOrEmpty()) {
                continue
            }

            sb.append("\n【")
            sb.append(partOfSpeech.ifBlank { "未知词性" })
            sb.append("】\n")

            val count = minOf(3, definitions.size)

            for (i in 0 until count) {
                val definition = definitions[i]

                sb.append("${i + 1}. ")
                sb.append(definition.definition.orEmpty())
                sb.append("\n")

                val example = definition.example
                if (!example.isNullOrBlank()) {
                    sb.append("   例句：")
                    sb.append(example)
                    sb.append("\n")
                }
            }

            shownCount++
            if (shownCount >= 3) {
                break
            }
        }

        if (shownCount == 0) {
            sb.append("\n未返回有效释义。")
        }

        return sb.toString().trim()
    }

    /**
     * 有些单词的音标在顶层，有些在 phonetics 数组中。
     */
    private fun pickPhonetic(data: DictionaryDto): String {
        if (!data.phonetic.isNullOrBlank()) {
            return data.phonetic
        }

        return data.phonetics
            ?.firstOrNull { !it.text.isNullOrBlank() }
            ?.text
            .orEmpty()
    }
}