package com.example.larpmusicplayer.data

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import com.example.larpmusicplayer.model.Sort
import com.example.larpmusicplayer.model.SortField
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

// Remembers the sort of each list, even after the app is closed
class SortStore(context: Context) {
    private val prefs = context.getSharedPreferences("sorts", Context.MODE_PRIVATE)

    // Observable property, saved on every change
    fun <F : SortField> state(key: String, fields: List<F>, default: Sort<F>) =
        object : ReadWriteProperty<Any?, Sort<F>> {
            private val state = mutableStateOf(load(key, fields, default))

            override fun getValue(thisRef: Any?, property: KProperty<*>) = state.value

            override fun setValue(thisRef: Any?, property: KProperty<*>, value: Sort<F>) {
                state.value = value
                prefs.edit().putString(key, "${value.field}:${value.reversed}").apply()
            }
        }

    private fun <F : SortField> load(key: String, fields: List<F>, default: Sort<F>): Sort<F> {
        val parts = prefs.getString(key, null)?.split(':') ?: return default
        val field = fields.find { it.toString() == parts[0] } ?: return default
        return Sort(field, parts.getOrNull(1) == "true")
    }
}