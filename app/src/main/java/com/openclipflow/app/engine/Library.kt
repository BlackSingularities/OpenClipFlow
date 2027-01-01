package com.openclipflow.app.engine

import com.openclipflow.app.tr
import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.openclipflow.app.data.readLimited
import com.openclipflow.app.model.ProjectJson
import java.io.File

/** Czcionki i LUT-y dodane przez użytkownika – wspólne dla wszystkich projektów. */
object Library {
    private lateinit var root: File
    private val faces = mutableMapOf<String, Typeface?>()
    private val luts = mutableMapOf<String, Array<Array<IntArray>>?>()

    fun init(context: Context) {
        root = context.filesDir
    }

    private fun dir(name: String) = File(root, name).apply { mkdirs() }
    val fontDir: File get() = dir("fonts")
    val lutDir: File get() = dir("luts")

    fun fonts(): List<String> = fontDir.list().orEmpty().sorted()

    private fun file(dir: File, name: String): File? = ProjectJson.safeFileName(name).takeIf { it.isNotEmpty() }?.let { File(dir, it) }?.takeIf { it.isFile }

    @Synchronized
    fun typeface(name: String): Typeface? {
        if (name.isEmpty() || !::root.isInitialized) return null
        return faces.getOrPut(name) { file(fontDir, name)?.let { runCatching { Typeface.createFromFile(it) }.getOrNull() } }
    }

    @Synchronized
    fun lut(name: String): Array<Array<IntArray>>? {
        if (name.isEmpty() || !::root.isInitialized) return null
        return luts.getOrPut(name) { file(lutDir, name)?.let { runCatching { CubeLut.parse(it.readText()) }.getOrNull() } }
    }

    /** Dodaje czcionkę .ttf/.otf i zwraca jej nazwę w bibliotece. */
    fun addFont(context: Context, uri: Uri): String {
        val bytes = read(context, uri, 32 * 1024 * 1024)
        val isFont = bytes.size > 4 && bytes.copyOf(4).let { it.contentEquals(byteArrayOf(0, 1, 0, 0)) || it.decodeToString() in setOf("OTTO", "true", "ttcf") }
        require(isFont) { tr("To nie jest plik czcionki", "This is not a font file") }
        return store(fontDir, displayName(context, uri), bytes)
    }

    fun addLut(context: Context, uri: Uri): String {
        val bytes = read(context, uri, CubeLut.MAX_FILE_BYTES)
        CubeLut.parse(bytes.decodeToString())
        return store(lutDir, displayName(context, uri), bytes)
    }

    /** Zapis pod własną nazwą; ten sam plik nie jest powielany, inny o tej samej nazwie dostaje numer. */
    @Synchronized
    fun store(dir: File, name: String, bytes: ByteArray): String {
        val safe = ProjectJson.safeFileName(name.take(100)).ifEmpty { "plik" }
        var target = File(dir, safe)
        var n = 2
        while (target.exists() && !target.readBytes().contentEquals(bytes)) target = File(dir, safe.substringBeforeLast('.') + "-${n++}." + safe.substringAfterLast('.', ""))
        if (!target.exists()) target.writeBytes(bytes)
        faces.remove(target.name)
        luts.remove(target.name)
        return target.name
    }

    private fun read(context: Context, uri: Uri, limit: Int) = context.contentResolver.openInputStream(uri)?.use { it.readLimited(limit) } ?: error(tr("Nie można odczytać pliku", "Can't read the file"))

    fun displayName(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "plik"
}
