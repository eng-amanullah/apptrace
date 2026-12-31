package com.apptrace.feature.mockstudio

import com.apptrace.feature.mockstudio.engine.MockSiteBuilderEngine
import com.apptrace.feature.mockstudio.model.MockSiteComponentType
import com.apptrace.feature.mockstudio.model.MockSitePage
import com.apptrace.feature.mockstudio.model.MockSiteProject
import com.apptrace.feature.mockstudio.model.MockSiteSourceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests covering visual builder components and HTML generation in [MockSiteBuilderEngine].
 */
class MockSiteBuilderEngineTest {

    @Test
    fun renderPageHtml_generatesValidHtmlString() {
        val page = MockSitePage(
            id = "p1",
            routePath = "/index.html",
            title = "Home",
            components = listOf(
                MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.HEADER),
                MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.HERO_SECTION),
            ),
        )
        val project = MockSiteProject(
            id = "site1",
            name = "Test Site",
            sourceType = MockSiteSourceType.VISUAL_BUILDER,
            pages = listOf(page),
        )

        val html = MockSiteBuilderEngine.renderPageHtml(project, page)

        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("Test Site"))
        assertTrue(html.contains("Home"))
        assertTrue(html.contains(page.components[0].title))
    }

    @Test
    fun addComponent_appendsNewComponentToPage() {
        val page = MockSitePage(id = "p1", routePath = "/index.html", title = "Home", components = emptyList())
        val comp = MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.CARD)

        val updated = MockSiteBuilderEngine.addComponent(page, comp)

        assertEquals(1, updated.components.size)
        assertEquals(MockSiteComponentType.CARD, updated.components[0].type)
    }

    @Test
    fun removeComponent_deletesSpecifiedComponent() {
        val comp1 = MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.HEADER)
        val comp2 = MockSiteBuilderEngine.defaultComponent(MockSiteComponentType.ALERT)
        val page = MockSitePage(id = "p1", routePath = "/index.html", title = "Home", components = listOf(comp1, comp2))

        val updated = MockSiteBuilderEngine.removeComponent(page, comp1.id)

        assertEquals(1, updated.components.size)
        assertFalse(updated.components.any { it.id == comp1.id })
    }
}
