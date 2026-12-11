package com.example.test0

data class Word(val id:Int, val en:String, val cn:String)
data class Record(val rid:Int, val wid:Int, val interval:Long, var startTime:Long = System.currentTimeMillis())

object WordRepo{
    var wordList = mutableListOf<Word>()
    var recordList = mutableListOf<Record>()
    private var wid = 1
    private var rid = 1

    fun addWord(en:String, cn:String){
        val w = Word(wid++, en, cn)
        wordList.add(w)
        recordList.add(Record(rid++, w.id, 5000))
    }

    fun getReadyReview():Record?{
        val now = System.currentTimeMillis()
        return recordList.firstOrNull { now - it.startTime >= it.interval }
    }
    fun resetRecordTime(r:Record){
        r.startTime = System.currentTimeMillis()
    }
    fun findWord(wid:Int):Word?{
        return wordList.firstOrNull { it.id == wid }
    }
}