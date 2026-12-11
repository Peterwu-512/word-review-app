package com.example.test0

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var tvInfo: TextView
    private lateinit var etEn: EditText
    private lateinit var etCn: EditText
    private lateinit var btnAdd: Button
    private lateinit var btnRefresh: Button

    private val handler = Handler(Looper.getMainLooper())
    private val checkTask = object : Runnable {
        override fun run() {
            checkReview()
            handler.postDelayed(this,1000)
        }
    }
    // 加锁标记：是否已经有弹窗正在显示
    private var isShowingDialog = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvInfo = findViewById<TextView>(R.id.tvInfo)
        etEn = findViewById<EditText>(R.id.etEn)
        etCn = findViewById<EditText>(R.id.etCn)
        btnAdd = findViewById<Button>(R.id.btnAdd)
        btnRefresh = findViewById<Button>(R.id.btnRefresh)

        btnAdd.setOnClickListener {
            val en = etEn.text.toString().trim()
            val cn = etCn.text.toString().trim()
            if(en.isNotEmpty() && cn.isNotEmpty()){
                WordRepo.addWord(en, cn)
                etEn.text.clear()
                etCn.text.clear()
                showData()
            }
        }
        btnRefresh.setOnClickListener {
            showData()
        }
        showData()
        handler.post(checkTask)
    }

    private fun checkReview(){
        // 如果弹窗正在显示，直接跳过，不再生成新弹窗
        if(isShowingDialog) return

        val rec = WordRepo.getReadyReview()
        rec?.let {
            val word = WordRepo.findWord(it.wid)
            word?.let { w->
                isShowingDialog = true
                AlertDialog.Builder(this)
                    .setTitle("复习单词")
                    .setMessage("英文：${w.en}\n释义：${w.cn}")
                    .setPositiveButton("完成复习"){_,_->
                        WordRepo.resetRecordTime(it)
                        showData()
                        isShowingDialog = false
                    }
                    .setCancelable(false) // 禁止点空白关闭，防止标记卡死
                    .show()
            }
        }
    }

    private fun showData(){
        val sb = StringBuilder()
        sb.append("====单词列表====\n")
        WordRepo.wordList.forEach {
            sb.append("${it.id}: ${it.en} | ${it.cn}\n")
        }
        sb.append("\n====复习记录====\n")
        WordRepo.recordList.forEach {
            sb.append("rid:${it.rid} wid:${it.wid} 间隔:${it.interval}ms\n")
        }
        tvInfo.text = sb.toString()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(checkTask)
    }
}
