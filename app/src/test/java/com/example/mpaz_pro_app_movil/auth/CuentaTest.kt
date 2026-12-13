package com.example.mpaz_pro_app_movil.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CuentaTest {

    // ---------- Crear la subclase según el rol del backend ----------

    @Test
    fun `ESTUDIANTE crea una CuentaAlumno`() {
        val cuenta = Cuenta.desdeBackend("estudiante@mpaz.cl", "Beto", "ESTUDIANTE")
        assertTrue(cuenta is CuentaAlumno)
        assertEquals(RolUsuario.ALUMNO, cuenta?.rol)
    }

    @Test
    fun `DOCENTE crea una CuentaDocente`() {
        val cuenta = Cuenta.desdeBackend("docente@mpaz.cl", "Docente 2.º B", "DOCENTE")
        assertTrue(cuenta is CuentaDocente)
        assertEquals(RolUsuario.DOCENTE, cuenta?.rol)
    }

    @Test
    fun `UTP crea una CuentaUtp`() {
        val cuenta = Cuenta.desdeBackend("utp@mpaz.cl", "Jefatura UTP", "UTP")
        assertTrue(cuenta is CuentaUtp)
        assertEquals(RolUsuario.UTP, cuenta?.rol)
    }

    @Test
    fun `el rol se reconoce aunque venga en minusculas o con espacios`() {
        assertTrue(Cuenta.desdeBackend("utp@mpaz.cl", "Jefatura UTP", " utp ") is CuentaUtp)
    }

    @Test
    fun `un rol desconocido o nulo no crea cuenta`() {
        assertNull(Cuenta.desdeBackend("x@mpaz.cl", "X", "ADMIN"))
        assertNull(Cuenta.desdeBackend("x@mpaz.cl", "X", null))
    }

    // ---------- Polimorfismo: misma llamada, respuesta distinta ----------

    @Test
    fun `cada subclase responde distinto a la misma llamada`() {
        val cuentas: List<Cuenta> = listOf(
            CuentaAlumno("estudiante@mpaz.cl", "Beto"),
            CuentaDocente("docente@mpaz.cl", "Docente 2.º B"),
            CuentaUtp("utp@mpaz.cl", "Jefatura UTP")
        )

        // La lista es de tipo Cuenta, pero cada una usa su propia versión.
        assertEquals(3, cuentas.map { it.descripcion() }.distinct().size)
        assertEquals(3, cuentas.map { it.emoji }.distinct().size)
        assertEquals(3, cuentas.map { it.rol }.distinct().size)
    }

    @Test
    fun `el alumno sobrescribe el saludo con su primer nombre`() {
        val cuenta: Cuenta = CuentaAlumno("estudiante@mpaz.cl", "Beto Pérez")
        assertEquals("¡Hola, Beto! Sigue aprendiendo ⭐", cuenta.saludo())
    }

    @Test
    fun `docente y UTP usan el saludo por defecto de Cuenta`() {
        val docente: Cuenta = CuentaDocente("docente@mpaz.cl", "Docente 2.º B")
        val utp: Cuenta = CuentaUtp("utp@mpaz.cl", "Jefatura UTP")
        assertEquals("Hola, Docente 2.º B", docente.saludo())
        assertEquals("Hola, Jefatura UTP", utp.saludo())
    }

    @Test
    fun `el saludo del alumno es distinto al saludo por defecto`() {
        val alumno: Cuenta = CuentaAlumno("a@mpaz.cl", "Beto")
        val docente: Cuenta = CuentaDocente("d@mpaz.cl", "Beto")
        assertNotEquals(alumno.saludo(), docente.saludo())
    }

    // ---------- Nombre vacío ----------

    @Test
    fun `sin nombre se usa la parte del correo antes de la arroba`() {
        val cuenta = Cuenta.desdeBackend("docente@mpaz.cl", null, "DOCENTE")
        assertEquals("docente", cuenta?.nombreVisible)
        assertEquals("Hola, docente", cuenta?.saludo())
    }

    @Test
    fun `un nombre con solo espacios cuenta como vacio`() {
        val cuenta = CuentaAlumno("estudiante@mpaz.cl", "   ")
        assertEquals("¡Hola, estudiante! Sigue aprendiendo ⭐", cuenta.saludo())
    }

    // ---------- Curso del alumno ----------

    @Test
    fun `el alumno trae su curso y aparece en su descripcion`() {
        val cuenta = Cuenta.desdeBackend("ana@mpaz.cl", "Ana", "ESTUDIANTE", "2° Básico A")

        assertEquals("2° Básico A", (cuenta as CuentaAlumno).curso)
        assertTrue(cuenta.descripcion().startsWith("Eres de 2° Básico A."))
    }

    @Test
    fun `sin curso la descripcion del alumno no lo menciona`() {
        val cuenta = CuentaAlumno("ana@mpaz.cl", "Ana")
        assertTrue(cuenta.descripcion().startsWith("Lees y escuchas"))
    }
}