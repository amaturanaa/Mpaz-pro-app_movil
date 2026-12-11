package com.example.mpaz_pro_app_movil.red

import com.example.mpaz_pro_app_movil.datos.model.Unidad

// Una observación del docente tal como la muestra la app:
// de qué estudiante (solo su código), de qué unidad, el texto y la fecha.
data class ObservacionDocente(
    val id: Int,
    val estudianteCodigo: String,
    val unidadId: Int,
    val texto: String,
    val fecha: String
)

// Observaciones del docente, guardadas en progreso-service.
// Se guardan por objetivo; la app trabaja con unidades, así que aquí se traduce.
class RepositorioObservaciones(private val api: ApiMpaz = RedMpaz.api) {

    private suspend fun objetivoDe(unidadId: Int): Long =
        api.objetivos(unidadId.toLong()).firstOrNull()?.id
            ?: throw IllegalStateException("La unidad no tiene objetivo en el servidor")

    // Observaciones de los estudiantes indicados (los que aparecen en los
    // informes, o sea, los que rindieron alguna prueba), en las unidades dadas.
    // Las de objetivos que no son de esas unidades se descartan.
    suspend fun listar(unidades: List<Unidad>, codigosEstudiantes: List<String>): List<ObservacionDocente> {
        val unidadPorObjetivo = unidades.mapNotNull { unidad ->
            api.objetivos(unidad.id.toLong()).firstOrNull()?.id?.let { objetivoId ->
                objetivoId to unidad.id
            }
        }.toMap()

        return codigosEstudiantes.distinct().flatMap { codigo ->
            api.observaciones(codigo).mapNotNull { remota ->
                val unidadId = remota.objetivoId?.let { unidadPorObjetivo[it] }
                    ?: return@mapNotNull null
                ObservacionDocente(
                    id = (remota.id ?: 0L).toInt(),
                    estudianteCodigo = codigo,
                    unidadId = unidadId,
                    texto = remota.texto.orEmpty(),
                    fecha = remota.fecha.orEmpty()
                )
            }
        }
    }

    suspend fun guardar(estudianteCodigo: String, unidadId: Int, texto: String) {
        api.crearObservacion(
            ObservacionApi(
                estudianteCodigo = estudianteCodigo,
                objetivoId = objetivoDe(unidadId),
                texto = texto
            )
        )
    }
}