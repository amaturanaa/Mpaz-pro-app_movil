package com.example.mpaz_pro_app_movil.informes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.mpaz_pro_app_movil.R
import java.io.File
import java.io.FileOutputStream


// PDF DEL INFORME DOCENTE
// Convierte el texto que arma TextoInforme en un archivo PDF tamaño carta/A4,
// con el logo del colegio, encabezados en negrita, saltos de línea
// automáticos, varias páginas si hace falta y número de página.
// Usa PdfDocument, que viene en Android: no necesita librerías externas.
//
// El archivo queda en la caché privada de la app (cacheDir/informes) y se
// comparte con FileProvider, así que no requiere permisos de almacenamiento.
object GeneradorPdfInforme {

    // Tamaño A4 en puntos (1 punto = 1/72 de pulgada).
    private const val ANCHO = 595
    private const val ALTO = 842
    private const val MARGEN = 40f
    private const val TAMANO_LOGO = 56

    private val AZUL = Color.rgb(25, 90, 170)
    private val GRIS = Color.rgb(110, 110, 110)

    // Crea el PDF y devuelve el archivo. Lanza IOException si no se pudo guardar.
    fun crear(context: Context, texto: String, nombreArchivo: String): File {
        val documento = PdfDocument()

        val pTitulo = Paint().apply {
            isAntiAlias = true; color = AZUL; textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pEncabezado = Paint().apply {
            isAntiAlias = true; color = AZUL; textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pNormal = Paint().apply {
            isAntiAlias = true; color = Color.BLACK; textSize = 11f
        }
        val pPie = Paint().apply {
            isAntiAlias = true; color = GRIS; textSize = 9f
        }
        val pLinea = Paint().apply { color = AZUL; strokeWidth = 1.5f }

        val anchoTexto = ANCHO - 2 * MARGEN
        val logo = cargarLogo(context)

        var numeroPagina = 0
        var pagina: PdfDocument.Page? = null
        var y = 0f

        fun cerrarPagina() {
            pagina?.let { actual ->
                actual.canvas.drawText(
                    "MPAZ PRO 2.º · Informe reservado al docente · Página $numeroPagina",
                    MARGEN, ALTO - 20f, pPie
                )
                documento.finishPage(actual)
            }
        }

        fun nuevaPagina() {
            cerrarPagina()
            numeroPagina++
            val info = PdfDocument.PageInfo.Builder(ANCHO, ALTO, numeroPagina).create()
            pagina = documento.startPage(info)
            y = MARGEN + 10f
        }

        // Pasa a la página siguiente si la línea no cabe.
        fun asegurarEspacio(alto: Float) {
            if (y + alto > ALTO - MARGEN) nuevaPagina()
        }

        nuevaPagina()

        // Logo del colegio arriba a la derecha (solo en la primera página).
        logo?.let {
            pagina!!.canvas.drawBitmap(it, ANCHO - MARGEN - TAMANO_LOGO, MARGEN - 10f, null)
        }

        val lineas = texto.lines()
        // Después de una línea en blanco viene el encabezado de cada unidad
        // ("Asignatura · OA-XXX-00"), que va en negrita.
        var siguienteEsEncabezado = false

        lineas.forEachIndexed { indice, linea ->
            val paint = when {
                indice == 0 -> pTitulo
                siguienteEsEncabezado -> pEncabezado
                else -> pNormal
            }

            if (linea.isBlank()) {
                y += 10f
                siguienteEsEncabezado = true
                return@forEachIndexed
            }

            val altoLinea = paint.textSize * 1.45f

            if (paint === pEncabezado) {
                // Deja espacio para el encabezado y una línea separadora.
                asegurarEspacio(altoLinea * 3)
                pagina!!.canvas.drawLine(MARGEN, y, ANCHO - MARGEN, y, pLinea)
                y += 8f
            }

            // El título deja libre el espacio del logo.
            val anchoDisponible =
                if (indice == 0 && logo != null) anchoTexto - TAMANO_LOGO - 10f else anchoTexto

            partir(linea, paint, anchoDisponible).forEach { parte ->
                asegurarEspacio(altoLinea)
                y += paint.textSize
                pagina!!.canvas.drawText(parte, MARGEN, y, paint)
                y += altoLinea - paint.textSize
            }

            if (indice == 0) y += 6f
            siguienteEsEncabezado = false
        }

        cerrarPagina()

        val carpeta = File(context.cacheDir, "informes").apply { mkdirs() }
        val archivo = File(carpeta, nombreArchivo)
        try {
            FileOutputStream(archivo).use { documento.writeTo(it) }
        } finally {
            documento.close()
        }
        return archivo
    }

    // Logo del colegio reducido. Si no se puede leer, el PDF sale sin logo.
    private fun cargarLogo(context: Context): Bitmap? =
        BitmapFactory.decodeResource(context.resources, R.drawable.logo_colegio)?.let {
            Bitmap.createScaledBitmap(it, TAMANO_LOGO, TAMANO_LOGO, true)
        }

    // Corta una línea larga en varias, sin partir palabras, para que quepa
    // en el ancho de la hoja.
    private fun partir(linea: String, paint: Paint, ancho: Float): List<String> {
        val resultado = mutableListOf<String>()
        var actual = ""
        for (palabra in linea.split(" ")) {
            val prueba = if (actual.isEmpty()) palabra else "$actual $palabra"
            if (actual.isEmpty() || paint.measureText(prueba) <= ancho) {
                actual = prueba
            } else {
                resultado.add(actual)
                actual = palabra
            }
        }
        resultado.add(actual)
        return resultado
    }
}