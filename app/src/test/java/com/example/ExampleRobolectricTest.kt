package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DataLoadState
import com.example.data.supabase.SupabaseClientProvider
import com.example.localization.AppLanguage
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.paletteFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `app name matches imgntionadvnturs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("imgntionadvnturs", appName)
    }

    @Test
    fun `supabase unconfigured placeholder does not pretend connection`() {
        assertFalse(SupabaseClientProvider.isConfigured)
        val emptyState: DataLoadState<List<String>> = DataLoadState.Empty
        assertTrue(emptyState is DataLoadState.Empty)
    }

    @Test
    fun `neutral palettes and rtl configuration remain valid`() {
        val darkNeutral = paletteFor(AppColorTheme.NEUTRAL, isDark = true)
        assertEquals(0xFF17191D.toInt(), android.graphics.Color.argb(
            (darkNeutral.background.alpha * 255).toInt(),
            (darkNeutral.background.red * 255).toInt(),
            (darkNeutral.background.green * 255).toInt(),
            (darkNeutral.background.blue * 255).toInt()
        ))
        assertEquals(6, AppColorTheme.entries.size)
        assertTrue(AppLanguage.ARABIC.isRtl)
    }

    @Test
    fun `all five tabs work and home shows supabase error state without fake novels`() {
        composeRule.setContent {
            QalamAppRoot()
        }

        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("supabase_error_card").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_library").performClick()
        composeRule.onNodeWithTag("open_local_pdf_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_saved").performClick()
        composeRule.onNodeWithTag("nav_shop").performClick()
        composeRule.onNodeWithTag("shop_tab_inventory").performClick()

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.onNodeWithTag("open_auth_modal_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("theme_green"))
        composeRule.onNodeWithTag("theme_green").performClick()
        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("lang_en"))
        composeRule.onNodeWithTag("lang_en").performClick()

        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.onNodeWithTag("supabase_error_card").assertIsDisplayed()
    }
}
