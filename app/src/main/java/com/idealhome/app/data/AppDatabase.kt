package com.idealhome.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Event::class, Category::class, Habit::class, HabitLog::class, Countdown::class,
        Asset::class, AssetCost::class, AssetCategory::class, Location::class, Channel::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
    abstract fun categoryDao(): CategoryDao
    abstract fun habitDao(): HabitDao
    abstract fun countdownDao(): CountdownDao
    abstract fun assetDao(): AssetDao
    abstract fun assetCostDao(): AssetCostDao
    abstract fun assetCategoryDao(): AssetCategoryDao
    abstract fun locationDao(): LocationDao
    abstract fun channelDao(): ChannelDao

    companion object {

        /** v1 → v2：新增 habits / habit_logs / countdowns 三张表 */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, `frequency` TEXT NOT NULL, `targetPerPeriod` INTEGER NOT NULL, " +
                        "`categoryId` INTEGER, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habit_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`habitId` INTEGER NOT NULL, `date` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `countdowns` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, `targetDate` INTEGER NOT NULL, `repeatYearly` INTEGER NOT NULL, " +
                        "`icon` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
            }
        }

        /** v2 → v3：新增 assets / asset_costs / asset_categories / locations / channels 五张表（记物模块大改） */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `assets` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, `price` REAL NOT NULL, `purchaseDate` INTEGER NOT NULL, " +
                        "`imageUri` TEXT, `categoryId` INTEGER, `iconKey` TEXT, " +
                        "`locationId` INTEGER, `channelId` INTEGER, " +
                        "`pricingMode` TEXT NOT NULL DEFAULT 'DAILY', `manualDailyPrice` REAL, " +
                        "`expectedRetireDate` INTEGER, `trackUsage` INTEGER NOT NULL DEFAULT 0, " +
                        "`usageCount` INTEGER NOT NULL DEFAULT 0, " +
                        "`inService` INTEGER NOT NULL DEFAULT 1, `hasWarranty` INTEGER NOT NULL DEFAULT 0, " +
                        "`warrantyEndDate` INTEGER, `note` TEXT, `favorite` INTEGER NOT NULL DEFAULT 0, " +
                        "`retiredDate` INTEGER, `childOfId` INTEGER, " +
                        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `asset_costs` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`assetId` INTEGER NOT NULL, `type` TEXT NOT NULL, `amount` REAL NOT NULL, " +
                        "`description` TEXT, `date` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `asset_categories` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `color` TEXT NOT NULL, `iconKey` TEXT, " +
                        "`sortOrder` INTEGER NOT NULL DEFAULT 0)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `locations` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `channels` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)"
                )
            }
        }

        /** v3 → v4：categories 加 parentId + sortOrder（多级分类支持） */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `parentId` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "idealhome.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    // 兜底：极端情况 schema 不匹配时清库重建，保证不闪退
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
