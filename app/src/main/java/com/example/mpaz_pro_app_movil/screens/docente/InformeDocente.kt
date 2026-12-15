package com.example.mpaz_pro_app_movil.screens.docente

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.mpaz_pro_app_movil.components.CampoValidado
import com.example.mpaz_pro_app_movil.components.MensajeError
import com.example.mpaz_pro_app_movil.datos.Calificacion
import com.example.mpaz_pro_app_movil.datos.model.Unidad
import com.example.mpaz_pro_app_movil.informes.GeneradorPdfInforme
import com.example.mpaz_pro_app_movil.red.ObservacionDocente
import com.example.mpaz_pro_app_movil.ui.theme.AzulPrincipal
import com.example.mpaz_pro_app_movil.ui.theme.FondoTarjetas
import com.example.mpaz_pro_app_movil.ui.theme.TextoPrincipal
import com.example.mpaz_pro_app_movil.ui.theme.TextoSecundario
import com.example.mpaz_pro_app_movil.ui.theme.VerdePrincipal
import com.example.mpaz_pro_app_movil.validacion.Fechas
import com.example.mpaz_pro_app_movil.validacion.Validador
import com.example.mpaz_pro_app_movil.viewmodel.InformeUnidad
import com.example.mpaz_pro_app_movil.viewmodel.TextoInforme


// INFORMES DEL DOCENTE
// informes             : un informe por cada unidad ya asignada
// observaciones        : comentarios que el docente ya dejó
// unidadPorId          : para mostrar el nombre de la unidad de cada observación
// estudiantesDe        : códigos de quienes rindieron la prueba de una unidad
// onAgregarObservacion : (estudianteCodigo, unidadId, texto) -> null si salió bien,
//                        o el motivo del error
// onAvisar             : muestra un aviso corto abajo en la pantalla
//
// Informe protegido: solo existen informes de unidades asignadas, y de los
// estudiantes solo se muestra el código, nunca el nombre.
@Composable
fun InformeDocente(
    informes: List<InformeUnidad>,
    observaciones: List<ObservacionDocente>,
    unidadPorId: (Int) -> Unidad?,
    estudiantesDe: (Int) -> List<String>,
    onAgregarObservacion: (String, Int, String) -> String?,
    onAvisar: (String) -> Unit
) {
    if (informes.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = FondoTarjetas)
        ) {
            Text(
                text = "Todavía no hay informes. Asigna una unidad a un curso " +
                        "y aquí verás cómo le va a los estudiantes.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextoSecundario,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    Text(
        text = "Resultados por unidad",
        style = MaterialTheme.typography.titleMedium,
        color = TextoPrincipal
    )

    // ---------- Informe en PDF ----------
    // TextoInforme calcula el resumen y el logro (lógica, con pruebas
    // unitarias) y GeneradorPdfInforme dibuja el PDF con colores por
    // asignatura. Se comparte con un intent implícito (ACTION_SEND) y
    // FileProvider: no necesita permisos.
    // Solo lleva códigos de estudiante, nunca nombres.
    val contexto = LocalContext.current

    Button(
        onClick = {
            try {
                val fecha = Fechas.hoyVisible()
                val archivo = GeneradorPdfInforme.crear(
                    context = contexto,
                    informes = informes,
                    fechaEmision = fecha,
                    nombreArchivo = "Informe_MPAZ_${fecha.replace("/", "-")}.pdf"
                )
                val uri = FileProvider.getUriForFile(
                    contexto,
                    "${contexto.packageName}.animalfileprovider",
                    archivo
                )
                val envio = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_SUBJECT, "Informe pedagógico MPAZ PRO 2.º")
                    putExtra(Intent.EXTRA_STREAM, uri)
                    // Resumen en texto: lo usan como mensaje el correo y WhatsApp.
                    putExtra(Intent.EXTRA_TEXT, TextoInforme.armar(informes, fecha))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                contexto.startActivity(Intent.createChooser(envio, "Compartir informe PDF"))
            } catch (e: Exception) {
                onAvisar("No se pudo crear el PDF del informe.")
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Filled.Share, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Descargar informe en PDF")
    }

    informes.forEach { informe ->
        TarjetaInforme(informe)
    }

    Text(
        text = "Los resultados vienen del servidor: por estudiante y curso, se muestra la mejor nota.",
        style = MaterialTheme.typography.bodySmall,
        color = TextoSecundario
    )

    // ---------- Observaciones ----------
    FormularioObservacion(
        unidades = informes.map { it.unidad },
        estudiantesDe = estudiantesDe,
        onGuardar = onAgregarObservacion,
        onAvisar = onAvisar
    )

    Text(
        text = "Observaciones guardadas (${observaciones.size})",
        style = MaterialTheme.typography.titleMedium,
        color = TextoPrincipal
    )

    if (observaciones.isEmpty()) {
        Text("Todavía no hay observaciones.", color = TextoSecundario)
    }

    // La más reciente primero.
    observaciones.reversed().forEach { observacion ->
        val unidad = unidadPorId(observacion.unidadId)

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = FondoTarjetas)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${observacion.estudianteCodigo} · " +
                            "${unidad?.titulo ?: "Unidad"} · " +
                            Fechas.aVisible(observacion.fecha),
                    style = MaterialTheme.typography.labelLarge,
                    color = AzulPrincipal
                )
                Text(
                    text = observacion.texto,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextoPrincipal
                )
            }
        }
    }
}

