package com.er.forever.feature.bucket

import com.er.forever.core.model.BucketCategoryItem

enum class BucketCategory(val key: String, val label: String, val emoji: String) {
    ROMANCE("romance", "浪漫日常", "💕"),
    ADVENTURE("adventure", "旅行冒险", "🌍"),
    LIFE("life", "共同生活", "🏡"),
    RITUAL("ritual", "仪式感", "✨");

    fun toCategoryItem(): BucketCategoryItem = BucketCategoryItem(key = key, emoji = emoji, label = label)

    companion object {
        fun fromKey(key: String?): BucketCategory =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ROMANCE
    }
}

fun resolveBucketCategory(key: String, categories: List<BucketCategoryItem>): BucketCategoryItem {
    categories.firstOrNull { it.key.equals(key, ignoreCase = true) }?.let { return it }
    BucketCategory.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.let {
        return it.toCategoryItem()
    }
    return categories.firstOrNull() ?: BucketCategory.ROMANCE.toCategoryItem()
}

enum class BucketStatusFilter(val label: String) {
    ALL("全部"),
    PENDING("待实现"),
    DONE("已完成")
}

data class BucketTemplate(
    val title: String,
    val description: String,
    val category: BucketCategory,
    val icon: String
)

val CURATED_BUCKET_TEMPLATES: List<BucketTemplate> = listOf(
    // 💕 浪漫日常（7）
    BucketTemplate("一起看一场海边日出", "凌晨出发牵手等待太阳升起", BucketCategory.ROMANCE, "🌅"),
    BucketTemplate("在零下几度一起看雪堆雪人", "给彼此戴上围巾合拍雪景照", BucketCategory.ROMANCE, "❄️"),
    BucketTemplate("雨天共撑一把伞散步", "慢慢走完一条安静的小路", BucketCategory.ROMANCE, "☔"),
    BucketTemplate("一起去看一场午夜电影", "包场般的静谧时刻，散场吃夜宵", BucketCategory.ROMANCE, "🎬"),
    BucketTemplate("并肩坐在天台看一次晚霞", "吹着晚风聊今天的开心小事", BucketCategory.ROMANCE, "🌇"),
    BucketTemplate("在花海或樱花树下野餐", "铺上野餐垫晒太阳拍照", BucketCategory.ROMANCE, "🌸"),
    BucketTemplate("深夜一起吃一顿路边摊夜宵", "烟火气里最真实的小幸福", BucketCategory.ROMANCE, "🍢"),

    // 🌍 旅行冒险（7）
    BucketTemplate("一起去体验一次蹦极或跳伞", "鼓起勇气牵着彼此的手跃出舒适圈", BucketCategory.ADVENTURE, "🪂"),
    BucketTemplate("来一场说走就走的周末短途自驾", "听着歌单去一座没去过的小城", BucketCategory.ADVENTURE, "🚗"),
    BucketTemplate("一起坐一次海边/游乐园摩天轮", "在最高点许下共同心愿", BucketCategory.ADVENTURE, "🎡"),
    BucketTemplate("一起去山顶露营看满天繁星", "关掉手机等流星划过夜空", BucketCategory.ADVENTURE, "⛺"),
    BucketTemplate("一起完成一次长距离徒步登山", "互相打气走到山顶看云海", BucketCategory.ADVENTURE, "🏔️"),
    BucketTemplate("一起去看一次真正的大海", "光脚踩在细沙上等浪花拍打", BucketCategory.ADVENTURE, "🌊"),
    BucketTemplate("一起去一座陌生的城市跨城约会", "打卡当地美食并留下足迹", BucketCategory.ADVENTURE, "✈️"),

    // 🏡 共同生活（7）
    BucketTemplate("养只属于我们的第一只宠物", "给小猫或小狗取一个有意义的名字", BucketCategory.LIFE, "🐾"),
    BucketTemplate("一起布置温馨的理想小家", "挑选喜欢的床品、香薰和台灯", BucketCategory.LIFE, "🏡"),
    BucketTemplate("合作做一顿丰盛的烛光晚餐", "点上蜡烛干杯庆祝普通的一天", BucketCategory.LIFE, "🕯️"),
    BucketTemplate("周末早起去菜市场挑菜做早饭", "把生活过成最烟火可爱的样子", BucketCategory.LIFE, "🍳"),
    BucketTemplate("一起养活一盆小植物并见证开花", "共同照顾一个小生命的成长", BucketCategory.LIFE, "🪴"),
    BucketTemplate("一起去超市大采购填满冰箱", "推着购物车挑满彼此爱的零食", BucketCategory.LIFE, "🛒"),
    BucketTemplate("一起坚持完成一个运动打卡目标", "晨跑、游泳或羽毛球 21 天挑战", BucketCategory.LIFE, "🏃"),

    // ✨ 仪式感（7）
    BucketTemplate("一起去听一场喜欢的演唱会", "在万人大合唱里紧紧拥抱", BucketCategory.RITUAL, "🎤"),
    BucketTemplate("一起拍一套专属情侣写真", "把此刻最快乐的我们定格下来", BucketCategory.RITUAL, "📸"),
    BucketTemplate("零点钟声敲响时一起跨年倒数", "新年第一秒和对方说新年快乐", BucketCategory.RITUAL, "🎆"),
    BucketTemplate("一起拼完一幅 1000 片拼图并装裱", "每拼好一片就像拼凑我们的未来", BucketCategory.RITUAL, "🧩"),
    BucketTemplate("写一封给一年后彼此的信", "约定好明年同一天一起拆开", BucketCategory.RITUAL, "💌"),
    BucketTemplate("为彼此亲手做一份小礼物或蛋糕", "笨拙但满载心意的手作纪念", BucketCategory.RITUAL, "🎂"),
    BucketTemplate("在周年纪念日重走第一次约会路线", "站在老地方重温最初的心动", BucketCategory.RITUAL, "💕")
)
