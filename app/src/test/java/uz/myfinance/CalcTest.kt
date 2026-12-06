package uz.myfinance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalcTest {
    private fun tx(id: Long, type: Int, amount: Long, cat: Long = 1, day: Long = LocalDate.now().toEpochDay()) =
        Txn(id = id, type = type, amount = amount, categoryId = cat, title = "", note = "", dateDay = day)

    @Test fun formatsThousandsWithSpaces() {
        assertEquals("0", 0L.uzs())
        assertEquals("999", 999L.uzs())
        assertEquals("1 000", 1000L.uzs())
        assertEquals("12 480 000", 12_480_000L.uzs())
        assertEquals("-1 500", (-1500L).uzs())
    }

    @Test fun signedFormat() {
        assertEquals("+5", 5L.signed())
        assertEquals("\u22121 500", (-1500L).signed())
        assertEquals("0", 0L.signed())
    }

    @Test fun totalsAndBalance() {
        val t = listOf(tx(1, 0, 5_000_000), tx(2, 1, 184_000), tx(3, 1, 42_000), tx(4, 0, 1_200_000))
        val s = t.totals()
        assertEquals(6_200_000L, s.inc)
        assertEquals(226_000L, s.exp)
        assertEquals(5_974_000L, s.net)
    }

    @Test fun noPrecisionLossOnLargeAmounts() {
        val big = 3_000_000_000_000_001L
        val t = listOf(tx(1, 0, big), tx(2, 0, big), tx(3, 0, big))
        assertEquals(9_000_000_000_000_003L, t.totals().inc)
    }

    @Test fun limitAlertThresholds() {
        val cat = Category(id = 1, name = "Oziq", type = 1, limitAmount = 1000)
        assertTrue(limitAlerts(listOf(tx(1, 1, 799)), listOf(cat)).isEmpty())
        val at80 = limitAlerts(listOf(tx(1, 1, 800)), listOf(cat))
        assertEquals(1, at80.size)
        assertEquals(80, at80[0].third)
        assertEquals(150, limitAlerts(listOf(tx(1, 1, 1500)), listOf(cat))[0].third)
    }

    @Test fun limitAlertIgnoresIncomeNoLimitAndOldMonths() {
        val cat = Category(id = 1, name = "Oziq", type = 1, limitAmount = 1000)
        val noLimit = cat.copy(limitAmount = 0)
        val lastMonth = YearMonth.now().minusMonths(1).atDay(1).toEpochDay()
        assertTrue(limitAlerts(listOf(tx(1, 0, 5000)), listOf(cat)).isEmpty())
        assertTrue(limitAlerts(listOf(tx(1, 1, 5000)), listOf(noLimit)).isEmpty())
        assertTrue(limitAlerts(listOf(tx(1, 1, 5000, day = lastMonth)), listOf(cat)).isEmpty())
    }

    @Test fun monthSeriesHasRequestedLengthAndCurrentMonthLast() {
        val s = monthSeries(listOf(tx(1, 0, 500), tx(2, 1, 200)), 6)
        assertEquals(6, s.size)
        assertEquals(500L, s.last().second)
        assertEquals(200L, s.last().third)
        assertEquals(12, monthSeries(emptyList(), 12).size)
    }

    @Test fun shortMonthLabelsAreUnique() {
        assertEquals(12, UZ_MONTHS_SHORT.toSet().size)
    }

    @Test fun csvCellEscapesAndBlocksFormulas() {
        assertEquals("\"normal\"", csvCell("normal"))
        assertEquals("\"\"", csvCell(""))
        assertEquals("\"a\"\"b\"", csvCell("a\"b"))
        assertEquals("\"'=1+1\"", csvCell("=1+1"))
        assertEquals("\"'+5\"", csvCell("+5"))
        assertEquals("\"'-5\"", csvCell("-5"))
        assertEquals("\"'@x\"", csvCell("@x"))
    }
}
