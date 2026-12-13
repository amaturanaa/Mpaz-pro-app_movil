package com.example.mpaz_pro_app_movil.validacion

import com.example.mpaz_pro_app_movil.datos.Cursos


// VALIDACIONES DE LA CUENTA
// Reglas del registro y de recuperar contraseña.
// Igual que Validador: null = válido, texto = mensaje de error.
// Son las mismas reglas que revisa auth-service en el backend.
object ValidadorCuenta {

    private val formatoCorreo = Regex("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$")

    const val CLAVE_MINIMO = 6
    const val CLAVE_MAXIMO = 30

    fun correo(valor: String): String? {
        val texto = valor.trim().lowercase()
        return when {
            texto.isEmpty() -> "El correo es obligatorio."
            !texto.contains("@") -> "Al correo le falta el @."
            !formatoCorreo.matches(texto) -> "Escribe un correo válido, por ejemplo nombre@mpaz.cl."
            else -> null
        }
    }

    // Reutiliza la regla de largo del Validador general.
    fun nombre(valor: String): String? = Validador.longitud(valor, "El nombre", 3, 60)

    fun clave(valor: String): String? {
        return when {
            valor.isEmpty() -> "La contraseña es obligatoria."
            valor.any { it.isWhitespace() } -> "La contraseña no puede tener espacios."
            valor.length < CLAVE_MINIMO -> "La contraseña debe tener al menos $CLAVE_MINIMO caracteres."
            valor.length > CLAVE_MAXIMO -> "La contraseña no puede superar los $CLAVE_MAXIMO caracteres."
            else -> null
        }
    }

    // NUEVO (Mi perfil): para cambiar la clave hay que escribir la actual.
    fun claveActual(valor: String): String? =
        if (valor.isEmpty()) "Escribe tu contraseña actual." else null

    // NUEVO (Mi perfil): la nueva sigue las reglas de siempre y no puede
    // ser igual a la actual.
    fun claveNueva(actual: String, nueva: String): String? =
        clave(nueva) ?: if (nueva == actual) "La contraseña nueva debe ser distinta a la actual." else null

    // El estudiante elige su curso al registrarse (2° Básico A o B).
    fun curso(valor: String?): String? =
        if (valor in Cursos.TODOS) null else "Elige tu curso."

    fun confirmacion(clave: String, confirmacion: String): String? {
        return when {
            confirmacion.isEmpty() -> "Repite la contraseña."
            confirmacion != clave -> "Las contraseñas no coinciden."
            else -> null
        }
    }
}