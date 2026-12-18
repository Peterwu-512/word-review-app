package com.example.test0.entity

data class ReviewPlan(
    var rid:Int = 0,
    val wordId:Int,
    var nextReviewTime:Long,
    var lastReviewTime:Long = 0L,
    var stage:Int = 0
)