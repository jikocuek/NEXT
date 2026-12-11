package com.nexterm.app

import java.io.BufferedReader
import java.io.InputStreamReader

/** Executes a command in Android's own shell. This is NOT the Linux PRoot environment. */
object CommandRunner {
    fun run(command: String): String = try {
        // The command is passed as one argument to sh -c. This is a local shell,
        // not a privileged shell; Android sandbox restrictions still apply.
        val process = ProcessBuilder("/system/bin/sh", "-c", command)
            .redirectErrorStream(true)
            .start()
        val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
        val code = process.waitFor()
        (output.ifBlank { if (code == 0) "(no output)" else "Command failed" }) + "\n[exit $code]"
    } catch (e: Exception) {
        "Error: ${e.message ?: "unknown error"}"
    }
}
