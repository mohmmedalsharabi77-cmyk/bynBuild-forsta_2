package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.ArabicStrings
import com.example.core.EnglishStrings
import com.example.core.LocalAppStrings
import com.example.data.model.Opportunity
import com.example.data.model.OpportunityCategory
import com.example.data.model.OpportunityType
import com.example.ui.components.OpportunityCard
import com.example.ui.theme.ForsatiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun `app name matches Forsati`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Forsati", appName)
    }

    @Test
    fun `opportunity card displays source, publication date, and toggles bookmark`() {
        val sample = Opportunity(
            id = "remotive_42",
            title = "Android Engineer",
            organization = "Acme Remote",
            category = OpportunityCategory.TECH,
            type = OpportunityType.REMOTE,
            city = "Worldwide",
            country = "Worldwide",
            remote = true,
            description = "Build Kotlin apps.",
            sourceName = "Remotive",
            sourceUrl = "https://remotive.com/remote-jobs/42",
            publishedDateText = "2026-12-10"
        )
        var bookmarkedClicked = false

        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
                ForsatiTheme(darkTheme = false, isArabic = false) {
                    OpportunityCard(
                        opportunity = sample,
                        isBookmarked = false,
                        onClick = {},
                        onToggleBookmark = { bookmarkedClicked = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Android Engineer").assertIsDisplayed()
        composeRule.onNodeWithText("Source: Remotive").assertIsDisplayed()
        composeRule.onNodeWithText("Published: 2026-12-10").assertIsDisplayed()
        composeRule.onNodeWithTag("bookmark_button_remotive_42").performClick()
        assertTrue(bookmarkedClicked)
    }

    @Test
    fun `arabic strings render properly in RTL mode`() {
        val sample = Opportunity(
            id = "portal_1",
            title = "منحة دراسية",
            organization = "DAAD",
            category = OpportunityCategory.EDUCATION,
            type = OpportunityType.SCHOLARSHIP,
            city = "Berlin",
            country = "ألمانيا",
            remote = false,
            description = "تفاصيل المنحة",
            sourceName = "DAAD Official",
            sourceUrl = "https://www2.daad.de/",
            publishedDateText = "قاعدة رسمية محدّثة"
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides ArabicStrings) {
                ForsatiTheme(darkTheme = true, isArabic = true) {
                    OpportunityCard(
                        opportunity = sample,
                        isBookmarked = true,
                        onClick = {},
                        onToggleBookmark = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("منحة دراسية").assertIsDisplayed()
        composeRule.onNodeWithText("المصدر: DAAD Official").assertIsDisplayed()
    }
}
