package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.UnitCategory
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "studio_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val hapticsEnabled: Boolean = true,
    val defaultCategory: UnitCategory = UnitCategory.LENGTH,
    val importNoticeDismissed: Boolean = false
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DEFAULT_CATEGORY = stringPreferencesKey("default_category")
        val IMPORT_NOTICE_DISMISSED = booleanPreferencesKey("import_notice_dismissed")
    }

    val preferencesFlow: Flow<UserPreferences> = context.studioDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.DARK
        val category = prefs[Keys.DEFAULT_CATEGORY]?.let { name ->
            UnitCategory.entries.firstOrNull { it.name == name }
        } ?: UnitCategory.LENGTH
        UserPreferences(
            themeMode = theme,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            defaultCategory = category,
            importNoticeDismissed = prefs[Keys.IMPORT_NOTICE_DISMISSED] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.studioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDefaultCategory(category: UnitCategory) {
        context.studioDataStore.edit { it[Keys.DEFAULT_CATEGORY] = category.name }
    }

    suspend fun dismissImportNotice() {
        context.studioDataStore.edit { it[Keys.IMPORT_NOTICE_DISMISSED] = true }
    }
}
