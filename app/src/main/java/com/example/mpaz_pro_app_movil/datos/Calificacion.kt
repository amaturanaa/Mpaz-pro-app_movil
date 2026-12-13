package com.example.mpaz_pro_app_movil.datos

import java.util.Locale
import kotlin.math.roundToInt


// NOTAS: cómo se muestran en la app
// La nota (escala 1,0 a 7,0 con 60 % de exigencia) la calcula
// progreso-service al registrar cada intento. Aquí solo se da formato
// y se calcula el promedio que ve el estudiante en su avance.
object Calificacion {

    // La nota se muestra con coma decimal: 5,5 en vez de 5.5.
    fun formatear(nota: Double): String =
        String.format(Locale.forLanguageTag("es-CL"), "%.1f", nota)

    // Promedio de varias notas, o null si todavía no hay ninguna.
    fun promedio(notas: List<Double>): Double? {
        if (notas.isEmpty()) return null
        return (notas.average() * 10).roundToInt() / 10.0
    }
}