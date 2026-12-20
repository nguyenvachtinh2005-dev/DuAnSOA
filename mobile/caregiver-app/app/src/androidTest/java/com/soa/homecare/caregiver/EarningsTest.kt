package com.soa.homecare.caregiver

import android.graphics.Bitmap
import java.io.File
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.soa.homecare.caregiver.feature.home.CaregiverEarnings
import com.soa.homecare.caregiver.feature.home.CaregiverMainScreen
import org.junit.Rule
import org.junit.Test

class EarningsTest {
    @get:Rule val compose = createComposeRule()

    private fun awaitText(text: String) {
        compose.waitUntil(10000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val directory = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
            ?.let { File(it) } ?: instrumentation.targetContext.cacheDir
        directory.mkdirs()
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(directory, "$name.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    @Test fun earningsDisplaysTodayAndWeekFromTestSource() {
        val fakeEarningsSource = { CaregiverEarnings(todayVnd = 350_000L, thisWeekVnd = 1_750_000L) }
        compose.setContent { CaregiverMainScreen(earnings = fakeEarningsSource()) }
        compose.onNodeWithText("Thu nhập").performClick()
        for ((period, amount) in listOf("Hôm nay" to "350.000 ₫", "Tuần này" to "1.750.000 ₫")) {
            compose.onNodeWithText(period).assertIsDisplayed()
            compose.onNode(hasText(amount) and hasAnySibling(hasText(period))).assertIsDisplayed()
        }
        compose.onNodeWithText("Tháng", substring = true, ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithText("Chưa có dữ liệu thu nhập từ hệ thống.").assertDoesNotExist()
        screenshot("thu-nhap-test")
    }

    @Test fun earningsShowsOnlyTodayAndThisWeekWithoutAmounts() {
        compose.setContent { CaregiverMainScreen() }
        compose.onNodeWithText("Thu nhập").performClick()
        awaitText("Hôm nay")
        awaitText("Tuần này")
        compose.onAllNodesWithText("Chưa có dữ liệu thu nhập từ hệ thống.").assertCountEquals(2)
        compose.onNodeWithText("Tháng", substring = true, ignoreCase = true).assertDoesNotExist()
        screenshot("thu-nhap")
    }

}
