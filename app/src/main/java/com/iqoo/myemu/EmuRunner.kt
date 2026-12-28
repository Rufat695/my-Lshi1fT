package com.iqoo.myemu

import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import kotlin.concurrent.thread

class EmuRunner(
    private val filesDir: File,
    private val nativeLibDir: String,
    private val onLog: (String) -> Unit,
    private val onExit: (Int) -> Unit
) {
    @Volatile
    private var process: Process? = null

    fun launch(config: EmuConfig) {
        val box64Bin = listOf(
            File(nativeLibDir, "libbox64.so"),
            File(filesDir, "bin/box64")
        ).firstOrNull {it.exists() }
        val wineBin = listOf(
            File(filesDir, "wine/bin/wine"),
            File(filesDir, "wine/bin/wine64")
        ).firstOrNull { it.exists() }

        if (box64Bin == null || wineBin == null) {
            val wineDirList = File(filesDir, "wine/bin").list()?.joinToString(", ") ?: "пусто"
            onLog("box64 найден: ${box64Bin != null}")
            onLog("wine/bin содержимое: $wineDirList")
            onExit(-1)
            return
        }

        box64Bin.setExecutable(true)
        wineBin.setExecutable(true)

        val ldLoader = File(nativeLibDir, "libld-linux.so")
        val command = if (ldLoader.exists()) {
            listOf(
                ldLoader.absolutePath,
                "--library-path",
                "$nativeLibDir:${config.rootfsDir}/usr/lib/aarch64-linux-gnu",
                box64Bin.absolutePath,
                wineBin.absolutePath,
          "explorer",
                "/desktop=shell,${config.resolution}",
                config.exePath
            )
        } else {
            listOf(
                box64Bin.absolutePath,
                wineBin.absolutePath,
                "explorer",
                "/desktop=shell,${config.resolution}",
                config.exePath
            )
        }
        thread(name = "emu-process") {
            try {
                val pb = ProcessBuilder(command)
                    .directory(File(config.rootfsDir))
                    .redirectErrorStream(true)

                val env = pb.environment()
                env.putAll(config.toEnvMap(nativeLibDir))

                onLog("Старт: ${command.joinToString(" ")}")
                val proc = pb.start()
                process = proc

                BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        onLog(line!!)
                    }
                }

                val code = proc.waitFor()
                onLog("Процесс завершился с кодом: $code")
                onExit(code)
            } catch (e: Exception) {
                onLog("Сбой запуска: ${e.message}")
                onExit(-2)
            }
        }
    }

    fun stop() {
        process?.destroy()
        process = null
    }
}
