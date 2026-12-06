package uz.myfinance

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDate

const val MAX_IMPORT_BYTES = 20 * 1024 * 1024

/** Faylni cheklangan hajmda o'qiydi; katta fayl rad etiladi. */
fun InputStream.readLimited(max: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(8192)
    var total = 0
    while (true) {
        val n = read(buf)
        if (n < 0) break
        total += n
        if (total > max) throw IllegalArgumentException("Fayl juda katta")
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

/** Zaxira faylini bazaga tegmasdan oldin tekshiradigan qoidalar. Xato bo'lsa matn qaytaradi, to'g'ri bo'lsa null. */
object BackupRules {
    const val SUPPORTED_VERSION = 1
    val SUPPORTED_CURRENCIES = setOf("UZS", "USD", "EUR", "RUB")
    const val MAX_AMOUNT = 999_999_999_999_999L
    private const val MIN_DAY = -25567L
    private val MAX_DAY = LocalDate.of(2200, 1, 1).toEpochDay()

    fun validate(version: Int, cats: List<Category>, txns: List<Txn>, rems: List<Reminder>): String? {
        if (version < 1 || version > SUPPORTED_VERSION) return "Zaxira versiyasi qo'llab-quvvatlanmaydi: $version"
        val catById = cats.associateBy { it.id }
        if (catById.size != cats.size) return "Kategoriya identifikatorlari takrorlangan"
        for (c in cats) {
            if (c.name.isBlank()) return "Nomsiz kategoriya topildi"
            if (c.type !in 0..1) return "Kategoriya turi noto'g'ri"
            if (c.limitAmount < 0 || c.limitAmount > MAX_AMOUNT) return "Kategoriya limiti noto'g'ri"
        }
        if (txns.map { it.id }.toSet().size != txns.size) return "Operatsiya identifikatorlari takrorlangan"
        for (t in txns) {
            if (t.type !in 0..1) return "Operatsiya turi noto'g'ri"
            if (t.amount <= 0 || t.amount > MAX_AMOUNT) return "Operatsiya summasi noto'g'ri"
            if (t.currency !in SUPPORTED_CURRENCIES) return "Operatsiya valyutasi noto'g'ri"
            val cat = catById[t.categoryId] ?: return "Operatsiya mavjud bo'lmagan kategoriyaga bog'langan"
            if (cat.type != t.type) return "Operatsiya turi kategoriya turiga mos emas"
            if (t.dateDay < MIN_DAY || t.dateDay > MAX_DAY) return "Operatsiya sanasi noto'g'ri"
        }
        if (rems.map { it.id }.toSet().size != rems.size) return "Eslatma identifikatorlari takrorlangan"
        for (r in rems) {
            if (r.title.isBlank()) return "Nomsiz eslatma topildi"
            if (r.amount < 0 || r.amount > MAX_AMOUNT) return "Eslatma summasi noto'g'ri"
        }
        return null
    }
}
