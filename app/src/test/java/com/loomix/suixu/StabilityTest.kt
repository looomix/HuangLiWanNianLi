package com.loomix.suixu

import com.loomix.suixu.core.Recurrence
import com.loomix.suixu.core.UiLogic
import com.loomix.suixu.data.AlarmIds
import com.loomix.suixu.data.BackupManager
import com.loomix.suixu.data.EventItem
import com.loomix.suixu.data.EventStore
import com.loomix.suixu.data.ReminderCalc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class StabilityTest {

    private val today = LocalDate.of(2026, 12, 28)

    @Test
    fun flexibleDateParsesChineseIsoAndKeywords() {
        assertEquals(LocalDate.of(2027, 1, 1), UiLogic.parseFlexibleDate("2027年1月1日", today))
        assertEquals(LocalDate.of(2027, 1, 1), UiLogic.parseFlexibleDate("2027-1-1", today))
        assertEquals(LocalDate.of(2027, 1, 1), UiLogic.parseFlexibleDate("2027/01/01", today))
        assertEquals(LocalDate.of(2027, 1, 1), UiLogic.parseFlexibleDate("2027.1.1", today))
        assertEquals(LocalDate.of(2026, 1, 5), UiLogic.parseFlexibleDate("1月5日", today))
        assertEquals(today, UiLogic.parseFlexibleDate("今天", today))
        assertEquals(today.plusDays(2), UiLogic.parseFlexibleDate("后天", today))
        assertEquals(today.minusDays(1), UiLogic.parseFlexibleDate("昨日", today))
    }

    @Test
    fun flexibleDateRejectsInvalidOrOutOfRange() {
        assertNull(UiLogic.parseFlexibleDate("2027年2月30日", today))
        assertNull(UiLogic.parseFlexibleDate("2026-02-29", today))
        assertNull(UiLogic.parseFlexibleDate("1899-01-01", today))
        assertNull(UiLogic.parseFlexibleDate("2101-01-01", today))
        assertNull(UiLogic.parseFlexibleDate("", today))
        assertNull(UiLogic.parseFlexibleDate("随便什么字", today))
    }

    @Test
    fun daysDiffLabelHandlesPastAndToday() {
        assertEquals("就是今天", UiLogic.daysDiffLabel(0))
        assertEquals("还有 5 天", UiLogic.daysDiffLabel(5))
        assertEquals("已过去 3 天", UiLogic.daysDiffLabel(-3))
        assertNull(UiLogic.daysDiffLabel(null))
    }

    @Test
    fun eventJsonRoundTripAndTolerantParse() {
        val items = listOf(
            EventItem(id = 101L, title = "体检", type = EventStore.TYPE_SCHEDULE, date = "2027-01-10", timeHm = "08:30", remindList = "0,30"),
            EventItem(id = 102L, title = "妈妈生日", type = EventStore.TYPE_BIRTHDAY, date = "2026-05-01", lunar = true, lunarMonth = 5, lunarDay = 3)
        )
        val restored = EventStore.fromJson(EventStore.toJson(items))
        assertEquals(2, restored.size)
        assertEquals("体检", restored[0].title)
        assertEquals("08:30", restored[0].timeHm)
        assertEquals(listOf(0, 30), restored[0].remindMinutesList())

        val messy = """
            [
              {"id": 1, "title": "  有效日程  ", "type": "unknown_type", "date": "bad-date", "timeHm": "25:99", "colorTag": 99},
              "not an object",
              {"id": 1, "title": "重复id应忽略"},
              {"title": "   "},
              null,
              {"id": 2, "title": "第二条好日程"}
            ]
        """.trimIndent()
        val parsed = EventStore.fromJson(messy)
        assertEquals(2, parsed.size)
        assertEquals("有效日程", parsed[0].title)
        assertEquals(EventStore.TYPE_SCHEDULE, parsed[0].type)
        assertEquals("", parsed[0].timeHm)
        assertEquals(EventStore.TAG_COUNT - 1, parsed[0].colorTag)
        assertEquals("第二条好日程", parsed[1].title)
        assertTrue(EventStore.fromJson("这不是JSON").isEmpty())
    }

    @Test
    fun reminderTriggersSkipPastAndAdvanceRecurring() {
        val now = LocalDateTime.of(2026, 12, 28, 9, 0)
        val oneOffPast = EventItem(
            id = 1L, title = "早晨会议", type = EventStore.TYPE_SCHEDULE,
            date = "2026-12-28", timeHm = "08:00", remindMinutes = 10, repeatRule = Recurrence.NONE
        )
        assertTrue(ReminderCalc.computeTriggers(oneOffPast, now).isEmpty())

        val oneOffFuture = oneOffPast.copy(date = "2026-12-30", timeHm = "10:00", remindList = "0,60,1440")
        val trig = ReminderCalc.computeTriggers(oneOffFuture, now)
        assertEquals(3, trig.size)
        assertTrue(trig.all { it.trigger.isAfter(now) })

        val dailyDone = oneOffFuture.copy(done = true)
        assertTrue(ReminderCalc.computeTriggers(dailyDone, now).isEmpty())

        val weeklyRecurring = EventItem(
            id = 2L, title = "周会", type = EventStore.TYPE_SCHEDULE,
            date = "2026-12-28", timeHm = "08:00", remindMinutes = 0, repeatRule = Recurrence.WEEKLY
        )
        val rt = ReminderCalc.computeTriggers(weeklyRecurring, now)
        assertTrue(rt.isNotEmpty())
        assertTrue(rt.first().trigger.isAfter(now))
    }

    @Test
    fun notificationTagsAreUniqueAndRequestCodesBounded() {
        val tags = mutableSetOf<String>()
        for (id in 1L..5000L) {
            tags.add(AlarmIds.notificationTag(id))
            for (idx in 0 until 6) {
                val rc = AlarmIds.requestCode(id, idx)
                assertTrue(rc >= 0)
            }
        }
        assertEquals(5000, tags.size)
        assertEquals(AlarmIds.requestCode(42L, 3), AlarmIds.requestCode(42L, 3))
    }

    @Test
    fun backupRoundTripAndValidation() {
        val events = listOf(EventItem(id = 9L, title = "纪念", type = EventStore.TYPE_ANNIVERSARY, date = "2020-05-20"))
        val json = BackupManager.buildExportJson(events, mapOf("theme_mode" to "dark"), exportedAt = 123456L)
        val parsed = BackupManager.parseBackup(json)
        assertEquals(1, parsed.events.size)
        assertEquals("纪念", parsed.events[0].title)
        assertEquals(123456L, parsed.exportedAt)
        assertTrue(parsed.hasPrefs)

        // 兼容旧版 SuiXu tag
        val legacy = json.replace("\"HuangLiWanNianLi\"", "\"SuiXu\"")
        assertEquals(1, BackupManager.parseBackup(legacy).events.size)

        // 拒绝其他应用或格式过新的备份
        try {
            BackupManager.parseBackup("""{"app":"OtherApp","events":[]}""")
            fail("should reject foreign app tag")
        } catch (_: IllegalArgumentException) { }

        try {
            BackupManager.parseBackup("""{"app":"HuangLiWanNianLi","formatVersion":99,"events":[]}""")
            fail("should reject newer formatVersion")
        } catch (_: IllegalArgumentException) { }

        try {
            BackupManager.parseBackup("""{"app":"HuangLiWanNianLi"}""")
            fail("should reject missing events array")
        } catch (_: IllegalArgumentException) { }
    }

    @Test
    fun recurrenceHandlesMonthAndYearBoundaries() {
        // 1月31日每月重复，在2月应落在2月末（2027非闰年2月28日）
        val feb = Recurrence.nextOccurrence(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 1), Recurrence.MONTHLY)
        assertEquals(LocalDate.of(2027, 2, 28), feb)
        val febNext = Recurrence.nextOccurrence(LocalDate.of(2027, 2, 28), LocalDate.of(2027, 2, 28).plusDays(1), Recurrence.MONTHLY)
        assertNotNull(febNext)
        val yearly = Recurrence.nextYearly(LocalDate.of(2024, 2, 29), LocalDate.of(2027, 1, 1))
        assertNotNull(yearly)
    }
}
