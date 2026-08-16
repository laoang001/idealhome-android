package com.idealhome.app.data

/** 预设数据（首次启动插入），配色对齐 v4 定稿 */
object DefaultData {

    // ============== 一级分类（支出）==============
    private val expenseTop = listOf(
        Category(name = "餐饮", icon = "food", color = "#FB923C", typeScope = "expense", parentId = 0, sortOrder = 0),
        Category(name = "水果", icon = "fruit", color = "#10B981", typeScope = "expense", parentId = 0, sortOrder = 1),
        Category(name = "零食", icon = "snack", color = "#E11D48", typeScope = "expense", parentId = 0, sortOrder = 2),
        Category(name = "交通", icon = "metro", color = "#0EA5E9", typeScope = "expense", parentId = 0, sortOrder = 3),
        Category(name = "汽车", icon = "car", color = "#059669", typeScope = "expense", parentId = 0, sortOrder = 4),
        Category(name = "购物", icon = "cart", color = "#4F46E5", typeScope = "expense", parentId = 0, sortOrder = 5),
        Category(name = "社交", icon = "social", color = "#EC4899", typeScope = "expense", parentId = 0, sortOrder = 6),
        Category(name = "恋爱", icon = "love", color = "#F472B6", typeScope = "expense", parentId = 0, sortOrder = 7),
        Category(name = "日常", icon = "home", color = "#84CC16", typeScope = "expense", parentId = 0, sortOrder = 8),
        Category(name = "学习", icon = "study", color = "#6366F1", typeScope = "expense", parentId = 0, sortOrder = 9),
        Category(name = "娱乐", icon = "game", color = "#A78BFA", typeScope = "expense", parentId = 0, sortOrder = 10),
        Category(name = "美妆", icon = "beauty", color = "#F472B6", typeScope = "expense", parentId = 0, sortOrder = 11),
        Category(name = "装修", icon = "house", color = "#0D9488", typeScope = "expense", parentId = 0, sortOrder = 12),
        Category(name = "养娃", icon = "baby", color = "#F59E0B", typeScope = "expense", parentId = 0, sortOrder = 13),
        Category(name = "工作", icon = "work", color = "#3B82F6", typeScope = "expense", parentId = 0, sortOrder = 14),
        Category(name = "其他", icon = "more", color = "#9CA3AF", typeScope = "expense", parentId = 0, sortOrder = 15)
    )

    /** 一级分类（精简版，给 DefaultData.CATEGORIES 用，兼容旧引用） */
    val CATEGORIES: List<Category> = listOf(
        // 支出（保留 5 个最常用作为顶级）
        Category(name = "餐饮", icon = "food", color = "#FB923C", typeScope = "expense", parentId = 0, sortOrder = 0),
        Category(name = "交通", icon = "car", color = "#059669", typeScope = "expense", parentId = 0, sortOrder = 1),
        Category(name = "购物", icon = "cart", color = "#4F46E5", typeScope = "expense", parentId = 0, sortOrder = 2),
        Category(name = "娱乐", icon = "game", color = "#7C3AED", typeScope = "expense", parentId = 0, sortOrder = 3),
        Category(name = "日常", icon = "home", color = "#F59E0B", typeScope = "expense", parentId = 0, sortOrder = 4),
        // 时间
        Category(name = "工作", icon = "work", color = "#6366F1", typeScope = "time", parentId = 0, sortOrder = 5),
        Category(name = "学习", icon = "study", color = "#0EA5E4", typeScope = "time", parentId = 0, sortOrder = 6),
        Category(name = "生活", icon = "home", color = "#F59E0B", typeScope = "time", parentId = 0, sortOrder = 7),
        Category(name = "休息", icon = "rest", color = "#A78BFA", typeScope = "time", parentId = 0, sortOrder = 8),
        // 物品
        Category(name = "电子", icon = "device", color = "#6366F1", typeScope = "asset", parentId = 0, sortOrder = 9),
        Category(name = "家居", icon = "home", color = "#F59E0B", typeScope = "asset", parentId = 0, sortOrder = 10),
        Category(name = "服饰", icon = "cloth", color = "#EC4899", typeScope = "asset", parentId = 0, sortOrder = 11)
    )

    /**
     * 完整默认分类：返回 (一级分类列表, parentName -> [二级分类列表])
     * 首次启动按顺序插入（先一级，再二级）
     */
    fun expenseTopWithChildren(): Pair<List<Category>, Map<Long, List<Category>>> {
        val tops = expenseTop
        val children = mutableMapOf<Long, List<Category>>()
        // 餐饮下子分类
        val food = tops.first { it.name == "餐饮" }.id
        children[food] = listOf(
            Category(name = "三餐", icon = "food", color = "#FB923C", typeScope = "expense", parentId = food, sortOrder = 0),
            Category(name = "早餐", icon = "sunrise", color = "#FB923C", typeScope = "expense", parentId = food, sortOrder = 1),
            Category(name = "午餐", icon = "rice", color = "#FB923C", typeScope = "expense", parentId = food, sortOrder = 2),
            Category(name = "晚餐", icon = "moon", color = "#FB923C", typeScope = "expense", parentId = food, sortOrder = 3),
            Category(name = "甜品", icon = "dessert", color = "#FB923C", typeScope = "expense", parentId = food, sortOrder = 4),
            Category(name = "蔬菜", icon = "veg", color = "#FB923C", typeScope = "expense", parentId = food, sortOrder = 5),
            Category(name = "零食", icon = "snack", color = "#FB923C", typeScope = "expense", parentId = food, sortOrder = 6)
        )
        return tops to children
    }

    /** 记物分类（独立表，仅首次启动插入） */
    val ASSET_CATEGORIES = listOf(
        AssetCategory(name = "数码", color = "#3B82F6", iconKey = "phone", sortOrder = 0),
        AssetCategory(name = "家电", color = "#F59E0B", iconKey = "bulb", sortOrder = 1),
        AssetCategory(name = "服饰", color = "#EC4899", iconKey = "shirt", sortOrder = 2),
        AssetCategory(name = "家居", color = "#10B981", iconKey = "home", sortOrder = 3),
        AssetCategory(name = "书籍", color = "#8B5CF6", iconKey = "book", sortOrder = 4),
        AssetCategory(name = "杂物", color = "#6B7280", iconKey = "box", sortOrder = 5)
    )

    /** 存放位置 */
    val LOCATIONS = listOf("家", "公司", "车里", "父母家", "储物间")

    /** 购买渠道 */
    val CHANNELS = listOf("京东", "淘宝", "拼多多", "线下", "二手", "其他")

    /**
     * 场景（首页场景选择）
     */
    val SCENES = listOf(
        "默认", "兴隆嘉园", "父母家", "公司", "旅行", "其他"
    )
}