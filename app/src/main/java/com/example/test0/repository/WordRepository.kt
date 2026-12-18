package com.example.test0.repository

import com.example.test0.entity.ReviewPlan
import com.example.test0.entity.Word

object WordRepository {
    val wordList = mutableListOf<Word>()
    val planList = mutableListOf<ReviewPlan>()
    private var wordIdCnt:Int = 1
    private var planIdCnt:Int = 1

    fun addWord(en:String, cn:String):Word{
        val w = Word(wordIdCnt++, en, cn)
        wordList.add(w)
        return w
    }

    fun addPlan(p:ReviewPlan){
        p.rid = planIdCnt++
        planList.add(p)
    }

    fun getReadyPlan():ReviewPlan?{
        val now = System.currentTimeMillis()
        return planList.firstOrNull { it.nextReviewTime <= now }
    }

    fun findWordById(id:Int):Word?{
        return wordList.firstOrNull { it.id == id }
    }

    fun deleteWord(wordId:Int){
        wordList.removeIf { it.id == wordId }
        planList.removeIf { it.wordId == wordId }
    }
}