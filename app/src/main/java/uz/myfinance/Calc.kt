package uz.myfinance

import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs

val UZ_MONTHS_SHORT = listOf("Yan", "Fev", "Mar", "Apr", "May", "Iyn", "Iyl", "Avg", "Sen", "Okt", "Noy", "Dek")
val UZ_MONTHS = listOf("Yanvar", "Fevral", "Mart", "Aprel", "May", "Iyun", "Iyul", "Avgust", "Sentabr", "Oktabr", "Noyabr", "Dekabr")

fun Long.uzs(): String = String.format(Locale.US, "%,d", this).replace(',', ' ')
fun Long.signed(): String = (if (this > 0) "+" else if (this < 0) "−" else "") + abs(this).uzs()
fun Long.toDate(): LocalDate = LocalDate.ofEpochDay(this)
fun Long.ym(): YearMonth = YearMonth.from(LocalDate.ofEpochDay(this))
fun LocalDate.uz(): String = "$dayOfMonth ${UZ_MONTHS[monthValue - 1].lowercase()} $year"
fun YearMonth.uz(): String = "${UZ_MONTHS[monthValue - 1]} $year"

data class Tot(val inc: Long, val exp: Long) { val net: Long get() = inc - exp }

fun List<Txn>.totals(): Tot = Tot(filter { it.type == 0 }.sumOf { it.amount }, filter { it.type == 1 }.sumOf { it.amount })

fun monthSeries(t: List<Txn>, n: Int): List<Triple<String, Long, Long>> {
    val now = YearMonth.now()
    val by = t.groupBy { it.dateDay.ym() }
    return (n - 1 downTo 0).map { i ->
        val ym = now.minusMonths(i.toLong())
        val s = (by[ym] ?: emptyList()).totals()
        Triple(UZ_MONTHS_SHORT[ym.monthValue - 1], s.inc, s.exp)
    }
}

/** Joriy oyda limitning 80% va undan ko'pini ishlatgan kategoriyalar: (kategoriya, sarflangan, foiz). */
fun limitAlerts(t: List<Txn>, cats: List<Category>): List<Triple<Category, Long, Int>> {
    val now = YearMonth.now()
    val cur = t.filter { it.type == 1 && it.dateDay.ym() == now }.groupBy { it.categoryId }.mapValues { e -> e.value.sumOf { it.amount } }
    return cats.filter { it.limitAmount > 0 }.mapNotNull { c ->
        val s = cur[c.id] ?: 0L
        if (s * 100 >= c.limitAmount * 80) Triple(c, s, (s * 100 / c.limitAmount).toInt()) else null
    }
}

/** CSV katagi: formula in'ektsiyasidan himoya (=, +, -, @ bilan boshlansa oldiga ' qo'yiladi). */
fun csvCell(s: String): String {
    val safe = if (s.isNotEmpty() && s[0] in "=+-@\t\r") "'$s" else s
    return "\"" + safe.replace("\"", "\"\"") + "\""
}
