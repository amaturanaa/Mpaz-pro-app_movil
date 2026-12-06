package com.example.mpaz_pro_app_movil.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpaz_pro_app_movil.red.RepositorioCuenta
import com.example.mpaz_pro_app_movil.validacion.ValidadorCuenta
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException



// ESTADOS DE LOS FORMULARIOS DE LA CUENTA
// Cada formulario guarda lo que escribió la persona y si está enviando.
// Los errores se CALCULAN aquí con ValidadorCuenta (no en la pantalla).
// "intentado" = ya tocó el botón una vez: desde ahí se muestran los errores.

data class EstadoRegistro(
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val confirmacion: String = "",
    val intentado: Boolean = false,
    val enviando: Boolean = false,
    val registrado: Boolean = false,
    val mensajeError: String? = null
) {
    val errorNombre get() = if (intentado) ValidadorCuenta.nombre(nombre) else null
    val errorCorreo get() = if (intentado) ValidadorCuenta.correo(correo) else null
    val errorClave get() = if (intentado) ValidadorCuenta.clave(clave) else null
    val errorConfirmacion get() =
        if (intentado) ValidadorCuenta.confirmacion(clave, confirmacion) else null

    val esValido: Boolean
        get() = ValidadorCuenta.nombre(nombre) == null &&
                ValidadorCuenta.correo(correo) == null &&
                ValidadorCuenta.clave(clave) == null &&
                ValidadorCuenta.confirmacion(clave, confirmacion) == null
}

data class EstadoRecuperacion(
    val correo: String = "",
    val intentado: Boolean = false,
    val enviando: Boolean = false,
    val claveTemporal: String? = null,
    val mensajeError: String? = null
) {
    val errorCorreo get() = if (intentado) ValidadorCuenta.correo(correo) else null
}


// VIEWMODEL DE LA CUENTA
// Maneja el registro y la recuperación de contraseña.
// Usa StateFlow: la pantalla lo observa con collectAsState() y se
// vuelve a dibujar sola cada vez que el estado cambia.
// El repositorio llega por parámetro para poder probarlo con MockK.
class CuentaViewModel(
    private val repositorio: RepositorioCuenta = RepositorioCuenta()
) : ViewModel() {

    private val _registro = MutableStateFlow(EstadoRegistro())
    val registro: StateFlow<EstadoRegistro> = _registro.asStateFlow()

    private val _recuperacion = MutableStateFlow(EstadoRecuperacion())
    val recuperacion: StateFlow<EstadoRecuperacion> = _recuperacion.asStateFlow()


    // ---------- REGISTRO ----------

    fun reiniciarRegistro() {
        _registro.value = EstadoRegistro()
    }

    // La pantalla manda el cambio, por ejemplo: editarRegistro { it.copy(nombre = texto) }
    fun editarRegistro(cambio: (EstadoRegistro) -> EstadoRegistro) {
        _registro.update { cambio(it).copy(mensajeError = null) }
    }

    fun registrar() {
        val actual = _registro.value
        if (actual.enviando) return
        _registro.update { it.copy(intentado = true, mensajeError = null) }
        if (!actual.esValido) return

        _registro.update { it.copy(enviando = true) }
        viewModelScope.launch {
            try {
                repositorio.registrar(actual.correo, actual.clave, actual.nombre)
                _registro.update { it.copy(enviando = false, registrado = true) }
            } catch (error: Exception) {
                Log.e(ETIQUETA, "registrar", error)
                _registro.update {
                    it.copy(
                        enviando = false,
                        mensajeError = mensajeDeError(
                            error,
                            conflicto = "Ya existe una cuenta con ese correo."
                        )
                    )
                }
            }
        }
    }


    // ---------- RECUPERAR CONTRASEÑA ----------

    fun reiniciarRecuperacion() {
        _recuperacion.value = EstadoRecuperacion()
    }

    fun editarCorreoRecuperacion(correo: String) {
        _recuperacion.update { it.copy(correo = correo, mensajeError = null) }
    }

    fun recuperar() {
        val actual = _recuperacion.value
        if (actual.enviando) return
        _recuperacion.update { it.copy(intentado = true, mensajeError = null) }
        if (ValidadorCuenta.correo(actual.correo) != null) return

        _recuperacion.update { it.copy(enviando = true) }
        viewModelScope.launch {
            try {
                val clave = repositorio.recuperar(actual.correo)
                _recuperacion.update { it.copy(enviando = false, claveTemporal = clave) }
            } catch (error: Exception) {
                Log.e(ETIQUETA, "recuperar", error)
                _recuperacion.update {
                    it.copy(
                        enviando = false,
                        mensajeError = mensajeDeError(
                            error,
                            noEncontrado = "No existe una cuenta con ese correo."
                        )
                    )
                }
            }
        }
    }


    // ---------- MANEJO DE EXCEPCIONES ----------
    // Convierte cada tipo de error en un mensaje claro para la pantalla.
    //   HttpException -> el servidor respondió con un código de error
    //   IOException   -> no hubo conexión (backend apagado, sin red)
    //   otra          -> error inesperado
    internal fun mensajeDeError(
        error: Exception,
        conflicto: String = "Ese dato ya existe.",
        noEncontrado: String = "No se encontró la cuenta.",
        noAutorizado: String = "Tu sesión venció. Vuelve a iniciar sesión."
    ): String = when (error) {
        is HttpException -> when (error.code()) {
            400 -> "Revisa los datos: el servidor los rechazó."
            401 -> noAutorizado
            404 -> noEncontrado
            409 -> conflicto
            else -> "El servidor respondió con un error (${error.code()})."
        }
        is IOException -> "No hay conexión con el servidor. Revisa que el backend esté encendido."
        else -> "Ocurrió un error inesperado. Inténtalo de nuevo."
    }

    private companion object {
        const val ETIQUETA = "CuentaViewModel"
    }
}