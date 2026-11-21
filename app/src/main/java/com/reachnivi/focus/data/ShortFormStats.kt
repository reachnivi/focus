package com.reachnivi.focus.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/** How many Shorts/Reels were skipped today. */
class ShortFormStats(context: Context) {
    private val prefs = context.getSharedPreferences("short_form", Context.MODE_PRIVATE)
    private val _today = MutableStateFlow(read())
    val today: StateFlow<Int> = _today.asStateFlow()

    fun increment() {
        val n = read() + 1
        prefs.edit().putString(K_DAY, LocalDate.now().toString()).putInt(K_COUNT, n).apply()
        _today.value = n
    }

    fun refresh() {
        _today.value = read()
    }

    private fun read(): Int = if (prefs.getString(K_DAY, null) == LocalDate.now().toString()) prefs.getInt(K_COUNT, 0) else 0

    private companion object {
        const val K_DAY = "day"
        const val K_COUNT = "count"
    }
}
