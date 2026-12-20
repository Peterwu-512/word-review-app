package com.example.test0

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.test0.entity.ReviewPlan
import com.example.test0.repository.WordRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var tvInfo: TextView
    private lateinit var etEn: EditText
    private lateinit var etCn: EditText
    private lateinit var etDelId: EditText
    private lateinit var btnAdd: Button
    private lateinit var btnRefresh: Button
    private lateinit var btnDelLast: Button
    private lateinit var btnDelById: Button

    private val handler = Handler(Looper.getMainLooper())
    private val checkTask = object : Runnable {
        override fun run() {
            checkReview()
            handler.postDelayed(this, 1000)
        }
    }
    private var isShowingDialog = false

    private fun getIntervalByStage(stage: Int): Long {
        return when (stage) {
            0 -> 5000L
            1 -> 10000L
            2 -> 20000L
            3 -> 40000L
            else -> 80000L
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvInfo = findViewById(R.id.tvInfo)
        etEn = findViewById(R.id.etEn)
        etCn = findViewById(R.id.etCn)
        etDelId = findViewById(R.id.etDelId)
        btnAdd = findViewById(R.id.btnAdd)
        btnRefresh = findViewById(R.id.btnRefresh)
        btnDelLast = findViewById(R.id.btnDelLast)
        btnDelById = findViewById(R.id.btnDelById)

        btnAdd.setOnClickListener {
            val en = etEn.text.toString().trim()
            val cn = etCn.text.toString().trim()
            if (en.isNotEmpty() && cn.isNotEmpty()) {
                val newWord = WordRepository.addWord(en, cn)
                val firstPlan = ReviewPlan(
                    wordId = newWord.id,
                    nextReviewTime = System.currentTimeMillis() + getIntervalByStage(0),
                    stage = 0
                )
                WordRepository.addPlan(firstPlan)
                etEn.text.clear()
                etCn.text.clear()
                showData()
            }
        }

        btnRefresh.setOnClickListener {
            showData()
        }

        btnDelLast.setOnClickListener {
            if (WordRepository.wordList.isNotEmpty()) {
                val lastWord = WordRepository.wordList.last()
                WordRepository.deleteWord(lastWord.id)
                showData()
            }
        }

        btnDelById.setOnClickListener {
            val idStr = etDelId.text.toString().trim()
            if(idStr.isEmpty()){
                Toast.makeText(this,"请输入单词ID",Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val targetId = idStr.toIntOrNull()
            if(targetId == null){
                Toast.makeText(this,"ID格式错误",Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val targetWord = WordRepository.findWordById(targetId)
            if(targetWord == null){
                Toast.makeText(this,"不存在该ID的单词",Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AlertDialog.Builder(this)
                .setTitle("确认删除")
                .setMessage("确定要删除【${targetWord.id}: ${targetWord.english}|${targetWord.chinese}】吗？\n对应的复习计划也会一并清除！")
                .setPositiveButton("确认删除"){_,_->
                    WordRepository.deleteWord(targetId)
                    etDelId.text.clear()
                    showData()
                    Toast.makeText(this,"删除成功",Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("取消",null)
                .show()
        }

        showData()
        handler.post(checkTask)
    }

    private fun checkReview() {
        if (isShowingDialog) return
        val plan = WordRepository.getReadyPlan() ?: return
        val word = WordRepository.findWordById(plan.wordId) ?: return

        isShowingDialog = true
        AlertDialog.Builder(this)
            .setTitle("复习单词")
            .setMessage("英文：${word.english}\n释义：${word.chinese}")
            .setPositiveButton("认识") { _, _ ->
                val idx = WordRepository.planList.indexOfFirst { it.wordId == plan.wordId }
                if (idx != -1) {
                    val newStage = WordRepository.planList[idx].stage + 1
                    val newInterval = getIntervalByStage(newStage)
                    WordRepository.planList[idx] = WordRepository.planList[idx].copy(
                        nextReviewTime = System.currentTimeMillis() + newInterval,
                        lastReviewTime = System.currentTimeMillis(),
                        stage = newStage
                    )
                }
                showData()
                isShowingDialog = false
            }
            .setNegativeButton("不认识") { _, _ ->
                val idx = WordRepository.planList.indexOfFirst { it.wordId == plan.wordId }
                if (idx != -1) {
                    WordRepository.planList[idx] = WordRepository.planList[idx].copy(
                        nextReviewTime = System.currentTimeMillis() + getIntervalByStage(0),
                        lastReviewTime = System.currentTimeMillis(),
                        stage = 0
                    )
                }
                showData()
                isShowingDialog = false
            }
            .setCancelable(false)
            .show()
    }

    private fun showData() {
        val now = System.currentTimeMillis()
        val totalWord = WordRepository.wordList.size
        val pendingReview = WordRepository.planList.count { it.nextReviewTime <= now }

        val sb = StringBuilder()
        sb.append("====统计====\n")
        sb.append("单词总数：$totalWord ｜ 待复习：$pendingReview\n")
        sb.append("\n====单词列表====\n")
        if (WordRepository.wordList.isEmpty()) {
            sb.append("暂无单词\n")
        } else {
            WordRepository.wordList.forEach {
                sb.append("${it.id}: ${it.english} | ${it.chinese}\n")
            }
        }
        sb.append("\n====复习计划====\n")
        if (WordRepository.planList.isEmpty()) {
            sb.append("暂无复习计划\n")
        } else {
            val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
            WordRepository.planList.forEach {
                val timeStr = if(it.lastReviewTime == 0L) "未复习" else sdf.format(Date(it.lastReviewTime))
                sb.append("rid:${it.rid} wid:${it.wordId} stage:${it.stage} lastReview:$timeStr\n")
            }
        }
        tvInfo.text = sb.toString()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(checkTask)
    }
}