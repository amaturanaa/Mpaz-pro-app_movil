package com.example.mpaz_pro_app_movil.screens.cuenta

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Colores del logo del colegio, los mismos del inicio de sesión.
internal val CelesteCuenta = Color(0xFFD6F3F9)
internal val GranateCuenta = Color(0xFFC23251)
internal val GranateOscuroCuenta = Color(0xFF7A1F33)


// BOTÓN CON CARGA
// Mientras se envía, el texto se funde (Crossfade) con un circulito de
// carga, igual que el botón de iniciar sesión. Así la persona sabe que
// la app está trabajando y no toca dos veces.
@Composable
internal fun BotonEnviar(
    texto: String,
    textoCargando: String,
    cargando: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !cargando,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = GranateCuenta)
    ) {
        Crossfade(targetState = cargando, label = "botonEnviarCuenta") { estaCargando ->
            if (estaCargando) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Text(textoCargando)
                }
            } else {
                Text(texto)
            }
        }
    }
}