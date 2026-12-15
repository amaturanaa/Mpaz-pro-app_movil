package com.example.mpaz_pro_app_movil.viewmodel

import com.example.mpaz_pro_app_movil.datos.model.Asignacion
import com.example.mpaz_pro_app_movil.datos.model.EstadoUnidad
import com.example.mpaz_pro_app_movil.datos.model.Unidad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextoInformeTest {

    private val unidad = Unidad(
        id = 1, asignatura = "Matemática", titulo = "Sumas hasta 100",
        codigoOA = "OA-MAT-06", objetivo = "Sumar números hasta 100",
        explicacion = "x", ejemplo = "x", estado = EstadoUnidad.PUBLICADO
    )
    private val asignacion = Asignacion(
        id = 1, unidadId = 1, curso = "2° Básico B",
        fechaInicio = "2026-12-01", fechaFin = "2026-12-20", maxIntentos = 3
    )

    @Test
    fun sinInformes_loIndica() {
        val texto = TextoInforme.armar(emptyList(), "14/12/2026")
        assertTrue(texto.contains("Todavía no hay informes."))
        assertTrue(texto.contains("Fecha de emisión: 14/12/2026"))
    }

    @Test
    fun conResultados_muestraCodigoNotaYPromedio() {
        val informe = InformeUnidad(
            unidad, listOf(asignacion),
            listOf(
                FilaInforme("EST-004", "2° Básico B", 2, 3, 6.0),
                FilaInforme("EST-005", "2° Básico B", 1, 3, 5.0)
            )
        )
        val texto = TextoInforme.armar(listOf(informe), "14/12/2026")

        assertTrue(texto.contains("Matemática · OA-MAT-06"))
        assertTrue(texto.contains("EST-004 (2° Básico B): intentos 2 de 3, mejor nota 6,0"))
        assertTrue(texto.contains("Promedio del objetivo: 5,5"))
    }

    @Test
    fun sinIntentos_noMuestraPromedio() {
        val informe = InformeUnidad(unidad, listOf(asignacion), emptyList())
        val texto = TextoInforme.armar(listOf(informe), "14/12/2026")

        assertTrue(texto.contains("Ningún estudiante ha rendido esta prueba."))
        assertFalse(texto.contains("Promedio"))
    }

    @Test
    fun estudianteSinNota_muestraSinNota() {
        val informe = InformeUnidad(
            unidad, listOf(asignacion),
            listOf(FilaInforme("EST-006", "2° Básico B", 0, 3, null))
        )
        val texto = TextoInforme.armar(listOf(informe), "14/12/2026")
        assertTrue(texto.contains("mejor nota sin nota"))
    }

    @Test
    fun esLogrado_desdeCuatro() {
        assertTrue(TextoInforme.esLogrado(4.0))
        assertTrue(TextoInforme.esLogrado(6.5))
        assertFalse(TextoInforme.esLogrado(3.9))
    }

    @Test
    fun resumen_cuentaUnidadesEstudiantesYPromedio() {
        val otraUnidad = unidad.copy(id = 2, asignatura = "Lenguaje y Comunicación")
        val informes = listOf(
            InformeUnidad(unidad, listOf(asignacion), listOf(
                FilaInforme("EST-004", "2° Básico B", 1, 3, 6.0),
                FilaInforme("EST-005", "2° Básico B", 1, 3, 4.0)
            )),
            InformeUnidad(otraUnidad, listOf(asignacion), listOf(
                FilaInforme("EST-004", "2° Básico B", 2, 3, 5.0),
                FilaInforme("EST-006", "2° Básico B", 0, 3, null)
            ))
        )
        val resumen = TextoInforme.resumen(informes)

        assertEquals(2, resumen.unidades)
        assertEquals(3, resumen.estudiantesEvaluados)
        assertEquals(5.0, resumen.promedioGeneral!!, 0.0)
    }

    @Test
    fun resumen_sinNotas_promedioNull() {
        val resumen = TextoInforme.resumen(emptyList())
        assertEquals(0, resumen.unidades)
        assertEquals(0, resumen.estudiantesEvaluados)
        assertNull(resumen.promedioGeneral)
    }

    @Test
    fun porcentajeLogrado_cuentaSoloQuienesTienenNota() {
        val filas = listOf(
            FilaInforme("EST-004", "2° Básico B", 1, 3, 6.0),
            FilaInforme("EST-005", "2° Básico B", 1, 3, 3.5),
            FilaInforme("EST-006", "2° Básico B", 2, 3, 4.0),
            FilaInforme("EST-007", "2° Básico B", 0, 3, null)
        )
        assertEquals(66, TextoInforme.porcentajeLogrado(filas))
    }

    @Test
    fun porcentajeLogrado_sinNotasEsNull() {
        assertNull(TextoInforme.porcentajeLogrado(emptyList()))
        assertNull(TextoInforme.porcentajeLogrado(
            listOf(FilaInforme("EST-007", "2° Básico B", 0, 3, null))
        ))
    }
}