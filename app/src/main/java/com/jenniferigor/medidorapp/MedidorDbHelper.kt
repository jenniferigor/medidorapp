package com.jenniferigor.medidorapp

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Clase nativa para gestionar la creación y actualización de la base de datos SQLite.
 * Al usar SQLiteOpenHelper nos aseguramos de no depender de librerías externas.
 */
class MedidorDbHelper(contexto: Context) :
    SQLiteOpenHelper(contexto, NOMBRE_BASE_DATOS, null, VERSION_BASE_DATOS) {

    companion object {
        private const val NOMBRE_BASE_DATOS = "MedidorDatabase.db"
        private const val VERSION_BASE_DATOS = 1

        // Estructura de la tabla según los requerimientos de la app
        const val TABLA_MEDICIONES = "mediciones"
        const val COLUMNA_ID = "id"
        const val COLUMNA_TIPO_GASTO = "tipoGasto"
        const val COLUMNA_VALOR_MEDIDOR = "valorMedidor"
        const val COLUMNA_FECHA_LECTURA = "fechaLectura"
    }

    // Se ejecuta de forma automática si la base de datos no existe en el teléfono
    override fun onCreate(db: SQLiteDatabase?) {
        val crearTablaScript = """
            CREATE TABLE $TABLA_MEDICIONES (
                $COLUMNA_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMNA_TIPO_GASTO TEXT NOT NULL,
                $COLUMNA_VALOR_MEDIDOR REAL NOT NULL,
                $COLUMNA_FECHA_LECTURA TEXT NOT NULL
            )
        """.trimIndent()

        db?.execSQL(crearTablaScript)
    }

    // Se encarga de limpiar si la versión de la base de datos cambia
    override fun onUpgrade(db: SQLiteDatabase?, viejaVersion: Int, nuevaVersion: Int) {
        db?.execSQL("DROP TABLE IF EXISTS $TABLA_MEDICIONES")
        onCreate(db)
    }

    /**
     * Función para Insertar un nuevo registro de medidor (Funcionalidad de Guardar)
     */
    fun insertarMedicion(tipoGasto: String, valor: Double, fecha: String): Long {
        val db = this.writableDatabase
        val contenedores = ContentValues().apply {
            put(COLUMNA_TIPO_GASTO, tipoGasto)
            put(COLUMNA_VALOR_MEDIDOR, valor)
            put(COLUMNA_FECHA_LECTURA, fecha)
        }
        return db.insert(TABLA_MEDICIONES, null, contenedores)
    }

    /**
     * Función para Listar todos los consumos ingresados ordenados por el más reciente
     */
    fun obtenerTodasLasMediciones(): List<Map<String, Any>> {
        val listaMediciones = mutableListOf<Map<String, Any>>()
        val db = this.readableDatabase
        val query = "SELECT * FROM $TABLA_MEDICIONES ORDER BY $COLUMNA_ID DESC"
        val puntero = db.rawQuery(query, null)

        if (puntero.moveToFirst()) {
            do {
                val mapaRegistro = mapOf(
                    "id" to puntero.getInt(puntero.getColumnIndexOrThrow(COLUMNA_ID)),
                    "tipoGasto" to puntero.getString(puntero.getColumnIndexOrThrow(COLUMNA_TIPO_GASTO)),
                    "valorMedidor" to puntero.getDouble(puntero.getColumnIndexOrThrow(COLUMNA_VALOR_MEDIDOR)),
                    "fechaLectura" to puntero.getString(puntero.getColumnIndexOrThrow(COLUMNA_FECHA_LECTURA))
                )
                listaMediciones.add(mapaRegistro)
            } while (puntero.moveToNext())
        }
        puntero.close()
        return listaMediciones
    }
}