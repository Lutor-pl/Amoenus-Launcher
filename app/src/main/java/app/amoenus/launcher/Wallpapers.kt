package app.amoenus.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Environment
import android.util.LruCache
import java.io.File

/** Eigene Hintergrundbilder: Import vom TV-Speicher oder USB-Stick in den App-Ordner, verkleinert laden. */
class Wallpapers(private val context: Context) {
    val ownDir = File(context.filesDir, "wallpapers").apply { mkdirs() }
    private val thumbs = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun ownImages(): List<File> = ownDir.listFiles()?.filter { it.isFile && isImage(it) }?.sortedBy { it.name.lowercase() }.orEmpty()

    /** Speicher, die durchsucht werden können: interner Speicher und eingesteckte USB-Sticks. */
    fun storageRoots(): List<Pair<String, File>> {
        val roots = mutableListOf<Pair<String, File>>()
        @Suppress("DEPRECATION")
        Environment.getExternalStorageDirectory()?.takeIf { it.canRead() }?.let { roots += "TV – interner Speicher" to it }
        File("/storage").listFiles()?.filter { it.isDirectory && it.name != "emulated" && it.name != "self" && it.canRead() }
            ?.forEach { roots += "USB-Stick (${it.name})" to it }
        return roots
    }

    fun list(dir: File): List<File> = dir.listFiles()
        ?.filter { !it.name.startsWith(".") && (it.isDirectory || isImage(it)) }
        ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
        .orEmpty()

    /** Bild in „Eigene“ kopieren; vorhandene Namen bekommen eine Nummer. */
    fun import(src: File): File {
        var target = File(ownDir, src.name)
        var n = 1
        while (target.exists()) target = File(ownDir, "${src.nameWithoutExtension}-${n++}.${src.extension}")
        src.copyTo(target)
        return target
    }

    fun delete(file: File) { if (file.parentFile == ownDir) file.delete(); thumbs.remove(file.path) }

    fun thumbnail(file: File): Bitmap? = thumbs.get(file.path) ?: decode(file, 320, 180)?.also { thumbs.put(file.path, it) }

    /** Vollbild-Hintergrund: höchstens 1280×720 in RGB_565 (ca. 1,8 MB). */
    fun fullImage(path: String): Bitmap? = decode(File(path), 1280, 720)

    fun clearThumbs() = thumbs.evictAll()

    companion object {
        private val EXT = setOf("jpg", "jpeg", "png", "webp")
        fun isImage(f: File) = f.isFile && f.extension.lowercase() in EXT

        fun decode(file: File, w: Int, h: Int): Bitmap? = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= w && bounds.outHeight / (sample * 2) >= h) sample *= 2
            BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            })
        }.getOrNull()
    }
}
