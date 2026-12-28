package com.loomix.suixu.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * 本地备份与恢复（纯 JSON 文本，不联网）。
 * 纯逻辑拆成 buildExportJson / parseBackup，可直接做 JVM 单元测试。
 */
object BackupManager {

    const val APP_TAG = "HuangLiWanNianLi"
    private const val LEGACY_APP_TAG = "SuiXu"
    const val FORMAT_VERSION = 1
    const val MAX_BACKUP_CHARS = 16 * 1024 * 1024

    data class BackupPayload(
        val events: List<EventItem>,
        val prefs: Map<String, Any?>,
        val exportedAt: Long?,
        val hasPrefs: Boolean
    )

    fun buildExportJson(
        events: List<EventItem>,
        prefsMap: Map<String, Any>,
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("app", APP_TAG)
        root.put("formatVersion", FORMAT_VERSION)
        root.put("exportedAt", exportedAt)
        root.put("events", JSONArray(EventStore.toJson(events)))
        val p = JSONObject()
        prefsMap.forEach { (k, v) ->
            when (v) {
                is Set<*> -> p.put(k, JSONArray(v.toList()))
                else -> p.put(k, v)
            }
        }
        root.put("prefs", p)
        root.put("count", events.size)
        return root.toString(2)
    }

    fun exportJson(context: Context): String =
        buildExportJson(EventStore.load(context), Prefs(context).exportMap())

    fun parseBackup(text: String): BackupPayload {
        if (text.length > MAX_BACKUP_CHARS) throw IllegalArgumentException("备份文件过大")
        val root = runCatching { JSONObject(text) }.getOrElse { throw IllegalArgumentException("文件不是有效的 JSON 备份") }
        val app = root.optString("app", "")
        if (app.isNotEmpty() && app != APP_TAG && app != LEGACY_APP_TAG) {
            throw IllegalArgumentException("不是黄历万年历的备份文件")
        }
        val fv = root.optInt("formatVersion", 1)
        if (fv > FORMAT_VERSION) throw IllegalArgumentException("备份文件格式过新，请先升级应用")
        val eventsArr = root.optJSONArray("events") ?: throw IllegalArgumentException("备份文件缺少 events 字段")
        val events = EventStore.fromJson(eventsArr.toString())
        val pObj = root.optJSONObject("prefs")
        val map = HashMap<String, Any?>()
        if (pObj != null) {
            val keys = pObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = when (val v = pObj.get(k)) {
                    is JSONArray -> {
                        val l = ArrayList<String>()
                        for (i in 0 until v.length()) l += v.optString(i)
                        l
                    }
                    JSONObject.NULL -> null
                    else -> v
                }
            }
        }
        return BackupPayload(
            events = events,
            prefs = map,
            exportedAt = if (root.has("exportedAt")) root.optLong("exportedAt") else null,
            hasPrefs = pObj != null
        )
    }

    private fun snapshotFile(ctx: Context): File =
        File(ctx.applicationContext.filesDir, "pre_restore_backup.json")

    fun hasSnapshot(ctx: Context): Boolean = snapshotFile(ctx).exists()

    /** 导入：先把当前全部数据与设置快照到 pre_restore_backup.json，再覆盖；返回导入条数 */
    @Synchronized
    fun importPayload(context: Context, payload: BackupPayload): Int {
        val oldEvents = EventStore.load(context)
        val oldPrefs = Prefs(context).exportMap()
        writeSnapshot(context, buildExportJson(oldEvents, oldPrefs))
        try {
            EventStore.save(context, payload.events)
            Prefs(context).importMap(payload.prefs)
        } catch (e: Exception) {
            runCatching {
                EventStore.save(context, oldEvents)
                Prefs(context).importMap(oldPrefs)
            }
            throw e
        }
        return payload.events.size
    }

    fun importJson(context: Context, text: String): Int = importPayload(context, parseBackup(text))

    /** 撤销上次导入：恢复快照中的数据与设置（保留快照以便重复核对） */
    fun restoreSnapshot(context: Context): Int {
        val f = snapshotFile(context)
        if (!f.exists()) throw IllegalArgumentException("没有可恢复的导入前快照")
        val payload = parseBackup(f.readText(Charsets.UTF_8))
        EventStore.save(context, payload.events)
        if (payload.hasPrefs) Prefs(context).importMap(payload.prefs)
        return payload.events.size
    }

    private fun writeSnapshot(ctx: Context, content: String) {
        val target = snapshotFile(ctx)
        val tmp = File(target.parentFile, "pre_restore_backup.json.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        runCatching {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }.onFailure {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
