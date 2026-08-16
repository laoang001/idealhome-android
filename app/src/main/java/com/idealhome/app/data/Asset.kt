package com.idealhome.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 物品（独立表，不复用 Event）
 *
 * 设计原则：
 * - 独立表便于复杂字段扩展，不污染 Event schema
 * - 关联字段（categoryId/locationId/channelId）允许 null
 * - 退役物品保留（inService=false + retiredDate），可重新启用
 * - 计价方式：NONE（不计价）/ DAILY（日均）/ CIRCULATE（循环）
 */
@Entity(tableName = "assets")
data class Asset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val price: Double,                          // 购买价格
    val purchaseDate: Long,                     // 购买日期 epoch millis
    val imageUri: String? = null,               // 物品图片本地 URI
    val categoryId: Long? = null,               // 物品分类
    val iconKey: String? = null,                // 图标 key
    val locationId: Long? = null,               // 存放位置
    val channelId: Long? = null,                // 购买渠道
    val pricingMode: String = "DAILY",          // NONE / DAILY / CIRCULATE
    val manualDailyPrice: Double? = null,       // 日均价格（仅 DAILY 手动输入）
    val expectedRetireDate: Long? = null,       // 预计退役日期
    val trackUsage: Boolean = false,            // 使用次数开关
    val usageCount: Int = 0,                    // 使用次数
    val inService: Boolean = true,              // 服役状态
    val hasWarranty: Boolean = false,           // 保修/保质期开关
    val warrantyEndDate: Long? = null,          // 保修截止日
    val note: String? = null,                   // 备注
    val favorite: Boolean = false,              // 收藏
    val retiredDate: Long? = null,              // 退役日期
    val childOfId: Long? = null,                // 子物品（父物品 id）
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/** 物品附加收支（成本明细） */
@Entity(tableName = "asset_costs")
data class AssetCost(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetId: Long,
    val type: String = "ADD",                   // ADD 附加支出 / SUB 附加收入（如卖出）
    val amount: Double,
    val description: String? = null,
    val date: Long = System.currentTimeMillis()
)

/** 物品分类（独立于记账 Category） */
@Entity(tableName = "asset_categories")
data class AssetCategory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: String = "#6366F1",
    val iconKey: String? = null,
    val sortOrder: Int = 0
)

/** 存放位置 */
@Entity(tableName = "locations")
data class Location(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

/** 购买渠道 */
@Entity(tableName = "channels")
data class Channel(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)
