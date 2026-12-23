package com.example.test0.network

import android.util.Log
import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

object DictionaryApi {

    private const val BASE_URL =
        "https://api.dictionaryapi.dev/api/v2/entries/en/"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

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

    fun translateToChinese(text: String): String {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return ""

        // 第一选择：MyMemory
        val myMemoryResult = translateByMyMemory(cleanText)
        if (myMemoryResult.isNotBlank()) {
            Log.d("Translate", "MyMemory 成功：$cleanText -> $myMemoryResult")
            return myMemoryResult
        }

        // 第二选择：Google 免费接口
        val googleResult = translateByGoogle(cleanText)
        if (googleResult.isNotBlank()) {
            Log.d("Translate", "Google 成功：$cleanText -> $googleResult")
            return googleResult
        }

        Log.e("Translate", "两个翻译接口均失败：$cleanText")
        return ""
    }

    private fun translateByMyMemory(text: String): String {
        return try {
            val encoded = java.net.URLEncoder.encode(text, "UTF-8")
            val url =
                "https://api.mymemory.translated.net/get?q=$encoded&langpair=en|zh-CN"

            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: return ""

                if (!response.isSuccessful) {
                    Log.e("Translate", "MyMemory HTTP ${response.code}: $body")
                    return ""
                }

                val json = gson.fromJson(body, TranslationResponse::class.java)
                val translated = json?.responseData?.translatedText.orEmpty()

                if (translated.contains("MYMEMORY WARNING", ignoreCase = true) ||
                    translated.contains("INVALID LANGUAGE PAIR", ignoreCase = true)
                ) {
                    Log.e("Translate", "MyMemory 返回警告：$translated")
                    return ""
                }

                translated
            }
        } catch (e: Exception) {
            Log.e("Translate", "MyMemory 异常：${e.message}")
            ""
        }
    }

    private fun translateByGoogle(text: String): String {
        return try {
            val encoded = java.net.URLEncoder.encode(text, "UTF-8")
            val url =
                "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=zh-CN&dt=t&q=$encoded"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: return ""

                if (!response.isSuccessful) {
                    Log.e("Translate", "Google HTTP ${response.code}: $body")
                    return ""
                }

                val root = gson.fromJson(body, List::class.java)
                val firstGroup = root?.getOrNull(0) as? List<*> ?: return ""

                val result = StringBuilder()
                for (item in firstGroup) {
                    val sentence = item as? List<*> ?: continue
                    val translated = sentence.getOrNull(0)?.toString().orEmpty()
                    result.append(translated)
                }

                result.toString()
            }
        } catch (e: Exception) {
            Log.e("Translate", "Google 异常：${e.message}")
            ""
        }
    }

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

                // 翻译英文释义
                val englishDefinition = definition.definition.orEmpty()
                val chineseDefinition = translateToChinese(englishDefinition)

                val displayDefinition = if (chineseDefinition.isNotBlank()) {
                    chineseDefinition
                } else {
                    englishDefinition
                }

                sb.append("${i + 1}. ")
                sb.append(displayDefinition)
                sb.append("\n")

                // 翻译例句；失败时保留英文
                val example = definition.example
                if (!example.isNullOrBlank()) {
                    val chineseExample = translateToChinese(example)

                    sb.append("   例句：")
                    if (chineseExample.isNotBlank()) {
                        sb.append(chineseExample)
                    } else {
                        sb.append(example)
                    }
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

    private fun pickPhonetic(data: DictionaryDto): String {
        if (!data.phonetic.isNullOrBlank()) {
            return data.phonetic
        }

        return data.phonetics
            ?.firstOrNull { !it.text.isNullOrBlank() }
            ?.text
            .orEmpty()
    }

    private data class TranslationResponse(
        val responseData: TranslationData? = null
    )

    private data class TranslationData(
        val translatedText: String? = null
    )
}