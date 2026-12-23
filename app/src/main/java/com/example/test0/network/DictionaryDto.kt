package com.example.test0.network

import com.google.gson.annotations.SerializedName

/**
 * 公共词典 API 返回的顶层数据。
 * 接口地址：
 * https://api.dictionaryapi.dev/api/v2/entries/en/{word}
 */
data class DictionaryDto(
    @SerializedName("word")
    val word: String? = null,

    @SerializedName("phonetic")
    val phonetic: String? = null,

    @SerializedName("phonetics")
    val phonetics: List<PhoneticDto>? = null,

    @SerializedName("meanings")
    val meanings: List<MeaningDto>? = null
)

data class PhoneticDto(
    @SerializedName("text")
    val text: String? = null,

    @SerializedName("audio")
    val audio: String? = null
)

data class MeaningDto(
    @SerializedName("partOfSpeech")
    val partOfSpeech: String? = null,

    @SerializedName("definitions")
    val definitions: List<DefinitionDto>? = null
)

data class DefinitionDto(
    @SerializedName("definition")
    val definition: String? = null,

    @SerializedName("example")
    val example: String? = null
)