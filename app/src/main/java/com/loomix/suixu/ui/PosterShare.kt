package com.loomix.suixu.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.loomix.suixu.core.DayAlmanac
import java.io.File
import java.io.FileOutputStream

/**
 * 每日黄历分享卡片：用系统 Canvas 离线绘制一张国风海报，写入应用缓存目录后通过系统分享发送。
 * 全程不联网、不申请存储权限（FileProvider 临时授权）。
 */
object PosterShare {

    const val AUTHORITY_SUFFIX = ".fileprovider"

    fun share(context: Context, a: DayAlmanac) {
        val uri = generateShareUri(context, a)
        openShare(context, uri, a)
    }

    /** 纯 IO 操作：生成海报 PNG 并清理过期缓存，返回 FileProvider Uri（建议在 IO 线程调用） */
    fun generateShareUri(context: Context, a: DayAlmanac): android.net.Uri {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        // 清理超过 24 小时的旧海报，避免缓存无限增长
        val now = System.currentTimeMillis()
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.name.startsWith("huangli_") && now - f.lastModified() > 24L * 3600 * 1000) {
                runCatching { f.delete() }
            }
        }
        val bmp = render(a)
        try {
            val file = File(dir, "huangli_${a.date}.png")
            FileOutputStream(file).use { out ->
                if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw java.io.IOException("图片压缩失败")
                }
            }
            return FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, file)
        } finally {
            bmp.recycle()
        }
    }

    fun buildShareIntent(context: Context, uri: android.net.Uri, a: DayAlmanac): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "${a.date.year}年${a.date.monthValue}月${a.date.dayOfMonth}日 农历${a.lunarShort} · ${a.ganZhiDay}日")
            clipData = android.content.ClipData.newRawUri("huangli", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun openShare(context: Context, uri: android.net.Uri, a: DayAlmanac) {
        context.startActivity(
            Intent.createChooser(buildShareIntent(context, uri, a), "分享黄历卡片")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun render(a: DayAlmanac): Bitmap {
        val w = 1080
        val h = 1560
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // 背景：朱砂渐变
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.parseColor("#D05636"), Color.parseColor("#822715"), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        // 隐约双环
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.argb(60, 240, 200, 120)
        }
        c.drawCircle(w / 2f, h * 0.42f, w * 0.42f, ring)
        ring.color = Color.argb(36, 240, 200, 120)
        ring.strokeWidth = 2.5f
        c.drawCircle(w / 2f, h * 0.42f, w * 0.38f, ring)

        // 米白日历卡
        val card = RectF(90f, 170f, w - 90f, h - 290f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FDF7EA") }
        c.drawRoundRect(card, 44f, 44f, cardPaint)
        // 页眉
        val header = RectF(card.left, card.top, card.right, card.top + 150f)
        val hdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, header.top, 0f, header.bottom, Color.parseColor("#C64C30"), Color.parseColor("#A63720"), Shader.TileMode.CLAMP)
        }
        c.save()
        c.clipRect(header)
        c.drawRoundRect(card, 44f, 44f, hdrPaint)
        c.restore()
        val goldLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D9A94A"); strokeWidth = 6f }
        c.drawLine(card.left, header.bottom, card.right, header.bottom, goldLine)

        fun text(s: String, size: Float, color: Int, x: Float, y: Float, bold: Boolean = false, serif: Boolean = true, center: Boolean = false): Float {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                typeface = Typeface.create(if (serif) Typeface.SERIF else Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            val dx = if (center) x - p.measureText(s) / 2f else x
            c.drawText(s, dx, y, p)
            return p.measureText(s)
        }

        // 页眉文字
        text("黄历万年历 · 每日黄历", 44f, Color.parseColor("#FCEAB8"), card.left + 44f, header.top + 96f, bold = true)
        val pDate = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 34f; color = Color.parseColor("#FFE9DC"); textAlign = Paint.Align.RIGHT
        }
        c.drawText("${a.date.monthValue}月${a.date.dayOfMonth}日 ${a.weekCn}", card.right - 40f, header.top + 94f, pDate)

        // 大号农历日期
        var y = card.top + 280f
        text("农历${a.lunarYearCn}${a.lunarShort}", 72f, Color.parseColor("#1F1B18"), w / 2f, y, bold = true, center = true)
        y += 66f
        text("${a.ganZhiYear}年 ${a.ganZhiMonth}月 ${a.ganZhiDay}日 · 属${a.zodiac}", 38f, Color.parseColor("#6B5E50"), w / 2f, y, center = true)
        y += 56f
        val tags = buildList {
            if (a.jieQi.isNotEmpty()) add("${a.jieQi}节气")
            addAll(a.festivals.take(2))
        }
        if (tags.isNotEmpty()) {
            text(tags.joinToString(" · "), 38f, Color.parseColor("#B5432A"), w / 2f, y, bold = true, center = true)
        }
        y += 40f
        // 信息条：值神 / 建除 / 星宿
        val infoY = y + 52f
        val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFE7D8") }
        val chipW = (card.width() - 88f * 2 - 40f) / 3f
        val labels = listOf("值神 ${a.tianShen}" to "${a.tianShenType}·${a.tianShenLuck}", "建除 ${a.zhiXing}日" to "十二建星", "星宿 ${a.xiu}宿" to a.xiuLuck.ifEmpty { "平" })
        labels.forEachIndexed { i, (t1, t2) ->
            val left = card.left + 88f + i * (chipW + 20f)
            c.drawRoundRect(RectF(left, infoY, left + chipW, infoY + 112f), 22f, 22f, chipPaint)
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 36f; color = Color.parseColor("#1F1B18"); typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER }
            c.drawText(t1, left + chipW / 2f, infoY + 56f, tp)
            tp.textSize = 26f; tp.color = Color.parseColor("#6B5E50"); tp.typeface = Typeface.DEFAULT
            c.drawText(t2, left + chipW / 2f, infoY + 94f, tp)
        }
        y = infoY + 190f

        // 宜 / 忌
        fun drawYiJi(badge: String, badgeColor: Int, items: List<String>) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor }
            c.drawRoundRect(RectF(card.left + 70f, y - 46f, card.left + 158f, y + 10f), 16f, 16f, badgePaint)
            val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 40f; color = Color.WHITE; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER }
            c.drawText(badge, card.left + 114f, y - 2f, bp)
            val body = if (items.isEmpty()) (if (badge == "宜") "诸事不宜" else "百无禁忌") else items.joinToString("  ")
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 38f; color = Color.parseColor("#1F1B18") }
            val maxW = card.right - 70f - (card.left + 190f)
            val lines = wrap(body, p, maxW)
            val shown = lines.take(2).toMutableList()
            if (lines.size > 2 && shown.isNotEmpty()) {
                val last = shown.last()
                shown[shown.lastIndex] = if (last.length > 1) last.dropLast(1) + "…" else last
            }
            var ly = y
            shown.forEach { line ->
                c.drawText(line, card.left + 190f, ly, p)
                ly += 50f
            }
            y = (ly - 50f).coerceAtLeast(y) + 96f
        }
        drawYiJi("宜", Color.parseColor("#2E7D57"), a.yi)
        drawYiJi("忌", Color.parseColor("#B5432A"), a.ji)

        // 冲煞 / 吉神方位
        val extra = buildString {
            append("冲${a.chongDesc} 煞${a.sha}")
            if (a.taiShen.isNotEmpty()) append(" · 胎神 ${a.taiShen.take(12)}")
        }
        text(extra, 32f, Color.parseColor("#6B5E50"), w / 2f, card.bottom - 44f, center = true)

        // 底部字标
        val bp2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 64f
            color = Color.parseColor("#F2C670")
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText("黄历万年历", w / 2f, h - 130f, bp2)
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 28f; color = Color.argb(200, 255, 240, 196); textAlign = Paint.Align.CENTER }
        c.drawText("离线万年历与传统黄历 · 仅供传统文化参考", w / 2f, h - 76f, fp)
        return bmp
    }

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = ArrayList<String>()
        var cur = StringBuilder()
        for (ch in text) {
            cur.append(ch)
            if (paint.measureText(cur.toString()) > maxWidth) {
                cur.deleteCharAt(cur.length - 1)
                out += cur.toString()
                cur = StringBuilder().append(ch)
            }
        }
        if (cur.isNotEmpty()) out += cur.toString()
        return out
    }
}
