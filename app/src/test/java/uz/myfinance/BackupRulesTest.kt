package uz.myfinance

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BackupRulesTest {
    private val cats = listOf(Category(1, "Maosh", 0), Category(2, "Oziq", 1))
    private fun tx(id: Long, type: Int, amount: Long, cat: Long, day: Long = 20000) =
        Txn(id = id, type = type, amount = amount, categoryId = cat, title = "", note = "", dateDay = day)
    private val ok = listOf(tx(1, 0, 1000, 1), tx(2, 1, 500, 2))

    @Test fun validBackupPasses() {
        assertNull(BackupRules.validate(1, cats, ok, emptyList()))
    }

    @Test fun emptyBackupPasses() {
        assertNull(BackupRules.validate(1, emptyList(), emptyList(), emptyList()))
    }

    @Test fun rejectsUnsupportedVersion() {
        assertNotNull(BackupRules.validate(2, cats, ok, emptyList()))
        assertNotNull(BackupRules.validate(0, cats, ok, emptyList()))
    }

    @Test fun rejectsMissingCategory() {
        assertNotNull(BackupRules.validate(1, cats, listOf(tx(1, 1, 500, 99)), emptyList()))
    }

    @Test fun rejectsTypeMismatch() {
        assertNotNull(BackupRules.validate(1, cats, listOf(tx(1, 1, 500, 1)), emptyList()))
    }

    @Test fun rejectsBadAmounts() {
        assertNotNull(BackupRules.validate(1, cats, listOf(tx(1, 0, 0, 1)), emptyList()))
        assertNotNull(BackupRules.validate(1, cats, listOf(tx(1, 0, -5, 1)), emptyList()))
        assertNotNull(BackupRules.validate(1, cats, listOf(tx(1, 0, BackupRules.MAX_AMOUNT + 1, 1)), emptyList()))
    }

    @Test fun rejectsDuplicateIdsAndBadDates() {
        assertNotNull(BackupRules.validate(1, cats, listOf(tx(1, 0, 10, 1), tx(1, 0, 20, 1)), emptyList()))
        assertNotNull(BackupRules.validate(1, listOf(Category(1, "A", 0), Category(1, "B", 0)), emptyList(), emptyList()))
        assertNotNull(BackupRules.validate(1, cats, listOf(tx(1, 0, 10, 1, day = 9_999_999)), emptyList()))
    }

    @Test fun rejectsBlankCategoryAndReminderTitles() {
        assertNotNull(BackupRules.validate(1, listOf(Category(1, "  ", 0)), emptyList(), emptyList()))
        assertNotNull(BackupRules.validate(1, cats, ok, listOf(Reminder(1, " ", 0, 20000))))
    }
}
