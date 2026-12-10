package com.myra.app

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device-safe smoke: it never creates an account, grants a permission, sends a
 * message, or invokes an external Android action. It only proves the activity
 * launches to a usable MYRA UI in either authenticated or welcome state.
 */
@RunWith(AndroidJUnit4::class)
class MyraUiSmokeTest {
    @Test
    fun launchShowsAnAvailableMyraEntryPoint() {
        ActivityScenario.launch(MainActivity::class.java).use {
            // A persisted session enters Home; a missing/invalid session enters Welcome.
            // Both are valid secure launch states.
            runCatching { onView(withContentDescription("GET STARTED")).check(matches(isDisplayed())) }
                .getOrElse { onView(withContentDescription("Tools")).check(matches(isDisplayed())) }
        }
    }
}
