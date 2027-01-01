package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

@Composable
fun UpdateBanner(version: String, onDownload: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalClubPalette.current
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = p.surfaceElevated, border = BorderStroke(1.dp, p.border)) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp)) {
            Text("Versão $version disponível", color = p.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Baixe e abra o arquivo para instalar por cima. Nada se perde.", Modifier.padding(top = 2.dp, end = 8.dp), color = p.textSecondary,
                style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Agora não", color = p.textSecondary) }
                TextButton(onClick = onDownload) { Text("Baixar", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