// Tarjeta con los resultados de una unidad: por estudiante, intentos y mejor nota.
@Composable
private fun TarjetaInforme(informe: InformeUnidad) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FondoTarjetas)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = informe.unidad.asignatura,
                style = MaterialTheme.typography.labelLarge,
                color = AzulPrincipal
            )
            Text(
                text = informe.unidad.titulo,
                style = MaterialTheme.typography.titleMedium,
                color = TextoPrincipal
            )
            Text(
                text = "Cursos: ${informe.asignaciones.joinToString { it.curso }}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextoSecundario
            )

            if (informe.filas.isEmpty()) {
                Text(
                    text = "Ningún estudiante ha rendido esta prueba todavía.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoSecundario
                )
            } else {
                informe.filas.forEach { fila ->
                    Text(
                        text = "${fila.estudianteCodigo} · ${fila.curso}: " +
                                "intentos ${fila.intentosUsados} de ${fila.maxIntentos}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoPrincipal
                    )
                    fila.mejorNota?.let { mejor ->
                        Text(
                            text = "Mejor nota: ${Calificacion.formatear(mejor)}",
                            style = MaterialTheme.typography.titleSmall,
                            // Verde si aprobó (4,0 o más), rojo si no.
                            color = if (mejor >= 4.0) VerdePrincipal else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

// Formulario para dejar una observación sobre un estudiante en una unidad.
// Primero se elige la unidad; después aparecen SOLO los estudiantes que
// rindieron la prueba de esa unidad (sale del informe).
@Composable
private fun FormularioObservacion(
    unidades: List<Unidad>,
    estudiantesDe: (Int) -> List<String>,
    onGuardar: (String, Int, String) -> String?,
    onAvisar: (String) -> Unit
) {
    var unidadId by remember { mutableStateOf<Int?>(null) }
    var estudianteCodigo by remember { mutableStateOf<String?>(null) }
    var texto by remember { mutableStateOf("") }

    // Los errores solo se muestran después de tocar el botón la primera vez.
    var mostrarErrores by remember { mutableStateOf(false) }
    var errorAlGuardar by remember { mutableStateOf<String?>(null) }

    // Estudiantes que se pueden elegir: los que rindieron la unidad elegida.
    val estudiantes = unidadId?.let(estudiantesDe).orEmpty()

    // Cada error sale del Validador central. null significa "está bien".
    val errorUnidad = Validador.opcionElegida(unidadId?.toString(), "Elige una unidad.")
    val errorEstudiante = Validador.opcionElegida(estudianteCodigo, "Elige un estudiante.")
    val errorTexto = Validador.longitud(texto, "El texto de la observación", 10, 200)

    val todoCorrecto = errorUnidad == null && errorEstudiante == null && errorTexto == null

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

        Text(
            text = "Nueva observación",
            style = MaterialTheme.typography.titleMedium,
            color = TextoPrincipal
        )

        Text(text = "Unidad", style = MaterialTheme.typography.labelLarge)
        unidades.forEach { unidad ->
            FilterChip(
                modifier = Modifier.fillMaxWidth(),
                selected = unidadId == unidad.id,
                onClick = {
                    // Al cambiar de unidad, el estudiante elegido ya no sirve.
                    if (unidadId != unidad.id) estudianteCodigo = null
                    unidadId = unidad.id
                },
                label = { Text(unidad.titulo) }
            )
        }
        MensajeError(if (mostrarErrores) errorUnidad else null)

        // De cada estudiante solo se muestra el código, nunca el nombre.
        Text(text = "Estudiante", style = MaterialTheme.typography.labelLarge)
        when {
            unidadId == null -> Text(
                text = "Elige primero una unidad.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextoSecundario
            )
            estudiantes.isEmpty() -> Text(
                text = "Todavía ningún estudiante rindió la prueba de esta unidad.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextoSecundario
            )
            else -> estudiantes.forEach { codigo ->
                FilterChip(
                    modifier = Modifier.fillMaxWidth(),
                    selected = estudianteCodigo == codigo,
                    onClick = { estudianteCodigo = codigo },
                    label = { Text(codigo) }
                )
            }
        }
        MensajeError(if (mostrarErrores && unidadId != null) errorEstudiante else null)

        CampoValidado(
            valor = texto,
            alCambiar = { texto = it },
            etiqueta = "Observación",
            icono = Icons.Filled.Edit,
            error = if (mostrarErrores) errorTexto else null,
            correcto = errorTexto == null,
            ayuda = "Entre 10 y 200 caracteres.",
            unaLinea = false,
            lineasMinimas = 3
        )

        // Si el ViewModel rechaza guardar, aquí se explica por qué.
        MensajeError(errorAlGuardar)

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                mostrarErrores = true

                val unidadElegida = unidadId
                val estudianteElegido = estudianteCodigo
                if (todoCorrecto && unidadElegida != null && estudianteElegido != null) {
                    val error = onGuardar(estudianteElegido, unidadElegida, texto)
                    errorAlGuardar = error

                    // Si salió bien, el formulario queda limpio.
                    if (error == null) {
                        unidadId = null
                        estudianteCodigo = null
                        texto = ""
                        mostrarErrores = false
                        onAvisar("Observación guardada.")
                    }
                }
            }
        ) {
            Text("Guardar observación")
        }
    }
}