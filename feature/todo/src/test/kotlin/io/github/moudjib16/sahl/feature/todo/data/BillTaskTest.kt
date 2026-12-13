package io.github.moudjib16.sahl.feature.todo.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BillTaskTest {
    @Test
    fun matchesBillAndPaymentTasksInEnglishFrenchAndArabic() {
        assertTrue(isBillTask("Pay the electricity bill"))
        assertTrue(isBillTask("Rent"))
        assertTrue(isBillTask("Internet invoice"))
        assertTrue(isBillTask("Payer la facture d'eau"))
        assertTrue(isBillTask("Loyer du mois"))
        assertTrue(isBillTask("دفع فاتورة الكهرباء"))
        assertTrue(isBillTask("تسديد الفاتورة"))
        assertTrue(isBillTask("سداد الإيجار"))
        assertTrue(isBillTask("الكراء"))
    }

    @Test
    fun ignoresUnrelatedTasksAndPartialWordMatches() {
        assertFalse(isBillTask("Buy bread"))
        assertFalse(isBillTask("Send the weekly report"))
        assertFalse(isBillTask("Water the plants"))
        assertFalse(isBillTask("Fix the display"))
        assertFalse(isBillTask("Audio playback check"))
        assertFalse(isBillTask("قراءة كتاب"))
    }
}
