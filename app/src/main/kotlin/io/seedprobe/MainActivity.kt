package io.seedprobe

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import android.os.Bundle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private val vm: ProbeViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { Surface { Screen(vm) } } }
    }
}

@Composable
fun Screen(vm: ProbeViewModel) {
    val ui = vm.ui
    val ctx = LocalContext.current
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("19132") }
    var secs by remember { mutableStateOf("20") }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Bedrock Seed Probe", style = MaterialTheme.typography.headlineSmall) }
        item {
            OutlinedTextField(host, { host = it }, label = { Text("Server IP / host") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(port, { port = it.filter(Char::isDigit) }, label = { Text("Port") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(secs, { secs = it.filter(Char::isDigit) }, label = { Text("Listen (s)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !ui.running && host.isNotBlank(), onClick = {
                    vm.start(host.trim(), port.toIntOrNull() ?: 19132, secs.toIntOrNull() ?: 0)
                }) { Text("Scan") }
                OutlinedButton(enabled = ui.running, onClick = { vm.stop() }) { Text("Stop") }
                OutlinedButton(onClick = {
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"; putExtra(Intent.EXTRA_TEXT, vm.export())
                    }, "Export research data"))
                }) { Text("Export") }
            }
        }
        item {
            Text("${ui.stage} (${ui.progress}%)")
            LinearProgressIndicator(progress = { ui.progress / 100f }, modifier = Modifier.fillMaxWidth())
        }
        ui.deviceCode?.let { code ->
            item {
                Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Xbox sign-in required", style = MaterialTheme.typography.titleMedium)
                    Text(code)
                    Button(onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://login.live.com/oauth20_remoteconnect.srf"))) }) { Text("Open sign-in page") }
                } }
            }
        }
        ui.error?.let { item { Text("Error: $it", color = MaterialTheme.colorScheme.error) } }
        item {
            Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Seed verdict: ${ui.verdict.level.label}", style = MaterialTheme.typography.titleMedium)
                ui.verdict.seed?.let { Text("Seed (as reported): $it") }
                ui.verdict.notes.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Text("Confidence is shown as an evidence level, not a percentage: nothing here can be scored as a probability.", style = MaterialTheme.typography.bodySmall)
            } }
        }
        item { Text("Log", style = MaterialTheme.typography.titleMedium) }
        items(ui.log) { Text(it, style = MaterialTheme.typography.bodySmall) }
        item { Text("History (${ui.history.size})", style = MaterialTheme.typography.titleMedium) }
        items(ui.history.reversed()) { h ->
            Text("${h.optString("host")}:${h.optInt("port")}  v${h.optString("version", "?")}  seed=${h.optString("seed_str", "-")}  dim=${h.optInt("dimension")}  chunks=${h.optInt("chunks_seen")}", style = MaterialTheme.typography.bodySmall)
        }
        item { TextButton(onClick = { vm.clear() }) { Text("Clear history") } }
    }
}
