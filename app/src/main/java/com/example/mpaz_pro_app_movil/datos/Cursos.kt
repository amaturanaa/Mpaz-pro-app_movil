package com.example.mpaz_pro_app_movil.datos

// CURSOS DEL NIVEL
// Un solo lugar con la lista: la usan el registro (el estudiante elige el
// suyo), la asignación del docente y las validaciones.
// Son los mismos que acepta auth-service al registrar una cuenta.
object Cursos {
    const val A = "2° Básico A"
    const val B = "2° Básico B"

    val TODOS = listOf(A, B)

    // Curso que se usa si el token no trae uno (cuentas antiguas o pruebas).
    const val POR_DEFECTO = B
}