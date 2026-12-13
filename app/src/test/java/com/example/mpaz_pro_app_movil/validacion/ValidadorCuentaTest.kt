package com.example.mpaz_pro_app_movil.validacion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadorCuentaTest {

    @Test
    fun correo_valido_devuelveNull() {
        assertNull(ValidadorCuenta.correo("nombre@mpaz.cl"))
        // Se limpia: espacios y mayúsculas no importan.
        assertNull(ValidadorCuenta.correo("  Nombre@MPAZ.cl "))
    }

    @Test
    fun correo_invalido_explicaQueFalta() {
        assertEquals("El correo es obligatorio.", ValidadorCuenta.correo("  "))
        assertEquals("Al correo le falta el @.", ValidadorCuenta.correo("nombre.mpaz.cl"))
        assertEquals(
            "Escribe un correo válido, por ejemplo nombre@mpaz.cl.",
            ValidadorCuenta.correo("nombre@mpaz")
        )
    }

    @Test
    fun nombre_usaElLargoEntre3y60() {
        assertNull(ValidadorCuenta.nombre("Ana"))
        assertEquals("El nombre es obligatorio.", ValidadorCuenta.nombre(""))
        assertEquals("El nombre debe tener al menos 3 caracteres.", ValidadorCuenta.nombre("Al"))
        assertEquals("El nombre no puede superar los 60 caracteres.", ValidadorCuenta.nombre("a".repeat(61)))
    }

    @Test
    fun clave_revisaVaciaEspaciosYLargo() {
        assertNull(ValidadorCuenta.clave("123456"))
        assertEquals("La contraseña es obligatoria.", ValidadorCuenta.clave(""))
        assertEquals("La contraseña no puede tener espacios.", ValidadorCuenta.clave("123 456"))
        assertEquals("La contraseña debe tener al menos 6 caracteres.", ValidadorCuenta.clave("12345"))
        assertEquals("La contraseña no puede superar los 30 caracteres.", ValidadorCuenta.clave("a".repeat(31)))
    }

    @Test
    fun confirmacion_debeCoincidir() {
        assertNull(ValidadorCuenta.confirmacion("123456", "123456"))
        assertEquals("Repite la contraseña.", ValidadorCuenta.confirmacion("123456", ""))
        assertEquals("Las contraseñas no coinciden.", ValidadorCuenta.confirmacion("123456", "654321"))
    }


    // ---------- MI PERFIL ----------

    @Test
    fun claveActual_esObligatoria() {
        assertNull(ValidadorCuenta.claveActual("123456"))
        assertEquals("Escribe tu contraseña actual.", ValidadorCuenta.claveActual(""))
    }

    @Test
    fun claveNueva_sigueLasReglasYDebeSerDistintaALaActual() {
        assertNull(ValidadorCuenta.claveNueva("123456", "abcdef"))
        assertEquals("La contraseña debe tener al menos 6 caracteres.", ValidadorCuenta.claveNueva("123456", "abc"))
        assertEquals(
            "La contraseña nueva debe ser distinta a la actual.",
            ValidadorCuenta.claveNueva("123456", "123456")
        )
    }

    // ---------- curso (registro) ----------

    @Test
    fun curso_debeSerUnoDeLosCursosDelNivel() {
        assertNull(ValidadorCuenta.curso("2° Básico A"))
        assertNull(ValidadorCuenta.curso("2° Básico B"))
        assertEquals("Elige tu curso.", ValidadorCuenta.curso(null))
        assertEquals("Elige tu curso.", ValidadorCuenta.curso("3° Básico A"))
    }
}