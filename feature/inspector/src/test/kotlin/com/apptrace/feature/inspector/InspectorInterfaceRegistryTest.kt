package com.apptrace.feature.inspector

import androidx.compose.runtime.Composable
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTraceInterfaceSpec
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.plugin.InspectorHubRenderContext
import com.apptrace.feature.inspector.plugin.InspectorInterfacePlugin
import com.apptrace.feature.inspector.plugin.InspectorInterfaceRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying pluggable registration, resolution, isolation, and fallback
 * behavior of [InspectorInterfaceRegistry] using fake plugins with zero coupling to
 * any concrete interface module.
 */
class InspectorInterfaceRegistryTest {

    private class FakeInterfacePlugin(
        id: String,
        isDefault: Boolean = false,
        lightPalette: AppTracePalette = AppTracePalette.Light,
        darkPalette: AppTracePalette = AppTracePalette.Dark,
    ) : InspectorInterfacePlugin {
        override val spec: AppTraceInterfaceSpec = AppTraceInterfaceSpec(
            id = id,
            titleRes = R.string.apptrace_settings_interface_title,
            descriptionRes = R.string.apptrace_settings_interface_subtitle,
            lightPalette = lightPalette,
            darkPalette = darkPalette,
            isDefault = isDefault,
        )

        @Composable
        override fun RenderHub(context: InspectorHubRenderContext) {
            // No-op test plugin.
        }
    }

    @Test
    fun resolvesByIdCaseInsensitively() {
        val registry = InspectorInterfaceRegistry()
        val first = FakeInterfacePlugin(id = "alpha", isDefault = true)
        val second = FakeInterfacePlugin(id = "beta")
        registry.register(plugin = first)
        registry.register(plugin = second)

        assertSame(first, registry.resolve(id = "ALPHA"))
        assertSame(second, registry.resolve(id = "Beta"))
        assertEquals(listOf("alpha", "beta"), registry.specs.map { it.id })
    }

    @Test
    fun fallsBackToDefaultWhenRequestedInterfaceRemoved() {
        val registry = InspectorInterfaceRegistry()
        val defaultPlugin = FakeInterfacePlugin(id = "alpha", isDefault = true)
        val secondaryPlugin = FakeInterfacePlugin(id = "beta")
        registry.register(plugin = defaultPlugin)
        registry.register(plugin = secondaryPlugin)

        assertTrue(registry.unregister(id = "beta"))
        assertFalse(registry.unregister(id = "beta"))
        assertSame(defaultPlugin, registry.resolve(id = "beta"))
        assertEquals(listOf("alpha"), registry.specs.map { it.id })
    }

    @Test
    fun fallsBackToFirstRegisteredWhenDefaultRemoved() {
        val customDark = AppTracePalette.Dark.copy(primary = AppTracePalette.Light.success)
        val registry = InspectorInterfaceRegistry()
        val defaultPlugin = FakeInterfacePlugin(id = "alpha", isDefault = true)
        val secondaryPlugin = FakeInterfacePlugin(id = "beta", darkPalette = customDark)
        registry.register(plugin = defaultPlugin)
        registry.register(plugin = secondaryPlugin)

        assertTrue(registry.unregister(id = "alpha"))
        assertSame(secondaryPlugin, registry.resolve(id = "alpha"))
        assertEquals(customDark, registry.darkPaletteFor(id = "alpha"))
    }

    @Test
    fun supportsAddingThirdInterfaceWithoutModifyingExistingOnes() {
        val registry = InspectorInterfaceRegistry()
        val first = FakeInterfacePlugin(id = "alpha", isDefault = true)
        val second = FakeInterfacePlugin(id = "beta")
        val third = FakeInterfacePlugin(id = "gamma")
        registry.register(plugin = first)
        registry.register(plugin = second)
        registry.register(plugin = third)

        assertEquals(listOf("alpha", "beta", "gamma"), registry.specs.map { it.id })
        assertSame(third, registry.resolve(id = "gamma"))
    }

    @Test
    fun replacesDuplicateIdInPlaceAndPreservesOrder() {
        val registry = InspectorInterfaceRegistry()
        val original = FakeInterfacePlugin(id = "custom", isDefault = false)
        val other = FakeInterfacePlugin(id = "beta")
        val replacement = FakeInterfacePlugin(id = "CUSTOM", isDefault = true)
        registry.register(plugin = original)
        registry.register(plugin = other)
        registry.register(plugin = replacement)

        assertEquals(listOf("CUSTOM", "beta"), registry.specs.map { it.id })
        assertSame(replacement, registry.resolve(id = "custom"))
        assertSame(replacement, registry.resolve(id = "unknown"))
    }

    @Test
    fun emptyRegistryReturnsNullAndDefaultFallbackPalettes() {
        val registry = InspectorInterfaceRegistry()
        assertNull(registry.resolve(id = "missing"))
        assertTrue(registry.specs.isEmpty())
        assertEquals(AppTracePalette.Light, registry.lightPaletteFor(id = "missing"))
        assertEquals(AppTracePalette.Dark, registry.darkPaletteFor(id = "missing"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankPluginIdIsRejected() {
        val registry = InspectorInterfaceRegistry()
        registry.register(plugin = FakeInterfacePlugin(id = "   "))
    }
}
