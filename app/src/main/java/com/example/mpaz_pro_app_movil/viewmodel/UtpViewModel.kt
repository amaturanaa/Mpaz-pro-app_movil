package com.example.mpaz_pro_app_movil.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpaz_pro_app_movil.datos.repositorio.AlmacenMpaz
import com.example.mpaz_pro_app_movil.datos.model.EstadoUnidad
import com.example.mpaz_pro_app_movil.datos.model.Pregunta
import com.example.mpaz_pro_app_movil.datos.model.Unidad
import com.example.mpaz_pro_app_movil.datos.model.siguientesPermitidos
import com.example.mpaz_pro_app_movil.red.RepositorioContenidos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import com.example.mpaz_pro_app_movil.red.RepositorioPruebas
import com.example.mpaz_pro_app_movil.red.CambioDeEstado
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue


// VIEWMODEL DEL PERFIL UTP
// Las pantallas solo muestran y avisan lo que la persona tocó.
// Las reglas (qué se puede editar, qué cambio de estado es válido)
// y los guardados viven aquí.
//
// Casi todas las acciones devuelven:
//   - null          -> salió bien
//   - un texto      -> el motivo por el que no se pudo (la pantalla lo muestra)
class UtpViewModel(application: Application) : AndroidViewModel(application) {

    private val mensajeNoGuardo = "No se pudo guardar en el teléfono."

    // Aviso para la pantalla si el servidor no respondió al abrir.
    // null = se cargó bien (o todavía no se intenta).
    // Va ANTES de init: init llama a cargarDesdeBackend, que la usa.
    var errorCarga: String? by mutableStateOf(null)
        private set

    init {
        AlmacenMpaz.iniciar(application)
        cargarDesdeBackend()
    }

    // Pide las unidades al backend (contenidos-service) y reemplaza la lista.
    // Lo que llega se guarda también en el teléfono (Room): si después el
    // servidor no responde, se muestran esos datos y un aviso.
    fun cargarDesdeBackend() {
        errorCarga = null
        viewModelScope.launch {
            try {
                val (unidades, preguntas) = withContext(Dispatchers.IO) {
                    val lista = RepositorioContenidos.cargarUnidades()
                    val repositorio = RepositorioPruebas()
                    lista to lista.flatMap { repositorio.preguntasDeUnidad(it) }
                }
                AlmacenMpaz.unidades.clear()
                AlmacenMpaz.unidades.addAll(unidades)
                AlmacenMpaz.preguntas.clear()
                AlmacenMpaz.preguntas.addAll(preguntas)
                AlmacenMpaz.guardarUnidades(getApplication())
                AlmacenMpaz.guardarPreguntas(getApplication())
                Log.d("UtpViewModel", "unidades: ${unidades.size}, preguntas: ${preguntas.size}")
            } catch (error: Exception) {
                errorCarga = MENSAJE_SIN_SERVIDOR
                Log.e("UtpViewModel", "no se pudieron cargar las unidades del backend", error)
            }
        }
    }

    val unidades: List<Unidad> get() = AlmacenMpaz.unidades

    fun unidadPorId(id: Int): Unidad? = AlmacenMpaz.unidades.firstOrNull { it.id == id }

    fun preguntasDe(unidadId: Int): List<Pregunta> =
        AlmacenMpaz.preguntas.filter { it.unidadId == unidadId }

    fun siguienteIdUnidad(): Int = (AlmacenMpaz.unidades.maxOfOrNull { it.id } ?: 0) + 1

    fun siguienteIdPregunta(): Int = (AlmacenMpaz.preguntas.maxOfOrNull { it.id } ?: 0) + 1

    // Una unidad publicada no se toca: primero hay que deshabilitarla.
    fun puedeEditarse(unidad: Unidad): Boolean = unidad.estado != EstadoUnidad.PUBLICADO

    // Crea la unidad en el backend. Solo si el servidor la acepta, aparece en la lista.
    fun crearUnidad(unidad: Unidad): String? {
        val creada = try {
            runBlocking(Dispatchers.IO) { RepositorioContenidos.crearUnidad(unidad) }
        } catch (error: Exception) {
            Log.e("UtpViewModel", "el backend no aceptó crear la unidad", error)
            return mensajeDeRed(error, "crear la unidad")
        }
        AlmacenMpaz.unidades.add(creada)
        return if (AlmacenMpaz.guardarUnidades(getApplication())) null else mensajeNoGuardo
    }

    // Edita la unidad en el backend. Solo si el servidor la acepta, cambia en la lista.
    fun editarUnidad(unidad: Unidad): String? {
        val posicion = AlmacenMpaz.unidades.indexOfFirst { it.id == unidad.id }
        if (posicion == -1) return "La unidad ya no existe."
        if (!puedeEditarse(AlmacenMpaz.unidades[posicion])) {
            return "Una unidad publicada no se puede editar. Deshabilítala primero."
        }
        try {
            runBlocking(Dispatchers.IO) { RepositorioContenidos.editarUnidad(unidad) }
        } catch (error: Exception) {
            Log.e("UtpViewModel", "el backend no aceptó editar la unidad", error)
            return mensajeDeRed(error, "editar la unidad")
        }
        AlmacenMpaz.unidades[posicion] = unidad
        return if (AlmacenMpaz.guardarUnidades(getApplication())) null else mensajeNoGuardo
    }

