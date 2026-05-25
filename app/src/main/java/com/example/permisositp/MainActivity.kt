package com.example.permisositp

import android.app.AlertDialog
import android.database.Cursor
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.apache.poi.xwpf.usermodel.ParagraphAlignment
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var db: DbHelper
    private var idAlumnoSeleccionado: Long = -1

    private lateinit var etMatricula: EditText
    private lateinit var etNombre: EditText
    private lateinit var etCarrera: EditText
    private lateinit var etSemestre: EditText
    private lateinit var etGrupo: EditText
    private lateinit var etSalida: EditText
    private lateinit var etRegreso: EditText
    private lateinit var etMotivo: EditText
    private lateinit var listaPermisos: ListView

    private var idPermisoSeleccionado: Int = -1
    private var listaPermisosIds = ArrayList<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = DbHelper(this)

        etMatricula = findViewById(R.id.entry_matricula)
        etNombre = findViewById(R.id.entry_nombre)
        etCarrera = findViewById(R.id.entry_carrera)
        etSemestre = findViewById(R.id.entry_semestre)
        etGrupo = findViewById(R.id.entry_grupo)
        etSalida = findViewById(R.id.entry_salida)
        etRegreso = findViewById(R.id.entry_regreso)
        etMotivo = findViewById(R.id.txt_motivo)
        listaPermisos = findViewById(R.id.lista_permisos)

        findViewById<Button>(R.id.btn_buscar).setOnClickListener { buscarAlumno() }
        findViewById<Button>(R.id.btn_guardar).setOnClickListener { guardarPermiso() }
        findViewById<Button>(R.id.btn_eliminar).setOnClickListener { eliminarPermiso() }
        findViewById<Button>(R.id.btn_registrar_alumno).setOnClickListener { mostrarDialogoRegistro() }
        findViewById<Button>(R.id.btn_ver_alumnos).setOnClickListener { mostrarAlumnos() }
        findViewById<Button>(R.id.btn_ver_usuarios).setOnClickListener { mostrarUsuarios() }

        listaPermisos.setOnItemClickListener { _, _, position, _ ->
            idPermisoSeleccionado = listaPermisosIds[position]
            Toast.makeText(this, "Permiso seleccionado para acciones", Toast.LENGTH_SHORT).show()
        }

        actualizarListaPermisos()
    }

    private fun buscarAlumno() {
        val matricula = etMatricula.text.toString().trim()
        if (matricula.isEmpty()) {
            Toast.makeText(this, "Ingresa una matrícula", Toast.LENGTH_SHORT).show()
            return
        }

        val cursor: Cursor = db.buscarAlumno(matricula)
        if (cursor.moveToFirst()) {
            etNombre.setText(cursor.getString(0))
            etCarrera.setText(cursor.getString(1))
            etSemestre.setText(cursor.getString(2))
            etGrupo.setText(cursor.getString(3))
            idAlumnoSeleccionado = cursor.getLong(4)
            Toast.makeText(this, "Datos cargados correctamente", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Alumno no registrado", Toast.LENGTH_SHORT).show()
            idAlumnoSeleccionado = -1
        }
        cursor.close()
    }

    private fun guardarPermiso() {
        val matricula = etMatricula.text.toString().trim()
        val salida = etSalida.text.toString().trim()
        val regreso = etRegreso.text.toString().trim()
        val motivo = etMotivo.text.toString().trim()

        if (idAlumnoSeleccionado == -1L || matricula.isEmpty()) {
            Toast.makeText(this, "Busca una matrícula registrada primero", Toast.LENGTH_SHORT).show()
            return
        }
        if (salida.isEmpty() || regreso.isEmpty() || motivo.isEmpty()) {
            Toast.makeText(this, "Completa los campos del horario y motivo", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Documento")
            .setMessage("¿Deseas descargar el justificante?")
            .setNegativeButton("No", null)
            .setPositiveButton("Sí") { _, _ ->
                val fechaActual = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                db.guardarPermiso(idAlumnoSeleccionado, fechaActual, salida, regreso, motivo)
                generarDocumentoWord(matricula, etNombre.text.toString(), etCarrera.text.toString(), etSemestre.text.toString(), etGrupo.text.toString(), salida, regreso, motivo, fechaActual)
                actualizarListaPermisos()
                limpiarCampos()
                Toast.makeText(this, "Permiso generado de forma exitosa", Toast.LENGTH_SHORT).show()
            }.show()
    }

    // =====================================================
    // FUNCIÓN CORREGIDA SIN ERRORES DE LIBRERÍA APACHE POI
    // =====================================================
    private fun generarDocumentoWord(matricula: String, nombre: String, carrera: String, semestre: String, grupo: String, salida: String, regreso: String, motivo: String, fecha: String) {
        try {
            val documento = XWPFDocument()

            val pTitulo = documento.createParagraph()
            pTitulo.alignment = ParagraphAlignment.CENTER

            val rTitulo = pTitulo.createRun()
            rTitulo.setText("JUSTIFICANTE ACADÉMICO")
            rTitulo.setBold(true)
            rTitulo.setFontSize(14)

            documento.createParagraph().createRun().setText("\n")
            val pCuerpo = documento.createParagraph()

            val r1 = pCuerpo.createRun()
            r1.setText("A QUIEN CORRESPONDA:\n")
            r1.setBold(true)

            val r2 = pCuerpo.createRun()
            r2.setText("P R E S E N T E\n\n")
            r2.setBold(true)

            val rTexto = pCuerpo.createRun()
            val texto = "Por medio del presente se informa que el(la) alumno(a) $nombre, con matrícula $matricula, estudiante de la carrera de $carrera, semestre $semestre y grupo $grupo, no asistirá a sus clases el día $fecha, en un horario de $salida a $regreso, debido a $motivo.\n\nLo anterior se realiza con la finalidad de justificar la ausencia del alumno y evitar afectaciones en sus actividades académicas.\n\nSin más por el momento y agradeciendo su comprensión, quedo a sus apreciables órdenes.\n\n\n"
            rTexto.setText(texto)

            val pFirma = documento.createParagraph()
            pFirma.alignment = ParagraphAlignment.CENTER

            val rFirma = pFirma.createRun()
            rFirma.setText("ATENTAMENTE\n\nDIVISIÓN DE ESTUDIOS PROFESIONALES\nINSTITUTO TECNOLÓGICO DE PINOTEPA")
            rFirma.setBold(true)

            val rutaArchivo = getExternalFilesDir(null)?.absolutePath + "/Justificante_$matricula.docx"
            val fos = FileOutputStream(rutaArchivo)
            documento.write(fos)
            fos.close()
            documento.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun eliminarPermiso() {
        if (idPermisoSeleccionado == -1) {
            Toast.makeText(this, "Selecciona un permiso de la tabla", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Confirmar")
            .setMessage("¿Deseas eliminar este permiso?")
            .setNegativeButton("No", null)
            .setPositiveButton("Sí") { _, _ ->
                db.eliminarPermiso(idPermisoSeleccionado)
                idPermisoSeleccionado = -1
                actualizarListaPermisos()
                Toast.makeText(this, "Permiso eliminado correctamente", Toast.LENGTH_SHORT).show()
            }.show()
    }

    private fun mostrarDialogoRegistro() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(45, 25, 45, 25)
        }

        val mat = EditText(this).apply { hint = "Matrícula" }
        val nom = EditText(this).apply { hint = "Nombre" }
        val car = EditText(this).apply { hint = "Carrera" }
        val sem = EditText(this).apply { hint = "Semestre" }
        val gru = EditText(this).apply { hint = "Grupo" }

        layout.addView(mat); layout.addView(nom); layout.addView(car); layout.addView(sem); layout.addView(gru)

        AlertDialog.Builder(this)
            .setTitle("REGISTRO DE ALUMNOS")
            .setView(layout)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Registrar") { _, _ ->
                val matricula = mat.text.toString().trim()
                val nombre = nom.text.toString().trim()
                if (matricula.isEmpty() || nombre.isEmpty()) {
                    Toast.makeText(this, "Matrícula y Nombre requeridos", Toast.LENGTH_SHORT).show()
                } else {
                    val res = db.registrarAlumno(matricula, nombre, car.text.toString(), sem.text.toString(), gru.text.toString())
                    if (res != -1L) Toast.makeText(this, "Alumno guardado correctamente", Toast.LENGTH_SHORT).show()
                    else Toast.makeText(this, "Error: La matrícula ya existe", Toast.LENGTH_SHORT).show()
                }
            }.show()
    }

    private fun mostrarAlumnos() {
        val cursor = db.obtenerTodosLosAlumnos()
        val datos = ArrayList<String>()
        while (cursor.moveToNext()) {
            datos.add("ID: ${cursor.getInt(0)} | Matrícula: ${cursor.getString(1)}\nNombre: ${cursor.getString(2)} | Gpo: ${cursor.getString(5)}")
        }
        cursor.close()
        mostrarVentanaListado("Tabla Alumnos", datos)
    }

    private fun mostrarUsuarios() {
        val cursor = db.obtenerTodosLosUsuarios()
        val datos = ArrayList<String>()
        while (cursor.moveToNext()) {
            datos.add("ID: ${cursor.getInt(0)} | Usuario: ${cursor.getString(1)}\nRol: ${cursor.getString(3)} | Alumno ID: ${cursor.getInt(4)}")
        }
        cursor.close()
        mostrarVentanaListado("Tabla Usuarios", datos)
    }

    private fun mostrarVentanaListado(titulo: String, lista: ArrayList<String>) {
        AlertDialog.Builder(this)
            .setTitle(titulo)
            .setItems(lista.toTypedArray(), null)
            .setPositiveButton("Cerrar", null)
            .show()
    }

    private fun actualizarListaPermisos() {
        val cursor: Cursor = db.obtenerPermisosConAlumnos()
        val listaTexto = ArrayList<String>()
        listaPermisosIds.clear()

        while (cursor.moveToNext()) {
            listaPermisosIds.add(cursor.getInt(0))
            val renglon = "ID: ${cursor.getInt(0)} - ${cursor.getString(1)}\nFecha: ${cursor.getString(2)} | Horario: ${cursor.getString(3)}-${cursor.getString(4)}\nMotivo: ${cursor.getString(5)}"
            listaTexto.add(renglon)
        }
        cursor.close()

        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, listaTexto)
        listaPermisos.adapter = adapter
    }

    private fun limpiarCampos() {
        etMatricula.text.clear()
        etNombre.text.clear()
        etCarrera.text.clear()
        etSemestre.text.clear()
        etGrupo.text.clear()
        etSalida.text.clear()
        etRegreso.text.clear()
        etMotivo.text.clear()
        idAlumnoSeleccionado = -1
    }
}