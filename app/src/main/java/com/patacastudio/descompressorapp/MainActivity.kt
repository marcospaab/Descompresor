package com.patacastudio.descompressorapp

import android.app.Activity
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.*
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

class MainActivity : AppCompatActivity() {

    private lateinit var btnSelectFile: Button
    private lateinit var btnUnzip: Button
    private lateinit var tvFileName: TextView

    private var selectedUri: Uri? = null
    private val PICK_FILE_REQUEST = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnSelectFile = findViewById(R.id.btnSelectFile)
        btnUnzip = findViewById(R.id.btnUnzip)
        tvFileName = findViewById(R.id.tvFileName)

        btnSelectFile.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "*/*"
            startActivityForResult(
                Intent.createChooser(intent, getString(R.string.select_file_title)),
                PICK_FILE_REQUEST
            )
        }

        btnUnzip.setOnClickListener {
            selectedUri?.let {
                val ext = getFileExtension(it)
                val outputDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                    "unziped"
                )
                outputDir.mkdirs()

                when (ext) {
                    "zip" -> unzip(it, outputDir)
                    else -> {
                        Toast.makeText(
                            this,
                            getString(R.string.unsupported_format, ext),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } ?: Toast.makeText(this, getString(R.string.select_file_first), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_FILE_REQUEST && resultCode == Activity.RESULT_OK) {
            selectedUri = data?.data
            val fileName = selectedUri?.let { getFileName(it) } ?: getString(R.string.file_none)
            tvFileName.text = getString(R.string.file_selected, fileName)
        }
    }

    private fun getFileName(uri: Uri): String {
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex("_display_name")
            if (cursor.moveToFirst() && nameIndex != -1) {
                return cursor.getString(nameIndex)
            }
        }
        return uri.lastPathSegment ?: getString(R.string.file_none)
    }

    private fun getFileExtension(uri: Uri): String {
        val contentResolver = contentResolver
        val mime = contentResolver.getType(uri)
        return when (mime) {
            "application/zip" -> "zip"
            else -> {
                val name = getFileName(uri)
                name.substringAfterLast('.', "")
            }
        }
    }

    private fun unzip(uri: Uri, outputDir: File) {
        try {
            val inputStream = contentResolver.openInputStream(uri)
                ?: throw IOException(getString(R.string.unzip_error, "No se pudo abrir el archivo"))
            val zis = ZipInputStream(BufferedInputStream(inputStream))
            val buffer = ByteArray(4096)
            var ze: ZipEntry?

            while (zis.nextEntry.also { ze = it } != null) {
                val entryName = ze!!.name

                if (entryName.contains("..")) continue

                val outputFile = File(outputDir, entryName)

                if (ze!!.isDirectory) {
                    outputFile.mkdirs()
                } else {
                    outputFile.parentFile?.mkdirs()
                    val fos = FileOutputStream(outputFile)
                    var count: Int
                    while (zis.read(buffer).also { count = it } != -1) {
                        fos.write(buffer, 0, count)
                    }
                    fos.close()
                }
            }

            zis.close()
            Toast.makeText(
                this,
                getString(R.string.unzip_success, outputDir.absolutePath),
                Toast.LENGTH_LONG
            ).show()

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(
                this,
                getString(R.string.unzip_error, e.message ?: "Unknown error"),
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
