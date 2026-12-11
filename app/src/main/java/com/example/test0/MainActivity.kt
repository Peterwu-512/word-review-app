package com.example.test0

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.test0.entity.ReviewPlan
import com.example.test0.repository.WordRepository

class MainActivity : AppCompatActivity() {
    private lateinit var tvInfo: TextView
    private lateinit var btnRefresh: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tvInfo = findViewById(R.id.tv_info)
        btnRefresh = findViewById(R.id.btn_refresh)

        // 测试：添加单词+复习计划
        val testWord = WordRepository.addWord("hello","你好")
        val fiveMinLater = System.currentTimeMillis() + 5 * 60 * 1000
        val plan = ReviewPlan(wordId = testWord.id, stage = 0, nextReviewTime = fiveMinLater)
        WordRepository.addPlan(plan)
        Log.d("TEST_MEM","添加单词成功：${testWord.english} ${testWord.explain}")

        // 刷新按钮点击事件
        btnRefresh.setOnClickListener {
            showMemoryData()
        }
    }

    // 新函数：在页面文本框展示内存中单词、复习计划
    private fun showMemoryData(){
        val sb = StringBuilder()
        sb.append("====单词列表====\n")
        WordRepository.wordList.forEach {
            sb.append("id:${it.id} | ${it.english} : ${it.explain}\n")
        }
        sb.append("\n====复习计划列表====\n")
        WordRepository.planList.forEach {
            sb.append("rid:${it.rid} | wordId:${it.wordId} | 阶段:${it.stage} | 下次复习:${it.nextReviewTime}\n")
        }
        tvInfo.text = sb.toString()
    }
}