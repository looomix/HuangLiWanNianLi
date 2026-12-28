package com.loomix.suixu.core

import java.time.LocalDate

data class ZhiJiItem(
    val key: String,
    val label: String,
    val keywords: List<String>
)

data class ZhiJiHit(
    val item: ZhiJiItem,
    val yiMatches: List<String>,
    val jiMatches: List<String>
)

data class ZhiJiResult(
    val almanac: DayAlmanac,
    val score: Int,
    val hits: List<ZhiJiHit>,
    val reasons: List<String>,
    val warnings: List<String>
)

/**
 * 择吉：按所选事项在日期范围内筛选"宜"的日子。
 *
 * 规则全部写死在这里、可解释、可测试：
 *  1. 黄道日 +3，黑道日 -2；星宿吉 +1；建除十二神按开/成/满/定 > 除/危/执/平 > 建/收 > 破/闭 加分。
 *  2. 所选事项的关键词命中"宜"→ 每项 +2 并记录理由；
 *  3. 命中"忌"→ 一票否决（不进入推荐列表）；冲所选生肖 → 一票否决。
 *  4. 得分相同按日期先后排。
 *
 * 结果仅供传统文化参考。
 */
object ZhiJi {

    val ITEMS: List<ZhiJiItem> = listOf(
        ZhiJiItem("marry", "嫁娶", listOf("嫁娶")),
        ZhiJiItem("engage", "订婚", listOf("纳采", "订盟", "纳婿")),
        ZhiJiItem("open", "开业", listOf("开市", "开业")),
        ZhiJiItem("move", "搬家", listOf("入宅", "移徙", "移居")),
        ZhiJiItem("travel", "出行", listOf("出行", "赴任")),
        ZhiJiItem("bed", "安床", listOf("安床")),
        ZhiJiItem("build", "动土装修", listOf("动土", "修造", "起基", "上梁", "作灶", "安门", "拆卸")),
        ZhiJiItem("sign", "签约交易", listOf("立券", "交易", "纳财")),
        ZhiJiItem("pray", "祭祀祈福", listOf("祭祀", "祈福", "求嗣", "斋醮", "开光")),
        ZhiJiItem("study", "入学", listOf("入学", "进人口")),
        ZhiJiItem("plant", "栽种", listOf("栽种")),
        ZhiJiItem("medical", "求医", listOf("求医", "治病", "针灸")),
        ZhiJiItem("meet", "会友宴请", listOf("会亲友", "宴会", "纳采")),
        ZhiJiItem("cut", "理发沐浴", listOf("理发", "整手足甲", "沐浴")),
        ZhiJiItem("bury", "安葬", listOf("安葬", "破土", "入殓", "除服", "成服"))
    )

    val ZODIACS = listOf("鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊", "猴", "鸡", "狗", "猪")

    private val JIAN_CHU_GOOD = setOf("成", "开", "满", "定")
    private val JIAN_CHU_OK = setOf("除", "危", "执", "平")
    private val JIAN_CHU_BAD = setOf("破", "闭")

    fun itemByKey(key: String): ZhiJiItem? = ITEMS.firstOrNull { it.key == key }

    /**
     * 评估某一天。返回 null 表示"一票否决"（命中忌或冲生肖），不进入推荐列表。
     */
    fun evaluate(
        almanac: DayAlmanac,
        selected: List<ZhiJiItem>,
        avoidZodiac: String? = null
    ): ZhiJiResult? {
        if (selected.isEmpty()) return null
        if (!avoidZodiac.isNullOrEmpty() && almanac.chongShengXiao == avoidZodiac) return null

        val reasons = ArrayList<String>()
        val warnings = ArrayList<String>()
        val hits = ArrayList<ZhiJiHit>()

        for (item in selected) {
            val yiMatch = almanac.yi.filter { yi -> item.keywords.any { yi.contains(it) } }
            val jiMatch = almanac.ji.filter { ji -> item.keywords.any { ji.contains(it) } }
            if (jiMatch.isNotEmpty()) {
                // 命中"忌"一票否决
                return null
            }
            if (yiMatch.isNotEmpty()) {
                hits += ZhiJiHit(item, yiMatch, jiMatch)
                reasons += "宜${item.label}（${yiMatch.joinToString("、")}）"
            }
        }

        var score = 0
        if (almanac.tianShenLuck == "吉") {
            score += 3
            reasons.add(0, "黄道吉日 · ${almanac.tianShen}")
        } else {
            score -= 2
            warnings += "黑道日 · ${almanac.tianShen}"
        }

        when (almanac.zhiXing) {
            in JIAN_CHU_GOOD -> {
                score += 2
                reasons += "${almanac.zhiXing}日"
            }
            in JIAN_CHU_OK -> {
                score += 1
                reasons += "${almanac.zhiXing}日"
            }
            in JIAN_CHU_BAD -> {
                score -= 2
                warnings += "${almanac.zhiXing}日（月建冲破）"
            }
        }

        if (almanac.xiuLuck == "吉") score += 1

        score += hits.size * 2

        if (hits.isEmpty()) {
            warnings += "通书未特别标明宜${selected.joinToString("、") { it.label }}"
        }

        return ZhiJiResult(
            almanac = almanac,
            score = score,
            hits = hits,
            reasons = reasons.distinct(),
            warnings = warnings.distinct()
        )
    }

    /** 在 [start, endInclusive] 内搜索吉日，按得分降序、日期升序，最多返回 [limit] 条 */
    fun search(
        start: LocalDate,
        endInclusive: LocalDate,
        selected: List<ZhiJiItem>,
        avoidZodiac: String? = null,
        byLiChun: Boolean = false,
        limit: Int = 40
    ): List<ZhiJiResult> {
        if (selected.isEmpty() || endInclusive.isBefore(start)) return emptyList()
        val out = ArrayList<ZhiJiResult>()
        var d = start
        var guard = 0
        while (!d.isAfter(endInclusive) && guard < 400) {
            val a = AlmanacEngine.day(d, byLiChun)
            evaluate(a, selected, avoidZodiac)?.let { out += it }
            d = d.plusDays(1)
            guard++
        }
        return out.sortedWith(compareByDescending<ZhiJiResult> { it.score }.thenBy { it.almanac.date }).take(limit)
    }
}
