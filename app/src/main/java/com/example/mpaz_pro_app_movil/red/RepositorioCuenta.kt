package com.example.mpaz_pro_app_movil.red

import com.example.mpaz_pro_app_movil.auth.Cuenta
import com.google.gson.Gson
import retrofit2.HttpException

// NUEVO: no hay token guardado (nadie inició sesión).
class SinSesionException : Exception("No hay una sesión iniciada")

// NUEVO: el servidor dijo que la contraseña actual no es correcta.
class ClaveActualIncorrectaException(mensaje: String) : Exception(mensaje)

// REPOSITORIO DE LA CUENTA (auth-service)
// Registro, recuperar contraseña y Mi perfil.
// Igual que los otros repositorios: recibe la API por parámetro para que
// en las pruebas se pueda reemplazar por una falsa (MockK).
// Si el servidor responde con error (400, 404, 409) Retrofit lanza
// HttpException; si no hay conexión, IOException. El ViewModel las atrapa.
//
// token: de dónde se lee el token de la sesión. Por defecto, de Sesion;
// en las pruebas se reemplaza por uno fijo.
class RepositorioCuenta(
    private val api: ApiMpaz = RedMpaz.api,
    private val token: () -> String? = { Sesion.token }
) {

    // Crea una cuenta de estudiante en el curso que eligió.
    suspend fun registrar(correo: String, clave: String, nombre: String, curso: String) {
        api.registrar(
            RegistroRequest(
                email = limpiarCorreo(correo),
                password = clave,
                nombre = nombre.trim(),
                curso = curso
            )
        )
    }

    // Devuelve la contraseña temporal que generó el servidor.
    suspend fun recuperar(correo: String): String {
        val respuesta = api.recuperarClave(RecuperarRequest(limpiarCorreo(correo)))
        return respuesta.claveTemporal
            ?: throw IllegalStateException("El servidor no envió la contraseña temporal")
    }


    // ---------- MI PERFIL ----------

    // Trae los datos de la cuenta y los entrega como la subclase de Cuenta
    // que corresponde a su rol (CuentaAlumno, CuentaDocente o CuentaUtp).
    suspend fun cargarPerfil(): Cuenta = aCuenta(api.perfil(autorizacion()))

    // Guarda el nombre. Si claveNueva tiene texto, también cambia la
    // contraseña (el servidor exige la actual). Si viene vacía, ni la clave
    // actual ni la nueva se envían.
    suspend fun guardarPerfil(nombre: String, claveActual: String, claveNueva: String): Cuenta {
        val cambiaClave = claveNueva.isNotEmpty()
        val datos = PerfilRequest(
            nombre = nombre.trim(),
            claveActual = if (cambiaClave) claveActual else null,
            claveNueva = if (cambiaClave) claveNueva else null
        )
        try {
            return aCuenta(api.actualizarPerfil(autorizacion(), datos))
        } catch (error: HttpException) {
            // Un 401 puede venir de dos lugares:
            //  - del gateway, porque el token venció: llega SIN mensaje.
            //  - de auth-service, porque la clave actual es incorrecta:
            //    llega con {message}.
            val mensaje = error.mensajeDelServidor()
            if (error.code() == 401 && cambiaClave && mensaje != null) {
                throw ClaveActualIncorrectaException(mensaje)
            }
            throw error
        }
    }

    private fun autorizacion(): String = "Bearer ${token() ?: throw SinSesionException()}"

    private fun aCuenta(respuesta: PerfilRespuesta): Cuenta =
        Cuenta.desdeBackend(respuesta.email.orEmpty(), respuesta.nombre, respuesta.role, respuesta.curso)
            ?: throw IllegalStateException("El servidor envió un rol desconocido")

    private fun limpiarCorreo(correo: String) = correo.trim().lowercase()
}

// Lee el {message} que auth-service pone en sus errores.
// null si la respuesta no trae cuerpo o no es un JSON con message.
internal fun HttpException.mensajeDelServidor(): String? = try {
    response()?.errorBody()?.string()
        ?.takeIf { it.isNotBlank() }
        ?.let { Gson().fromJson(it, MensajeRespuesta::class.java)?.message }
        ?.takeIf { it.isNotBlank() }
} catch (error: Exception) {
    null
}