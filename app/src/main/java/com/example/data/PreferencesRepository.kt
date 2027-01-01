package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.UnitCategory
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "central_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.COBALT,
    val hapticsEnabled: Boolean = true,
    val defaultCategory: UnitCategory = UnitCategory.LENGTH,
    val uiScale: Float = 1.0f,
    val activeSpaceId: String = "",
    val favoriteTools: Set<String> = setOf("calc", "notes", "vault", "ai", "finance", "calendar"),
    val dashboardWidgets: Set<String> = setOf("summary", "calendar", "tasks", "finance", "favorites", "alerts")
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DEFAULT_CATEGORY = stringPreferencesKey("default_category")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val ACTIVE_SPACE_ID = stringPreferencesKey("active_space_id")
        val FAVORITE_TOOLS = stringPreferencesKey("favorite_tools_csv")
        val DASHBOARD_WIDGETS = stringPreferencesKey("dashboard_widgets_csv")
    }

    val preferencesFlow: Flow<UserPreferences> = context.studioDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.DARK
        val accent = prefs[Keys.ACCENT_PRESET]?.let { name ->
            AccentPreset.entries.firstOrNull { it.name == name }
        } ?: AccentPreset.COBALT
        val category = prefs[Keys.DEFAULT_CATEGORY]?.let { name ->
            UnitCategory.entries.firstOrNull { it.name == name }
        } ?: UnitCategory.LENGTH
        val favs = prefs[Keys.FAVORITE_TOOLS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: setOf("calc", "notes", "vault", "ai", "finance", "calendar")
        val widgets = prefs[Keys.DASHBOARD_WIDGETS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: setOf("summary", "calendar", "tasks", "finance", "favorites", "alerts")

        UserPreferences(
            themeMode = theme,
            accentPreset = accent,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            defaultCategory = category,
            uiScale = (prefs[Keys.UI_SCALE] ?: 1.0f).coerceIn(0.9f, 1.2f),
            activeSpaceId = prefs[Keys.ACTIVE_SPACE_ID] ?: "",
            favoriteTools = favs,
            dashboardWidgets = widgets
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.studioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.studioDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDefaultCategory(category: UnitCategory) {
        context.studioDataStore.edit { it[Keys.DEFAULT_CATEGORY] = category.name }
    }

    suspend fun setUiScale(scale: Float) {
        context.studioDataStore.edit { it[Keys.UI_SCALE] = scale.coerceIn(0.9f, 1.2f) }
    }

    suspend fun setActiveSpaceId(spaceId: String) {
        context.studioDataStore.edit { it[Keys.ACTIVE_SPACE_ID] = spaceId }
    }

    suspend fun toggleFavoriteTool(toolId: String) {
        context.studioDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_TOOLS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: mutableSetOf("calc", "notes", "vault", "ai", "finance", "calendar")
            if (!current.add(toolId)) current.remove(toolId)
            prefs[Keys.FAVORITE_TOOLS] = current.joinToString(",")
        }
    }

    suspend fun toggleDashboardWidget(widgetId: String) {
        context.studioDataStore.edit { prefs ->
            val current = prefs[Keys.DASHBOARD_WIDGETS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: mutableSetOf("summary", "calendar", "tasks", "finance", "favorites", "alerts")
            if (!current.add(widgetId)) current.remove(widgetId)
            prefs[Keys.DASHBOARD_WIDGETS] = current.joinToString(",")
        }
    }
}
