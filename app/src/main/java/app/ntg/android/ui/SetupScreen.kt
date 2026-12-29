package app.ntg.android.ui

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.ntg.android.R
import app.ntg.android.data.Source
import app.ntg.android.data.SourceType
import app.ntg.android.transfer.ConfigServer
import app.ntg.android.transfer.NetworkUtil
import java.io.File

@Composable
fun SetupScreen(
    sources: List<Source>,
    onSourceAdded: (Source) -> Unit,
    onOpen: (Source) -> Unit,
    onDelete: (String) -> Unit,
) {
    val context = LocalContext.current
    val currentOnAdded by rememberUpdatedState(onSourceAdded)
    var port by remember { mutableIntStateOf(-1) }
    var showManual by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Source?>(null) }

    DisposableEffect(Unit) {
        val server = ConfigServer(File(context.filesDir, "uploads")) { source ->
            Handler(Looper.getMainLooper()).post { currentOnAdded(source) }
        }
        port = server.start()
        onDispose { server.stop() }
    }

    val ip = remember { NetworkUtil.localIpv4() ?: "IP_DA_TV" }
    val address = if (port > 0) "http://$ip:$port" else "Iniciando servidor…"

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val narrow = maxWidth < 760.dp
        val qrSize = if (maxWidth < 420.dp) (maxWidth - 90.dp).coerceAtMost(240.dp) else 240.dp
        if (narrow) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                QrPane(address, port, qrSize.value.toInt()) { showManual = true }
                Spacer(Modifier.height(24.dp))
                SavedLists(sources, onOpen, { editing = it }, onDelete)
            }
        } else {
            Row(Modifier.fillMaxSize().padding(32.dp), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                Column(
                    Modifier.width(360.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    QrPane(address, port, qrSize.value.toInt()) { showManual = true }
                }
                Column(Modifier.weight(1f)) {
                    SavedLists(sources, onOpen, { editing = it }, onDelete)
                }
            }
        }
    }

    if (showManual) {
        ManualSourceDialog(
            initial = null,
            onDismiss = { showManual = false },
            onSave = { s ->
                showManual = false
                onSourceAdded(s)
            },
        )
    }
    val ed = editing
    if (ed != null) {
        ManualSourceDialog(
            initial = ed,
            onDismiss = { editing = null },
            onSave = { s ->
                editing = null
                onSourceAdded(s)
            },
        )
    }
}

