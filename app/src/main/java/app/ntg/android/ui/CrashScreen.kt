package app.ntg.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CrashScreen(report: String, onContinue: () -> Unit, onSetup: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text("O app fechou inesperadamente", style = MaterialTheme.typography.headlineMedium, color = NtgOnBackground)
        Spacer(Modifier.height(8.dp))
        Text(
            "Envie um print desta tela para corrigirmos a causa. O relatório abaixo é o erro técnico exato.",
            color = NtgMuted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        TvCard(onClick = {}, modifier = Modifier.weight(1f).fillMaxWidth()) {
            Text(
                report,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = NtgOnBackground,
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvButton("Continuar", onClick = onContinue)
            TvButton("Enviar outra lista", onClick = onSetup)
        }
    }
}