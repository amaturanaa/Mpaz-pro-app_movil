package com.example.mpaz_pro_app_movil.auth

import android.util.Log
import com.example.mpaz_pro_app_movil.red.LoginRequest
import com.example.mpaz_pro_app_movil.red.RedMpaz
import com.example.mpaz_pro_app_movil.red.Sesion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException


// MODELOS DE AUTENTICACIÓN
// Enum representa los tres tipos de perfil.
// Cada usuario tendrá exactamente uno de estos roles.
enum class RolUsuario(val nombreVisible: String) {
    ALUMNO("Alumno"),
    DOCENTE("Docente"),
    UTP("UTP")
}

// El usuario que inició sesión. No lleva la contraseña:
// una vez que se entra, la clave ya no se necesita.
data class UsuarioDemo(
    val usuario: String,
    val nombre: String,
    val rol: RolUsuario
)

// RESULTADO DEL INICIO DE SESIÓN
// En vez de solo "usuario o null", la pantalla sabe POR QUÉ no se pudo
// entrar y muestra un mensaje distinto para cada caso.
sealed class ResultadoLogin {
    // Correo y clave correctos: se entra con este usuario.
    data class Correcto(val usuario: UsuarioDemo) : ResultadoLogin()

    // El backend respondió que el correo o la clave no calzan (401).
    object CredencialesIncorrectas : ResultadoLogin()

    // No se pudo llegar al servidor (backend apagado, sin red).
    object SinConexion : ResultadoLogin()

    // El servidor respondió con otro error, o la cuenta no tiene un rol válido.
    object ErrorDelServidor : ResultadoLogin()
}

// INICIO DE SESIÓN CON EL BACKEND (auth-service)
// Se envía el correo y la clave a POST /auth/login del gateway.
// El backend devuelve un token (JWT) con el rol dentro; la app lo
// guarda en Sesion y lo envía en cada petición siguiente.
// El perfil (Alumno, Docente o UTP) NO se elige: lo decide la cuenta.
object AutenticacionDemo {

    private const val ETIQUETA = "Autenticacion"

    // El backend llama ESTUDIANTE al perfil que la app llama ALUMNO.
    private fun rolDesdeBackend(rol: String?): RolUsuario? = when (rol) {
        "UTP" -> RolUsuario.UTP
        "DOCENTE" -> RolUsuario.DOCENTE
        "ESTUDIANTE" -> RolUsuario.ALUMNO
        else -> null
    }

    // Comprueba el correo y la clave en el backend y dice cómo salió.
    // Trabaja en segundo plano porque usa la red.
    // Cada tipo de excepción se convierte en un resultado distinto:
    //   HttpException 401 -> CredencialesIncorrectas
    //   IOException       -> SinConexion
    //   otra              -> ErrorDelServidor
    suspend fun iniciarSesion(
        usuarioIngresado: String,
        contrasenaIngresada: String
    ): ResultadoLogin = withContext(Dispatchers.IO) {
        try {
            val correo = usuarioIngresado.trim().lowercase()
            val respuesta = RedMpaz.api.login(LoginRequest(correo, contrasenaIngresada))
            val token = respuesta.token

            if (respuesta.status != "ok" || token.isNullOrBlank()) {
                Sesion.cerrar()
                return@withContext ResultadoLogin.CredencialesIncorrectas
            }

            // Guardamos el token para que las próximas peticiones lo lleven.
            Sesion.token = token

            // El rol sale de la cuenta (viene dentro del token).
            val rolDeLaCuenta = rolDesdeBackend(Sesion.rol)
            if (rolDeLaCuenta == null) {
                Log.e(ETIQUETA, "iniciarSesion: la cuenta tiene un rol desconocido (${Sesion.rol})")
                Sesion.cerrar()
                return@withContext ResultadoLogin.ErrorDelServidor
            }

            ResultadoLogin.Correcto(
                UsuarioDemo(
                    usuario = correo,
                    nombre = correo,
                    rol = rolDeLaCuenta
                )
            )
        } catch (error: HttpException) {
            Log.e(ETIQUETA, "iniciarSesion: el servidor respondió ${error.code()}", error)
            Sesion.cerrar()
            if (error.code() == 401) {
                ResultadoLogin.CredencialesIncorrectas
            } else {
                ResultadoLogin.ErrorDelServidor
            }
        } catch (error: IOException) {
            Log.e(ETIQUETA, "iniciarSesion: no se pudo conectar con el backend", error)
            Sesion.cerrar()
            ResultadoLogin.SinConexion
        } catch (error: Exception) {
            Log.e(ETIQUETA, "iniciarSesion: error inesperado", error)
            Sesion.cerrar()
            ResultadoLogin.ErrorDelServidor
        }
    }

    // Versión corta: el usuario si se pudo entrar; si no, null.
    suspend fun validar(
        usuarioIngresado: String,
        contrasenaIngresada: String
    ): UsuarioDemo? =
        (iniciarSesion(usuarioIngresado, contrasenaIngresada) as? ResultadoLogin.Correcto)?.usuario
}

// SESIÓN GUARDADA
// Cuando la app queda en segundo plano, Android puede cerrarla para liberar
// memoria. Al volver, la pantalla se reconstruye con lo que se guardó aquí.
// Si no se guardara el token, la app mostraría el panel pero el servidor
// respondería 401 en cada petición (el token solo vivía en memoria).
// Se guarda: correo, nombre, rol y token. Nunca la contraseña.
object SesionGuardada {

    fun aLista(usuario: UsuarioDemo?): List<String> =
        if (usuario == null) {
            emptyList()
        } else {
            listOf(usuario.usuario, usuario.nombre, usuario.rol.name, Sesion.token.orEmpty())
        }

    // null = no hay sesión que recuperar: se vuelve al login.
    fun desdeLista(datos: List<String>): UsuarioDemo? {
        if (datos.size != 4 || datos[3].isBlank()) return null
        val rol = RolUsuario.entries.firstOrNull { it.name == datos[2] } ?: return null
        Sesion.token = datos[3]
        return UsuarioDemo(usuario = datos[0], nombre = datos[1], rol = rol)
    }
}