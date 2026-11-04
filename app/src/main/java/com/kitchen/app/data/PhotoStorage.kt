package com.kitchen.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Копіює вибране фото у сховище застосунку (зменшене JPEG). У БД зберігається лише ім'я файлу. */
class PhotoStorage(private val context: Context) {
    private val dir: File = File(context.filesDir, "photos").apply { mkdirs() }

    fun file(name: String): File = File(dir, File(name).name)

    fun delete(name: String?) {
        if (name != null) file(name).delete()
    }

    suspend fun importFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > MAX_SIDE) {
                    val scale = MAX_SIDE.toFloat() / longest
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
            val name = UUID.randomUUID().toString() + ".jpg"
            file(name).outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bitmap.recycle()
            name
        }.getOrNull()
    }

    /** Видаляє файли, на які більше не посилається жодний рецепт. */
    fun deleteOrphans(referenced: Set<String>) {
        dir.listFiles()?.forEach { if (it.name !in referenced) it.delete() }
    }

    private companion object {
        const val MAX_SIDE = 1600
    }
}
