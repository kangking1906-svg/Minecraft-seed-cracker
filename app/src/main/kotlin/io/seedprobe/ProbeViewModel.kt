package io.seedprobe

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import go.seedprobe.Listener
import go.seedprobe.Seedprobe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONObject

data class Ui(
    val running: Boolean = false,
    val stage: String = "Idle",
    val progress: Int = 0,
    val deviceCode: String? = null,
    val log: List<String> = emptyList(),
    val history: List<JSONObject> = emptyList(),
    val verdict: Verdict = SeedAnalyzer.analyze(emptyList()),
    val error: String? = null,
)

class ProbeViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    var ui by mutableStateOf(Ui(history = store.load()))
        private set
    private var job: Job? = null

    private fun seedsFor(h: List<JSONObject>, host: String, port: Int) =
        h.filter { it.optString("host") == host && it.optInt("port") == port && it.has("seed_str") }
            .mapNotNull { it.optString("seed_str").toLongOrNull() }

    fun start(host: String, port: Int, listenSeconds: Int) {
        if (ui.running) return
        ui = ui.copy(running = true, error = null, log = emptyList(), progress = 0, deviceCode = null)
        val listener = object : Listener {
            override fun onLog(msg: String) { ui = ui.copy(log = (ui.log + msg).takeLast(60)) }
            override fun onDeviceCode(prompt: String) { ui = ui.copy(deviceCode = prompt) }
            override fun onProgress(percent: Int, stage: String) {
                ui = ui.copy(progress = percent, stage = stage, deviceCode = if (percent >= 40) null else ui.deviceCode)
            }
        }
        job = viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = JSONObject(Seedprobe.probe(host, port, store.tokenPath, listenSeconds, listener))
                val all = store.add(json)
                ui = ui.copy(history = all, verdict = SeedAnalyzer.analyze(seedsFor(all, host, port)))
            } catch (e: Exception) {
                ui = ui.copy(error = e.message ?: e.toString())
            } finally {
                ui = ui.copy(running = false)
            }
        }
    }

    fun stop() { Seedprobe.cancel() }
    fun clear() { store.clear(); ui = Ui() }
    fun export(): String = store.exportText()
}
