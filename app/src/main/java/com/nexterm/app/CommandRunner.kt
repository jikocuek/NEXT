package com.nexterm.app

import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.Executors
import android.os.Handler
import android.os.Looper

/** Persistent unprivileged Android shell. It is not a PTY and not a Linux distro. */
class CommandRunner(
    private val onOutput: (String) -> Unit,
    private val onExit: (Int) -> Unit
) {
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private fun emit(line: String) { main.post { onOutput(line) } }
    private fun finish(code: Int) = main.post { onExit(code) }
    @Volatile private var process: Process? = null
    @Volatile private var writer: java.io.BufferedWriter? = null

    fun start(command: List<String> = listOf("/system/bin/sh")) {
        if (process?.isAlive == true) return
        try {
            val p = ProcessBuilder(command).redirectErrorStream(true).start()
            process = p
            writer = p.outputStream.bufferedWriter()
            io.execute {
                try {
                    BufferedReader(InputStreamReader(p.inputStream)).useLines { lines ->
                        lines.forEach { line -> emit(line) }
                    }
                    finish(p.waitFor())
                } catch (e: Exception) {
                    emit("[stream error] ${e.message ?: "unknown"}")
                }
            }
        } catch (e: Exception) {
            emit("[start error] ${e.message ?: "unknown"}")
        }
    }

    @Synchronized fun send(command: String) {
        try {
            writer?.apply { write(command); newLine(); flush() }
                ?: emit("[shell is not running]")
        } catch (e: Exception) {
            emit("[write error] ${e.message ?: "unknown"}")
        }
    }

    fun stop() {
        try { writer?.close() } catch (_: Exception) { }
        process?.destroy()
        process = null
        writer = null
    }
}
