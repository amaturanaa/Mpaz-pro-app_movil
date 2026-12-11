package com.example.mpaz_pro_app_movil.viewmodel

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpaz_pro_app_movil.datos.model.EstadoUnidad
import com.example.mpaz_pro_app_movil.datos.model.Unidad
import com.example.mpaz_pro_app_movil.red.DatosEstudianteMpaz
import com.example.mpaz_pro_app_movil.red.RedMpaz
import com.example.mpaz_pro_app_movil.red.RepositorioAsignaciones
import com.example.mpaz_pro_app_movil.red.RepositorioContenidos
import com.example.mpaz_pro_app_movil.red.RepositorioEvaluaciones
import com.example.mpaz_pro_app_movil.validacion.Fechas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


// UNA UNIDAD QUE EL DOCENTE ASIGNÓ
data class UnidadAsignada(
    val unidad: Unidad,
    val cursos: List<String>,
    val fechaHasta: String
)

// UNA PRUEBA QUE EL ALUMNO PUEDE RENDIR, CON SU AVANCE
// Todo viene del backend: intentos, mejor nota y promedio.
// fechaInicio y fechaFin vienen en formato año-mes-día (2026-12-15).
data class PruebaUnidad(
    val unidad: Unidad,
    val asignacionId: Int,
    val maxIntentos: Int,
    val intentosUsados: Int,
    val mejorNota: Double?,
    val promedio: Double?,
    val fechaInicio: String = "",
    val fechaFin: String = ""
) {
    // null si hoy se puede rendir; si no, el motivo que ve el alumno.
    // Las fechas año-mes-día se pueden comparar como texto.
    fun motivoNoDisponible(hoy: String = Fechas.hoyIso()): String? = when {
        fechaInicio.isNotBlank() && hoy < fechaInicio ->
            "Disponible desde el ${Fechas.aVisible(fechaInicio)}"
        fechaFin.isNotBlank() && hoy > fechaFin ->
            "Cerrada el ${Fechas.aVisible(fechaFin)}"
        else -> null
    }
}


// VIEWMODEL DEL PERFIL ALUMNO
// Los datos vienen del backend, filtrados por el curso del alumno.
// No se usa AlmacenMpaz: así lo que el alumno ve no depende de lo que haya en el teléfono.
class EstudianteViewModel(application: Application) : AndroidViewModel(application) {

    var unidadesAsignadas: List<UnidadAsignada> by mutableStateOf(emptyList())
        private set

    var pruebasAsignadas: List<PruebaUnidad> by mutableStateOf(emptyList())
        private set

    var cargando: Boolean by mutableStateOf(false)
        private set

    var errorCarga: String? by mutableStateOf(null)
        private set

    val asignaturas: List<String> = listOf(
        "Lenguaje y Comunicación",
        "Matemáticas",
        "Ciencias Naturales",
        "Historia, Geografía y Ciencias Sociales"
    )

    init {
        cargarDesdeBackend()
    }

    // Trae unidades, asignaciones del curso e intentos usados por el alumno.
    // Solo muestra unidades PUBLICADAS que tengan asignación al curso del alumno.
    fun cargarDesdeBackend() {
        viewModelScope.launch {
            cargando = true
            errorCarga = null
            try {
                val (unidades, asignaciones, avances) = withContext(Dispatchers.IO) {
                    val unidades = RepositorioContenidos.cargarUnidades()
                    val asignaciones = RepositorioAsignaciones(RedMpaz.api)
                        .todasLasAsignaciones(DatosEstudianteMpaz.CURSO)
                    val avances = RepositorioEvaluaciones().miAvance()
                    Triple(unidades, asignaciones, avances)
                }

                val asignadas = unidades
                    .filter { it.estado == EstadoUnidad.PUBLICADO }
                    .mapNotNull { unidad ->
                        val deLaUnidad = asignaciones.filter { it.unidadId == unidad.id }
                        if (deLaUnidad.isEmpty()) {
                            null
                        } else {
                            UnidadAsignada(
                                unidad = unidad,
                                cursos = deLaUnidad.map { it.curso }.distinct(),
                                fechaHasta = Fechas.aVisible(deLaUnidad.maxOf { it.fechaFin })
                            )
                        }
                    }

                val pruebas = asignaciones.mapNotNull { asignacion ->
                    val unidad = asignadas.firstOrNull { it.unidad.id == asignacion.unidadId }
                        ?.unidad
                        ?: return@mapNotNull null
                    val avance = avances.firstOrNull { it.asignacionId == asignacion.id.toLong() }
                    PruebaUnidad(
                        unidad = unidad,
                        asignacionId = asignacion.id,
                        maxIntentos = asignacion.maxIntentos,
                        intentosUsados = avance?.intentosUsados ?: 0,
                        mejorNota = avance?.mejorNota,
                        promedio = avance?.promedio,
                        fechaInicio = asignacion.fechaInicio,
                        fechaFin = asignacion.fechaFin
                    )
                }

                unidadesAsignadas = asignadas
                pruebasAsignadas = pruebas
                Log.d("EstudianteViewModel", "asignadas: ${asignadas.size}, pruebas: ${pruebas.size}")
            } catch (error: Exception) {
                Log.e("EstudianteViewModel", "no se pudieron cargar las unidades del curso", error)
                errorCarga = "No se pudieron cargar tus unidades. Revisa la conexión."
            } finally {
                cargando = false
            }
        }
    }
}