package com.desarrollocreativo.vendedoras.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.desarrollocreativo.vendedoras.core.Session
import com.desarrollocreativo.vendedoras.ui.components.ConfirmDialog
import com.desarrollocreativo.vendedoras.ui.components.InfoRow
import com.desarrollocreativo.vendedoras.ui.components.ScreenScaffold
import com.desarrollocreativo.vendedoras.ui.components.SecondaryButton
import com.desarrollocreativo.vendedoras.ui.theme.AppColors
import com.desarrollocreativo.vendedoras.ui.theme.Space

@Composable
fun ProfileScreen(session: Session, onLogout: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val initials = session.fullName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }

    ScreenScaffold(title = "Perfil", subtitle = "Tu sesión en la tienda") { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(Space.screen),
            verticalArrangement = Arrangement.spacedBy(Space.mid),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(AppColors.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(initials, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.tertiary)
            }
            Text(session.fullName, style = MaterialTheme.typography.headlineSmall)
            InfoRow(label = "Correo", value = session.email)
            InfoRow(label = "Sucursal", value = session.sucursaleName ?: "Sin sucursal")
            InfoRow(label = "Empresa", value = session.tenant)
            SecondaryButton(
                text = "Cerrar sesión",
                onClick = { confirm = true },
                modifier = Modifier.fillMaxWidth().padding(top = Space.tight),
            )
        }
    }
    if (confirm) {
        ConfirmDialog(
            title = "Cerrar sesión",
            body = "Tendrás que volver a entrar para vender.",
            confirmLabel = "Salir",
            onConfirm = {
                confirm = false
                onLogout()
            },
            onDismiss = { confirm = false },
        )
    }
}
