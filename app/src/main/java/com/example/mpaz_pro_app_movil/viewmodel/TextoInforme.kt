package com.example.mpaz_pro_app_movil.viewmodel

import com.example.mpaz_pro_app_movil.datos.Calificacion

// TEXTO DEL INFORME PEDAGÓGICO
// Arma el contenido del informe, agrupado por unidad y objetivo de
// aprendizaje. Es lógica pura (sin Android), por eso se prueba con JUnit.
// GeneradorPdfInforme usa este texto para dibujar el PDF.
// Solo muestra códigos de estudiante, nunca nombres.
object TextoInforme {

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