package com.idealhome.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 全局分类（v4 多级版）：消费 / 时间 / 物品 / 其他
 *
 * - parentId = 0：顶级（一级分类）
 * - parentId > 0：二级分类（指向一级 id）
 *
 * 所有原数据升级时默认 parentId = 0
 */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** 图标 key（前端映射线性 SVG） */
    val icon: String,
    /** 十六进制色值如 "#6366F1" */
    val color: String,
    /** expense / time / asset / all */
    val typeScope: String,
    /** 0=一级；>0 表示父分类 id（二级） */
    val parentId: Long = 0,
    /** 排序：越小越靠前 */
    val sortOrder: Int = 0
)
