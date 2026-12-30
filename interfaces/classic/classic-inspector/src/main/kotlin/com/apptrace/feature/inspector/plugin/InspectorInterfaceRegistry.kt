package com.apptrace.feature.inspector.plugin

import com.apptrace.core.ui.theme.AppTraceInterfaceSpec
import com.apptrace.core.ui.theme.AppTracePalette

/**
 * Thread-safe, ordered registry of pluggable [InspectorInterfacePlugin] implementations.
 *
 * Mirrors [com.apptrace.feature.inspector.navigation.InspectorRouteRegistry] so interfaces
 * can be added or removed independently without cross-package coupling.
 */
class InspectorInterfaceRegistry {
    private val lock = Any()
    private val pluginsById = LinkedHashMap<String, InspectorInterfacePlugin>()

    /** All registered interface plugins in registration order. */
    val all: List<InspectorInterfacePlugin>
        get() = synchronized(lock) { pluginsById.values.toList() }

    /** Metadata specs for all registered interfaces (used by dynamic Settings switchers). */
    val specs: List<AppTraceInterfaceSpec>
        get() = synchronized(lock) { pluginsById.values.map { it.spec } }

    /** Registers or replaces a plugin keyed by its case-insensitive [AppTraceInterfaceSpec.id]. */
    fun register(plugin: InspectorInterfacePlugin) {
        val key = plugin.spec.id.trim().lowercase(java.util.Locale.US)
        require(value = key.isNotEmpty()) { "InspectorInterfacePlugin id must not be blank" }
        synchronized(lock) {
            pluginsById[key] = plugin
        }
    }

    /** Removes the plugin matching [id] (case-insensitive). Returns `true` if removed. */
    fun unregister(id: String): Boolean {
        val key = id.trim().lowercase(java.util.Locale.US)
        return synchronized(lock) {
            pluginsById.remove(key) != null
        }
    }

    /** Removes all registered plugins. */
    fun clear() {
        synchronized(lock) {
            pluginsById.clear()
        }
    }

    /**
     * Resolves a plugin by case-insensitive [id].
     * Falls back to the first plugin marked [AppTraceInterfaceSpec.isDefault],
     * then the first registered plugin, or `null` if the registry is empty.
     */
    fun resolve(id: String): InspectorInterfacePlugin? {
        val key = id.trim().lowercase(java.util.Locale.US)
        return synchronized(lock) {
            pluginsById[key]
                ?: pluginsById.values.firstOrNull { it.spec.isDefault }
                ?: pluginsById.values.firstOrNull()
        }
    }

    /** Returns the resolved light palette for [id], falling back to [AppTracePalette.Light]. */
    fun lightPaletteFor(id: String): AppTracePalette =
        resolve(id = id)?.spec?.lightPalette ?: AppTracePalette.Light

    /** Returns the resolved dark palette for [id], falling back to [AppTracePalette.Dark]. */
    fun darkPaletteFor(id: String): AppTracePalette =
        resolve(id = id)?.spec?.darkPalette ?: AppTracePalette.Dark
}
