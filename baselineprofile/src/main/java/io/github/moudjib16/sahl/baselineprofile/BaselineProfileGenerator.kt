package io.github.moudjib16.sahl.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(
            packageName = "io.github.moudjib16.sahl",
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()
            device.waitForIdle()

            // Exercise the Home dashboard and open visible feature screens.
            val featureLabels = listOf(
                "Todo",
                "Budget",
                "Counter",
                "Countdowns",
                "Notes",
                "Shopping",
                "Habits",
                "Debts",
                "Study timer",
                "Subscriptions",
            )

            for (label in featureLabels) {
                var target = device.findObject(By.text(label))
                if (target == null) {
                    device.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 0.6f)
                    device.waitForIdle()
                    target = device.findObject(By.text(label))
                }
                if (target != null) {
                    target.click()
                    device.waitForIdle()
                    device.pressBack()
                    device.wait(Until.hasObject(By.pkg(packageName)), 2_000)
                    device.waitForIdle()
                }
            }
        }
    }
}
