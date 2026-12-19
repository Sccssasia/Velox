package com.danidu.adbopt

import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private val status = mutableStateOf(ShizukuStatus.NOT_RUNNING)

    private val onBinder = Shizuku.OnBinderReceivedListener { refresh() }
    private val onDead = Shizuku.OnBinderDeadListener { refresh() }
    private val onPermission =
        Shizuku.OnRequestPermissionResultListener { _, _ -> refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addBinderReceivedListenerSticky(onBinder)
        Shizuku.addBinderDeadListener(onDead)
        Shizuku.addRequestPermissionResultListener(onPermission)
        refresh()

        setContent {
            AppTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(status.value, ::requestPermission)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(onBinder)
        Shizuku.removeBinderDeadListener(onDead)
        Shizuku.removeRequestPermissionResultListener(onPermission)
        super.onDestroy()
    }

    private fun refresh() {
        runOnUiThread { status.value = ShizukuRunner.currentStatus() }
    }

    private fun requestPermission() {
        try {
            if (Shizuku.shouldShowRequestPermissionRationale()) {
                Toast.makeText(
                    this,
                    "Shizuku app එකට ගිහින් මේ app එකට අවසරය දෙන්න",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Shizuku.requestPermission(1001)
            }
        } catch (e: Throwable) {
            Toast.makeText(this, "Shizuku සම්බන්ධ වෙන්න බැහැ", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun HomeScreen(status: ShizukuStatus, onRequestPermission: () -> Unit) {
    val scope = rememberCoroutineScope()
    val log = remember { mutableStateListOf<String>() }
    var running by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<OptTask?>(null) }
    var pkg by remember { mutableStateOf("") }
    val ready = status == ShizukuStatus.READY

    fun appendLog(line: String) {
        log.add(line)
        if (log.size > 500) log.removeRange(0, log.size - 500)
    }

    fun runTask(task: OptTask) {
        if (running) return
        running = true
        scope.launch {
            appendLog("▶ ${task.title}")
            try {
                for (cmd in task.commands) {
                    appendLog("$ $cmd")
                    val code = ShizukuRunner.exec(cmd) { appendLog(it) }
                    appendLog(if (code == 0) "✓ අවසන්" else "✗ exit code $code")
                }
            } catch (e: Throwable) {
                appendLog("✗ දෝෂය: ${e.cause?.message ?: e.message}")
            }
            appendLog("")
            running = false
        }
    }

    fun onRun(task: OptTask) {
        if (task.heavy) pending = task else runTask(task)
    }

    pending?.let { t ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(t.title) },
            text = {
                Text(
                    "මේක විනාඩි 5-15ක් විතර යනවා. Charger එකට ගහලා (battery 50% ට වැඩි), " +
                        "අවසන් වෙනකම් වෙන app එකකට මාරු වෙන්න එපා."
                )
            },
            confirmButton = {
                TextButton(onClick = { pending = null; runTask(t) }) { Text("පටන් ගන්න") }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("අවලංගු") }
            },
        )
    }

    val pkgValid = packageRegex.matches(pkg)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(top = 24.dp, bottom = 4.dp)) {
                Text("ADB Optimizer", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Shizuku හරහා phone එක optimize කරන්න",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { StatusCard(status, onRequestPermission) }

        taskGroups.forEach { group ->
            item {
                Text(
                    group.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            group.tasks.forEach { task ->
                item { TaskCard(task, enabled = ready && !running) { onRun(task) } }
            }
        }

        item {
            Text(
                "📦 එක app එකක් සඳහා",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pkg,
                        onValueChange = { pkg = it.trim() },
                        label = { Text("Package name (උදා: com.whatsapp)") },
                        singleLine = true,
                        isError = pkg.isNotEmpty() && !pkgValid,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (pkgValid) {
                        packageTasks(pkg).forEach { t ->
                            FilledTonalButton(
                                onClick = { onRun(t) },
                                enabled = ready && !running,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(t.title) }
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("ප්‍රතිඵල", fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { log.clear() }, enabled = !running) {
                            Text("හිස් කරන්න")
                        }
                    }
                    if (running) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        text = if (log.isEmpty()) "තවම කිසිවක් නැහැ" else log.takeLast(150).joinToString("\n"),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("⚠ පරිස්සම්", fontWeight = FontWeight.SemiBold)
                    Text("• නොදන්න system apps අක්‍රිය කරන්න එපා")
                    Text("• Restrict කළ apps වලින් notifications ප්‍රමාද වෙන්න පුළුවන්")
                    Text("• අන්තිමට Phone එක Restart කරන්න")
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun StatusCard(status: ShizukuStatus, onRequestPermission: () -> Unit) {
    val ok = status == ShizukuStatus.READY
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (ok) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.errorContainer
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                when (status) {
                    ShizukuStatus.READY -> "✅ Shizuku සූදානම්"
                    ShizukuStatus.NO_PERMISSION -> "🔑 Shizuku අවසරය අවශ්‍යයි"
                    ShizukuStatus.NOT_RUNNING -> "⛔ Shizuku ක්‍රියාත්මක නැහැ"
                },
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
            )
            when (status) {
                ShizukuStatus.NOT_RUNNING ->
                    Text("Shizuku app එක ඇරලා Wireless debugging හෝ root මගින් start කරන්න.")
                ShizukuStatus.NO_PERMISSION -> {
                    Text("Commands run කරන්න මේ app එකට Shizuku අවසරය දෙන්න ඕන.")
                    FilledTonalButton(onClick = onRequestPermission) { Text("අවසරය දෙන්න") }
                }
                ShizukuStatus.READY ->
                    Text("Commands shell අවසරයෙන් run වෙනවා.")
            }
        }
    }
}

@Composable
fun TaskCard(task: OptTask, enabled: Boolean, onRun: () -> Unit) {
    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(task.title, fontWeight = FontWeight.SemiBold)
                Text(
                    task.desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(onClick = onRun, enabled = enabled) { Text("Run") }
        }
    }
}
