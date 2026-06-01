package com.example

import android.content.Context
import com.example.data.repository.ChatRepository
import com.example.ui.viewmodel.ChatViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun testDatabaseAndViewModelInitialization() = runBlocking {
        val context = RuntimeEnvironment.getApplication() as Context

        // 1. Initialize ChatRepository
        val repository = ChatRepository(context)
        repository.initDatabase("Test User")
        
        val profile = repository.getProfile()
        assertNotNull(profile)
        assertEquals("Test User", profile?.displayName)

        // 2. Initialize ChatViewModel
        val application = context.applicationContext as android.app.Application
        val viewModel = ChatViewModel(application)
        assertNotNull(viewModel)
    }

    @Test
    fun testMainActivityLaunch() {
        // Build and setup MainActivity
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)
    }
}
