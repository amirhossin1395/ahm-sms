package com.ahm.sms.ui

import androidx.compose.foundation.background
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class DemoConversation(
    val name: String,
    val message: String,
    val time: String,
    val unread: Int = 0,
    val initials: String
)

private val demoConversations = listOf(
    DemoConversation("پیام‌های شخصی", "به ahm sms خوش آمدید", "اکنون", 1, "ا"),
    DemoConversation("پشتیبانی", "این یک پیش‌نمایش از صندوق پیام‌هاست", "دیروز", 0, "پ"),
    DemoConversation("اطلاع‌رسانی", "گفت‌وگوهای واقعی هنوز متصل نشده‌اند", "سه‌شنبه", 0, "ا")
)

@Composable
fun InboxScreen() {
    var search by remember { mutableStateOf("") }
    val conversations = demoConversations.filter {
        it.name.contains(search, ignoreCase = true) ||
            it.message.contains(search, ignoreCase = true)
    }

    Scaffold(
        containerColor = Color(0xFFF6F7FB),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { /* TODO: implement new conversation flow */ },
                containerColor = Color(0xFF2457D6),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "گفت‌وگوی جدید")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.size(22.dp))
            Text(
                text = "ahm sms",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF17233D)
            )
            Text(
                text = "پیام‌ها، مرتب و در دسترس",
                color = Color(0xFF69758C),
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
            )
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("جست‌وجوی پیام‌ها") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp)
            )
            Text(
                text = "صندوق ورودی",
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF17233D),
                modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(conversations) { conversation ->
                    ConversationRow(conversation)
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(item: DemoConversation) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .background(Color(0xFFE9EEFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.initials,
                    color = Color(0xFF2457D6),
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, fontWeight = FontWeight.SemiBold, color = Color(0xFF17233D))
                Text(
                    item.message,
                    color = Color(0xFF758097),
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(item.time, color = Color(0xFF8993A7), fontSize = 11.sp)
                if (item.unread > 0) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2457D6))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(item.unread.toString(), color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
