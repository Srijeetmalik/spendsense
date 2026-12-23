package com.spendsense.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.spendsense.app.data.DemoData
import com.spendsense.app.ui.screens.HomeScreen
import com.spendsense.app.ui.screens.InsightsScreen
import com.spendsense.app.ui.screens.OnboardingScreen
import com.spendsense.app.ui.screens.SettingsScreen
import com.spendsense.app.ui.screens.TransactionsScreen
import com.spendsense.app.ui.theme.SpendSenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals

/**
 * Renders the real screens on the JVM with Robolectric's native graphics pipeline.
 * Doubles as a smoke test (each screen must compose without crashing) and writes PNGs
 * to app/build/reports/screenshots for visual review.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenRenderTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val demoTransactions = DemoData.generate().mapIndexed { index, tx -> tx.copy(id = index + 1L) }

    private fun demoState(hasSmsPermission: Boolean = true) = AppUiState(
        loaded = true,
        onboardingDone = true,
        transactions = demoTransactions,
        monthlyBudget = 40_000.0,
        autoTrack = true,
        lastScanAt = System.currentTimeMillis() - 22 * 60_000L,
        hasSmsPermission = hasSmsPermission
    )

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

    /**
     * Captures the activity window with the top-most dialog window (ModalBottomSheet) composited on
     * top. Material 3 bottom sheets live in their own dialog window, so the activity decor view
     * alone does not include them.
     */
    private fun captureSheet(name: String) {
        compose.waitForIdle()
        val base = compose.activity.window.decorView
        val dialog = ShadowDialog.getLatestDialog()
        val top = dialog?.takeIf { it.isShowing }?.window?.decorView
        val bitmap = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread {
            val canvas = Canvas(bitmap)
            base.draw(canvas)
            if (top != null && top.width > 0 && top.height > 0) {
                canvas.save()
                canvas.scale(base.width / top.width.toFloat(), base.height / top.height.toFloat())
                top.draw(canvas)
                canvas.restore()
            }
        }
        val dir = File("build/reports/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    /** Scrolls roughly 45% of the screen height, then captures. */
    private fun scrollAndCapture(name: String) {
        compose.onRoot().performTouchInput {
            swipe(
                start = Offset(centerX, height * 0.78f),
                end = Offset(centerX, height * 0.33f),
                durationMillis = 400
            )
        }
        capture(name)
    }

    @Test
    fun onboarding() {
        compose.setContent {
            SpendSenseTheme(darkTheme = false) {
                OnboardingScreen(onEnableSms = {}, onExploreDemo = {})
            }
        }
        compose.onNodeWithText("Every payment\ntells a story.").assertExists()
        capture("01-onboarding")
    }

    @Test
    fun homeWithDemoData() {
        compose.setContent {
            SpendSenseTheme(darkTheme = false) {
                HomeScreen(
                    state = demoState(),
                    onOpenTransactions = {},
                    onOpenInsights = {},
                    onOpenSettings = {},
                    onTransactionClick = {},
                    onSync = {},
                    onAddManual = {},
                    onLoadDemo = {}
                )
            }
        }
        compose.onNodeWithText("Where your money went").assertExists()
        capture("02-home-top")
        scrollAndCapture("03-home-2")
        scrollAndCapture("04-home-3")
    }

    @Test
    fun homeEmpty() {
        compose.setContent {
            SpendSenseTheme(darkTheme = false) {
                HomeScreen(
                    state = demoState().copy(transactions = emptyList(), hasSmsPermission = false),
                    onOpenTransactions = {},
                    onOpenInsights = {},
                    onOpenSettings = {},
                    onTransactionClick = {},
                    onSync = {},
                    onAddManual = {},
                    onLoadDemo = {}
                )
            }
        }
        compose.onNodeWithText("No transactions yet").assertExists()
        capture("05-home-empty")
    }

    @Test
    fun transactions() {
        compose.setContent {
            SpendSenseTheme(darkTheme = false) {
                TransactionsScreen(transactions = demoTransactions, onTransactionClick = {})
            }
        }
        compose.onNodeWithText("Transactions").assertExists()
        capture("06-transactions")
    }

    @Test
    fun insightsWithDemoData() {
        compose.setContent {
            SpendSenseTheme(darkTheme = false) {
                InsightsScreen(
                    transactions = demoTransactions,
                    monthlyBudget = 40_000.0,
                    onLoadDemo = {}
                )
            }
        }
        compose.onNodeWithText("Monthly trend").assertExists()
        capture("07-insights-1")
        scrollAndCapture("08-insights-2")
        scrollAndCapture("09-insights-3")
        scrollAndCapture("10-insights-4")
        scrollAndCapture("11-insights-5")
    }

    @Test
    fun settings() {
        compose.setContent {
            SpendSenseTheme(darkTheme = false) {
                SettingsScreen(
                    state = demoState(hasSmsPermission = false),
                    onPermissionResult = {},
                    onAutoTrackChange = {},
                    onSync = {},
                    onLoadDemo = {},
                    onRemoveDemo = {},
                    onDeleteAll = {},
                    onSetBudget = {},
                    onDarkThemeChange = {}
                )
            }
        }
        compose.onNodeWithText("Tracking").assertExists()
        capture("12-settings-1")
        scrollAndCapture("13-settings-2")
        scrollAndCapture("14-settings-3")
    }

    @Test
    fun darkModeToggle() {
        var override by mutableStateOf<Boolean?>(null)
        compose.setContent {
            SpendSenseTheme(darkTheme = override ?: false) {
                SettingsScreen(
                    state = demoState(hasSmsPermission = false).copy(darkThemeOverride = override),
                    onPermissionResult = {},
                    onAutoTrackChange = {},
                    onSync = {},
                    onLoadDemo = {},
                    onRemoveDemo = {},
                    onDeleteAll = {},
                    onSetBudget = {},
                    onDarkThemeChange = { override = it }
                )
            }
        }
        compose.onNodeWithText("Following your phone's setting", substring = true).assertExists()
        compose.onNodeWithText("Match system setting").assertDoesNotExist()

        compose.onNodeWithTag("dark-mode-switch").performClick()
        compose.waitForIdle()
        assertEquals(true, override)
        compose.onNodeWithText("On — a dimmer palette", substring = true).assertExists()
        compose.onNodeWithText("Match system setting").assertExists()
        capture("19-settings-dark")

        compose.onNodeWithText("Match system setting").performClick()
        compose.waitForIdle()
        assertEquals(null, override)
        compose.onNodeWithText("Match system setting").assertDoesNotExist()
    }

    @Test
    fun budgetSheet() {
        var savedBudget: Double? = null
        compose.setContent {
            SpendSenseTheme(darkTheme = false) {
                SettingsScreen(
                    state = demoState(hasSmsPermission = false),
                    onPermissionResult = {},
                    onAutoTrackChange = {},
                    onSync = {},
                    onLoadDemo = {},
                    onRemoveDemo = {},
                    onDeleteAll = {},
                    onSetBudget = { savedBudget = it },
                    onDarkThemeChange = {}
                )
            }
        }
        compose.onNodeWithText("Monthly budget").performClick()
        compose.onNodeWithText("Save budget").assertExists()
        compose.onNodeWithText("₹50k").performClick()
        captureSheet("18-budget-sheet")
        compose.onNodeWithText("Save budget").performClick()
        compose.waitForIdle()
        assertEquals(50_000.0, savedBudget)
        compose.onNodeWithText("Save budget").assertDoesNotExist()
    }

    @Test
    fun homeDark() {
        compose.setContent {
            SpendSenseTheme(darkTheme = true) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    HomeScreen(
                        state = demoState(),
                        onOpenTransactions = {},
                        onOpenInsights = {},
                        onOpenSettings = {},
                        onTransactionClick = {},
                        onSync = {},
                        onAddManual = {},
                        onLoadDemo = {}
                    )
                }
            }
        }
        compose.onNodeWithText("Where your money went").assertExists()
        capture("15-home-dark-1")
        scrollAndCapture("16-home-dark-2")
        scrollAndCapture("17-home-dark-3")
    }
}
