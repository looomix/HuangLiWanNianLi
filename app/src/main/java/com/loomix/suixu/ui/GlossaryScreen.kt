package com.loomix.suixu.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loomix.suixu.core.Glossary
import com.loomix.suixu.data.Prefs

/** 黄历词典：全部词条浏览、搜索、收藏 */
@Composable
fun GlossaryScreen(
    prefs: Prefs,
    refresh: Int,
    onBack: () -> Unit,
    onOpenDetail: (java.time.LocalDate) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var onlyFav by rememberSaveable { mutableStateOf(false) }
    var favs by remember(refresh) { mutableStateOf(prefs.glossaryFavs) }
    var selected by remember { mutableStateOf<Pair<String, String>?>(null) }

    val list = remember(query, onlyFav, favs) {
        val base = if (query.isBlank()) Glossary.entries().sortedByDescending { it.first in favs } else Glossary.search(query)
        if (onlyFav) base.filter { it.first in favs } else base
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column(Modifier.weight(1f)) {
                Text("黄历词典", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("共 ${Glossary.entries().size} 条 · 点击查看释义，可收藏", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("搜索词条，如：嫁娶、金匮、冲煞") },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    androidx.compose.material3.IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "清空搜索")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
        )
        Row(Modifier.padding(horizontal = 12.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = !onlyFav, onClick = { onlyFav = false }, label = { Text("全部") })
            FilterChip(selected = onlyFav, onClick = { onlyFav = true }, label = { Text("我的收藏（${favs.size}）") })
        }
        if (list.isEmpty()) {
            EmptyState(
                title = if (onlyFav) "还没有收藏词条" else "没有找到相关词条",
                subtitle = if (onlyFav) "在词条详情里点击「收藏」，常用词条会出现在这里。" else "换一个关键词试试，例如「祭祀」「黄道」「胎神」。"
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                items(list, key = { it.first }) { (term, desc) ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                            .clickable { selected = term to desc }
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(term, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                if (term in favs) {
                                    Text("  ★ 已收藏", fontSize = 11.sp, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                            Text(desc, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
        }
    }

    selected?.let { (term, desc) ->
        val isFav = term in favs
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(term, fontWeight = FontWeight.Bold) },
            text = { Text(desc, lineHeight = 22.sp) },
            confirmButton = {
                TextButton(onClick = {
                    favs = if (isFav) favs - term else favs + term
                    prefs.glossaryFavs = favs
                    selected = null
                }) { Text(if (isFav) "取消收藏" else "收藏") }
            },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("关闭") } }
        )
    }
}
