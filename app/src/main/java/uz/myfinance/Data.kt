package uz.myfinance

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** type: 0 = daromad, 1 = xarajat. Barcha summalar butun son (UZS), floating-point ishlatilmaydi. */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: Int,
    val limitAmount: Long = 0
)

@Entity(tableName = "txns", indices = [Index("dateDay")])
data class Txn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: Int,
    val amount: Long,
    val categoryId: Long,
    val title: String,
    val note: String,
    val dateDay: Long,
    val createdAt: Long = System.currentTimeMillis(),
    /** ISO 4217 kodi. Summa shu valyutaning eng kichik birligida (UZS uchun 1, USD/EUR/RUB uchun tiyin). */
    @ColumnInfo(defaultValue = "'UZS'") val currency: String = "UZS"
)

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Long,
    val dueDay: Long,
    val done: Boolean = false
)

@Dao
abstract class AppDao {
    @Query("SELECT * FROM txns ORDER BY dateDay DESC, id DESC") abstract fun txns(): Flow<List<Txn>>
    @Query("SELECT * FROM categories ORDER BY name") abstract fun cats(): Flow<List<Category>>
    @Query("SELECT * FROM reminders ORDER BY done, dueDay") abstract fun reminders(): Flow<List<Reminder>>

    @Insert abstract suspend fun insert(t: Txn): Long
    @Update abstract suspend fun update(t: Txn)
    @Delete abstract suspend fun delete(t: Txn)
    @Insert abstract suspend fun insertCat(c: Category): Long
    @Update abstract suspend fun updateCat(c: Category)
    @Insert abstract suspend fun insertCats(l: List<Category>)
    @Delete abstract suspend fun deleteCat(c: Category)
    @Insert abstract suspend fun insertRem(r: Reminder): Long
    @Update abstract suspend fun updateRem(r: Reminder)
    @Delete abstract suspend fun deleteRem(r: Reminder)

    @Query("SELECT * FROM txns") abstract suspend fun allTxns(): List<Txn>
    @Query("SELECT * FROM categories") abstract suspend fun allCats(): List<Category>
    @Query("SELECT * FROM reminders") abstract suspend fun allRems(): List<Reminder>
    @Query("DELETE FROM txns") abstract suspend fun clearTxns()
    @Query("DELETE FROM categories") abstract suspend fun clearCats()
    @Query("DELETE FROM reminders") abstract suspend fun clearRems()
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putTxns(l: List<Txn>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putCats(l: List<Category>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putRems(l: List<Reminder>)

    @Transaction
    open suspend fun restore(c: List<Category>, t: List<Txn>, r: List<Reminder>) {
        clearTxns(); clearCats(); clearRems()
        putCats(c); putTxns(t); putRems(r)
    }
}

@Database(entities = [Category::class, Txn::class, Reminder::class], version = 2, exportSchema = true)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        /** Kelajakdagi versiyalar uchun migratsiyalar shu yerga qo'shiladi. */
        /** v1 -> v2: mavjud ma'lumotlar o'chmaydi; eski operatsiyalar UZS deb hisoblanadi. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE txns ADD COLUMN currency TEXT NOT NULL DEFAULT 'UZS'")
            }
        }
        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

        @Volatile private var inst: AppDb? = null
        fun get(c: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "myfinance.db")
                .addMigrations(*MIGRATIONS)
                .build().also { inst = it }
        }
    }
}
