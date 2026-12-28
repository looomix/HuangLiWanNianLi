package com.loomix.suixu.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * 本地备份与恢复（纯 JSON 文本，不联网）。
 * 导出内容包含：全部日程/纪念日/倒数日/生日 + 偏好设置。
 */
object BackupManager {

    const val APP_TAG = "HuangLiWanNianLi"
    const val FORMAT_VERSION = 1

    fun exportJson(context: Context): String {
        val root = JSONObject()
        root.put("app", APP_TAG)
        root.put("formatVersion", FORMAT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        val events = EventStore.load(context)
        root.put("events", JSONArray(EventStore.toJson(events)))
        val prefs = Prefs(context)
        val p = JSONObject()
        prefs.exportMap().forEach { (k, v) ->
            when (v) {
                is Set<*> -> p.put(k, JSONArray(v.toList()))
                else -> p.put(k, v)
            }
        }
        root.put("prefs", p)
        root.put("count", events.size)
        return root.toString(2)
    }

    /** 导入：返回导入的条目数量；失败抛出异常由调用方提示 */
    fun importJson(context: Context, text: String): Int {
        val root = JSONObject(text)
        val app = root.optString("app", "")
        if (app.isNotEmpty() && app != APP_TAG) {
            throw IllegalArgumentException("不是黄历万年历的备份文件")
        }
        val eventsArr = root.optJSONArray("events") ?: throw IllegalArgumentException("备份文件缺少 events 字段")
        val events = EventStore.fromJson(eventsArr.toString())
        EventStore.save(context, events)
        root.optJSONObject("prefs")?.let { p ->
            val map = HashMap<String, Any?>()
            val keys = p.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = when (val v = p.get(k)) {
                    is JSONArray -> {
                        val l = ArrayList<String>()
                        for (i in 0 until v.length()) l += v.optString(i)
                        l
                    }
                    JSONObject.NULL -> null
                    else -> v
                }
            }
            Prefs(context).importMap(map)
        }
        return events.size
    }
}
