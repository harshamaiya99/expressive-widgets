package com.example.expressivewidgets

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchResultNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun selectingSearchResultOpensWidgetDetails() {
        composeRule.onNodeWithContentDescription("Search widgets").performClick()
        composeRule.onNodeWithText("Search widgets").performTextInput("Analog Clock")
        composeRule.onNodeWithText("Analog Clock").performClick()

        composeRule.onNodeWithText("Widget theme").assertIsDisplayed()
    }
}
