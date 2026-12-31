package com.apptrace.feature.webview

import com.apptrace.feature.webview.contract.WebViewMainTab
import com.apptrace.feature.webview.contract.WebViewToolSection
import com.apptrace.feature.webview.contract.WebViewToolkitEvent
import com.apptrace.feature.webview.ui.WebViewToolkitViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for state updates and event dispatch in [WebViewToolkitViewModel].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WebViewToolkitViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun selectMainTab_updatesTabInState() = runTest {
        val viewModel = WebViewToolkitViewModel()
        assertEquals(WebViewMainTab.DASHBOARD, viewModel.state.value.selectedMainTab)

        viewModel.onEvent(WebViewToolkitEvent.SelectMainTab(WebViewMainTab.TOOLS))
        assertEquals(WebViewMainTab.TOOLS, viewModel.state.value.selectedMainTab)
    }

    @Test
    fun selectToolSection_updatesSectionInState() = runTest {
        val viewModel = WebViewToolkitViewModel()
        viewModel.onEvent(WebViewToolkitEvent.SelectToolSection(WebViewToolSection.COMPATIBILITY))
        assertEquals(WebViewToolSection.COMPATIBILITY, viewModel.state.value.selectedToolSection)
    }

    @Test
    fun saveMockRule_savesRuleAndHidesEditor() = runTest {
        val viewModel = WebViewToolkitViewModel()
        viewModel.onEvent(WebViewToolkitEvent.ShowMockEditor)
        assertTrue(viewModel.state.value.showMockEditor)

        viewModel.onEvent(
            WebViewToolkitEvent.SaveMockRule(
                method = "GET",
                pathPattern = "/api/v2/test",
                statusCode = 200,
                delayMs = 100L,
                priority = 5,
                responseBody = "{\"status\":\"ok\"}",
                simulateOffline = false,
            ),
        )

        assertFalse(viewModel.state.value.showMockEditor)
        assertTrue(viewModel.state.value.mockRules.any { it.pathPattern == "/api/v2/test" })
    }

    @Test
    fun mockFromNetworkEvent_createsRuleAndNavigatesToMocksTab() = runTest {
        val viewModel = WebViewToolkitViewModel()

        viewModel.onEvent(
            WebViewToolkitEvent.MockFromNetworkEvent(
                url = "https://api.example.com/v1/user",
                method = "GET",
            ),
        )

        assertEquals(WebViewMainTab.TOOLS, viewModel.state.value.selectedMainTab)
        assertEquals(WebViewToolSection.MOCKS, viewModel.state.value.selectedToolSection)
        assertTrue(viewModel.state.value.mockRules.any { it.pathPattern == "/v1/user" })
    }
}
