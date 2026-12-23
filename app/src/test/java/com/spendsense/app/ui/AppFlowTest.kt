package com.spendsense.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.core.app.ApplicationProvider
import com.spendsense.app.SpendSenseApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * End-to-end UI flow through SpendSenseRoot with the real ViewModel, SQLite database and
 * navigation: onboarding -> demo data -> add transaction -> tabs -> budget -> remove demo -> delete all.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class AppFlowTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val dir = File("build/reports/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    private fun waitForText(text: String, substring: Boolean = false, timeoutMillis: Long = 15_000) {
        compose.waitUntil(timeoutMillis = timeoutMillis) {
            compose.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun hasText(text: String, substring: Boolean = false): Boolean =
        compose.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()

    /** Drags the current screen's scrollable content up, like a finger swipe. */
    private fun swipeUp() {
        compose.onRoot().performTouchInput {
            swipe(
                start = Offset(centerX, height * 0.72f),
                end = Offset(centerX, height * 0.30f),
                durationMillis = 350
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun fullUserJourney() {
        val app = ApplicationProvider.getApplicationContext<SpendSenseApplication>()
        compose.setContent {
            SpendSenseRoot(app)
        }

        // 1. Onboarding -> sample data
        waitForText("Skip")
        compose.onNodeWithText("Skip").performClick()
        compose.waitForIdle()
        waitForText("Explore with sample data")
        compose.onNodeWithText("Explore with sample data").performClick()

        // 2. Home with sample data
        waitForText("Spending trend")
        waitForText("You're exploring with sample data")
        capture("20-app-home")

        // 3. Transactions tab
        compose.onNodeWithTag("tab-transactions").performClick()
        waitForText("177 transactions tracked on this device")
        compose.onNodeWithContentDescription("Add transaction").assertExists()
        capture("21-app-transactions")

        // 4. Add a manual transaction from the FAB
        compose.onNodeWithContentDescription("Add transaction").performClick()
        waitForText("Add expense")
        compose.onNode(hasSetTextAction().and(androidx.compose.ui.test.hasText("Amount"))).performTextInput("250")
        compose.onNode(hasSetTextAction().and(androidx.compose.ui.test.hasText("Merchant"))).performTextInput("Chai Point")
        compose.onNodeWithText("Add expense").performClick()

        waitForText("178 transactions tracked on this device")
        waitForText("Chai Point")
        capture("22-app-transactions-added")

        // 5. Insights tab
        compose.onNodeWithTag("tab-insights").performClick()
        waitForText("Monthly trend")
        waitForText("Highlights for", substring = true)
        capture("23-app-insights")

        // 6. Settings tab -> change budget
        compose.onNodeWithTag("tab-settings").performClick()
        waitForText("Tracking")
        compose.onNodeWithText("Monthly budget").performClick()
        waitForText("Save budget")
        compose.onNodeWithText("₹50k").performClick()
        compose.onNodeWithText("Save budget").performClick()
        waitForText("₹50,000 per month", substring = true)
        capture("24-app-settings")

        // 6b. Dark mode toggle (overrides system, persists, and can be reset to follow system)
        compose.onNodeWithTag("dark-mode-switch").performClick()
        waitForText("Match system setting")
        assertEquals(true, app.settings.darkThemeOverride)
        capture("24c-app-settings-dark")
        compose.onNodeWithText("Match system setting").performClick()
        compose.waitUntil(timeoutMillis = 5_000) { app.settings.darkThemeOverride == null }
        compose.waitForIdle()
        assertTrue("System-theme reset link should disappear", !hasText("Match system setting"))

        // 7. Remove sample data -> only the manual transaction remains
        // A swipe-up clears the floating bottom nav and any lingering snackbar first.
        swipeUp()
        compose.onNodeWithText("Remove sample data").performClick()
        waitForText("Add sample data")
        waitForText("Removes 1 transaction from this device", substring = true)

        compose.onNodeWithTag("tab-home").performClick()
        waitForText("Spent in", substring = true)
        waitForText("Chai Point")
        assertTrue("New budget should be shown on Home", hasText("of ₹50,000", substring = true))
        assertTrue("Demo banner should be gone", !hasText("You're exploring with sample data"))
        capture("25-app-home-manual-only")

        // 8. Delete all transactions
        compose.onNodeWithTag("tab-settings").performClick()
        waitForText("Delete all data")
        // Bring the button well clear of the floating bottom nav before tapping it.
        swipeUp()
        compose.onNodeWithText("Delete all data").performClick()
        waitForText("Delete all transactions?")
        compose.onNodeWithText("Delete all").performClick()
        waitForText("Removes 0 transactions from this device", substring = true)
        capture("24b-app-settings-after-delete")

        compose.onNodeWithTag("tab-home").performClick()
        waitForText("No transactions yet")
        capture("26-app-home-after-delete")
    }
}
