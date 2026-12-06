package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dual_view_prefs")

class SplitPreferencesRepository(private val context: Context) {

  val splitRatioFlow: Flow<Float> =
    context.dataStore.data.map { preferences ->
      val saved = preferences[SPLIT_RATIO_KEY] ?: DEFAULT_SPLIT_RATIO
      clampSplitRatio(saved)
    }

  suspend fun saveSplitRatio(ratio: Float) {
    val clamped = clampSplitRatio(ratio)
    context.dataStore.edit { preferences -> preferences[SPLIT_RATIO_KEY] = clamped }
  }

  companion object {
    const val DEFAULT_SPLIT_RATIO = 0.5f
    const val MIN_SPLIT_RATIO = 0.10f
    const val MAX_SPLIT_RATIO = 0.90f

    private val SPLIT_RATIO_KEY = floatPreferencesKey("split_ratio")

    fun clampSplitRatio(ratio: Float): Float = ratio.coerceIn(MIN_SPLIT_RATIO, MAX_SPLIT_RATIO)
  }
}
