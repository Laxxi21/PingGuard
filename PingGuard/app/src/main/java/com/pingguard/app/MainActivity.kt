package com.pingguard.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.pingguard.app.domain.MonitorState
import com.pingguard.app.domain.NetworkReport
import com.pingguard.app.domain.Stage
import com.pingguard.app.domain.Transport
import com.pingguard.app.service.MonitorService
import com.pingguard.app.ui.AdviceText
import com.pingguard.app.ui.boostLabel
import com.pingguard.app.ui.signalLabel
import com.pingguard.app.ui.stageLabel
import com.pingguard.app.ui.trendLabel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val engine = (application as PingGuardApp).engine
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    val state by engine.state.collectAsState()
                    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                        MonitorService.start(this)
                    }
                    Screen(
                        state = state,
                        onToggle = {
                            if (state.running) MonitorService.stop(this)
                            else if (Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else MonitorService.start(this)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Screen(state: MonitorState, onToggle: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Button(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.running) "Hentikan pemantauan" else "Mulai pemantauan")
            }
        }
        if (state.running) {
            item { Text(boostLabel(state.boost), style = MaterialTheme.typography.labelLarge) }
            state.throughputMbps?.let { item { Text("Trafik perangkat: %.1f Mbps".format(it)) } }
            items(state.reports, key = { it.info.id }) { NetworkCard(it) }
            if (state.advice.isNotEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Saran", style = MaterialTheme.typography.titleMedium)
                            state.advice.forEach { Text("• " + AdviceText.of(it)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkCard(r: NetworkReport) {
    val s = r.smart
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (r.info.transport == Transport.WIFI) "Wi-Fi" else "Seluler", style = MaterialTheme.typography.titleMedium)
                Text(stageLabel(s.stage), color = stageColor(s.stage))
            }
            Text(
                s.stableMs?.let { "$it ms" } ?: "Mengukur…",
                style = MaterialTheme.typography.headlineLarge,
            )
            Text("Mentah: ${r.lastRttMs?.let { "$it ms" } ?: "timeout"} · ${trendLabel(s.trend)} · risiko lonjakan ${s.spikeRisk}%")
            Text("Jitter ${r.stats.jitterMs ?: "—"} ms · loss ${r.stats.lossPercent}%")
            if (r.info.transport == Transport.WIFI) {
                Text("Sinyal ${signalLabel(s.signal)}" + (r.info.rssiDbm?.let { " ($it dBm)" } ?: ""))
            }
            if (s.stage == Stage.RECOVERING) {
                LinearProgressIndicator(progress = { s.recoveryPercent / 100f }, modifier = Modifier.fillMaxWidth())
                Text("Pemulihan bertahap ${s.recoveryPercent}%")
            }
            Sparkline(r.history, Modifier.fillMaxWidth().height(56.dp))
        }
    }
}

private fun stageColor(s: Stage): Color = when (s) {
    Stage.STEADY -> Color(0xFF2E7D32)
    Stage.WATCH -> Color(0xFFF9A825)
    Stage.PROTECT -> Color(0xFFC62828)
    Stage.RECOVERING -> Color(0xFF1565C0)
}

@Composable
private fun Sparkline(history: List<Long?>, modifier: Modifier) {
    val line = MaterialTheme.colorScheme.primary
    val lossColor = Color(0xFFC62828)
    Canvas(modifier) {
        val values = history.filterNotNull()
        if (history.size < 2 || values.isEmpty()) return@Canvas
        val max = values.max().toFloat().coerceAtLeast(1f)
        val dx = size.width / (history.size - 1)
        val path = Path()
        var started = false
        history.forEachIndexed { i, v ->
            val x = i * dx
            if (v == null) {
                drawLine(lossColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2f)
                started = false
            } else {
                val y = size.height - v / max * size.height
                if (started) path.lineTo(x, y) else path.moveTo(x, y)
                started = true
            }
        }
        drawPath(path, line, style = Stroke(width = 3f))
    }
}
