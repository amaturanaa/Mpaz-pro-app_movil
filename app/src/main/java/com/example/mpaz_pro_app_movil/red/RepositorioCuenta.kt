package com.example.mpaz_pro_app_movil.red

// REPOSITORIO DE LA CUENTA (auth-service)
// Registro y recuperar contraseña.
// Igual que los otros repositorios: recibe la API por parámetro para que
// en las pruebas se pueda reemplazar por una falsa (MockK).
// Si el servidor responde con error (400, 404, 409) Retrofit lanza
// HttpException; si no hay conexión, IOException. El ViewModel las atrapa.
class RepositorioCuenta(private val api: ApiMpaz = RedMpaz.api) {

    // Crea una cuenta de estudiante.
    suspend fun registrar(correo: String, clave: String, nombre: String) {
        api.registrar(
            RegistroRequest(
                email = limpiarCorreo(correo),
                password = clave,
                nombre = nombre.trim()
            )
        )
    }

    // Devuelve la contraseña temporal que generó el servidor.
    suspend fun recuperar(correo: String): String {
        val respuesta = api.recuperarClave(RecuperarRequest(limpiarCorreo(correo)))
        return respuesta.claveTemporal
            ?: throw IllegalStateException("El servidor no envió la contraseña temporal")
    }

    private fun limpiarCorreo(correo: String) = correo.trim().lowercase()
}