package com.example.mpaz_pro_app_movil.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpaz_pro_app_movil.auth.Cuenta
import com.example.mpaz_pro_app_movil.red.ClaveActualIncorrectaException
import com.example.mpaz_pro_app_movil.red.RepositorioCuenta
import com.example.mpaz_pro_app_movil.red.SinSesionException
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
    val curso: String? = null,
    val correo: String = "",
    val clave: String = "",
    val confirmacion: String = "",
    val intentado: Boolean = false,
    val enviando: Boolean = false,
    val registrado: Boolean = false,
    val mensajeError: String? = null
) {
    val errorNombre get() = if (intentado) ValidadorCuenta.nombre(nombre) else null
    val errorCurso get() = if (intentado) ValidadorCuenta.curso(curso) else null
    val errorCorreo get() = if (intentado) ValidadorCuenta.correo(correo) else null
    val errorClave get() = if (intentado) ValidadorCuenta.clave(clave) else null
    val errorConfirmacion get() =
        if (intentado) ValidadorCuenta.confirmacion(clave, confirmacion) else null

    val esValido: Boolean
        get() = ValidadorCuenta.nombre(nombre) == null &&
                ValidadorCuenta.curso(curso) == null &&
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

// NUEVO: estado de Mi perfil.
// cuenta es de tipo Cuenta: la pantalla no sabe si es alumno, docente o UTP.
// El nombre siempre se puede cambiar. La contraseña solo si cambiarClave
// está activo (un Switch en la pantalla); si no, sus campos no se validan.
data class EstadoPerfil(
    val cuenta: Cuenta? = null,
    val cargando: Boolean = false,
    val nombre: String = "",
    val cambiarClave: Boolean = false,
    val claveActual: String = "",
    val claveNueva: String = "",
    val confirmacion: String = "",
    val intentado: Boolean = false,
    val enviando: Boolean = false,
    val guardado: Boolean = false,
    val sesionVencida: Boolean = false,
    val mensajeError: String? = null,
    // Lo que respondió el servidor cuando la clave actual no coincide.
    val claveActualRechazada: String? = null
) {
    val errorNombre get() = if (intentado) ValidadorCuenta.nombre(nombre) else null

    val errorClaveActual
        get() = if (intentado && cambiarClave) {
            ValidadorCuenta.claveActual(claveActual) ?: claveActualRechazada
        } else {
            claveActualRechazada
        }

    val errorClaveNueva
        get() = if (intentado && cambiarClave) ValidadorCuenta.claveNueva(claveActual, claveNueva) else null

    val errorConfirmacion
        get() = if (intentado && cambiarClave) ValidadorCuenta.confirmacion(claveNueva, confirmacion) else null

    val esValido: Boolean
        get() = ValidadorCuenta.nombre(nombre) == null &&
                (!cambiarClave || (
                        ValidadorCuenta.claveActual(claveActual) == null &&
                                ValidadorCuenta.claveNueva(claveActual, claveNueva) == null &&
                                ValidadorCuenta.confirmacion(claveNueva, confirmacion) == null
                        ))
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
                repositorio.registrar(actual.correo, actual.clave, actual.nombre, actual.curso.orEmpty())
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

    // ---------- MI PERFIL ----------

    private val _perfil = MutableStateFlow(EstadoPerfil())
    val perfil: StateFlow<EstadoPerfil> = _perfil.asStateFlow()

    // Pide la cuenta al servidor y deja el nombre listo para editar.
    fun cargarPerfil() {
        if (_perfil.value.cargando) return
        _perfil.update { it.copy(cargando = true, mensajeError = null) }
        viewModelScope.launch {
            try {
                val cuenta = repositorio.cargarPerfil()
                _perfil.update {
                    it.copy(cargando = false, cuenta = cuenta, nombre = cuenta.nombre)
                }
            } catch (error: Exception) {
                Log.e(ETIQUETA, "cargarPerfil", error)
                _perfil.update { estadoConError(it.copy(cargando = false), error) }
            }
        }
    }

    // La pantalla manda el cambio, por ejemplo: editarPerfil { it.copy(nombre = texto) }
    // Cualquier cambio borra los avisos anteriores (error y "guardado").
    fun editarPerfil(cambio: (EstadoPerfil) -> EstadoPerfil) {
        _perfil.update {
            cambio(it).copy(mensajeError = null, claveActualRechazada = null, guardado = false)
        }
    }

    fun guardarPerfil() {
        val actual = _perfil.value
        if (actual.enviando) return
        _perfil.update {
            it.copy(intentado = true, mensajeError = null, claveActualRechazada = null, guardado = false)
        }
        if (!actual.esValido) return

        _perfil.update { it.copy(enviando = true) }
        viewModelScope.launch {
            try {
                val cuenta = repositorio.guardarPerfil(
                    nombre = actual.nombre,
                    claveActual = if (actual.cambiarClave) actual.claveActual else "",
                    claveNueva = if (actual.cambiarClave) actual.claveNueva else ""
                )
                // Listo: se muestra la cuenta nueva y se vacían las contraseñas.
                _perfil.update {
                    EstadoPerfil(cuenta = cuenta, nombre = cuenta.nombre, guardado = true)
                }
            } catch (error: ClaveActualIncorrectaException) {
                _perfil.update {
                    it.copy(enviando = false, claveActualRechazada = error.message)
                }
            } catch (error: Exception) {
                Log.e(ETIQUETA, "guardarPerfil", error)
                _perfil.update { estadoConError(it.copy(enviando = false), error) }
            }
        }
    }

    // Al cerrar sesión, el perfil se olvida.
    fun reiniciarPerfil() {
        _perfil.value = EstadoPerfil()
    }

    // Sin sesión o con el token vencido (401) hay que volver a ingresar.
    private fun estadoConError(estado: EstadoPerfil, error: Exception): EstadoPerfil {
        val vencida = error is SinSesionException ||
                (error is HttpException && error.code() == 401)
        return estado.copy(
            sesionVencida = vencida,
            mensajeError = if (vencida) "Tu sesión venció. Vuelve a iniciar sesión."
            else mensajeDeError(error)
        )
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