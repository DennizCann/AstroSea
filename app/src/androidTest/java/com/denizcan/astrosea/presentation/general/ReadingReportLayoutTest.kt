package com.denizcan.astrosea.presentation.general

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.denizcan.astrosea.R
import com.denizcan.astrosea.presentation.components.AstroTopBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ReadingReportLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun flagDoesNotMoveExistingHeaderOrContent() {
        val showFlag = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                Column(Modifier.width(320.dp)) {
                    AstroTopBar(
                        title = "Daily Reading",
                        onBackClick = {},
                        actions = { if (showFlag.value) ReadingReportFlag {} }
                    )
                    Box(Modifier.height(160.dp).testTag("cards"))
                    Text("Reading text")
                }
            }
        }

        val title = compose.onNodeWithText("Daily Reading")
        val cards = compose.onNodeWithTag("cards")
        val reading = compose.onNodeWithText("Reading text")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val back = compose.onNodeWithContentDescription(context.getString(R.string.cd_back))
        val unchanged = listOf(title, back, cards, reading)
        val before = unchanged.map { it.getUnclippedBoundsInRoot() }

        compose.runOnIdle { showFlag.value = true }
        assertEquals(before, unchanged.map { it.getUnclippedBoundsInRoot() })
        val flag = compose.onNodeWithContentDescription(context.getString(R.string.reading_report))
        assertTrue(flag.getUnclippedBoundsInRoot().left >= title.getUnclippedBoundsInRoot().right)
    }

    @Test
    fun aLongTitleKeepsItsSpace() {
        var fits = true
        compose.setContent {
            MaterialTheme {
                val density = LocalDensity.current.density
                CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 1.3f)) {
                    fits = readingReportFitsInTopBar("An especially long reading title for a narrow screen", 320.dp)
                }
            }
        }
        compose.runOnIdle { assertFalse(fits) }
    }

    @Test
    fun reportRequiresAReasonAndShowsConfirmation() {
        val reported = mutableStateOf(false)
        var sentReason: ReadingReportReason? = null
        compose.setContent {
            MaterialTheme {
                ReadingReportDialog(
                    reported = reported.value,
                    onReport = { reason, detail -> sentReason = reason; assertEquals(null, detail) },
                    onReported = { reported.value = true },
                    onDismiss = {}
                )
            }
        }

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val send = compose.onNodeWithText(context.getString(R.string.reading_report_send))
        send.assertIsNotEnabled()
        compose.onNodeWithText(context.getString(R.string.reading_report_harmful)).performClick()
        send.assertIsEnabled().performClick()
        compose.onNodeWithText(context.getString(R.string.reading_report_sent)).assertExists()
        compose.runOnIdle { assertEquals(ReadingReportReason.HARMFUL, sentReason) }
    }

    @Test
    fun otherRequiresAnExplanationAndSendsItWithTheReport() {
        val reported = mutableStateOf(false)
        var sent: Pair<ReadingReportReason, String?>? = null
        compose.setContent {
            MaterialTheme {
                ReadingReportDialog(
                    reported = reported.value,
                    onReport = { reason, detail -> sent = reason to detail },
                    onReported = { reported.value = true },
                    onDismiss = {}
                )
            }
        }

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val explanation = compose.onNode(hasSetTextAction())
        explanation.assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.reading_report_other)).performClick()
        explanation.assertExists()
        val send = compose.onNodeWithText(context.getString(R.string.reading_report_send))
        send.assertIsNotEnabled()
        explanation.performTextInput("  Example explanation  ")
        send.assertIsEnabled().performClick()
        compose.onNodeWithText(context.getString(R.string.reading_report_sent)).assertExists()
        compose.runOnIdle { assertEquals(ReadingReportReason.OTHER to "Example explanation", sent) }
    }
}