    fun agregarPregunta(pregunta: Pregunta): String? {
        val unidad = unidadPorId(pregunta.unidadId) ?: return "La unidad ya no existe."
        if (!puedeEditarse(unidad)) {
            return "Una unidad publicada no admite cambios en sus preguntas."
        }
        val orden = AlmacenMpaz.preguntas.count { it.unidadId == unidad.id } + 1
        val creada = try {
            runBlocking(Dispatchers.IO) { RepositorioPruebas().agregarPregunta(unidad, pregunta, orden) }
        } catch (error: Exception) {
            Log.e("UtpViewModel", "el backend no aceptó la pregunta", error)
            return mensajeDeRed(error, "agregar la pregunta")
        }
        AlmacenMpaz.preguntas.add(creada)
        return if (AlmacenMpaz.guardarPreguntas(getApplication())) null else mensajeNoGuardo
    }

    fun eliminarPregunta(preguntaId: Int): String? {
        val pregunta = AlmacenMpaz.preguntas.firstOrNull { it.id == preguntaId }
            ?: return "La pregunta ya no existe."
        val unidad = unidadPorId(pregunta.unidadId) ?: return "La unidad ya no existe."
        if (!puedeEditarse(unidad)) {
            return "Una unidad publicada no admite cambios en sus preguntas."
        }
        try {
            runBlocking(Dispatchers.IO) { RepositorioPruebas().eliminarPregunta(preguntaId) }
        } catch (error: Exception) {
            Log.e("UtpViewModel", "el backend no aceptó borrar la pregunta", error)
            return mensajeDeRed(error, "borrar la pregunta")
        }
        AlmacenMpaz.preguntas.remove(pregunta)
        return if (AlmacenMpaz.guardarPreguntas(getApplication())) null else mensajeNoGuardo
    }

    // Cambia el estado respetando el flujo y las reglas de cada paso.
    fun cambiarEstado(unidadId: Int, nuevo: EstadoUnidad): String? {
        val posicion = AlmacenMpaz.unidades.indexOfFirst { it.id == unidadId }
        if (posicion == -1) return "La unidad ya no existe."
        val unidad = AlmacenMpaz.unidades[posicion]

        // 1. Solo se puede avanzar (o retroceder) por el flujo permitido.
        if (nuevo !in unidad.estado.siguientesPermitidos()) {
            return "No se puede pasar de ${unidad.estado.texto} a ${nuevo.texto}."
        }

        // 2. Una unidad sin preguntas no puede salir de borrador:
        //    el docente no tendría con qué evaluar.
        if (nuevo == EstadoUnidad.EN_REVISION && preguntasDe(unidadId).isEmpty()) {
            return "Agrega al menos una pregunta antes de enviar la unidad a revisión."
        }

        // 3. Se avisa al backend. Solo si lo acepta, el cambio se ve en la pantalla.
        try {
            runBlocking(Dispatchers.IO) { RepositorioContenidos.cambiarEstado(unidadId, nuevo) }
        } catch (error: Exception) {
            Log.e("UtpViewModel", "el backend no aceptó el cambio de estado", error)
            return mensajeDeRed(error, "cambiar el estado")
        }

        AlmacenMpaz.unidades[posicion] = unidad.copy(estado = nuevo)
        // El cambio quedó en el historial: se vuelve a pedir para mostrarlo.
        cargarHistorial(unidadId)
        return if (AlmacenMpaz.guardarUnidades(getApplication())) null else mensajeNoGuardo
    }

    // Historial de cambios de estado de la unidad abierta (admin-service):
    // de qué estado a cuál, quién lo hizo y cuándo.
    var historial: List<CambioDeEstado> by mutableStateOf(emptyList())
        private set

    fun cargarHistorial(unidadId: Int) {
        // Se limpia primero para no mostrar el historial de otra unidad.
        historial = emptyList()
        viewModelScope.launch {
            try {
                historial = withContext(Dispatchers.IO) {
                    RepositorioContenidos.historial(unidadId)
                }
            } catch (error: Exception) {
                Log.e("UtpViewModel", "no se pudo cargar el historial", error)
            }
        }
    }

    // Traduce los errores del servidor a un texto que se entienda.
    private fun mensajeDeRed(error: Exception, accion: String): String = when {
        error is HttpException && error.code() == 400 -> "El servidor rechazó los datos al intentar $accion."
        error is HttpException && error.code() == 403 -> "No tienes permiso para $accion."
        error is HttpException && error.code() == 404 -> "La unidad ya no existe en el servidor."
        error is HttpException && error.code() == 409 -> "El servidor no permite $accion en este momento."
        error is HttpException -> "El servidor respondió con error ${error.code()}."
        error is IOException -> "No hay conexión con el servidor."
        else -> "No se pudo $accion."
    }
}