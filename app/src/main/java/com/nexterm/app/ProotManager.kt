package com.nexterm.app

import android.content.Context
import java.io.File

/**
 * Launches a user-supplied, ABI-compatible PRoot runtime and rootfs.
 * This class deliberately does not download executable binaries from arbitrary hosts.
 */
class ProotManager(context: Context) {
    private val base = File(context.filesDir, "linux")
    val rootfs = File(base, "rootfs")
    val proot = File(base, "bin/proot")

    fun isReady(): Boolean = proot.isFile && proot.canExecute() &&
        File(rootfs, "bin/sh").exists() && File(rootfs, "usr/bin/env").exists()

    fun missingRequirements(): String = buildList {
        if (!proot.isFile) add("PRoot executable missing: ${proot.absolutePath}")
        else if (!proot.canExecute()) add("PRoot is not executable")
        if (!File(rootfs, "bin/sh").exists()) add("Linux rootfs missing /bin/sh")
        if (!File(rootfs, "usr/bin/env").exists()) add("Linux rootfs missing /usr/bin/env")
    }.joinToString("\n").ifBlank { "Runtime ready" }

    fun command(): List<String> {
        require(isReady()) { missingRequirements() }
        return listOf(
            proot.absolutePath,
            "--link2symlink",
            "-0",
            "-r", rootfs.absolutePath,
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sys",
            "-b", "/sdcard:/sdcard",
            "/usr/bin/env", "-i",
            "HOME=/root", "TERM=xterm-256color", "LANG=C.UTF-8",
            "PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
            "/bin/sh", "-l"
        )
    }
}
