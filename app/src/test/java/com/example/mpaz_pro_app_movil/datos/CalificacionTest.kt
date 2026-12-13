package com.example.mpaz_pro_app_movil.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalificacionTest {

    @Test
    fun formatear_usaComaDecimal() {
        assertEquals("5,5", Calificacion.formatear(5.5))
        assertEquals("7,0", Calificacion.formatear(7.0))
    }

    @Test
    fun promedio_sinNotasEsNull() {
        assertNull(Calificacion.promedio(emptyList()))
    }

    @Test
    fun promedio_calculaYRedondeaAUnDecimal() {
        assertEquals(5.5, Calificacion.promedio(listOf(5.0, 6.0))!!, 0.0)
        assertEquals(6.2, Calificacion.promedio(listOf(5.5, 6.0, 7.0))!!, 0.0)
    }
}