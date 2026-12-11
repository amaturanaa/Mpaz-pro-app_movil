package com.example.mpaz_pro_app_movil.viewmodel

import com.example.mpaz_pro_app_movil.red.unidadDePrueba
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Una prueba solo se puede rendir entre su fecha de inicio y la de término.
class PruebaUnidadTest {

    private fun prueba() = PruebaUnidad(
        unidad = unidadDePrueba(),
        asignacionId = 2,
        maxIntentos = 3,
        intentosUsados = 0,
        mejorNota = null,
        promedio = null,
        fechaInicio = "2026-12-10",
        fechaFin = "2026-12-20"
    )

    @Test
    fun dentroDelRango_seRinde() {
        assertNull(prueba().motivoNoDisponible(hoy = "2026-12-15"))
    }

    @Test
    fun elPrimerYUltimoDia_tambienSeRinde() {
        assertNull(prueba().motivoNoDisponible(hoy = "2026-12-10"))
        assertNull(prueba().motivoNoDisponible(hoy = "2026-12-20"))
    }

    @Test
    fun antesDelInicio_diceDesdeCuando() {
        assertEquals(
            "Disponible desde el 10/12/2026",
            prueba().motivoNoDisponible(hoy = "2026-12-09")
        )
    }

    @Test
    fun despuesDelTermino_diceQueCerro() {
        assertEquals(
            "Cerrada el 20/12/2026",
            prueba().motivoNoDisponible(hoy = "2026-12-21")
        )
    }
}