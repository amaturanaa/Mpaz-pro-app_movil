package com.example.mpaz_pro_app_movil.datos

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.mpaz_pro_app_movil.datos.dao.AsignacionDao
import com.example.mpaz_pro_app_movil.datos.dao.PreguntaDao
import com.example.mpaz_pro_app_movil.datos.dao.UnidadDao
import com.example.mpaz_pro_app_movil.datos.entidad.AsignacionEntidad
import com.example.mpaz_pro_app_movil.datos.entidad.PreguntaEntidad
import com.example.mpaz_pro_app_movil.datos.entidad.UnidadEntidad


// BASE DE DATOS LOCAL DE LA APP (Room)
// Reúne las tablas y los DAOs para consultarlas.
// El archivo "mpaz_pro.db" queda en la carpeta privada de la app,
// así que los datos sobreviven aunque se cierre la aplicación.
//
// Versión 1: unidades, preguntas, asignaciones y observaciones.
// Versión 2: las asignaciones guardan si se avisa al curso y si el
//            estudiante puede ver sus respuestas.
// Versión 3: tabla de usuarios para el inicio de sesión (clave cifrada).
// Versión 4: se borra la tabla de usuarios. El inicio de sesión lo hace
//            auth-service (backend), así que el teléfono no guarda cuentas
//            ni claves.
// Versión 5: se borra la tabla de observaciones. Las observaciones del
//            docente se leen y se guardan siempre en progreso-service.
@Database(
    entities = [
        UnidadEntidad::class,
        PreguntaEntidad::class,
        AsignacionEntidad::class
    ],
    version = 5,
    exportSchema = false
)
abstract class BaseDatosMpaz : RoomDatabase() {

    abstract fun unidadDao(): UnidadDao
    abstract fun preguntaDao(): PreguntaDao
    abstract fun asignacionDao(): AsignacionDao

    companion object {

        // Versión 1 -> 2: agrega dos columnas a las asignaciones; las que ya
        // existían quedan con "sí" (1).
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE asignaciones " +
                            "ADD COLUMN notificarCurso INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE asignaciones " +
                            "ADD COLUMN permitirVerRespuestas INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        // Versión 2 -> 3: crea la tabla de usuarios. No toca ninguna otra.
        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS usuarios (" +
                            "usuario TEXT NOT NULL, " +
                            "nombre TEXT NOT NULL, " +
                            "rol TEXT NOT NULL, " +
                            "sal TEXT NOT NULL, " +
                            "claveCifrada TEXT NOT NULL, " +
                            "PRIMARY KEY(usuario))"
                )
            }
        }

        // Versión 3 -> 4: borra la tabla de usuarios, que ya no se usa.
        // Las demás tablas quedan igual.
        private val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS usuarios")
            }
        }

        // Versión 4 -> 5: borra la tabla de observaciones, que ya no se usa.
        private val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS observaciones")
            }
        }

        @Volatile
        private var instancia: BaseDatosMpaz? = null

        // Una sola base de datos para toda la app.
        fun obtener(context: Context): BaseDatosMpaz =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    BaseDatosMpaz::class.java,
                    "mpaz_pro.db"
                )
                    .addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5)
                    .build()
                    .also { instancia = it }
            }
    }
}