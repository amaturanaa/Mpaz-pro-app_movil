package com.example.mpaz_pro_app_movil.screens.cuenta

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mpaz_pro_app_movil.components.CampoValidado
import com.example.mpaz_pro_app_movil.components.MensajeError
import com.example.mpaz_pro_app_movil.validacion.ValidadorCuenta
import com.example.mpaz_pro_app_movil.viewmodel.CuentaViewModel


// PANTALLA "OLVIDÉ MI CONTRASEÑA"
// Como los usuarios son ficticios no hay un correo real donde mandar un
// enlace: el servidor genera una contraseña temporal (POST /auth/recuperar)
// y la app la muestra. Después se cambia en "Mi perfil".
@Composable
fun RecuperarScreen(
    onVolver: () -> Unit,
    viewModel: CuentaViewModel = viewModel()
) {
    val estado by viewModel.recuperacion.collectAsState()

    LaunchedEffect(Unit) { viewModel.reiniciarRecuperacion() }
    BackHandler(onBack = onVolver)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Recuperar contraseña",
            style = MaterialTheme.typography.headlineMedium,
            color = GranateOscuroCuenta,
            fontWeight = FontWeight.Bold
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CelesteCuenta)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Escribe el correo de tu cuenta y te daremos una contraseña temporal.")

                CampoValidado(
                    valor = estado.correo,
                    alCambiar = { viewModel.editarCorreoRecuperacion(it) },
                    etiqueta = "Correo",
                    icono = Icons.Filled.Email,
                    error = estado.errorCorreo,
                    correcto = ValidadorCuenta.correo(estado.correo) == null,
                    teclado = KeyboardType.Email
                )

                MensajeError(estado.mensajeError)

                BotonEnviar(
                    texto = "🔑 Generar contraseña temporal",
                    textoCargando = "Generando...",
                    cargando = estado.enviando,
                    onClick = { viewModel.recuperar() }
                )
            }
        }

        // La contraseña temporal aparece desplegándose cuando llega.
        AnimatedVisibility(
            visible = estado.claveTemporal != null,
            enter = fadeIn() + expandVertically(),
            label = "claveTemporal"
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE6F4EA))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("✅ Tu contraseña temporal es:", fontWeight = FontWeight.SemiBold)
                    // SelectionContainer permite mantener presionado para copiarla.
                    SelectionContainer {
                        Text(
                            text = estado.claveTemporal.orEmpty(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Inicia sesión con ella y cámbiala en 👤 Mi perfil.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        TextButton(onClick = onVolver) {
            Text("← Volver a iniciar sesión", color = GranateOscuroCuenta)
        }
    }
}