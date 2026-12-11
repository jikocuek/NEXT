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
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private val Bg = Color(0xFF0B0D12)
private val Panel = Color(0xFF151923)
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
    val scope = rememberCoroutineScope()
    val lines = remember { mutableStateListOf("NEXTERM v0.1.0", "Android command console ready.", "Linux PRoot runtime: not installed", "Type 'help' for available commands.", "") }
    var command by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = Panel)) {
        Column(Modifier.fillMaxSize().background(Bg).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Terminal, contentDescription = null, tint = Accent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("NEXTERM", color = Color.White, fontSize = 20.sp)
                    Text("ANDROID LINUX CONSOLE", color = Color.Gray, fontSize = 10.sp, letterSpacing = 1.5.sp)
                }
                Surface(color = Color(0xFF20352B), shape = RoundedCornerShape(50)) {
                    Text("LOCAL", color = Green, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip("SHELL", "Android")
                StatusChip("LINUX", "Not installed")
                StatusChip("SESSION", "01")
            }
            Spacer(Modifier.height(14.dp))
            Surface(Modifier.weight(1f).fillMaxWidth(), color = Panel, shape = RoundedCornerShape(18.dp)) {
                LazyColumn(Modifier.fillMaxSize().padding(14.dp)) {
                    items(lines) { line ->
                        Text(line.ifEmpty { " " }, color = if (line.startsWith("$") ) Green else Color(0xFFD7DCE8), fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 19.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("$", color = Green, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = command,
                    onValueChange = { command = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        val cmd = command.trim(); command = ""
                        if (cmd.isNotEmpty()) {
                            lines.add("$ $cmd")
                            busy = true
                            scope.launch(Dispatchers.IO) {
                                val result = CommandRunner.run(cmd)
                                kotlinx.coroutines.withContext(Dispatchers.Main) {
                                    lines.addAll(result.lines())
                                    lines.add("")
                                    busy = false
                                }
                            }
                        }
                    })
                )
                IconButton(onClick = {
                    val cmd = command.trim(); command = ""
                    if (cmd.isNotEmpty() && !busy) {
                        lines.add("$ $cmd"); busy = true
                        scope.launch(Dispatchers.IO) {
                            val result = CommandRunner.run(cmd)
                            kotlinx.coroutines.withContext(Dispatchers.Main) { lines.addAll(result.lines()); lines.add(""); busy = false }
                        }
                    }
                }, enabled = !busy) { Icon(Icons.Default.Send, contentDescription = "Run", tint = Accent) }
            }
            Spacer(Modifier.height(8.dp))
            Text("MVP: Android shell only. Install PRoot runtime + distro to enable Linux mode.", color = Color.Gray, fontSize = 10.sp)
        }
    }
}

@Composable
private fun StatusChip(label: String, value: String) {
    Surface(color = Panel, shape = RoundedCornerShape(10.dp)) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(label, color = Color.Gray, fontSize = 9.sp)
            Text(value, color = Color.White, fontSize = 11.sp)
        }
    }
}
