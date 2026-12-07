package com.example.mpaz_pro_app_movil.screens.cuenta

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mpaz_pro_app_movil.auth.Cuenta
import com.example.mpaz_pro_app_movil.components.CampoValidado
import com.example.mpaz_pro_app_movil.components.MensajeError
import com.example.mpaz_pro_app_movil.ui.theme.VerdePrincipal
import com.example.mpaz_pro_app_movil.validacion.ValidadorCuenta
import com.example.mpaz_pro_app_movil.viewmodel.CuentaViewModel
import com.example.mpaz_pro_app_movil.viewmodel.EstadoPerfil


// PANTALLA "MI PERFIL"
// La misma pantalla sirve para los tres perfiles. Trabaja con una variable
// de tipo Cuenta y NO pregunta si es alumno, docente o UTP: el emoji, el
// saludo y la descripción los da cada subclase (polimorfismo).
// Las reglas y el envío viven en CuentaViewModel; aquí solo se dibuja.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    viewModel: CuentaViewModel,
    onVolver: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val estado by viewModel.perfil.collectAsState()

    // Si todavía no se tiene la cuenta (por ejemplo, falló la primera
    // carga), se vuelve a pedir al entrar.
    LaunchedEffect(Unit) {
        if (estado.cuenta == null) viewModel.cargarPerfil()
    }

    // El botón "atrás" del teléfono vuelve al panel.
    BackHandler(onBack = onVolver)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi perfil") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val cuenta = estado.cuenta
            when {
                // La sesión venció: no tiene sentido mostrar el formulario.
                estado.sesionVencida -> AvisoSesionVencida(
                    mensaje = estado.mensajeError,
                    onCerrarSesion = onCerrarSesion
                )

                // Primera carga.
                cuenta == null && estado.cargando -> CargandoPerfil()

                // No se pudo cargar (sin conexión, error del servidor).
                cuenta == null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MensajeError(estado.mensajeError ?: "No se pudo cargar tu perfil.")
                    OutlinedButton(onClick = { viewModel.cargarPerfil() }) {
                        Text("Reintentar")
                    }
                }

                else -> {
                    TarjetaCuenta(cuenta)
                    FormularioPerfil(estado, viewModel)
                }
            }
        }
    }
}


// TARJETA DE LA CUENTA
// Recibe una Cuenta (sin saber cuál) y le pide su emoji, saludo,
// rol y descripción. Cada subclase responde a su manera.
@Composable
private fun TarjetaCuenta(cuenta: Cuenta) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CelesteCuenta)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = cuenta.emoji, fontSize = 56.sp)

            // AnimatedContent: al guardar un nombre nuevo, el saludo
            // cambia con una transición suave.
            AnimatedContent(targetState = cuenta.saludo(), label = "saludoPerfil") { saludo ->
                Text(
                    text = saludo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = GranateOscuroCuenta,
                    textAlign = TextAlign.Center
                )
            }

            AssistChip(
                onClick = {},
                label = { Text(cuenta.rol.nombreVisible) }
            )

            Text(
                text = cuenta.correo,
                style = MaterialTheme.typography.bodyMedium
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            Text(
                text = cuenta.descripcion(),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}


// FORMULARIO: nombre y, si se activa el switch, la contraseña.
@Composable
private fun FormularioPerfil(estado: EstadoPerfil, viewModel: CuentaViewModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "✏️ Editar mis datos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GranateOscuroCuenta
            )

            CampoValidado(
                valor = estado.nombre,
                alCambiar = { texto -> viewModel.editarPerfil { it.copy(nombre = texto) } },
                etiqueta = "Nombre",
                icono = Icons.Filled.Person,
                error = estado.errorNombre,
                correcto = ValidadorCuenta.nombre(estado.nombre) == null
            )

            // Switch: toda la fila se puede tocar, no solo el interruptor.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = estado.cambiarClave,
                        role = Role.Switch,
                        onValueChange = { activo ->
                            viewModel.editarPerfil { it.copy(cambiarClave = activo) }
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cambiar contraseña", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = if (estado.cambiarClave) "Escribe la actual y la nueva."
                        else "Tu contraseña no se modificará.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(checked = estado.cambiarClave, onCheckedChange = null)
            }

            // Los campos de contraseña aparecen y desaparecen con animación.
            AnimatedVisibility(
                visible = estado.cambiarClave,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoValidado(
                        valor = estado.claveActual,
                        alCambiar = { texto -> viewModel.editarPerfil { it.copy(claveActual = texto) } },
                        etiqueta = "Contraseña actual",
                        icono = Icons.Filled.Lock,
                        error = estado.errorClaveActual,
                        correcto = false,
                        esClave = true
                    )
                    CampoValidado(
                        valor = estado.claveNueva,
                        alCambiar = { texto -> viewModel.editarPerfil { it.copy(claveNueva = texto) } },
                        etiqueta = "Contraseña nueva",
                        icono = Icons.Filled.Lock,
                        error = estado.errorClaveNueva,
                        correcto = ValidadorCuenta.claveNueva(estado.claveActual, estado.claveNueva) == null,
                        ayuda = "Entre ${ValidadorCuenta.CLAVE_MINIMO} y ${ValidadorCuenta.CLAVE_MAXIMO} caracteres, sin espacios.",
                        esClave = true
                    )
                    CampoValidado(
                        valor = estado.confirmacion,
                        alCambiar = { texto -> viewModel.editarPerfil { it.copy(confirmacion = texto) } },
                        etiqueta = "Repetir contraseña nueva",
                        icono = Icons.Filled.Lock,
                        error = estado.errorConfirmacion,
                        correcto = estado.confirmacion.isNotEmpty() &&
                                ValidadorCuenta.confirmacion(estado.claveNueva, estado.confirmacion) == null,
                        esClave = true
                    )
                }
            }

            // Error del servidor (sin conexión, datos rechazados...).
            MensajeError(estado.mensajeError)

            // Aviso de éxito con animación.
            AnimatedVisibility(visible = estado.guardado) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = VerdePrincipal
                    )
                    Text("Cambios guardados.", color = VerdePrincipal)
                }
            }

            BotonEnviar(
                texto = "💾 Guardar cambios",
                textoCargando = "Guardando...",
                cargando = estado.enviando,
                onClick = { viewModel.guardarPerfil() }
            )
        }
    }
}


@Composable
private fun CargandoPerfil() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CircularProgressIndicator(color = GranateCuenta)
        Text("Cargando tu perfil...")
    }
}


@Composable
private fun AvisoSesionVencida(mensaje: String?, onCerrarSesion: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CelesteCuenta)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "⏰ ${mensaje ?: "Tu sesión venció. Vuelve a iniciar sesión."}",
                style = MaterialTheme.typography.titleMedium,
                color = GranateOscuroCuenta
            )
            BotonEnviar(
                texto = "Ir a iniciar sesión",
                textoCargando = "",
                cargando = false,
                onClick = onCerrarSesion
            )
        }
    }
}