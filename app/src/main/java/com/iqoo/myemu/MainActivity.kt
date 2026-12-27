package com.iqoo.myemu

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var runner: EmuRunner
    private lateinit var logView: TextView
    private lateinit var exeInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        exeInput = EditText(this).apply {
            hint = "Путь к .exe внутри rootfs"
            setText("/sdcard/Download/game.exe")
        }

        val startBtn = Button(this).apply { text = "Запустить .exe" }
        val stopBtn = Button(this).apply { text = "Остановить" }
        logView = TextView(this).apply { textSize = 12f }

        val scroll = ScrollView(this).apply { addView(logView) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
            addView(exeInput)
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

    override fun onDestroy() {
        runner.stop()
        super.onDestroy()
    }
}
