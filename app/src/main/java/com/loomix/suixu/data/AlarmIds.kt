package com.loomix.suixu.data

/** 提醒 ID 生成：避免不同日程在通知栏互相覆盖（纯函数，可测试） */
object AlarmIds {

    fun requestCode(id: Long, idx: Int): Int {
        var h = id xor (id ushr 33)
        h *= -0x491e1d3a2c5b6fL
        h = h xor (h ushr 29)
        val base = Math.floorMod(h.toInt(), 120000000)
        return base * 16 + idx.coerceIn(0, 15)
    }

    /** 通知 tag 使用完整 id，不截断取模，彻底避免不同日程的通知互相覆盖 */
    fun notificationTag(id: Long): String = "event_$id"
}
