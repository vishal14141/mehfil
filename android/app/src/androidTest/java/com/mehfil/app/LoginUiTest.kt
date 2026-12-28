package com.mehfil.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class LoginUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun loginShowsGoogleOnly() {
        rule.onNodeWithText("Continue with Google").assertExists()
        rule.onNodeWithText("Welcome to MEHFIL").assertExists()
    }
}
