package com.example.test0.repository

import com.example.test0.entity.ReviewPlan
import com.example.test0.entity.Word

object WordRepository {
    val wordList = mutableListOf<Word>()
    val planList = mutableListOf<ReviewPlan>()
    private var autoId = 1

    fun addWord(english:String, chinese:String): Word? {
        if(wordList.any { it.english.equals(english, ignoreCase = true) }){
            return null
        }
        val w = Word(autoId++, english, chinese)
        wordList.add(w)
        return w
    }

    // 补上这个缺失方法
    fun addPlan(plan: ReviewPlan){
        planList.add(plan)
    }

    fun findWordById(id:Int): Word? {
        return wordList.find { it.id == id }
    }

    fun deleteWord(id:Int){
        wordList.removeIf { it.id == id }
        planList.removeIf { it.wordId == id }
    }

    fun getReadyPlan(): ReviewPlan? {
        val now = System.currentTimeMillis()
        return planList.firstOrNull { it.nextReviewTime <= now }
    }
}