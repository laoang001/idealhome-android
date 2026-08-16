package com.idealhome.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Query("SELECT * FROM events WHERE startTime >= :from AND startTime < :to ORDER BY startTime")
    fun observeByRange(from: Long, to: Long): Flow<List<Event>>

    @Query("SELECT * FROM events ORDER BY startTime DESC LIMIT 200")
    fun observeRecent(): Flow<List<Event>>

    @Query("SELECT * FROM events WHERE type = 'NOTE' ORDER BY startTime DESC")
    fun observeNotes(): Flow<List<Event>>

    /** 按 (type, title, startTime) 判重：恢复导入时跳过已存在记录，防止重复恢复数据翻倍 */
    @Query("SELECT COUNT(*) FROM events WHERE type = :type AND title = :title AND ((:start IS NULL AND startTime IS NULL) OR startTime = :start)")
    suspend fun countDuplicate(type: String, title: String, start: Long?): Int

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getById(id: Long): Event?

    @Insert
    suspend fun insert(e: Event): Long

    @Update
    suspend fun update(e: Event)

    @Delete
    suspend fun delete(e: Event)

    @Query("UPDATE events SET status = :status, updatedAt = :now WHERE id = :id")
    suspend fun setStatus(id: Long, status: String, now: Long)
}

@Dao
interface CategoryDao {

    @Query("SELECT * FROM categories ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE typeScope = :scope OR typeScope = 'all' ORDER BY sortOrder, id")
    fun observeByScope(scope: String): Flow<List<Category>>

    /** 一级分类（parentId = 0）按 typeScope 过滤 */
    @Query("SELECT * FROM categories WHERE parentId = 0 AND (typeScope = :scope OR typeScope = 'all') ORDER BY sortOrder, id")
    fun observeTopByScope(scope: String): Flow<List<Category>>

    /** 二级分类（按 parentId 查子） */
    @Query("SELECT * FROM categories WHERE parentId = :parentId ORDER BY sortOrder, id")
    fun observeChildren(parentId: Long): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): Category?

    @Query("SELECT * FROM categories WHERE id = :id")
    fun observeById(id: Long): Flow<Category?>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert
    suspend fun insert(c: Category): Long

    @Update
    suspend fun update(c: Category)

    @Delete
    suspend fun delete(c: Category)

    @Query("UPDATE events SET categoryId = NULL WHERE categoryId = :cid")
    suspend fun clearCategoryRef(cid: Long)
}

@Dao
interface HabitDao {

    @Query("SELECT * FROM habits ORDER BY id")
    fun observeAll(): Flow<List<Habit>>

    @Insert
    suspend fun insert(h: Habit): Long

    @Delete
    suspend fun delete(h: Habit)

    @Query("SELECT * FROM habit_logs WHERE habitId = :hid AND date = :date")
    suspend fun findLog(hid: Long, date: String): HabitLog?

    @Insert
    suspend fun addLog(l: HabitLog)

    @Delete
    suspend fun removeLog(l: HabitLog)

    @Query("SELECT date FROM habit_logs WHERE habitId = :hid ORDER BY date")
    fun logDates(hid: Long): Flow<List<String>>
}

@Dao
interface CountdownDao {

    @Query("SELECT * FROM countdowns ORDER BY targetDate")
    fun observeAll(): Flow<List<Countdown>>

    @Insert
    suspend fun insert(c: Countdown): Long

    @Delete
    suspend fun delete(c: Countdown)
}

// ============== 记物模块 v3 ==============

@Dao
interface AssetDao {
    @Query("SELECT * FROM assets ORDER BY purchaseDate DESC")
    fun observeAll(): Flow<List<Asset>>

    @Query("SELECT * FROM assets WHERE id = :id")
    suspend fun getById(id: Long): Asset?

    @Query("SELECT * FROM assets WHERE id = :id")
    fun observeById(id: Long): Flow<Asset?>

    @Insert
    suspend fun insert(a: Asset): Long

    @Update
    suspend fun update(a: Asset)

    @Delete
    suspend fun delete(a: Asset)

    @Query("SELECT COUNT(*) FROM assets")
    suspend fun count(): Int
}

@Dao
interface AssetCostDao {
    @Query("SELECT * FROM asset_costs WHERE assetId = :aid ORDER BY date DESC")
    fun observeByAsset(aid: Long): Flow<List<AssetCost>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM asset_costs WHERE assetId = :aid AND type = 'ADD'")
    suspend fun sumAdd(aid: Long): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM asset_costs WHERE assetId = :aid AND type = 'SUB'")
    suspend fun sumSub(aid: Long): Double

    @Insert
    suspend fun insert(c: AssetCost): Long

    @Delete
    suspend fun delete(c: AssetCost)
}

@Dao
interface AssetCategoryDao {
    @Query("SELECT * FROM asset_categories ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<AssetCategory>>

    @Insert
    suspend fun insert(c: AssetCategory): Long

    @Update
    suspend fun update(c: AssetCategory)

    @Delete
    suspend fun delete(c: AssetCategory)

    /** 删除分类前先解绑引用它的资产，避免悬空 categoryId */
    @Query("UPDATE assets SET categoryId = NULL WHERE categoryId = :cid")
    suspend fun clearAssetRef(cid: Long)
}

@Dao
interface LocationDao {
    @Query("SELECT * FROM locations ORDER BY id")
    fun observeAll(): Flow<List<Location>>

    @Insert
    suspend fun insert(l: Location): Long

    @Delete
    suspend fun delete(l: Location)
}

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels ORDER BY id")
    fun observeAll(): Flow<List<Channel>>

    @Insert
    suspend fun insert(c: Channel): Long

    @Delete
    suspend fun delete(c: Channel)
}
