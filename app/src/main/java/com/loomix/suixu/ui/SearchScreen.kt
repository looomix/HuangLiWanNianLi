package com.loomix.suixu.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loomix.suixu.core.Festivals
import com.loomix.suixu.core.Glossary
import com.loomix.suixu.core.UiLogic
import com.loomix.suixu.data.EventStore
import com.loomix.suixu.data.Prefs
import java.time.LocalDate

private sealed class SearchHit {
    data class DateHit(val date: LocalDate, val label: String) : SearchHit()
    data class EventHit(val title: String, val sub: String, val date: LocalDate) : SearchHit()
    data class FestHit(val name: String, val date: LocalDate, val days: Long, val kind: String) : SearchHit()
    data class TermHit(val term: String, val desc: String) : SearchHit()
}

/** 全局搜索：日期、日程/纪念日、未来一年的节气节日、黄历词典词条 */
@Composable
fun SearchScreen(
    prefs: Prefs,
    refresh: Int,
    onBack: () -> Unit,
    onOpenDetail: (LocalDate) -> Unit,
    onOpenGlossary: () -> Unit
) {
    val ctx = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    var q by rememberSaveable { mutableStateOf("") }
    var dialogTerm by remember { mutableStateOf<String?>(null) }
    val today = LocalDate.now()

    val events = remember(refresh, today.toEpochDay()) { EventStore.load(ctx) }
    val upcoming = remember(refresh, today.toEpochDay()) { runCatching { Festivals.upcoming(today, 370) }.getOrDefault(emptyList()) }
    val leap = remember(refresh) { prefs.leapMonthCelebrate }

    val hits: List<SearchHit> = remember(q, events, upcoming, leap, today.toEpochDay()) {
        val key = q.trim()
        if (key.isEmpty()) emptyList() else buildList {
            val parsed = UiLogic.parseFlexibleDate(key, today)
            if (parsed != null) {
                add(SearchHit.DateHit(parsed, "跳转到 ${parsed.year}年${parsed.monthValue}月${parsed.dayOfMonth}日 黄历"))
            }
            events.filter { it.title.contains(key, true) || it.note.contains(key, true) }.take(12).forEach { e ->
                val d = runCatching { EventStore.nextOccurrence(e, today, leap) }.getOrNull() ?: e.parsedDate()
                val days = EventStore.daysDiff(e, today, leap)
                val diffText = UiLogic.daysDiffLabel(days)
                val sub = buildString {
                    append(EventStore.typeLabel(e.type))
                    if (diffText != null) append(" · ").append(diffText)
                    append(" · ").append(d.toString())
                }
                add(SearchHit.EventHit(e.title, sub, d))
            }
            upcoming.filter { it.name.contains(key, true) }.take(12).forEach { f ->
                val kind = when (f.kind) {
                    "jieqi" -> "节气"
                    "holiday" -> "法定假日"
                    else -> "节日"
                }
                add(SearchHit.FestHit(f.name, f.date, f.days, kind))
            }
            Glossary.search(key).take(12).forEach { (t, d) -> add(SearchHit.TermHit(t, d)) }
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text("搜索", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        OutlinedTextField(
            value = q,
            onValueChange = { q = it },
            placeholder = { Text("搜日程、节日、节气、词条或日期") },
            singleLine = true,
            trailingIcon = {
                if (q.isNotEmpty()) {
                    IconButton(onClick = { q = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "清空搜索内容")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { keyboard?.hide() }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
        )
        when {
            q.isBlank() -> EmptyState(
                title = "全局搜索",
                subtitle = "输入关键词试试：\n· 日程/纪念日标题或备注\n· 节日、节气（如「春节」「大雪」）\n· 黄历词条（如「嫁娶」「冲煞」）\n· 日期（如 2027-01-01、2027年1月1日、今天）"
            )
            hits.isEmpty() -> EmptyState(
                title = "没有找到「${q.trim()}」",
                subtitle = "换个关键词试试，或到「黄历词典」里浏览全部词条。",
                action = {
                    TextButton(onClick = onOpenGlossary) { Text("打开黄历词典") }
                }
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(hits.size) { i ->
                    val hit = hits[i]
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                keyboard?.hide()
                                when (hit) {
                                    is SearchHit.DateHit -> onOpenDetail(hit.date)
                                    is SearchHit.EventHit -> onOpenDetail(hit.date)
                                    is SearchHit.FestHit -> onOpenDetail(hit.date)
                                    is SearchHit.TermHit -> dialogTerm = hit.term
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        when (hit) {
                            is SearchHit.DateHit -> {
                                Text(hit.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                            }
                            is SearchHit.EventHit -> {
                                Text(hit.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                                Text(hit.sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            is SearchHit.FestHit -> {
                                Text("${hit.name}  ·  ${hit.kind}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                                val dateText = "${hit.date.year}-${"%02d".format(hit.date.monthValue)}-${"%02d".format(hit.date.dayOfMonth)}"
                                val dLabel = UiLogic.daysDiffLabel(hit.days) ?: ""
                                Text(if (hit.days == 0L) "就是今天 · $dateText" else "$dLabel · $dateText", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            is SearchHit.TermHit -> {
                                Text("${hit.term}  ·  词典", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                                Text(hit.desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }

    dialogTerm?.let { term ->
        GlossaryDialog(term = term, onDismiss = { dialogTerm = null })
    }
}
