package com.example.test0

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var etEn: EditText
    private lateinit var etCn: EditText
    private lateinit var btnAdd: Button
    private lateinit var btnRefresh: Button
    private lateinit var tvInfo: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etEn = findViewById(R.id.et_en)
        etCn = findViewById(R.id.et_cn)
        btnAdd = findViewById(R.id.btn_add)
        btnRefresh = findViewById(R.id.btn_refresh)
        tvInfo = findViewById(R.id.tv_info)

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
}