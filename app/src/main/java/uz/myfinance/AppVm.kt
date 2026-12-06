package uz.myfinance

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class AppVm(app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).dao()
    private val prefs = app.getSharedPreferences("myfinance", Context.MODE_PRIVATE)

    /** Ma'lumotlar bazasi xatolari UI'ga shu oqim orqali yetkaziladi (ilova qulamaydi). */
    val errors = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private fun safe(block: suspend () -> Unit) {
        viewModelScope.launch {
            try { block() } catch (e: Exception) { errors.tryEmit("Ma'lumotlar bazasi xatoligi") }
        }
    }

    val txns: StateFlow<List<Txn>?> = dao.txns().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val cats: StateFlow<List<Category>> = dao.cats().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val reminders: StateFlow<List<Reminder>> = dao.reminders().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val theme = MutableStateFlow(prefs.getInt("theme", 0))
    val budget = MutableStateFlow(prefs.getLong("budget", 0L))

    init {
        safe {
            if (!prefs.getBoolean("seeded", false) && dao.allCats().isEmpty()) {
                val inc = listOf("Maosh", "Biznes", "Frilans", "Sovg'a", "Boshqa").map { Category(name = it, type = 0) }
                val exp = listOf("Oziq-ovqat", "Transport", "Kommunal", "Uy-joy", "Salomatlik", "Ta'lim", "Ko'ngilochar", "Kiyim", "Boshqa").map { Category(name = it, type = 1) }
                dao.insertCats(inc + exp)
                prefs.edit().putBoolean("seeded", true).apply()
            }
        }
    }

    fun addTxn(t: Txn) { safe { dao.insert(t) } }
    fun updateTxn(t: Txn) { safe { dao.update(t) } }
    fun deleteTxn(t: Txn) { safe { dao.delete(t) } }
    fun addCategory(name: String, type: Int, done: (Long) -> Unit) {
        val n = name.trim()
        if (n.isEmpty()) return
        val ex = cats.value.firstOrNull { it.type == type && it.name.equals(n, true) }
        if (ex != null) { done(ex.id); return }
        safe { done(dao.insertCat(Category(name = n, type = type))) }
    }
    /** false: nom bo'sh yoki shu turda allaqachon bor. */
    fun renameCategory(c: Category, name: String): Boolean {
        val n = name.trim()
        if (n.isEmpty() || cats.value.any { it.id != c.id && it.type == c.type && it.name.equals(n, true) }) return false
        safe { dao.updateCat(c.copy(name = n)) }
        return true
    }
    /** false: kategoriya operatsiyalarda ishlatilgan, o'chirib bo'lmaydi. */
    fun deleteCategory(c: Category): Boolean {
        if ((txns.value ?: emptyList()).any { it.categoryId == c.id }) return false
        safe { dao.deleteCat(c) }
        return true
    }
    fun setLimit(c: Category, v: Long) { safe { dao.updateCat(c.copy(limitAmount = v)) } }
    fun setBudget(v: Long) { budget.value = v; prefs.edit().putLong("budget", v).apply() }
    fun setTheme(m: Int) { theme.value = m; prefs.edit().putInt("theme", m).apply() }
    fun addReminder(r: Reminder) { safe { dao.insertRem(r) } }
    fun toggleReminder(r: Reminder) { safe { dao.updateRem(r.copy(done = !r.done)) } }
    fun deleteReminder(r: Reminder) { safe { dao.deleteRem(r) } }

    suspend fun exportJson(): String {
        val o = JSONObject()
        o.put("app", "MyFinance"); o.put("version", 1); o.put("budget", budget.value)
        val c = JSONArray(); dao.allCats().forEach { c.put(JSONObject().put("id", it.id).put("name", it.name).put("type", it.type).put("limit", it.limitAmount)) }
        val t = JSONArray(); dao.allTxns().forEach {
            t.put(JSONObject().put("id", it.id).put("type", it.type).put("amount", it.amount).put("categoryId", it.categoryId)
                .put("title", it.title).put("note", it.note).put("dateDay", it.dateDay).put("createdAt", it.createdAt).put("currency", it.currency))
        }
        val r = JSONArray(); dao.allRems().forEach {
            r.put(JSONObject().put("id", it.id).put("title", it.title).put("amount", it.amount).put("dueDay", it.dueDay).put("done", it.done))
        }
        o.put("categories", c); o.put("txns", t); o.put("reminders", r)
        return o.toString(2)
    }

    suspend fun importJson(s: String) {
        val o = JSONObject(s)
        val ca = o.getJSONArray("categories"); val ta = o.getJSONArray("txns"); val ra = o.optJSONArray("reminders") ?: JSONArray()
        val cs = (0 until ca.length()).map { i -> ca.getJSONObject(i).let { Category(it.getLong("id"), it.getString("name"), it.getInt("type"), it.optLong("limit", 0)) } }
        val ts = (0 until ta.length()).map { i ->
            ta.getJSONObject(i).let {
                Txn(it.getLong("id"), it.getInt("type"), it.getLong("amount"), it.getLong("categoryId"),
                    it.optString("title", ""), it.optString("note", ""), it.getLong("dateDay"), it.optLong("createdAt", 0), it.optString("currency", "UZS"))
            }
        }
        val rs = (0 until ra.length()).map { i -> ra.getJSONObject(i).let { Reminder(it.getLong("id"), it.getString("title"), it.getLong("amount"), it.getLong("dueDay"), it.optBoolean("done", false)) } }
        BackupRules.validate(o.optInt("version", 1), cs, ts, rs)?.let { throw IllegalArgumentException(it) }
        // Tiklashdan oldin joriy ma'lumotlarning zaxira nusxasi ilova xotirasida saqlanadi. Yozilmasa, tiklash to'xtaydi.
        val dir = getApplication<Application>().filesDir
        File(dir, "pre-restore-${System.currentTimeMillis()}.json").writeText(exportJson(), Charsets.UTF_8)
        dir.listFiles { f -> f.name.startsWith("pre-restore-") }?.sortedByDescending { it.name }?.drop(3)?.forEach { it.delete() }
        dao.restore(cs, ts, rs)
        setBudget(o.optLong("budget", 0))
        prefs.edit().putBoolean("seeded", true).apply()
    }

    suspend fun exportCsv(): String {
        val cm = dao.allCats().associateBy { it.id }
        val sb = StringBuilder("\uFEFFSana,Turi,Kategoriya,Nima uchun,Summa (UZS),Izoh\n")
        dao.allTxns().sortedBy { it.dateDay }.forEach {
            sb.append(it.dateDay.toDate()).append(',').append(if (it.type == 0) "Daromad" else "Xarajat").append(',')
                .append(csvCell(cm[it.categoryId]?.name ?: "")).append(',').append(csvCell(it.title)).append(',')
                .append(it.amount).append(',').append(csvCell(it.note)).append('\n')
        }
        return sb.toString()
    }
}
