package app.ntg.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.ntg.android.data.Source
import app.ntg.android.data.SourceType

@Composable
fun ListsScreen(
    sources: List<Source>,
    activeSourceId: String,
    onOpenSetup: () -> Unit,
    onOpenSource: (Source) -> Unit,
    onDeleteSource: (String) -> Unit,
    onSaveEpg: (Source, String) -> Unit,
) {
    var epgDialog by remember { mutableStateOf<Source?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvButton("Adicionar lista / QR") { onOpenSetup() }
        }
        Spacer(Modifier.height(12.dp))
        if (sources.isEmpty()) {
            Text("Nenhuma lista salva. Envie uma pelo QR ou adicione a URL.", color = NtgMuted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(sources, key = { it.id }) { s ->
                    TvCard(selected = s.id == activeSourceId, onClick = { onOpenSource(s) }, modifier = Modifier.fillMaxWidth()) {
                        Text(s.name, style = MaterialTheme.typography.titleSmall, color = NtgOnBackground)
                        Text(
                            (if (s.type == SourceType.XTREAM) "Xtream · " else "M3U · ") + s.url,
                            style = MaterialTheme.typography.bodySmall,
                            color = NtgMuted,
                            maxLines = 1,
                        )
                        Text(
                            if (s.epgUrl.isEmpty()) "EPG: não configurado" else "EPG: ${s.epgUrl}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NtgMuted,
                            maxLines = 1,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TvButton("Abrir") { onOpenSource(s) }
                            TvButton("URL XMLTV") { epgDialog = s }
                            TvButton("Excluir") { onDeleteSource(s.id) }
                        }
                    }
                }
            }
        }
    }

    val s = epgDialog
    if (s != null) {
        var url by remember(s.id) { mutableStateOf(s.epgUrl) }
        AlertDialog(
            onDismissRequest = { epgDialog = null },
            containerColor = NtgSurface,
            title = { Text("EPG de ${s.name}", color = NtgOnBackground) },
            text = {
                OutlinedTextField(
                    url, { url = it },
                    label = { Text("URL XMLTV") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    epgDialog = null
                    onSaveEpg(s, url.trim())
                }) { Text("Salvar e recarregar", color = NtgCyan) }
            },
            dismissButton = { TextButton({ epgDialog = null }) { Text("Cancelar", color = NtgMuted) } },
        )
    }
}

@Composable
fun SettingsScreen(onOpenProfiles: () -> Unit) {
    var diagFile by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val diag = remember(diagFile) {
        diagFile?.let { n -> runCatching { java.io.File(context.filesDir, n).readText() }.getOrNull() }
    }

    Column(Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvButton("Perfis") { onOpenProfiles() }
            TvButton("Diagnóstico da carga") { diagFile = "last_load.txt" }
            TvButton("Diagnóstico do player") { diagFile = "last_play.txt" }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "O diagnóstico da carga mostra contagens por tipo e os maiores grupos de canais com um exemplo de cada. " +
                "O do player mostra o erro exato da última reprodução (codec, resolução e causa).",
            style = MaterialTheme.typography.bodyMedium,
            color = NtgMuted,
        )
        Spacer(Modifier.weight(1f))
        Text("NTG 1.0 (1)", style = MaterialTheme.typography.bodySmall, color = NtgMuted)
    }

    if (diagFile != null) {
        AlertDialog(
            onDismissRequest = { diagFile = null },
            containerColor = NtgSurface,
            title = {
                Text(
                    if (diagFile == "last_play.txt") "Diagnóstico do player" else "Diagnóstico da última carga",
                    color = NtgOnBackground,
                )
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        diag ?: "Nenhum registro ainda.",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = NtgOnBackground,
                    )
                }
            },
            confirmButton = { TextButton({ diagFile = null }) { Text("Fechar", color = NtgCyan) } },
        )
    }
}