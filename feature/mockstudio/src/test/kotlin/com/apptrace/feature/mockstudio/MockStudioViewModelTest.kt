package com.apptrace.feature.mockstudio

import com.apptrace.feature.mockstudio.contract.MockStudioEvent
import com.apptrace.feature.mockstudio.contract.MockStudioTab
import com.apptrace.feature.mockstudio.ui.MockStudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for state updates in [MockStudioViewModel].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MockStudioViewModelTest {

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
    fun selectTab_updatesTabInState() = runTest {
        val viewModel = MockStudioViewModel()
        assertEquals(MockStudioTab.PROJECTS, viewModel.state.value.selectedTab)

        viewModel.onEvent(MockStudioEvent.SelectTab(MockStudioTab.CREATE))
        assertEquals(MockStudioTab.CREATE, viewModel.state.value.selectedTab)
    }

    @Test
    fun updateSiteName_updatesInputValueInState() = runTest {
        val viewModel = MockStudioViewModel()

        viewModel.onEvent(MockStudioEvent.UpdateSiteName("My Test Site"))
        assertEquals("My Test Site", viewModel.state.value.siteNameInput)
    }
}
