package com.example.permisositp

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DbHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "permisos_itp.db"
        private const val DATABASE_VERSION = 1
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE alumnos (
                id_alumno INTEGER PRIMARY KEY AUTOINCREMENT,
                matricula TEXT UNIQUE,
                nombre TEXT,
                carrera TEXT,
                semestre TEXT,
                grupo TEXT
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE usuarios (
                id_usuario INTEGER PRIMARY KEY AUTOINCREMENT,
                usuario TEXT,
                contrasena TEXT,
                rol TEXT,
                id_alumno INTEGER,
                FOREIGN KEY(id_alumno) REFERENCES alumnos(id_alumno) ON DELETE CASCADE
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE permisos (
                id_permiso INTEGER PRIMARY KEY AUTOINCREMENT,
                id_alumno INTEGER,
                fecha TEXT,
                hora_salida TEXT,
                hora_regreso TEXT,
                motivo TEXT,
                estado TEXT,
                FOREIGN KEY(id_alumno) REFERENCES alumnos(id_alumno) ON DELETE CASCADE
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS permisos")
        db.execSQL("DROP TABLE IF EXISTS usuarios")
        db.execSQL("DROP TABLE IF EXISTS alumnos")
        onCreate(db)
    }

    fun buscarAlumno(matricula: String): Cursor {
        val db = this.readableDatabase
        return db.rawQuery("SELECT nombre, carrera, semestre, grupo, id_alumno FROM alumnos WHERE matricula = ?", arrayOf(matricula))
    }

    fun registrarAlumno(matricula: String, nombre: String, carrera: String, semestre: String, grupo: String): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("matricula", matricula)
            put("nombre", nombre)
            put("carrera", carrera)
            put("semestre", semestre)
            put("grupo", grupo)
        }
        val idAlumno = db.insert("alumnos", null, values)

        if (idAlumno != -1L) {
            val valuesUsuario = ContentValues().apply {
                put("usuario", matricula)
                put("contrasena", "12345")
                put("rol", "alumno")
                put("id_alumno", idAlumno)
            }
            db.insert("usuarios", null, valuesUsuario)
        }
        return idAlumno
    }

    fun obtenerTodosLosAlumnos(): Cursor {
        val db = this.readableDatabase
        return db.rawQuery("SELECT * FROM alumnos", null)
    }

    fun obtenerTodosLosUsuarios(): Cursor {
        val db = this.readableDatabase
        return db.rawQuery("SELECT * FROM usuarios", null)
    }

    fun guardarPermiso(idAlumno: Long, fecha: String, salida: String, regreso: String, motivo: String): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("id_alumno", idAlumno)
            put("fecha", fecha)
            put("hora_salida", salida)
            put("hora_regreso", regreso)
            put("motivo", motivo)
            put("estado", "Aprobado")
        }
        return db.insert("permisos", null, values)
    }

    fun obtenerPermisosConAlumnos(): Cursor {
        val db = this.readableDatabase
        return db.rawQuery("""
            SELECT p.id_permiso, a.nombre, p.fecha, p.hora_salida, p.hora_regreso, p.motivo, p.estado 
            FROM permisos p 
            INNER JOIN alumnos a ON p.id_alumno = a.id_alumno
        """.trimIndent(), null)
    }

    fun eliminarPermiso(idPermiso: Int): Int {
        val db = this.writableDatabase
        return db.delete("permisos", "id_permiso = ?", arrayOf(idPermiso.toString()))
    }
}