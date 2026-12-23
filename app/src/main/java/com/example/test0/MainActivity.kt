package com.example.test0

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Environment
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.test0.entity.ReviewPlan
import com.example.test0.network.DictionaryApi
import com.example.test0.repository.WordRepository
import java.io.File
import java.io.FileOutputStream
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private lateinit var tvInfo: TextView
    private lateinit var etEn: EditText
    private lateinit var etCn: EditText
    private lateinit var etDelId: EditText
    private lateinit var etSearch: EditText
    private lateinit var btnAdd: Button
    private lateinit var btnRefresh: Button
    private lateinit var btnDelLast: Button
    private lateinit var btnDelById: Button
    private lateinit var btnExport: Button
    private lateinit var btnImport: Button
    private lateinit var btnOnlineQuery: Button
    private lateinit var rgExportMode: RadioGroup

    private val handler = Handler(Looper.getMainLooper())

    // 网络请求线程池
    private val networkExecutor = Executors.newSingleThreadExecutor()

    // 联网结果显示 5 秒后自动清除
    private val clearOnlineResultTask = Runnable {
        onlineResult = null
        showData()
    }

    private val checkReviewTask = object : Runnable {
        override fun run() {
            checkReview()
            handler.postDelayed(this, 1000)
        }
    }

    private val refreshUITask = object : Runnable {
        override fun run() {
            showData()
            handler.postDelayed(this, 1000)
        }
    }

    private var isShowingDialog = false
    private var searchKey = ""
    private var onlineResult: String? = null

    private fun getIntervalByStage(stage: Int): Long {
        return when (stage) {
            0 -> 5000L
            1 -> 10000L
            2 -> 20000L
            3 -> 40000L
            else -> 80000L
        }
    }

    private fun parseTime(input: String): Long {
        val num = input.toLongOrNull()
        if (num != null && num > 100000000000L) {
            return num
        }
        return try {
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val fullSdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            fullSdf.parse("$todayStr $input")?.time ?: 0L
        } catch (_: ParseException) {
            0L
        }
    }

    private val pickFileLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri ?: return@registerForActivityResult
        runCatching {
            contentResolver.openInputStream(uri)?.bufferedReader().use { reader ->
                var count = 0
                reader?.lines()?.forEach { line ->
                    val trimLine = line.trim()
                    if (trimLine.isNotEmpty() && trimLine.contains(",")) {
                        val splitArr = trimLine.split(",")
                        val en = splitArr[0].trim()
                        val cn = splitArr[1].trim()
                        if (en.isNotEmpty() && cn.isNotEmpty()) {
                            val newWord = WordRepository.addWord(en, cn)
                            if (newWord != null && splitArr.size >= 5) {
                                val st = splitArr[2].toIntOrNull() ?: 0
                                val nextT = parseTime(splitArr[3].trim())
                                val lastT = if (splitArr[4].trim() == "-") 0L else parseTime(splitArr[4].trim())
                                val plan = ReviewPlan(
                                    wordId = newWord.id,
                                    nextReviewTime = nextT,
                                    lastReviewTime = lastT,
                                    stage = st
                                )
                                WordRepository.addPlan(plan)
                                count++
                            }
                        }
                    }
                }
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "导入成功，共$count 条单词", Toast.LENGTH_LONG).show()
                    showData()
                }
            }
        }.onFailure {
            runOnUiThread {
                Toast.makeText(this@MainActivity, "导入失败：${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openFilePicker() {
        pickFileLauncher.launch("text/plain")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvInfo = findViewById(R.id.tvInfo)
        etEn = findViewById(R.id.etEn)
        etCn = findViewById(R.id.etCn)
        etDelId = findViewById(R.id.etDelId)
        etSearch = findViewById(R.id.etSearch)
        btnAdd = findViewById(R.id.btnAdd)
        btnRefresh = findViewById(R.id.btnRefresh)
        btnDelLast = findViewById(R.id.btnDelLast)
        btnDelById = findViewById(R.id.btnDelById)
        btnExport = findViewById(R.id.btnExport)
        btnImport = findViewById(R.id.btnImport)
        btnOnlineQuery = findViewById(R.id.btnOnlineQuery)
        rgExportMode = findViewById(R.id.rgExportMode)

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchKey = s.toString().trim().lowercase()
                showData()
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        btnAdd.setOnClickListener {
            val en = etEn.text.toString().trim()
            val cn = etCn.text.toString().trim()
            if (en.isNotEmpty() && cn.isNotEmpty()) {
                val newWord = WordRepository.addWord(en, cn)
                if (newWord == null) {
                    Toast.makeText(
                        this@MainActivity,
                        "该英文单词已存在，禁止重复添加",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                // 在这里生成复习计划
                val firstPlan = ReviewPlan(
                    wordId = newWord.id,
                    nextReviewTime = System.currentTimeMillis() + getIntervalByStage(0),
                    lastReviewTime = 0L,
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
                Toast.makeText(this@MainActivity, "已删除最后一条单词", Toast.LENGTH_SHORT).show()
            }
        }

        btnDelById.setOnClickListener {
            val idStr = etDelId.text.toString().trim()
            if (idStr.isEmpty()) {
                Toast.makeText(this, "请输入单词ID", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val targetId = idStr.toIntOrNull()
            if (targetId == null) {
                Toast.makeText(this, "ID格式错误", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val targetWord = WordRepository.findWordById(targetId)
            if (targetWord == null) {
                Toast.makeText(this, "不存在该ID的单词", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            AlertDialog.Builder(this)
                .setTitle("确认删除")
                .setMessage("确定要删除【${targetWord.id}: ${targetWord.english}|${targetWord.chinese}】吗？\n所有关联复习计划也会一并清除！")
                .setPositiveButton("确认删除") { _, _ ->
                    WordRepository.deleteWord(targetId)
                    etDelId.text.clear()
                    showData()
                    Toast.makeText(this@MainActivity, "删除成功", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("取消", null)
                .show()
        }

        btnExport.setOnClickListener {
            exportWordToTxt()
        }

        btnImport.setOnClickListener {
            openFilePicker()
        }

        btnOnlineQuery.setOnClickListener {
            queryOnlineWord()
        }

        showData()
        handler.post(checkReviewTask)
        handler.post(refreshUITask)
    }

    private fun queryOnlineWord() {
        val word = etSearch.text.toString().trim()
        if (word.isEmpty()) {
            Toast.makeText(this, "请先输入英文单词", Toast.LENGTH_SHORT).show()
            return
        }

        btnOnlineQuery.isEnabled = false
        btnOnlineQuery.text = "查询中..."

        networkExecutor.execute {
            val result = try {
                DictionaryApi.queryWord(word)
            } catch (e: Exception) {
                "网络请求失败：${e.message ?: "未知错误"}"
            }

            val shortMeaning = extractShortMeaning(result)

            // 中文翻译也放在子线程执行
            val chineseMeaning = if (shortMeaning.isNotBlank()) {
                DictionaryApi.translateToChinese(shortMeaning)
            } else {
                ""
            }

            runOnUiThread {
                btnOnlineQuery.isEnabled = true
                btnOnlineQuery.text = "联网查询单词"
                showOnlineResult(word, result, shortMeaning, chineseMeaning)
            }
        }
    }

    private fun showOnlineResult(
        word: String,
        result: String,
        shortMeaning: String,
        chineseMeaning: String
    ) {
        onlineResult = result

        // 重新查询时，取消上一次的 5 秒计时
        handler.removeCallbacks(clearOnlineResultTask)
        handler.postDelayed(clearOnlineResultTask, 5000)

        val resultViewId = resources.getIdentifier(
            "tvResult",
            "id",
            packageName
        )

        val resultView = if (resultViewId != 0) {
            findViewById<TextView?>(resultViewId)
        } else {
            null
        }

        if (resultView != null) {
            resultView.text = result
        } else {
            showData()
        }

        // 自动填入英文输入框
        etEn.setText(word)

        // 优先填入中文翻译；翻译失败时保留英文释义
        if (chineseMeaning.isNotBlank()) {
            etCn.setText(chineseMeaning)
            onlineResult =
                onlineResult.orEmpty() +
                        "\n\n【中文释义】$chineseMeaning"
        } else if (shortMeaning.isNotBlank()) {
            etCn.setText(shortMeaning)
            onlineResult =
                onlineResult.orEmpty() +
                        "\n\n【翻译失败】已保留英文释义，请检查模拟器网络或翻译接口。"
        }

        Toast.makeText(this, "查询完成，确认后点击“添加”", Toast.LENGTH_SHORT).show()
    }

    private fun extractShortMeaning(result: String): String {
        val meanings = mutableListOf<String>()
        var currentPos = ""

        for (line in result.lines()) {
            val trimmed = line.trim()

            if (trimmed.startsWith("【") && trimmed.endsWith("】")) {
                currentPos = trimmed
                continue
            }

            if (trimmed.matches(Regex("^\\d+\\..*"))) {
                val meaning = trimmed
                    .replace(Regex("^\\d+\\.\\s*"), "")
                    .split("   例句：")
                    .first()
                    .trim()

                val prefix = if (currentPos.isNotBlank()) {
                    "$currentPos "
                } else {
                    ""
                }

                meanings.add(prefix + meaning)

                if (meanings.size >= 2) {
                    break
                }
            }
        }

        return meanings.joinToString("；")
    }

    private fun exportWordToTxt() {
        runCatching {
            val isFullMode = rgExportMode.checkedRadioButtonId == R.id.rbFull
            val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val fileName = if (isFullMode) "word_full.txt" else "word_list.txt"
            val outFile = File(downloadDir, fileName)
            val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)

            FileOutputStream(outFile).bufferedWriter().use { writer ->
                if (isFullMode) {
                    WordRepository.planList.forEach { plan ->
                        val word = WordRepository.findWordById(plan.wordId)
                        word?.let {
                            val nextStr = sdf.format(Date(plan.nextReviewTime))
                            val lastStr = if (plan.lastReviewTime == 0L) "-" else sdf.format(Date(plan.lastReviewTime))
                            writer.write("${it.english},${it.chinese},${plan.stage},${nextStr},${lastStr}\n")
                        }
                    }
                } else {
                    WordRepository.wordList.forEach {
                        writer.write("${it.english},${it.chinese}\n")
                    }
                }
            }

            runOnUiThread {
                Toast.makeText(this@MainActivity, "导出成功！Download/$fileName", Toast.LENGTH_LONG).show()
            }
        }.onFailure {
            runOnUiThread {
                Toast.makeText(this@MainActivity, "导出失败：${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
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
                val idx = WordRepository.planList.indexOf(plan)
                if (idx != -1) {
                    val newStage = plan.stage + 1
                    if (newStage >= 10) {
                        WordRepository.deleteWord(plan.wordId)
                    } else {
                        val newInterval = getIntervalByStage(newStage)
                        WordRepository.planList[idx] = plan.copy(
                            nextReviewTime = System.currentTimeMillis() + newInterval,
                            lastReviewTime = System.currentTimeMillis(),
                            stage = newStage
                        )
                    }
                }
                showData()
                isShowingDialog = false
            }
            .setNegativeButton("不认识") { _, _ ->
                val idx = WordRepository.planList.indexOf(plan)
                if (idx != -1) {
                    WordRepository.planList[idx] = plan.copy(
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

    private fun formatMs(ms: Long): String {
        if (ms <= 0) return "已到期"
        val s = ms / 1000
        val m = s / 60
        val sec = s % 60
        return "${m}分${sec}秒"
    }

    private fun showData() {
        val now = System.currentTimeMillis()
        val totalWord = WordRepository.wordList.size
        val pendingReview = WordRepository.planList.count { it.nextReviewTime <= now }

        val filterWords = if (searchKey.isEmpty()) {
            WordRepository.wordList
        } else {
            WordRepository.wordList.filter { it.english.lowercase().contains(searchKey) }
        }

        val sortedPlans = WordRepository.planList.sortedBy { it.nextReviewTime }

        val sb = StringBuilder()

        if (!onlineResult.isNullOrBlank()) {
            sb.append("====联网查询结果====\n")
            sb.append(onlineResult)
            sb.append("\n\n")
        }

        sb.append("====统计====\n")
        sb.append("单词总数：$totalWord ｜ 待复习：$pendingReview\n")
        sb.append("\n====单词列表====\n")

        if (filterWords.isEmpty()) {
            sb.append("无匹配单词\n")
        } else {
            filterWords.forEach {
                sb.append("${it.id}: ${it.english} | ${it.chinese}\n")
            }
        }

        sb.append("\n====复习时间轴（按复习先后排序）====\n")
        if (sortedPlans.isEmpty()) {
            sb.append("暂无复习计划\n")
        } else {
            val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
            sortedPlans.forEachIndexed { index, p ->
                val word = WordRepository.findWordById(p.wordId)
                if (word != null) {
                    val remain = p.nextReviewTime - now
                    val remainStr = formatMs(remain)
                    val lastStr = if (p.lastReviewTime == 0L) "未复习" else sdf.format(Date(p.lastReviewTime))
                    val tag = if (remain <= 0) " ⚠️【到期】" else ""
                    sb.append("[$index] ${word.english} | ${word.chinese} | stage:${p.stage} | 剩余:$remainStr | 上次:$lastStr $tag\n")
                }
            }
        }

        tvInfo.text = sb.toString()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(checkReviewTask)
        handler.removeCallbacks(refreshUITask)
        handler.removeCallbacks(clearOnlineResultTask)
        networkExecutor.shutdown()
    }
}