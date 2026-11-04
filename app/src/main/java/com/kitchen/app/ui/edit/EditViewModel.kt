package com.kitchen.app.ui.edit

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kitchen.app.R
import com.kitchen.app.data.IngredientInput
import com.kitchen.app.data.KitchenRepository
import com.kitchen.app.data.PhotoStorage
import com.kitchen.app.data.RecipeDraft
import com.kitchen.app.domain.Category
import com.kitchen.app.domain.UnitType
import com.kitchen.app.domain.formatQuantity
import com.kitchen.app.domain.isValidQuantity
import com.kitchen.app.domain.parseQuantity
import kotlinx.coroutines.launch

data class IngredientDraft(
    val key: Long,
    val name: String = "",
    val quantity: String = "",
    val unit: UnitType = UnitType.G,
)

data class StepDraft(val key: Long, val text: String = "")

class EditViewModel(
    private val repository: KitchenRepository,
    private val photos: PhotoStorage,
    private val recipeId: Long,
) : ViewModel() {
    var title by mutableStateOf("")
        private set
    var categories by mutableStateOf<Set<Category>>(emptySet())
        private set
    var time by mutableStateOf("")
        private set
    var temperature by mutableStateOf("")
        private set
    var description by mutableStateOf("")
        private set
    var notes by mutableStateOf("")
        private set
    var photoFile by mutableStateOf<String?>(null)
        private set
    val ingredients = mutableStateListOf<IngredientDraft>()
    val steps = mutableStateListOf<StepDraft>()

    var showErrors by mutableStateOf(false)
        private set
    var loading by mutableStateOf(recipeId != 0L)
        private set
    var saving by mutableStateOf(false)
        private set
    var photoFailed by mutableStateOf(false)
    var dirty by mutableStateOf(false)
        private set

    val isEditing: Boolean = recipeId != 0L

    private var nextKey = 1L
    private var originalPhoto: String? = null
    private var saved = false

    init {
        if (recipeId == 0L) {
            ingredients += IngredientDraft(nextKey++)
            steps += StepDraft(nextKey++)
        } else {
            viewModelScope.launch {
                repository.getRecipe(recipeId)?.let { r ->
                    title = r.recipe.title
                    categories = Category.parseAll(r.recipe.category).toSet()
                    time = r.recipe.timeMinutes?.toString().orEmpty()
                    temperature = r.recipe.temperatureCelsius?.toString().orEmpty()
                    description = r.recipe.description
                    notes = r.recipe.notes
                    photoFile = r.recipe.photoFile
                    originalPhoto = r.recipe.photoFile
                    ingredients.addAll(
                        r.ingredientsSorted.map {
                            IngredientDraft(
                                nextKey++, it.name,
                                it.quantity?.let(::formatQuantity).orEmpty(),
                                UnitType.fromCode(it.unit),
                            )
                        },
                    )
                    steps.addAll(r.stepsSorted.map { StepDraft(nextKey++, it.text) })
                    if (ingredients.isEmpty()) ingredients += IngredientDraft(nextKey++)
                    if (steps.isEmpty()) steps += StepDraft(nextKey++)
                }
                loading = false
            }
        }
    }

    fun onTitle(value: String) { title = value; dirty = true }
    fun toggleCategory(value: Category) {
        categories = if (value in categories) categories - value else categories + value
        dirty = true
    }
    fun onTime(value: String) { time = value.filter { it.isDigit() }.take(4); dirty = true }
    fun onTemperature(value: String) { temperature = value.filter { it.isDigit() }.take(3); dirty = true }
    fun onDescription(value: String) { description = value; dirty = true }
    fun onNotes(value: String) { notes = value; dirty = true }

    fun addIngredient() { ingredients += IngredientDraft(nextKey++); dirty = true }
    fun removeIngredient(index: Int) {
        ingredients.removeAt(index)
        if (ingredients.isEmpty()) ingredients += IngredientDraft(nextKey++)
        dirty = true
    }
    fun updateIngredient(index: Int, draft: IngredientDraft) { ingredients[index] = draft; dirty = true }

    fun addStep() { steps += StepDraft(nextKey++); dirty = true }
    fun removeStep(index: Int) {
        steps.removeAt(index)
        if (steps.isEmpty()) steps += StepDraft(nextKey++)
        dirty = true
    }
    fun updateStep(index: Int, text: String) { steps[index] = steps[index].copy(text = text); dirty = true }
    fun moveStep(from: Int, to: Int) {
        if (from == to) return
        steps.add(to, steps.removeAt(from))
        dirty = true
    }

    fun setPhoto(uri: Uri) {
        viewModelScope.launch {
            val name = photos.importFromUri(uri)
            if (name == null) {
                photoFailed = true
            } else {
                discardTemporaryPhoto()
                photoFile = name
                dirty = true
            }
        }
    }

    fun removePhoto() {
        discardTemporaryPhoto()
        photoFile = null
        dirty = true
    }

    /** Файл, доданий у цій сесії редагування й ще не збережений, можна безпечно видалити. */
    private fun discardTemporaryPhoto() {
        val current = photoFile
        if (current != null && current != originalPhoto) photos.delete(current)
    }

    // ---- Валідація ----

    @StringRes
    fun titleError(): Int? = if (showErrors && title.isBlank()) R.string.err_title else null

    @StringRes
    fun categoryError(): Int? = if (showErrors && categories.isEmpty()) R.string.err_category else null

    @StringRes
    fun timeError(): Int? = if (showErrors && time.isNotBlank() && (time.toIntOrNull() ?: 0) <= 0) R.string.err_time else null

    @StringRes
    fun temperatureError(): Int? = if (showErrors && !isTemperatureValid()) R.string.err_temperature else null

    /** Порожнє — нормально; інакше від 1 до 400 °C. */
    private fun isTemperatureValid(): Boolean =
        temperature.isBlank() || (temperature.toIntOrNull() ?: 0) in 1..400

    @StringRes
    fun ingredientsError(): Int? =
        if (showErrors && ingredients.none { it.name.isNotBlank() }) R.string.err_ingredients else null

    @StringRes
    fun ingredientNameError(draft: IngredientDraft): Int? =
        if (showErrors && draft.name.isBlank() && draft.quantity.isNotBlank()) R.string.err_ingredient_name else null

    @StringRes
    fun ingredientQuantityError(draft: IngredientDraft): Int? =
        if (showErrors && !isValidQuantity(draft.quantity)) R.string.err_quantity else null

    @StringRes
    fun stepsError(): Int? = if (showErrors && steps.none { it.text.isNotBlank() }) R.string.err_steps else null

    private fun isValid(): Boolean =
        title.isNotBlank() &&
            categories.isNotEmpty() &&
            (time.isBlank() || (time.toIntOrNull() ?: 0) > 0) &&
            isTemperatureValid() &&
            ingredients.any { it.name.isNotBlank() } &&
            ingredients.all { (it.name.isNotBlank() || it.quantity.isBlank()) && isValidQuantity(it.quantity) } &&
            steps.any { it.text.isNotBlank() }

    fun save(onSaved: (Long) -> Unit) {
        showErrors = true
        if (!isValid() || saving) return
        saving = true
        val draft = RecipeDraft(
            title = title.trim(),
            categoryCode = Category.encode(categories),
            description = description.trim(),
            notes = notes.trim(),
            timeMinutes = time.toIntOrNull(),
            temperatureCelsius = temperature.toIntOrNull(),
            photoFile = photoFile,
            ingredients = ingredients.filter { it.name.isNotBlank() }.map {
                IngredientInput(
                    name = it.name.trim(),
                    quantity = if (it.unit == UnitType.TO_TASTE) null else parseQuantity(it.quantity),
                    unit = it.unit,
                )
            },
            steps = steps.map { it.text.trim() }.filter { it.isNotEmpty() },
        )
        viewModelScope.launch {
            val id = repository.saveRecipe(recipeId, draft)
            saved = true
            saving = false
            onSaved(id)
        }
    }

    override fun onCleared() {
        if (!saved) discardTemporaryPhoto()
    }
}
