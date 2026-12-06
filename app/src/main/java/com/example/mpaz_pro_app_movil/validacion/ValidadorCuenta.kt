package com.example.mpaz_pro_app_movil.validacion

// =============================================
// VALIDACIONES DE LA CUENTA
// =============================================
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

    fun confirmacion(clave: String, confirmacion: String): String? {
        return when {
            confirmacion.isEmpty() -> "Repite la contraseña."
            confirmacion != clave -> "Las contraseñas no coinciden."
            else -> null
        }
    }
}