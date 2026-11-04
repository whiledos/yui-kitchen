package com.kitchen.app

import android.app.Application
import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.kitchen.app.data.BackupManager
import com.kitchen.app.data.KitchenDatabase
import com.kitchen.app.data.KitchenRepository
import com.kitchen.app.data.PhotoStorage
import com.kitchen.app.data.RecipePdfExporter
import com.kitchen.app.data.SettingsStore

class AppContainer(context: Context) {
    val database = KitchenDatabase.build(context)
    val photos = PhotoStorage(context)
    val settings = SettingsStore(context)
    val repository = KitchenRepository(database, photos)
    val backup = BackupManager(context, repository, photos)
    val pdf = RecipePdfExporter(context, photos)
}

class KitchenApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Єдина мова — українська: гарантує правильні правила множини незалежно від мови телефона.
        val localeManager = getSystemService(LocaleManager::class.java)
        if (localeManager.applicationLocales.isEmpty) {
            localeManager.applicationLocales = LocaleList.forLanguageTags("uk")
        }
    }
}

fun CreationExtras.container(): AppContainer = (this[APPLICATION_KEY] as KitchenApp).container
