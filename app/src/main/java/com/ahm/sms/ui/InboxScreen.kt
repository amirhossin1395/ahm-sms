package com.ahm.sms.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ahm.sms.data.local.SmsMessageDao
import com.ahm.sms.data.local.SmsMessageEntity
import java.text.DateFormat
import java.util.Date

@Composable
fun InboxScreen(dao: SmsMessageDao, isDefaultSmsApp: Boolean, onRequestDefaultSmsApp: () -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    val messages by (if (search.isBlank()) dao.observeInbox() else dao.search(search))
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val conversations = messages.groupBy { it.threadAddress }
        .mapNotNull { (_, thread) -> thread.maxByOrNull { it.dateMillis } }
        .sortedByDescending { it.dateMillis }

    Scaffold(
        containerColor = Color(0xFFF4F6FC),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { /* Composer screen will be added next. */ },
                containerColor = Color(0xFF315CE8),
                contentColor = Color.White,
                shape = RoundedCornerShape(20.dp)
            ) { Icon(Icons.Default.Add, contentDescription = "پیام جدید") }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            Spacer(Modifier.size(24.dp))
            Text("ahm sms", fontSize = 31.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF15213A))
            Text("همه گفتگوها، یک‌جا و مرتب", color = Color(0xFF74809A), fontSize = 14.sp,
                modifier = Modifier.padding(top = 3.dp, bottom = 18.dp))
            if (!isDefaultSmsApp) {
                Surface(Modifier.fillMaxWidth().padding(bottom = 14.dp), shape = RoundedCornerShape(18.dp), color = Color(0xFFEAF0FF)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("برای فعال‌شدن پیامک واقعی", fontWeight = FontWeight.Bold, color = Color(0xFF1E3F9B))
                        Text("ahm sms باید با اجازه‌ی خودت برنامه‌ی پیش‌فرض پیامک شود.", color = Color(0xFF52658F), fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
                        androidx.compose.material3.Button(onClick = onRequestDefaultSmsApp, shape = RoundedCornerShape(14.dp)) {
                            Text("فعال‌سازی برنامه پیامک")
                        }
                    }
                }
            }
            OutlinedTextField(
                value = search, onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("جست‌وجو در پیام‌ها و شماره‌ها") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true, shape = RoundedCornerShape(18.dp)
            )
            Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("صندوق پیام‌ها", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15213A))
                Spacer(Modifier.weight(1f))
                Text("${conversations.size} گفتگو", color = Color(0xFF74809A), fontSize = 12.sp)
            }
            if (conversations.isEmpty()) {
                Surface(Modifier.fillMaxWidth().padding(top = 24.dp), shape = RoundedCornerShape(24.dp), color = Color.White) {
                    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(66.dp).background(Color(0xFFEAF0FF), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Archive, contentDescription = null, tint = Color(0xFF315CE8))
                        }
                        Text(if (search.isBlank()) "هنوز پیامی اینجا نیست" else "پیامی پیدا نشد",
                            modifier = Modifier.padding(top = 16.dp), fontWeight = FontWeight.Bold, color = Color(0xFF15213A))
                        Text(if (search.isBlank()) "بعد از دریافت پیامک، گفتگوها در این بخش نمایش داده می‌شوند." else "عبارت دیگری را جست‌وجو کن.",
                            modifier = Modifier.padding(top = 6.dp), color = Color(0xFF74809A), fontSize = 13.sp)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(conversations, key = { it.id }) { message -> ConversationRow(message) }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(message: SmsMessageEntity) {
    Surface(Modifier.fillMaxWidth().clickable { }, color = Color.White,
        shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp).background(Color(0xFFE9EEFF), CircleShape), contentAlignment = Alignment.Center) {
                Text(message.address.takeLast(1).ifBlank { "؟" }, color = Color(0xFF315CE8), fontWeight = FontWeight.Bold, fontSize = 19.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(message.address, fontWeight = FontWeight.SemiBold, color = Color(0xFF17233D))
                Text(message.body, color = Color(0xFF758097), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(message.dateMillis)), color = Color(0xFF8993A7), fontSize = 11.sp)
        }
    }
}
