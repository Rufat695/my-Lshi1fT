package com.iqoo.myemu

import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.util.zip.ZipInputStream
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var runner: EmuRunner
    private lateinit var logView: TextView
    private lateinit var exeInput: EditText

    private val pickArchive = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            importZip(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        exeInput = EditText(this).apply {
            hint = "Путь к .exe внутри rootfs"
            setText("/sdcard/Download/game.exe")
        }

        val importBtn = Button(this).apply { text = "Импорт архива (box64 + wine)" }
        val startBtn = Button(this).apply { text = "Запустить .exe" }
        val stopBtn = Button(this).apply { text = "Остановить" }
        logView = TextView(this).apply { textSize = 12f }

        val scroll = ScrollView(this).apply { addView(logView) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
            addView(exeInput)
            addView(importBtn)
            addView(startBtn)
            addView(stopBtn)
            addView(scroll, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ))
        }
        setContentView(root)

        runner = EmuRunner(
            filesDir = filesDir,
            nativeLibDir = applicationInfo.nativeLibraryDir,
            onLog = { line ->
                runOnUiThread { logView.append("$line\n") }
            },
            onExit = { code ->
                runOnUiThread { logView.append("--- выход ($code) ---\n") }
            }
        )

        importBtn.setOnClickListener {
            pickArchive.launch("application/zip")
        }

        startBtn.setOnClickListener {
            val rootfs = File(filesDir, "rootfs").absolutePath
            val prefix = File(filesDir, "wineprefix").absolutePath
            File(rootfs).mkdirs()
            File(prefix).mkdirs()

            val config = EmuConfig(
                winePrefix = prefix,
                rootfsDir = rootfs,
                exePath = exeInput.text.toString().trim()
            )
            runner.launch(config)
        }

        stopBtn.setOnClickListener {
            runner.stop()
            logView.append("Остановлено пользователем\n")
        }
    }

    private fun importZip(uri: Uri) {
        logView.append("Распаковка архива...\n")
        val targetRoot = filesDir.canonicalPath + File.separator
        thread(name = "emu-unzip") {
            try {
                contentResolver.openInputStream(uri)?.use { input ->
                    ZipInputStream(input).use { zis ->
                        var entry = zis.nextEntry
                        var count = 0
                        while (entry != null) {
                            val outFile = File(filesDir, entry.name)
                            if (!outFile.canonicalPath.startsWith(targetRoot)) {
                                throw SecurityException("Небезопасный путь: ${entry.name}")
                            }
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                outFile.outputStream().use { out -> zis.copyTo(out) }
                                if (entry.name.startsWith("bin/") || entry.name.contains("/bin/")) {
                                    outFile.setExecutable(true)
                                }
                                count++
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                        runOnUiThread { logView.append("Готово: распаковано файлов — $count\n") }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { logView.append("Ошибка распаковки: ${e.message}\n") }
            }
        }
    }

    override fun onDestroy() {
        runner.stop()
        super.onDestroy()
    }
}
