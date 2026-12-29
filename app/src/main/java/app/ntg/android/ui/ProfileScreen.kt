package app.ntg.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.ntg.android.data.Profile

@Composable
fun ProfileScreen(
    profiles: List<Profile>,
    activeId: String,
    onPick: (String) -> Unit,
    onCreate: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
) {
    var selectedId by remember { mutableStateOf(activeId.ifEmpty { profiles.firstOrNull()?.id ?: "" }) }
    var showCreate by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    val selected = profiles.firstOrNull { it.id == selectedId }

    Column(Modifier.fillMaxSize().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Quem está assistindo?", style = MaterialTheme.typography.displaySmall, color = NtgOnBackground)
        Spacer(Modifier.height(28.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(180.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(profiles, key = { it.id }) { p ->
                TvCard(
                    selected = p.id == selectedId,
                    onClick = { selectedId = p.id },
                    modifier = Modifier.height(170.dp),
                ) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        tint = if (p.id == activeId) NtgCyan else NtgMuted,
                        modifier = Modifier.size(56.dp).align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(p.name, style = MaterialTheme.typography.titleMedium, color = NtgOnBackground, modifier = Modifier.align(Alignment.CenterHorizontally))
                    if (p.id == activeId) {
                        Text("ativo", style = MaterialTheme.typography.bodySmall, color = NtgCyan, modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvButton("Assistir") { if (selectedId.isNotEmpty()) onPick(selectedId) }
            TvButton("Novo perfil") { showCreate = true }
            TvButton("Renomear") { if (selected != null) showRename = true }
            TvButton("Excluir") { if (selected != null && profiles.size > 1) showDelete = true }
        }
    }

    if (showCreate) {
        NameDialog("Novo perfil", "", onDismiss = { showCreate = false }) { name ->
            showCreate = false
            onCreate(name)
        }
    }
    if (showRename && selected != null) {
        NameDialog("Renomear perfil", selected.name, onDismiss = { showRename = false }) { name ->
            showRename = false
            onRename(selected.id, name)
        }
    }
    if (showDelete && selected != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            containerColor = NtgSurface,
            title = { Text("Excluir perfil", color = NtgOnBackground) },
            text = { Text("Excluir \"${selected.name}\"? Favoritos e progresso desse perfil serão apagados.", color = NtgMuted) },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    onDelete(selected.id)
                    selectedId = profiles.firstOrNull { it.id != selected.id }?.id ?: ""
                }) { Text("Excluir", color = NtgError) }
            },
            dismissButton = { TextButton({ showDelete = false }) { Text("Cancelar", color = NtgMuted) } },
        )
    }
}

@Composable
private fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NtgSurface,
        title = { Text(title, color = NtgOnBackground) },
        text = {
            OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true)
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name.trim()) }) { Text("Salvar", color = NtgCyan) }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar", color = NtgMuted) } },
    )
}