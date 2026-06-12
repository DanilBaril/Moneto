package dam.a51812.moneto.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dam.a51812.moneto.model.*

@Database(
    entities = [Expense::class, Subscription::class, Saving::class, Debt::class],
    version = 1,
    exportSchema = false
)
abstract class MonetoDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun savingDao(): SavingDao
    abstract fun debtDao(): DebtDao

    companion object {
        @Volatile private var instance: MonetoDatabase? = null

        fun get(context: Context): MonetoDatabase {
            return instance ?: synchronized(this) {
                Room.databaseBuilder(context.applicationContext, MonetoDatabase::class.java, "moneto.db")
                    // se o schema mudou apaga a db local em vez de crashar
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
