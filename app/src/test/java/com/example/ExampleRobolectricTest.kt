package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DevPocketDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.SnippetEntity
import com.example.features.tools.ToolsHubScreen
import com.example.ui.components.AuthScreen
import com.example.ui.theme.DevPocketTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: DevPocketDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, DevPocketDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app_name matches DevPocket`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DevPocket", appName)
    }

    @Test
    fun `room database persists snippets and projects`() = runBlocking {
        val snippet = SnippetEntity(
            id = "snip_1",
            title = "Coroutine Retry",
            description = "Exponential backoff helper",
            code = "suspend fun retry() {}",
            language = "Kotlin"
        )
        val project = ProjectEntity(
            id = "proj_1",
            name = "API Gateway",
            description = "Fastify service",
            language = "TypeScript",
            category = "Backend"
        )
        db.snippetDao().upsert(snippet)
        db.projectDao().upsert(project)

        val snippets = db.snippetDao().getAllOnce()
        val projects = db.projectDao().getAllOnce()
        assertEquals(1, snippets.size)
        assertEquals("Coroutine Retry", snippets.first().title)
        assertEquals(1, projects.size)
        assertEquals("API Gateway", projects.first().name)
    }

    @Test
    fun `auth screen exposes Google Sign-In and offline continuation`() {
        var offlineClicked = false
        composeRule.setContent {
            DevPocketTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    onContinueOffline = { offlineClicked = true }
                )
            }
        }
        composeRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("continue_offline_button").assertIsDisplayed().performClick()
        assertTrue(offlineClicked)
    }

    @Test
    fun `tools hub displays categories and triggers tool navigation`() {
        var openedTool = ""
        composeRule.setContent {
            DevPocketTheme {
                ToolsHubScreen(onOpenTool = { openedTool = it })
            }
        }
        composeRule.onNodeWithText("JSON Formatter").assertIsDisplayed().performClick()
        assertEquals("json_formatter", openedTool)
    }
}
