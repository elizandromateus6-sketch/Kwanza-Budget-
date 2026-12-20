package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AccountDao
import com.example.data.local.dao.AttachmentDao
import com.example.data.local.dao.CategoryDao
import com.example.data.local.dao.FinancialGoalDao
import com.example.data.local.dao.SavingsPlanDao
import com.example.data.local.dao.TransactionDao
import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.AttachmentEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.FinancialGoalEntity
import com.example.data.local.entities.SavingsPlanEntity
import com.example.data.local.entities.TransactionEntity

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        SavingsPlanEntity::class,
        FinancialGoalEntity::class,
        AttachmentEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class KwanzaDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun savingsPlanDao(): SavingsPlanDao
    abstract fun financialGoalDao(): FinancialGoalDao
    abstract fun attachmentDao(): AttachmentDao

    companion object {
        private const val DB_NAME = "kwanza_budget.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `savings_plans` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `allocationPercent` REAL NOT NULL,
                        `allocatedCents` INTEGER NOT NULL,
                        `colorIndex` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `financial_goals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `targetCents` INTEGER NOT NULL,
                        `currentCents` INTEGER NOT NULL,
                        `deadlineMillis` INTEGER,
                        `colorIndex` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `attachments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `filePath` TEXT NOT NULL,
                        `transactionId` INTEGER,
                        `note` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`transactionId`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_attachments_transactionId` ON `attachments` (`transactionId`)",
                )
            }
        }

        @Volatile
        private var INSTANCE: KwanzaDatabase? = null

        fun getInstance(context: Context): KwanzaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KwanzaDatabase::class.java,
                    DB_NAME,
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
