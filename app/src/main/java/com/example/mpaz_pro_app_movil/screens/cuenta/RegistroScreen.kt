package com.example.mpaz_pro_app_movil.screens.cuenta

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mpaz_pro_app_movil.components.CampoValidado
import com.example.mpaz_pro_app_movil.components.MensajeError
import com.example.mpaz_pro_app_movil.datos.Cursos
import com.example.mpaz_pro_app_movil.validacion.ValidadorCuenta
import com.example.mpaz_pro_app_movil.viewmodel.CuentaViewModel


// PANTALLA DE REGISTRO
// Crea una cuenta de estudiante en auth-service (POST /auth/register).
// La pantalla solo dibuja: las reglas y el envío viven en CuentaViewModel.
@Composable
fun RegistroScreen(
    onVolver: () -> Unit,
    viewModel: CuentaViewModel = viewModel()
) {
    // StateFlow -> State: cada cambio del estado vuelve a dibujar la pantalla.
    val estado by viewModel.registro.collectAsState()

    // Al entrar, el formulario parte limpio.
    LaunchedEffect(Unit) { viewModel.reiniciarRegistro() }

    // El botón "atrás" del teléfono vuelve al inicio de sesión.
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
            text = "Crear cuenta",
            style = MaterialTheme.typography.headlineMedium,
            color = GranateOscuroCuenta,
            fontWeight = FontWeight.Bold
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CelesteCuenta)
        ) {
            // AnimatedContent: al registrarse, el formulario se cambia
            // por el mensaje de éxito con una transición suave.
            AnimatedContent(
                targetState = estado.registrado,
                label = "registroListo"
            ) { registrado ->
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (registrado) {
                        Text(
                            text = "✅ ¡Cuenta creada!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = GranateOscuroCuenta
                        )
                        Text("Ya puedes iniciar sesión con ${estado.correo.trim().lowercase()}.")
                        BotonEnviar(
                            texto = "Ir a iniciar sesión",
                            textoCargando = "",
                            cargando = false,
                            onClick = onVolver
                        )
                    } else {
                        Text(
                            text = "🧒 Registro de estudiante",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = GranateOscuroCuenta
                        )
                        Text(
                            text = "Las cuentas de docente y UTP las crea el colegio.",
                            style = MaterialTheme.typography.bodySmall
                        )

                        CampoValidado(
                            valor = estado.nombre,
                            alCambiar = { texto -> viewModel.editarRegistro { it.copy(nombre = texto) } },
                            etiqueta = "Nombre",
                            icono = Icons.Filled.Person,
                            error = estado.errorNombre,
                            correcto = ValidadorCuenta.nombre(estado.nombre) == null
                        )

                        // Curso: el estudiante elige el suyo. Así solo ve
                        // las pruebas que el docente asignó a ese curso.
                        Text(text = "Curso", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Cursos.TODOS.forEach { curso ->
                                FilterChip(
                                    selected = estado.curso == curso,
                                    onClick = { viewModel.editarRegistro { it.copy(curso = curso) } },
                                    label = { Text(curso) }
                                )
                            }
                        }
                        MensajeError(estado.errorCurso)

                        CampoValidado(
                            valor = estado.correo,
                            alCambiar = { texto -> viewModel.editarRegistro { it.copy(correo = texto) } },
                            etiqueta = "Correo",
                            icono = Icons.Filled.Email,
                            error = estado.errorCorreo,
                            correcto = ValidadorCuenta.correo(estado.correo) == null,
                            teclado = KeyboardType.Email
                        )
                        CampoValidado(
                            valor = estado.clave,
                            alCambiar = { texto -> viewModel.editarRegistro { it.copy(clave = texto) } },
                            etiqueta = "Contraseña",
                            icono = Icons.Filled.Lock,
                            error = estado.errorClave,
                            correcto = ValidadorCuenta.clave(estado.clave) == null,
                            ayuda = "Entre ${ValidadorCuenta.CLAVE_MINIMO} y ${ValidadorCuenta.CLAVE_MAXIMO} caracteres, sin espacios.",
                            esClave = true
                        )
                        CampoValidado(
                            valor = estado.confirmacion,
                            alCambiar = { texto -> viewModel.editarRegistro { it.copy(confirmacion = texto) } },
                            etiqueta = "Repetir contraseña",
                            icono = Icons.Filled.Lock,
                            error = estado.errorConfirmacion,
                            correcto = estado.confirmacion.isNotEmpty() &&
                                    ValidadorCuenta.confirmacion(estado.clave, estado.confirmacion) == null,
                            esClave = true
                        )

                        // Error del servidor (correo repetido, sin conexión...).
                        MensajeError(estado.mensajeError)

                        BotonEnviar(
                            texto = "📝 Crear cuenta",
                            textoCargando = "Creando...",
                            cargando = estado.enviando,
                            onClick = { viewModel.registrar() }
                        )
                    }
                }
            }
        }

        // Solo mientras se llena el formulario: después de crear la cuenta
        // ya está el botón "Ir a iniciar sesión" y este sobraría.
        if (!estado.registrado) {
            TextButton(onClick = onVolver) {
                Text("← Volver a iniciar sesión", color = GranateOscuroCuenta)
            }
        }
    }
}