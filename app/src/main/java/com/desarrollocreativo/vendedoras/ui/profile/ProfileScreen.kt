package com.desarrollocreativo.vendedoras.ui.profile

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.desarrollocreativo.vendedoras.core.Session
import com.desarrollocreativo.vendedoras.ui.components.ConfirmDialog
import com.desarrollocreativo.vendedoras.ui.components.ScreenScaffold
import com.desarrollocreativo.vendedoras.ui.components.SecondaryButton
import com.desarrollocreativo.vendedoras.ui.theme.Space

@Composable
fun ProfileScreen(session: Session, onLogout: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    ScreenScaffold(title = "Perfil") { padding ->
        androidx.compose.foundation.layout.Column(Modifier.padding(padding).padding(Space.screen)) {
            Text(session.fullName, style = MaterialTheme.typography.headlineSmall)
            Text(session.email, modifier = Modifier.padding(top = Space.tight), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Sucursal: ${session.sucursaleName ?: "Sin sucursal"}",
                modifier = Modifier.padding(top = Space.tight, bottom = Space.section),
            )
            SecondaryButton(text = "Cerrar sesión", onClick = { confirm = true })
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
