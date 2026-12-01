package com.pm.ridepay

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

// JUnit test rule that overirdes 'Dispatchers.Main' with a TestDispatcher
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
): TestWatcher() {


    // Runs automatically before each @Test function executes
    override fun starting(description: Description?) {
        Dispatchers.setMain(dispatcher)
    }

    // Runs automatically after each @Test function executes
    override fun finished(description: Description?) {
        Dispatchers.resetMain()
    }

}
