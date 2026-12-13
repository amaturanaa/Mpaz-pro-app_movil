package com.example.mpaz_pro_app_movil.auth



// CUENTAS DE USUARIO (POO)
// Cuenta es una clase ABSTRACTA: define lo que toda cuenta tiene
// (correo, nombre, rol, emoji, descripción y saludo), pero no se puede
// crear una "Cuenta" a secas. Solo existen sus tres subclases:
// CuentaAlumno, CuentaDocente y CuentaUtp.
//
// - abstract: cada subclase ESTÁ OBLIGADA a dar su propia versión.
// - open    : hay una versión por defecto; la subclase PUEDE cambiarla.
//
// La pantalla trabaja con una variable de tipo Cuenta y no sabe cuál
// subclase es. Al llamar a cuenta.saludo() o cuenta.descripcion(),
// Kotlin ejecuta la versión de la subclase real: eso es POLIMORFISMO.
abstract class Cuenta(
    val correo: String,
    val nombre: String
) {

    abstract val rol: RolUsuario
    abstract val emoji: String
    abstract fun descripcion(): String

    // Saludo por defecto: "Hola, Docente 2.º B".
    open fun saludo(): String = "Hola, $nombreVisible"

    // Si la cuenta no tiene nombre, se usa lo que va antes de la @ del correo.
    val nombreVisible: String
        get() = nombre.trim().ifBlank { correo.substringBefore("@") }

    companion object {

        // Crea la subclase que corresponde al rol que manda el backend
        // ("ESTUDIANTE", "DOCENTE" o "UTP"). Si el rol no se reconoce, null.
        // Quien la llama recibe una Cuenta y no necesita saber cuál es.
        // curso solo lo usa el alumno.
        fun desdeBackend(correo: String, nombre: String?, rol: String?, curso: String? = null): Cuenta? =
            when (rol?.trim()?.uppercase()) {
                "ESTUDIANTE" -> CuentaAlumno(correo, nombre.orEmpty(), curso.orEmpty())
                "DOCENTE" -> CuentaDocente(correo, nombre.orEmpty())
                "UTP" -> CuentaUtp(correo, nombre.orEmpty())
                else -> null
            }
    }
}


// ALUMNO: cambia el saludo por uno más cercano, con su primer nombre.
// Además tiene un curso (solo los alumnos lo tienen), que aparece en su
// descripción.
class CuentaAlumno(
    correo: String,
    nombre: String,
    val curso: String = ""
) : Cuenta(correo, nombre) {

    override val rol = RolUsuario.ALUMNO
    override val emoji = "🎒"

    override fun descripcion(): String {
        val tarea = "Lees y escuchas las explicaciones, y rindes las pruebas de tus unidades."
        return if (curso.isBlank()) tarea else "Eres de $curso. $tarea"
    }

    // "Beto Pérez" -> "¡Hola, Beto! Sigue aprendiendo ⭐"
    override fun saludo(): String =
        "¡Hola, ${nombreVisible.substringBefore(" ")}! Sigue aprendiendo ⭐"
}


// DOCENTE: usa el saludo por defecto de Cuenta.
class CuentaDocente(correo: String, nombre: String) : Cuenta(correo, nombre) {

    override val rol = RolUsuario.DOCENTE
    override val emoji = "🍎"

    override fun descripcion(): String =
        "Asignas unidades a tus cursos, revisas los informes y registras observaciones."
}


// UTP: usa el saludo por defecto de Cuenta.
class CuentaUtp(correo: String, nombre: String) : Cuenta(correo, nombre) {

    override val rol = RolUsuario.UTP
    override val emoji = "📋"

    override fun descripcion(): String =
        "Creas unidades y preguntas, y controlas su revisión y publicación."
}