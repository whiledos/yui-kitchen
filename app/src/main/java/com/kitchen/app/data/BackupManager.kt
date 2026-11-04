package com.kitchen.app.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.kitchen.app.domain.UnitType
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class BackupFile(
    val format: Int = FORMAT,
    val app: String = "Kitchen",
    val exportedAt: Long = 0L,
    val recipes: List<BackupRecipe> = emptyList(),
) {
    companion object {
        const val FORMAT = 1
    }
}

@Serializable
data class BackupRecipe(
    val uuid: String,
    val title: String,
    val category: String,
    val description: String = "",
    val notes: String = "",
    val timeMinutes: Int? = null,
    val temperatureCelsius: Int? = null,
    val photo: String? = null,
    val isFavorite: Boolean = false,
    val cookedCount: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val ingredients: List<BackupIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
)

@Serializable
data class BackupIngredient(val name: String, val quantity: Double? = null, val unit: String = "none")

class InvalidBackupException(message: String) : Exception(message)

/** ZIP: recipes.json + images/<файл>. Працює через Storage Access Framework (Uri). */
class BackupManager(
    private val context: Context,
    private val repository: KitchenRepository,
    private val photos: PhotoStorage,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun suggestedFileName(): String =
        "yuipeachy-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".zip"

    suspend fun export(out: OutputStream): Int = withContext(Dispatchers.IO) {
        val recipes = repository.allRecipes()
        val backup = BackupFile(
            exportedAt = System.currentTimeMillis(),
            recipes = recipes.map { r ->
                val photoName = r.recipe.photoFile?.takeIf { photos.file(it).exists() }
                BackupRecipe(
                    uuid = r.recipe.uuid, title = r.recipe.title, category = r.recipe.category,
                    description = r.recipe.description, notes = r.recipe.notes,
                    timeMinutes = r.recipe.timeMinutes, temperatureCelsius = r.recipe.temperatureCelsius,
                    photo = photoName,
                    isFavorite = r.recipe.isFavorite, cookedCount = r.recipe.cookedCount,
                    createdAt = r.recipe.createdAt, updatedAt = r.recipe.updatedAt,
                    ingredients = r.ingredientsSorted.map { BackupIngredient(it.name, it.quantity, it.unit) },
                    steps = r.stepsSorted.map { it.text },
                )
            },
        )
        ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(JSON_ENTRY))
            zip.write(json.encodeToString(BackupFile.serializer(), backup).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            backup.recipes.mapNotNull { it.photo }.distinct().forEach { name ->
                zip.putNextEntry(ZipEntry("$IMAGES_DIR$name"))
                photos.file(name).inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        recipes.size
    }

    suspend fun exportTo(uri: Uri): Int = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw InvalidBackupException("open failed")
        out.use { export(it) }
    }

    /** Створює файл у кеші для «Надіслати» і повертає Uri через FileProvider. */
    suspend fun createShareUri(): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, suggestedFileName())
        file.outputStream().use { export(it) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /** Перевіряє файл і повертає кількість рецептів. */
    suspend fun inspect(uri: Uri): Int = withContext(Dispatchers.IO) {
        readJsonOnly(uri).recipes.size
    }

    suspend fun import(uri: Uri, replace: Boolean): ImportResult = withContext(Dispatchers.IO) {
        var backup: BackupFile? = null
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input.buffered()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val name = entry.name
                    when {
                        entry.isDirectory -> Unit
                        name == JSON_ENTRY -> backup = parse(zip.readBytes().toString(Charsets.UTF_8))
                        name.startsWith(IMAGES_DIR) -> {
                            val safe = File(name).name
                            if (SAFE_NAME.matches(safe)) {
                                photos.file(safe).outputStream().use { zip.copyTo(it) }
                            }
                        }
                    }
                    entry = zip.nextEntry
                }
            }
        } ?: throw InvalidBackupException("open failed")
        val file = backup ?: throw InvalidBackupException("recipes.json not found")

        val now = System.currentTimeMillis()
        val entities = file.recipes.map { r ->
            val photoName = r.photo?.let { File(it).name }?.takeIf { SAFE_NAME.matches(it) && photos.file(it).exists() }
            RecipeWithDetails(
                recipe = RecipeEntity(
                    uuid = r.uuid, title = r.title, category = r.category,
                    description = r.description, notes = r.notes, timeMinutes = r.timeMinutes,
                    temperatureCelsius = r.temperatureCelsius, photoFile = photoName, isFavorite = r.isFavorite, cookedCount = r.cookedCount,
                    createdAt = if (r.createdAt > 0) r.createdAt else now,
                    updatedAt = if (r.updatedAt > 0) r.updatedAt else now,
                ),
                ingredients = r.ingredients.mapIndexed { i, ing ->
                    IngredientEntity(
                        recipeId = 0, position = i, name = ing.name, quantity = ing.quantity,
                        unit = UnitType.fromCode(ing.unit).code,
                    )
                },
                steps = r.steps.mapIndexed { i, text -> StepEntity(recipeId = 0, position = i, text = text) },
            )
        }
        val result = repository.importRecipes(entities, replace)
        photos.deleteOrphans(repository.referencedPhotos())
        result
    }

    private fun readJsonOnly(uri: Uri): BackupFile {
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input.buffered()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == JSON_ENTRY) return parse(zip.readBytes().toString(Charsets.UTF_8))
                    entry = zip.nextEntry
                }
            }
        }
        throw InvalidBackupException("recipes.json not found")
    }

    private fun parse(text: String): BackupFile {
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: Exception) {
            throw InvalidBackupException("bad json")
        }
        if (file.format > BackupFile.FORMAT) throw InvalidBackupException("newer format")
        return file
    }

    private companion object {
        const val JSON_ENTRY = "recipes.json"
        const val IMAGES_DIR = "images/"
        val SAFE_NAME = Regex("[A-Za-z0-9._-]{1,100}")
    }
}
