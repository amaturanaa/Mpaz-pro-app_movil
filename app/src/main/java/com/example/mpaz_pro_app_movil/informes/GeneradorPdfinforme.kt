package com.example.mpaz_pro_app_movil.informes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.mpaz_pro_app_movil.R
import com.example.mpaz_pro_app_movil.datos.Calificacion
import com.example.mpaz_pro_app_movil.viewmodel.FilaInforme
import com.example.mpaz_pro_app_movil.viewmodel.InformeUnidad
import com.example.mpaz_pro_app_movil.viewmodel.TextoInforme
import java.io.File
import java.io.FileOutputStream


// PDF DEL INFORME DOCENTE
// Dibuja el informe pedagógico en un PDF tamaño A4 con PdfDocument, que
// viene incluido en Android (no necesita librerías externas):
//   - encabezado con degradado, logo del colegio y fecha de emisión;
//   - tarjetas de resumen (unidades, estudiantes evaluados, promedio general);
//   - una tarjeta por unidad con el color de su asignatura y una tabla con
//     el código de cada estudiante, intentos, mejor nota y estado;
//   - promedio y porcentaje de logro de cada objetivo de aprendizaje;
//   - pie con número de página en todas las hojas.
// Los cálculos (resumen y logro) están en TextoInforme y tienen pruebas
// unitarias; aquí solo se dibuja.
//
// El archivo queda en la caché privada de la app (cacheDir/informes) y se
// comparte con FileProvider, así que no requiere permisos de almacenamiento.
object GeneradorPdfInforme {

    // Tamaño A4 en puntos (1 punto = 1/72 de pulgada).
    private const val ANCHO = 595f
    private const val ALTO = 842f
    private const val MARGEN = 36f
    private const val ESPACIO_PIE = 44f
    private const val ALTO_FILA = 22f

    // Paleta: los mismos colores de la app (ui/theme/Color.kt).
    private val AZUL = Color.rgb(0x35, 0x68, 0xC9)
    private val MORADO = Color.rgb(0x77, 0x51, 0xB8)
    private val VERDE = Color.rgb(0x18, 0x82, 0x72)
    private val VERDE_CLARO = Color.rgb(0xDD, 0xF5, 0xEA)
    private val ROJO = Color.rgb(0xC6, 0x3B, 0x3B)
    private val ROJO_CLARO = Color.rgb(0xFD, 0xE4, 0xE4)
    private val AMARILLO = Color.rgb(0xFF, 0xD1, 0x66)
    private val ROSADO = Color.rgb(0xFF, 0x8F, 0xAE)
    private val NARANJO = Color.rgb(0xE0, 0x8A, 0x00)
    private val TEXTO = Color.rgb(0x25, 0x32, 0x4A)
    private val TEXTO_SECUNDARIO = Color.rgb(0x50, 0x5B, 0x6B)
    private val BORDE = Color.rgb(0xD6, 0xDD, 0xEA)
    private val FONDO_FILA = Color.rgb(0xF4, 0xF6, 0xFB)

    // Color fuerte y color claro de cada asignatura.
    private class Tema(val fuerte: Int, val claro: Int)

    private fun temaDe(asignatura: String): Tema = when {
        asignatura.contains("Lenguaje", ignoreCase = true) ->
            Tema(Color.rgb(0xD9, 0x4F, 0x7E), Color.rgb(0xFF, 0xE8, 0xEF))
        asignatura.contains("Matem", ignoreCase = true) ->
            Tema(AZUL, Color.rgb(0xE5, 0xEE, 0xFF))
        asignatura.contains("Naturales", ignoreCase = true) ->
            Tema(VERDE, VERDE_CLARO)
        asignatura.contains("Historia", ignoreCase = true) ->
            Tema(NARANJO, Color.rgb(0xFF, 0xF3, 0xD9))
        else -> Tema(MORADO, Color.rgb(0xEF, 0xE8, 0xFA))
    }