@Composable
private fun QrPane(address: String, port: Int, qrSize: Int, onManual: () -> Unit) {
    Image(
        painter = painterResource(R.drawable.ntg_icon),
        contentDescription = "NTG",
        modifier = Modifier.size(96.dp),
    )
    Spacer(Modifier.height(8.dp))
    Image(
        painter = painterResource(R.drawable.ntg_wordmark),
        contentDescription = null,
        modifier = Modifier.fillMaxWidth().height(56.dp),
    )
    Spacer(Modifier.height(8.dp))
    Text("Envie a lista do celular para a TV", style = MaterialTheme.typography.titleMedium, color = NtgOnBackground)
    Spacer(Modifier.height(20.dp))
    if (port > 0) {
        Box(
            Modifier
                .border(2.dp, Brush.horizontalGradient(listOf(NtgCyan, NtgPrimary)), RoundedCornerShape(24.dp))
                .padding(8.dp),
        ) {
            Box(Modifier.background(NtgOnBackground, RoundedCornerShape(16.dp)).padding(10.dp)) {
                QrImage(address, qrSize)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Box(Modifier.background(NtgSurfaceVariant, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(address, style = MaterialTheme.typography.titleMedium, color = NtgCyan)
    }
    Spacer(Modifier.height(8.dp))
    Text(
        "Escaneie o QR com a câmera do celular, abra o endereço e envie a URL M3U, o arquivo .m3u ou os dados Xtream. TV e celular precisam estar na mesma rede Wi-Fi.",
        style = MaterialTheme.typography.bodyMedium,
        color = NtgMuted,
    )
    Spacer(Modifier.height(16.dp))
    TvButton("Adicionar manualmente", onClick = onManual)
}

@Composable
private fun SavedLists(
    sources: List<Source>,
    onOpen: (Source) -> Unit,
    onEdit: (Source) -> Unit,
    onDelete: (String) -> Unit,
) {
    Text("Listas salvas", style = MaterialTheme.typography.headlineSmall, color = NtgOnBackground)
    Spacer(Modifier.height(12.dp))
    if (sources.isEmpty()) {
        Text("Nenhuma lista ainda. Envie pelo QR ao lado.", color = NtgMuted)
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            sources.forEach { s ->
                TvCard(onClick = { onOpen(s) }, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (s.type == SourceType.XTREAM) "XTREAM" else "M3U",
                            style = MaterialTheme.typography.labelMedium,
                            color = NtgBackground,
                            modifier = Modifier
                                .background(if (s.type == SourceType.XTREAM) NtgPrimary else NtgCyan, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                        Text(s.name, style = MaterialTheme.typography.titleMedium, color = NtgOnBackground)
                    }
                    Text(
                        s.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = NtgMuted,
                        maxLines = 1,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TvButton("Abrir") { onOpen(s) }
                        TvButton("Editar") { onEdit(s) }
                        TvButton("Excluir") { onDelete(s.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualSourceDialog(initial: Source?, onDismiss: () -> Unit, onSave: (Source) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var url by remember { mutableStateOf(if (initial?.type == SourceType.M3U) initial.url else "") }
    var host by remember { mutableStateOf(if (initial?.type == SourceType.XTREAM) initial.url else "") }
    var user by remember { mutableStateOf(initial?.username ?: "") }
    var pass by remember { mutableStateOf(initial?.password ?: "") }
    var epg by remember { mutableStateOf(initial?.epgUrl ?: "") }
    var xtream by remember { mutableStateOf(initial?.type == SourceType.XTREAM) }
    var dialogError by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NtgSurface,
        title = { Text(if (initial != null) "Editar lista" else if (xtream) "Adicionar Xtream" else "Adicionar lista M3U", color = NtgOnBackground) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvButton(if (xtream) "Usar M3U" else "Usar Xtream") { xtream = !xtream }
                }
                OutlinedTextField(name, { name = it }, label = { Text("Nome da lista") }, singleLine = true)
                if (xtream) {
                    OutlinedTextField(host, { host = it }, label = { Text("Servidor (http://host:porta)") }, singleLine = true)
                    OutlinedTextField(user, { user = it }, label = { Text("Usuário") }, singleLine = true)
                    OutlinedTextField(pass, { pass = it }, label = { Text("Senha") }, singleLine = true)
                } else {
                    OutlinedTextField(url, { url = it }, label = { Text("URL ou caminho do arquivo M3U") }, singleLine = true)
                }
                OutlinedTextField(epg, { epg = it }, label = { Text("URL XMLTV (EPG, opcional)") }, singleLine = true)
                if (dialogError.isNotEmpty()) {
                    Text(dialogError, color = NtgError, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val id = initial?.id ?: "s${System.currentTimeMillis()}"
                val createdAt = initial?.createdAt ?: System.currentTimeMillis()
                val base = host.trim().trimEnd('/').let { h ->
                    if (h.isEmpty() || h.startsWith("http://") || h.startsWith("https://")) h else "http://$h"
                }
                if (xtream) {
                    onSave(Source(id, name.ifBlank { base }, SourceType.XTREAM, url = base, username = user.trim(), password = pass.trim(), epgUrl = epg.trim(), createdAt = createdAt))
                } else {
                    val norm = runCatching { app.ntg.android.source.SourceDetect.normalizeUrl(url) }
                    norm.fold(
                        onSuccess = { onSave(Source(id, name.ifBlank { "Lista M3U" }, SourceType.M3U, url = it, epgUrl = epg.trim(), createdAt = createdAt)) },
                        onFailure = { dialogError = it.message ?: "URL inválida." },
                    )
                }
            }) { Text("Salvar", color = NtgCyan) }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar", color = NtgMuted) } },
    )
}