package com.nexterm.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Bg = Color(0xFF090B10)
private val Panel = Color(0xFF141923)
private val Panel2 = Color(0xFF1B2230)
private val Accent = Color(0xFF9B8CFF)
private val Green = Color(0xFF8BE9A5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NextermApp() }
    }
}

@Composable
private fun NextermApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val proot = remember { ProotManager(context) }
    val lines = remember { mutableStateListOf<String>() }
    var command by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("ANDROID") }
    var running by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val runner = remember {
        CommandRunner(
            onOutput = { line -> lines.add(line) },
            onExit = { code -> lines.add("[process exited: $code]"); running = false }
        )
    }
    val scope = rememberCoroutineScope()

    fun startSession() {
        if (running) return
        if (mode == "LINUX") {
            if (!proot.isReady()) {
                lines.addAll(listOf("[NEXTERM] Linux runtime belum siap.", proot.missingRequirements()))
                return
            }
            runner.start(proot.command())
        } else runner.start()
        running = true
        lines.add("[session started: $mode]")
    }

    fun submit() {
        val cmd = command.trim()
        if (cmd.isEmpty()) return
        command = ""
        lines.add("$ $cmd")
        when (cmd) {
            "help" -> lines.addAll(listOf("Built-in: help, clear, mode android, mode linux, runtime, exit", "Other commands are sent to the selected shell."))
            "clear" -> lines.clear()
            "runtime" -> lines.add(proot.missingRequirements())
            "mode android" -> { runner.stop(); running = false; mode = "ANDROID"; lines.add("[mode changed to Android shell]") }
            "mode linux" -> { runner.stop(); running = false; mode = "LINUX"; lines.add("[mode changed to Linux / PRoot]") }
            "exit" -> { runner.stop(); running = false; lines.add("[session stopped]") }
            else -> {
                if (!running) startSession()
                if (running) runner.send(cmd)
            }
        }
        scope.launch { if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex) }
    }

    DisposableEffect(Unit) { onDispose { runner.stop() } }

    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = Panel)) {
        Column(Modifier.fillMaxSize().background(Bg).padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Accent.copy(alpha = .16f), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Terminal, null, tint = Accent, modifier = Modifier.padding(11.dp).size(25.dp))
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("NEXTERM", color = Color.White, fontSize = 21.sp, fontFamily = FontFamily.SansSerif)
                    Text("MOBILE LINUX WORKSPACE", color = Color.Gray, fontSize = 9.sp, letterSpacing = 1.7.sp)
                }
                IconButton(onClick = { showInfo = true }) { Icon(Icons.Default.Info, "Runtime info", tint = Color.LightGray) }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ModeButton("ANDROID", mode == "ANDROID") { runner.stop(); running = false; mode = "ANDROID" }
                ModeButton("LINUX / PROOT", mode == "LINUX") { runner.stop(); running = false; mode = "LINUX" }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoChip("MODE", mode)
                InfoChip("PRoot", if (proot.isReady()) "READY" else "NOT SET UP")
                InfoChip("SESSION", if (running) "ACTIVE" else "IDLE")
            }
            Spacer(Modifier.height(12.dp))
            Surface(Modifier.weight(1f).fillMaxWidth(), color = Panel, shape = RoundedCornerShape(18.dp)) {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item {
                        Text("NEXTERM  •  v0.2.0", color = Accent, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        Text("Persistent shell interface", color = Color.LightGray, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        Text("Type help to see commands.", color = Color.Gray, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                    }
                    items(lines) { line ->
                        Text(line.ifEmpty { " " }, color = when {
                            line.startsWith("$ ") -> Green
                            line.startsWith("[") -> Accent
                            else -> Color(0xFFD9DEEA)
                        }, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().background(Panel2, RoundedCornerShape(15.dp)).padding(start = 13.dp, end = 5.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("❯", color = Green, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.width(9.dp))
                BasicTextField(
                    value = command,
                    onValueChange = { command = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                    decorationBox = { inner -> Box { if (command.isEmpty()) Text("Enter command…", color = Color.Gray, fontSize = 13.sp); inner() } }
                )
                IconButton(onClick = { submit() }) { Icon(Icons.Default.Send, "Run command", tint = Accent) }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Unprivileged • App sandbox", color = Color.Gray, fontSize = 10.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { if (running) { runner.stop(); running = false } else startSession() }) {
                    Icon(if (running) Icons.Default.Stop else Icons.Default.PlayArrow, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp)); Text(if (running) "STOP" else "START", fontSize = 10.sp)
                }
            }
        }
        if (showInfo) AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text("Linux runtime status") },
            text = { Text("${proot.missingRequirements()}\n\nPRoot binary dan root filesystem distro harus dipasang ke direktori privat aplikasi. Starter ini belum menyertakan binary atau rootfs Linux.") },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("OK") } }
        )
    }
}

@Composable private fun ModeButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, color = if (selected) Accent.copy(alpha = .2f) else Panel, shape = RoundedCornerShape(11.dp), modifier = Modifier.height(40.dp)) {
        Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) Accent else Color.LightGray, fontSize = 10.sp, letterSpacing = .5.sp)
        }
    }
}

@Composable private fun InfoChip(label: String, value: String) {
    Surface(color = Panel, shape = RoundedCornerShape(9.dp)) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(label, color = Color.Gray, fontSize = 8.sp, letterSpacing = .8.sp)
            Text(value, color = Color.White, fontSize = 10.sp)
        }
    }
}