    // Crea el PDF y devuelve el archivo. Lanza una excepción si no se pudo guardar.
    fun crear(
        context: Context,
        informes: List<InformeUnidad>,
        fechaEmision: String,
        nombreArchivo: String
    ): File {
        val documento = PdfDocument()
        val carpeta = File(context.cacheDir, "informes").apply { mkdirs() }
        val archivo = File(carpeta, nombreArchivo)

        try {
            val hoja = Hoja(documento)
            hoja.nuevaPagina()

            dibujarEncabezado(hoja, cargarLogo(context), fechaEmision)
            dibujarResumen(hoja, informes)

            hoja.canvas.drawText("Resultados por objetivo de aprendizaje", MARGEN, hoja.y + 14f,
                pincel(TEXTO, 14f, negrita = true))
            hoja.y += 28f

            if (informes.isEmpty()) {
                hoja.canvas.drawText("Todavía no hay informes.", MARGEN, hoja.y + 12f,
                    pincel(TEXTO_SECUNDARIO, 11f))
            }
            informes.forEach { dibujarUnidad(hoja, it) }

            hoja.cerrar()
            FileOutputStream(archivo).use { documento.writeTo(it) }
        } finally {
            documento.close()
        }
        return archivo
    }

    // ---------------------------------------------------------------------
    // Páginas
    // ---------------------------------------------------------------------

    // Lleva la página actual y la altura (y) donde se sigue dibujando.
    private class Hoja(private val documento: PdfDocument) {
        private var pagina: PdfDocument.Page? = null
        var numero = 0
            private set
        var y = 0f
        val canvas: Canvas get() = pagina!!.canvas

        fun nuevaPagina() {
            cerrar()
            numero++
            val info = PdfDocument.PageInfo.Builder(ANCHO.toInt(), ALTO.toInt(), numero).create()
            pagina = documento.startPage(info)
            y = MARGEN
            // Desde la segunda hoja, un encabezado delgado.
            if (numero > 1) dibujarEncabezadoCorto(this)
        }

        // Devuelve true si tuvo que pasar a otra página.
        fun asegurarEspacio(alto: Float): Boolean {
            if (y + alto <= ALTO - ESPACIO_PIE) return false
            nuevaPagina()
            return true
        }

        fun cerrar() {
            pagina?.let {
                dibujarPie(it.canvas, numero)
                documento.finishPage(it)
            }
            pagina = null
        }
    }

    private fun dibujarEncabezado(hoja: Hoja, logo: Bitmap?, fechaEmision: String) {
        val canvas = hoja.canvas
        val altoBanda = 118f

        // Banda con degradado azul → morado.
        val banda = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, ANCHO, altoBanda, AZUL, MORADO, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, ANCHO, altoBanda, banda)

