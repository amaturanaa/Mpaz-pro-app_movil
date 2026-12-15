package com.example.mpaz_pro_app_movil.viewmodel

import com.example.mpaz_pro_app_movil.datos.Calificacion

// TEXTO DEL INFORME PEDAGÓGICO
// Arma el contenido del informe, agrupado por unidad y objetivo de
// aprendizaje. Es lógica pura (sin Android), por eso se prueba con JUnit.
// GeneradorPdfInforme usa el resumen y el logro para dibujar el PDF, y el
// texto va como mensaje al compartirlo.
// Solo muestra códigos de estudiante, nunca nombres.

// Números de las tarjetas de resumen del PDF.
data class ResumenInforme(
    val unidades: Int,
    val estudiantesEvaluados: Int,
    val promedioGeneral: Double?
)

object TextoInforme {

    // Nota mínima para considerar logrado el objetivo (escala 1,0 a 7,0).
    const val NOTA_APROBACION = 4.0

    fun esLogrado(nota: Double): Boolean = nota >= NOTA_APROBACION

    // Cantidad de unidades, estudiantes distintos que rindieron alguna prueba
    // y promedio de todas las mejores notas (null si no hay notas).
    fun resumen(informes: List<InformeUnidad>): ResumenInforme {
        val filas = informes.flatMap { it.filas }
        return ResumenInforme(
            unidades = informes.size,
            estudiantesEvaluados = filas.map { it.estudianteCodigo }.distinct().size,
            promedioGeneral = Calificacion.promedio(filas.mapNotNull { it.mejorNota })
        )
    }

    // Porcentaje (0 a 100) de estudiantes con nota que lograron el objetivo.
    // null si nadie tiene nota todavía.
    fun porcentajeLogrado(filas: List<FilaInforme>): Int? {
        val notas = filas.mapNotNull { it.mejorNota }
        if (notas.isEmpty()) return null
        return notas.count { esLogrado(it) } * 100 / notas.size
    }

    fun armar(informes: List<InformeUnidad>, fechaEmision: String): String = buildString {
        appendLine("MPAZ PRO 2.º · Informe pedagógico")
        appendLine("Escuela Escritora Marcela Paz · Uso exclusivo docente")
        appendLine("Fecha de emisión: $fechaEmision")

        if (informes.isEmpty()) {
            appendLine()
            appendLine("Todavía no hay informes.")
            return@buildString
        }

        informes.forEach { informe ->
            appendLine()
            appendLine("${informe.unidad.asignatura} · ${informe.unidad.codigoOA}")
            appendLine(informe.unidad.titulo)
            appendLine("Objetivo: ${informe.unidad.objetivo}")
            appendLine("Cursos: ${informe.asignaciones.joinToString { it.curso }}")

            if (informe.filas.isEmpty()) {
                appendLine("- Ningún estudiante ha rendido esta prueba.")
            }
            informe.filas.forEach { fila ->
                val nota = fila.mejorNota?.let { Calificacion.formatear(it) } ?: "sin nota"
                appendLine(
                    "- ${fila.estudianteCodigo} (${fila.curso}): " +
                            "intentos ${fila.intentosUsados} de ${fila.maxIntentos}, mejor nota $nota"
                )
            }

            // Rendimiento del objetivo: promedio de las mejores notas.
            Calificacion.promedio(informe.filas.mapNotNull { it.mejorNota })?.let {
                appendLine("Promedio del objetivo: ${Calificacion.formatear(it)}")
            }
        }
    }.trimEnd()
}