        // Círculos decorativos semitransparentes.
        val burbuja = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(28, 255, 255, 255) }
        canvas.drawCircle(ANCHO - 40f, 10f, 80f, burbuja)
        canvas.drawCircle(ANCHO - 170f, altoBanda, 36f, burbuja)
        canvas.drawCircle(ANCHO - 120f, 52f, 14f, burbuja)

        // Logo sobre un cuadro blanco redondeado.
        canvas.drawRoundRect(RectF(MARGEN, 20f, MARGEN + 78f, 98f), 16f, 16f, pincel(Color.WHITE, 1f))
        logo?.let {
            // Se dibuja el logo en alta resolución dentro de un rectángulo de
            // 66 × 66 puntos: así se ve nítido al hacer zoom.
            canvas.drawBitmap(
                it, null, RectF(MARGEN + 6f, 26f, MARGEN + 72f, 92f),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
        }

        val x = MARGEN + 94f
        canvas.drawText("Informe pedagógico", x, 50f, pincel(Color.WHITE, 22f, negrita = true))
        canvas.drawText("MPAZ PRO 2.º · Escuela Escritora Marcela Paz", x, 69f,
            pincel(Color.WHITE, 11.5f))

        // Etiqueta amarilla con la fecha de emisión.
        val textoFecha = "Emitido el $fechaEmision · Uso exclusivo docente"
        val pFecha = pincel(TEXTO, 9.5f, negrita = true)
        val anchoEtiqueta = pFecha.measureText(textoFecha) + 18f
        canvas.drawRoundRect(RectF(x, 79f, x + anchoEtiqueta, 97f), 9f, 9f, pincel(AMARILLO, 1f))
        canvas.drawText(textoFecha, x + 9f, 91.5f, pFecha)

        // Franja de colores de las cuatro asignaturas.
        val colores = listOf(ROSADO, AZUL, VERDE, NARANJO)
        val anchoTramo = ANCHO / colores.size
        colores.forEachIndexed { i, color ->
            canvas.drawRect(i * anchoTramo, altoBanda, (i + 1) * anchoTramo, altoBanda + 6f, pincel(color, 1f))
        }

        hoja.y = altoBanda + 26f
    }

    private fun dibujarEncabezadoCorto(hoja: Hoja) {
        val canvas = hoja.canvas
        val banda = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, ANCHO, 0f, AZUL, MORADO, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, ANCHO, 34f, banda)
        canvas.drawText("Informe pedagógico · MPAZ PRO 2.º", MARGEN, 22f,
            pincel(Color.WHITE, 11f, negrita = true))
        hoja.y = 54f
    }

    private fun dibujarPie(canvas: Canvas, numero: Int) {
        val yLinea = ALTO - 30f
        canvas.drawLine(MARGEN, yLinea, ANCHO - MARGEN, yLinea, pincel(BORDE, 1f).apply { strokeWidth = 1f })
        canvas.drawText(
            "MPAZ PRO 2.º · Informe reservado al docente · Solo se muestran códigos de estudiante",
            MARGEN, ALTO - 16f, pincel(TEXTO_SECUNDARIO, 8.5f)
        )
        canvas.drawText("Página $numero", ANCHO - MARGEN, ALTO - 16f,
            pincel(TEXTO_SECUNDARIO, 8.5f, negrita = true).apply { textAlign = Paint.Align.RIGHT })
    }

    // ---------------------------------------------------------------------
    // Resumen
    // ---------------------------------------------------------------------

    private fun dibujarResumen(hoja: Hoja, informes: List<InformeUnidad>) {
        val resumen = TextoInforme.resumen(informes)
        val promedio = resumen.promedioGeneral

        val colorPromedio = when {
            promedio == null -> MORADO
            TextoInforme.esLogrado(promedio) -> VERDE
            else -> ROJO
        }
        val fondoPromedio = when {
            promedio == null -> Color.rgb(0xEF, 0xE8, 0xFA)
            TextoInforme.esLogrado(promedio) -> VERDE_CLARO
            else -> ROJO_CLARO
        }

        val tarjetas = listOf(
            Triple(resumen.unidades.toString(), "Unidades en el informe", Tema(AZUL, Color.rgb(0xE5, 0xEE, 0xFF))),
            Triple(resumen.estudiantesEvaluados.toString(), "Estudiantes evaluados", Tema(NARANJO, Color.rgb(0xFF, 0xF3, 0xD9))),
            Triple(promedio?.let { Calificacion.formatear(it) } ?: "—", "Promedio general", Tema(colorPromedio, fondoPromedio))
        )

        val separacion = 12f
        val ancho = (ANCHO - 2 * MARGEN - 2 * separacion) / 3
        val alto = 62f
        tarjetas.forEachIndexed { i, (valor, etiqueta, tema) ->
            val x = MARGEN + i * (ancho + separacion)
            tarjeta(hoja.canvas, RectF(x, hoja.y, x + ancho, hoja.y + alto), tema, 5f)
            hoja.canvas.drawText(valor, x + 16f, hoja.y + 32f, pincel(tema.fuerte, 22f, negrita = true))
            hoja.canvas.drawText(etiqueta, x + 16f, hoja.y + 50f, pincel(TEXTO_SECUNDARIO, 9.5f))
        }
        hoja.y += alto + 24f
    }

    // ---------------------------------------------------------------------
    // Una unidad: tarjeta de encabezado + tabla de estudiantes + promedio
    // ---------------------------------------------------------------------

    private fun dibujarUnidad(hoja: Hoja, informe: InformeUnidad) {
        val tema = temaDe(informe.unidad.asignatura)
        val pObjetivo = pincel(TEXTO_SECUNDARIO, 10f)
        val anchoUtil = ANCHO - 2 * MARGEN
        val lineasObjetivo = partir("Objetivo: ${informe.unidad.objetivo}", pObjetivo, anchoUtil - 36f)

        val altoTarjeta = 12f + 18f + 10f + 16f + lineasObjetivo.size * 14f + 18f + 8f
        // La tarjeta, la cabecera de la tabla y al menos una fila van juntas.
        hoja.asegurarEspacio(altoTarjeta + 8f + ALTO_FILA * 2)

        val canvas = hoja.canvas
        val arriba = hoja.y
        tarjeta(canvas, RectF(MARGEN, arriba, ANCHO - MARGEN, arriba + altoTarjeta), tema, 6f)

        val x = MARGEN + 18f
        var y = arriba + 12f

        // Etiqueta con el nombre de la asignatura.
        val pAsignatura = pincel(Color.WHITE, 9.5f, negrita = true)
        val anchoEtiqueta = pAsignatura.measureText(informe.unidad.asignatura) + 18f
        canvas.drawRoundRect(RectF(x, y, x + anchoEtiqueta, y + 18f), 9f, 9f, pincel(tema.fuerte, 1f))
        canvas.drawText(informe.unidad.asignatura, x + 9f, y + 12.5f, pAsignatura)

        // Código OA a la derecha.
        canvas.drawText(informe.unidad.codigoOA, ANCHO - MARGEN - 14f, y + 13f,
            pincel(tema.fuerte, 11f, negrita = true).apply { textAlign = Paint.Align.RIGHT })

        y += 18f + 10f + 13f
        canvas.drawText(informe.unidad.titulo, x, y, pincel(TEXTO, 14f, negrita = true))
        y += 3f
        lineasObjetivo.forEach { linea ->
            y += 14f
            canvas.drawText(linea, x, y, pObjetivo)
        }
        y += 16f
        canvas.drawText("Cursos: ${informe.asignaciones.joinToString { it.curso }}", x, y,
            pincel(TEXTO_SECUNDARIO, 9.5f, negrita = true))

        hoja.y = arriba + altoTarjeta + 8f

        dibujarTabla(hoja, informe.filas, tema)
        dibujarLogro(hoja, informe.filas, tema)
        hoja.y += 20f
    }

    // Posición de cada columna (desde el margen izquierdo).
    private val COLUMNAS = listOf(
        "Estudiante" to 12f,
        "Curso" to 110f,
        "Intentos" to 230f,
        "Mejor nota" to 320f,
        "Estado" to 420f
    )

    private fun dibujarCabeceraTabla(hoja: Hoja, tema: Tema) {
        val y = hoja.y
        hoja.canvas.drawRoundRect(RectF(MARGEN, y, ANCHO - MARGEN, y + ALTO_FILA), 6f, 6f, pincel(tema.fuerte, 1f))
        val pCabecera = pincel(Color.WHITE, 9.5f, negrita = true)
        COLUMNAS.forEach { (titulo, x) -> hoja.canvas.drawText(titulo, MARGEN + x, y + 14.5f, pCabecera) }
        hoja.y += ALTO_FILA
    }

    private fun dibujarTabla(hoja: Hoja, filas: List<FilaInforme>, tema: Tema) {
        dibujarCabeceraTabla(hoja, tema)

        if (filas.isEmpty()) {
            val y = hoja.y
            hoja.canvas.drawRect(MARGEN, y, ANCHO - MARGEN, y + ALTO_FILA, pincel(FONDO_FILA, 1f))
            hoja.canvas.drawText("Ningún estudiante ha rendido esta prueba todavía.", MARGEN + 12f, y + 14.5f,
                pincel(TEXTO_SECUNDARIO, 10f).apply { textSkewX = -0.2f })
            hoja.y += ALTO_FILA
            return
        }

        val pTexto = pincel(TEXTO, 10f)
        filas.forEachIndexed { i, fila ->
            // Si la fila no cabe, sigue en otra hoja y repite la cabecera.
            if (hoja.asegurarEspacio(ALTO_FILA)) dibujarCabeceraTabla(hoja, tema)

            val canvas = hoja.canvas
            val y = hoja.y
            val base = y + 14.5f
            canvas.drawRect(MARGEN, y, ANCHO - MARGEN, y + ALTO_FILA,
                pincel(if (i % 2 == 0) FONDO_FILA else Color.WHITE, 1f))

            canvas.drawText(fila.estudianteCodigo, MARGEN + COLUMNAS[0].second, base, pincel(TEXTO, 10f, negrita = true))
            canvas.drawText(fila.curso, MARGEN + COLUMNAS[1].second, base, pTexto)
            canvas.drawText("${fila.intentosUsados} de ${fila.maxIntentos}", MARGEN + COLUMNAS[2].second, base, pTexto)

            val nota = fila.mejorNota
            val logrado = nota != null && TextoInforme.esLogrado(nota)
            canvas.drawText(
                nota?.let { Calificacion.formatear(it) } ?: "—",
                MARGEN + COLUMNAS[3].second, base,
                pincel(if (nota == null) TEXTO_SECUNDARIO else if (logrado) VERDE else ROJO, 11f, negrita = true)
            )

            // Etiqueta de estado: Logrado / Por reforzar / Sin nota.
            val (textoEstado, colorEstado, fondoEstado) = when {
                nota == null -> Triple("Sin nota", TEXTO_SECUNDARIO, BORDE)
                logrado -> Triple("Logrado", VERDE, VERDE_CLARO)
                else -> Triple("Por reforzar", ROJO, ROJO_CLARO)
            }
            val pEstado = pincel(colorEstado, 8.5f, negrita = true)
            val xEstado = MARGEN + COLUMNAS[4].second
            canvas.drawRoundRect(
                RectF(xEstado, y + 4f, xEstado + pEstado.measureText(textoEstado) + 16f, y + ALTO_FILA - 4f),
                7f, 7f, pincel(fondoEstado, 1f)
            )
            canvas.drawText(textoEstado, xEstado + 8f, y + 14f, pEstado)

            hoja.y += ALTO_FILA
        }
    }

    // Promedio del objetivo y barra con el porcentaje de estudiantes que lo lograron.
    private fun dibujarLogro(hoja: Hoja, filas: List<FilaInforme>, tema: Tema) {
        val porcentaje = TextoInforme.porcentajeLogrado(filas) ?: return
        val promedio = Calificacion.promedio(filas.mapNotNull { it.mejorNota }) ?: return

        hoja.asegurarEspacio(34f)
        val canvas = hoja.canvas
        val y = hoja.y + 10f

        // Promedio del objetivo.
        val pEtiqueta = pincel(TEXTO, 10f, negrita = true)
        canvas.drawText("Promedio del objetivo", MARGEN + 12f, y + 14f, pEtiqueta)
        val xNota = MARGEN + 12f + pEtiqueta.measureText("Promedio del objetivo") + 10f
        val colorNota = if (TextoInforme.esLogrado(promedio)) VERDE else ROJO
        val textoNota = Calificacion.formatear(promedio)
        val pNota = pincel(Color.WHITE, 11f, negrita = true)
        canvas.drawRoundRect(RectF(xNota, y + 1f, xNota + pNota.measureText(textoNota) + 18f, y + 20f),
            9.5f, 9.5f, pincel(colorNota, 1f))
        canvas.drawText(textoNota, xNota + 9f, y + 14.5f, pNota)

        // Barra de logro.
        val anchoBarra = 150f
        val xBarra = ANCHO - MARGEN - anchoBarra
        val textoLogro = "$porcentaje % logrado"
        canvas.drawText(textoLogro, xBarra - 8f, y + 14f,
            pincel(tema.fuerte, 10f, negrita = true).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawRoundRect(RectF(xBarra, y + 5f, xBarra + anchoBarra, y + 15f), 5f, 5f, pincel(BORDE, 1f))
        if (porcentaje > 0) {
            canvas.drawRoundRect(RectF(xBarra, y + 5f, xBarra + anchoBarra * porcentaje / 100f, y + 15f),
                5f, 5f, pincel(VERDE, 1f))
        }

        hoja.y = y + 24f
    }

    // ---------------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------------

    // Tarjeta redondeada de color claro con una franja de color fuerte a la
    // izquierda. La franja se recorta con la misma forma de la tarjeta.
    private fun tarjeta(canvas: Canvas, rect: RectF, tema: Tema, anchoFranja: Float) {
        canvas.drawRoundRect(rect, 12f, 12f, pincel(tema.claro, 1f))
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(rect, 12f, 12f, Path.Direction.CW) })
        canvas.drawRect(rect.left, rect.top, rect.left + anchoFranja, rect.bottom, pincel(tema.fuerte, 1f))
        canvas.restore()
    }

    private fun pincel(color: Int, tamano: Float, negrita: Boolean = false) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = tamano
            typeface = Typeface.create(Typeface.SANS_SERIF, if (negrita) Typeface.BOLD else Typeface.NORMAL)
        }

    // Logo del colegio. El original mide más de 2000 px: se lee reducido a
    // 1/8 (unos 260 px), suficiente para que se vea nítido en 66 puntos
    // sin que el PDF pese demasiado. Si no se puede leer, sale sin logo.
    private fun cargarLogo(context: Context): Bitmap? {
        val opciones = BitmapFactory.Options().apply { inSampleSize = 8 }
        return BitmapFactory.decodeResource(context.resources, R.drawable.logo_colegio, opciones)
    }

    // Corta un texto largo en varias líneas, sin partir palabras.
    private fun partir(texto: String, paint: Paint, ancho: Float): List<String> {
        val resultado = mutableListOf<String>()
        var actual = ""
        for (palabra in texto.split(" ")) {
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