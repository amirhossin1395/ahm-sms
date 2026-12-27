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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.StarRate
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ahm.sms.data.local.SmsMessageDao
import com.ahm.sms.data.local.SmsMessageEntity
import com.ahm.sms.data.local.InboxFilter
import com.ahm.sms.data.local.filterConversations
import com.ahm.sms.data.importer.SmsBackupXmlParser
import com.ahm.sms.data.importer.SmsHistoryImporter
import com.ahm.sms.data.importer.SmsImportReport
import com.ahm.sms.intelligence.SmartMathEngine
import com.ahm.sms.intelligence.MessageActionExtractor
import com.ahm.sms.intelligence.MessageActionType
import com.ahm.sms.security.SmsLinkSafetyAnalyzer
import com.ahm.sms.security.LinkRisk
import com.ahm.sms.messaging.SmsSender
import com.ahm.sms.messaging.SmsSendResult
import com.ahm.sms.messaging.SmsProviderWriter
import com.ahm.sms.performance.AdaptivePerformanceProfile
import com.ahm.sms.contacts.ContactNameResolver
import com.ahm.sms.store.MyketReviewLauncher
import android.provider.Telephony
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun InboxScreen(
    dao: SmsMessageDao,
    isDefaultSmsApp: Boolean,
    onRequestDefaultSmsApp: () -> Unit,
    notificationsAllowed: Boolean,
    onRequestNotifications: () -> Unit,
    contactsAllowed: Boolean,
    onRequestContacts: () -> Unit,
    historySyncStatus: String?,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    performanceProfile: AdaptivePerformanceProfile
) {
    var search by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(InboxFilter.ALL) }
    var composerOpen by rememberSaveable { mutableStateOf(false) }
    var recipient by rememberSaveable { mutableStateOf("") }
    var draft by rememberSaveable { mutableStateOf("") }
    var sendStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var importReport by remember { mutableStateOf<SmsImportReport?>(null) }
    var importStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedThreadAddress by rememberSaveable { mutableStateOf<String?>(null) }
    var showDefaultSmsSetup by rememberSaveable { mutableStateOf(!isDefaultSmsApp) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            importReport = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { SmsBackupXmlParser.parse(it) }
            }
            importStatus = null
        }
    }
    val messages by (if (search.isBlank()) dao.observeInbox() else dao.search(search))
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val conversations = remember(messages, selectedFilter) {
        filterConversations(messages, selectedFilter)
    }
    val unreadConversationCount = remember(messages) {
        messages.groupBy { it.threadAddress }.values.count { thread ->
            thread.any { !it.read && it.type != Telephony.Sms.MESSAGE_TYPE_SENT }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { composerOpen = true; sendStatus = null },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp)
            ) { Icon(Icons.Default.Add, contentDescription = "پیام جدید") }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            Spacer(Modifier.size(18.dp))
            Box(
                modifier = Modifier.fillMaxWidth()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF182A58),
                                Color(0xFF3157B7),
                                Color(0xFF087E83)
                            )
                        ),
                        shape = RoundedCornerShape(30.dp)
                    )
            ) {
                Column(Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "AHM SMS",
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                "پیام‌رسانی، با تمرکز بر تجربه بهتر",
                                color = Color.White.copy(alpha = 0.84f),
                                fontSize = 13.sp,
                                modifier = Modifier.padding(top = 5.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                "ULTRA",
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 22.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            "گفتگوها" to conversations.size.toString(),
                            "خوانده‌نشده" to unreadConversationCount.toString(),
                            "حالت نمایش" to themeMode.label
                        ).forEach { (label, value) ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(17.dp),
                                color = Color.White.copy(alpha = 0.13f)
                            ) {
                                Column(Modifier.padding(horizontal = 11.dp, vertical = 12.dp)) {
                                    Text(
                                        value,
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        label,
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { MyketReviewLauncher.open(context) }) {
                    Icon(Icons.Default.StarRate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("امتیاز دادن به AHM SMS در مایکت")
                }
            }
            Surface(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp), color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("تنظیم خودکار عملکرد: ${performanceProfile.tier.label}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(performanceProfile.reason, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 1)
                }
            }
            Text("ظاهر برنامه", color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 15.dp, bottom = 7.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    Modifier.padding(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.label, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { filePicker.launch(arrayOf("application/xml", "text/xml", "*/*")) },
                    shape = RoundedCornerShape(14.dp)) { Text("انتقال تاریخچه") }
                if (!notificationsAllowed) {
                    Button(onClick = onRequestNotifications, shape = RoundedCornerShape(14.dp)) { Text("فعال‌سازی اعلان") }
                }
                if (!contactsAllowed) {
                    Button(onClick = onRequestContacts, shape = RoundedCornerShape(14.dp)) { Text("اتصال مخاطبین") }
                }
            }
            historySyncStatus?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, modifier = Modifier.padding(vertical = 5.dp)) }
            importStatus?.let { Text(it, color = MaterialTheme.colorScheme.onSecondaryContainer, fontSize = 11.sp) }
            if (!isDefaultSmsApp) {
                Surface(Modifier.fillMaxWidth().padding(bottom = 14.dp), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(Modifier.padding(14.dp)) {
                        Text("برای فعال‌شدن پیامک واقعی", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text("ahm sms باید با اجازه‌ی خودت برنامه‌ی پیش‌فرض پیامک شود.", color = MaterialTheme.colorScheme.onSecondaryContainer, fontSize = 12.sp,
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
                Text("صندوق پیام‌ها", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.weight(1f))
                Text("$unreadConversationCount خوانده‌نشده", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(
                    InboxFilter.ALL to "همه",
                    InboxFilter.UNREAD to "خوانده‌نشده",
                    InboxFilter.STARRED to "ستاره‌دار",
                    InboxFilter.SENT to "ارسالی"
                ).forEach { (filter, label) ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${conversations.size} گفتگو", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                if (selectedFilter != InboxFilter.ALL || search.isNotBlank()) {
                    TextButton(onClick = { selectedFilter = InboxFilter.ALL; search = "" }) {
                        Text("پاک‌کردن فیلترها")
                    }
                }
            }
            if (conversations.isEmpty()) {
                Surface(Modifier.fillMaxWidth().padding(top = 24.dp), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(66.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Text(if (search.isBlank()) "هنوز پیامی اینجا نیست" else "پیامی پیدا نشد",
                            modifier = Modifier.padding(top = 16.dp), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(if (search.isBlank()) "بعد از دریافت پیامک، گفتگوها در این بخش نمایش داده می‌شوند." else "عبارت دیگری را جست‌وجو کن.",
                            modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(conversations, key = { it.id }) { message -> ConversationRow(message, performanceProfile, contactsAllowed, onClick = { selectedThreadAddress = message.threadAddress }) }
                }
            }
        }
    }


    if (showDefaultSmsSetup && !isDefaultSmsApp) {
        AlertDialog(
            onDismissRequest = { showDefaultSmsSetup = false },
            title = { Text("راه‌اندازی AHM SMS") },
            text = {
                Text("برای دریافت و مدیریت کامل پیامک‌ها، AHM SMS باید با تأیید خودت برنامه پیامک پیش‌فرض شود. اندروید صفحه تأیید رسمی خودش را نمایش می‌دهد.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDefaultSmsSetup = false
                    onRequestDefaultSmsApp()
                }) { Text("ادامه و انتخاب AHM SMS") }
            },
            dismissButton = {
                TextButton(onClick = { showDefaultSmsSetup = false }) { Text("فعلاً نه") }
            }
        )
    }

    selectedThreadAddress?.let { address ->
        ConversationDetailDialog(
            address = address,
            dao = dao,
            isDefaultSmsApp = isDefaultSmsApp,
            onDismiss = { selectedThreadAddress = null }
        )
    }

    if (composerOpen) {
        val suggestion = SmartMathEngine.solveFromText(draft)
        AlertDialog(
            onDismissRequest = { composerOpen = false },
            title = { Text("پیام جدید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = recipient, onValueChange = { recipient = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("شماره گیرنده") }, singleLine = true)
                    OutlinedTextField(value = draft, onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("متن پیام") }, minLines = 3)
                    suggestion?.let {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable { draft = draft.trimEnd() + " " + it.display }) {
                            Text("پاسخ محاسبه‌شده: ${it.display}  •  افزودن به پیام",
                                modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                        }
                    }
                    sendStatus?.let { Text(it, color = MaterialTheme.colorScheme.onTertiaryContainer, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (!isDefaultSmsApp) {
                        sendStatus = "ابتدا ahm sms را با اجازه خودت برنامه پیش‌فرض پیامک کن."
                    } else {
                        val result = SmsSender(context).send(recipient.trim(), draft)
                        when (result) {
                            SmsSendResult.QueuedBySystem -> {
                                val sent = SmsMessageEntity(
                                    address = recipient.trim(), threadAddress = recipient.trim(),
                                    body = draft, dateMillis = System.currentTimeMillis(),
                                    type = Telephony.Sms.MESSAGE_TYPE_SENT, read = true, seen = true
                                )
                                scope.launch(Dispatchers.IO) {
                                    SmsProviderWriter.insertSent(context, sent)
                                    dao.insert(sent)
                                }
                                sendStatus = "پیام به صف ارسال سیستم سپرده شد."
                                composerOpen = false
                                recipient = ""; draft = ""
                            }
                            is SmsSendResult.Failed -> sendStatus = result.reason
                        }
                    }
                }) { Text("ارسال پیامک") }
            },
            dismissButton = { TextButton(onClick = { composerOpen = false }) { Text("بستن") } }
        )
    }

    importReport?.let { report ->
        AlertDialog(
            onDismissRequest = { importReport = null },
            title = { Text("پیش‌نمایش انتقال پیام‌ها") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("پیام‌های قابل انتقال: ${report.messages.size}")
                    Text("موارد ردشده: ${report.skipped}")
                    Text("فرمت: پشتیبان XML پیامک")
                    Text("برای نوشتن تاریخچه در حافظه پیامک اندروید، ahm sms باید برنامه پیش‌فرض پیامک باشد.")
                    report.warnings.take(3).forEach { Text(it, color = MaterialTheme.colorScheme.onTertiaryContainer, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (!isDefaultSmsApp) {
                        onRequestDefaultSmsApp()
                    } else {
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                SmsHistoryImporter(context.contentResolver).import(report)
                            }
                            withContext(Dispatchers.IO) {
                                dao.insertAll(report.messages.map {
                                    SmsMessageEntity(
                                        address = it.address,
                                        threadAddress = it.address,
                                        body = it.body,
                                        dateMillis = it.dateMillis,
                                        type = it.type,
                                        read = it.read,
                                        seen = it.seen
                                    )
                                })
                            }
                            importStatus = "واردشده: ${result.imported}، تکراری: ${result.duplicates}، ناموفق: ${result.failed}"
                            importReport = null
                        }
                    }
                }) { Text(if (isDefaultSmsApp) "شروع انتقال" else "فعال‌سازی برنامه پیش‌فرض") }
            },
            dismissButton = { TextButton(onClick = { importReport = null }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun ConversationRow(message: SmsMessageEntity, performanceProfile: AdaptivePerformanceProfile, contactsAllowed: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val contactName by produceState(initialValue = message.address, message.address, contactsAllowed) {
        value = if (contactsAllowed) withContext(Dispatchers.IO) { ContactNameResolver.displayName(context, message.address) ?: message.address } else message.address
    }
    Surface(Modifier.fillMaxWidth().clickable(onClick = onClick), color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Text(message.address.takeLast(1).ifBlank { "؟" }, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(contactName, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(message.body, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                MessageInsights(message.body, performanceProfile.maxInlineHints)
            }
            Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(message.dateMillis)), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}



@Composable
private fun ConversationDetailDialog(
    address: String,
    dao: SmsMessageDao,
    isDefaultSmsApp: Boolean,
    onDismiss: () -> Unit
) {
    var draft by rememberSaveable(address) { mutableStateOf("") }
    var status by rememberSaveable(address) { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages by dao.observeThread(address).collectAsStateWithLifecycle(initialValue = emptyList())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(address, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { message ->
                        val outgoing = message.type == Telephony.Sms.MESSAGE_TYPE_SENT
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (outgoing) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(Modifier.padding(11.dp)) {
                                Text(
                                    message.body,
                                    color = if (outgoing) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                        .format(Date(message.dateMillis)),
                                    modifier = Modifier.padding(top = 5.dp),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("پاسخ") },
                    minLines = 2,
                    maxLines = 4
                )
                status?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (!isDefaultSmsApp) {
                    status = "برای ارسال، ابتدا ahm sms را برنامه پیش‌فرض پیامک کن."
                } else if (draft.isBlank()) {
                    status = "متن پیام خالی است."
                } else {
                    val body = draft.trim()
                    when (val result = SmsSender(context).send(address, body)) {
                        SmsSendResult.QueuedBySystem -> {
                            val sent = SmsMessageEntity(
                                address = address,
                                threadAddress = address,
                                body = body,
                                dateMillis = System.currentTimeMillis(),
                                type = Telephony.Sms.MESSAGE_TYPE_SENT,
                                read = true,
                                seen = true
                            )
                            scope.launch(Dispatchers.IO) {
                                SmsProviderWriter.insertSent(context, sent)
                                dao.insert(sent)
                            }
                            draft = ""
                            status = "پیام به صف ارسال سیستم سپرده شد."
                        }
                        is SmsSendResult.Failed -> status = result.reason
                    }
                }
            }) { Text("ارسال") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

@Composable
private fun MessageInsights(body: String, maxHints: Int) {
    val math = SmartMathEngine.solveFromText(body)
    val links = SmsLinkSafetyAnalyzer.inspectText(body)
    val actions = MessageActionExtractor.extract(body)
    if (math == null && links.isEmpty() && actions.isEmpty()) return
    Column(Modifier.padding(top = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        math?.let {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(9.dp)) {
                Text("پاسخ پیشنهادی: ${it.display}", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        links.take(2).forEach { link ->
            val suspicious = link.risk == LinkRisk.SUSPICIOUS
            Surface(color = if (suspicious) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(9.dp)) {
                Text(if (suspicious) "هشدار لینک: مشکوک" else "وضعیت لینک: تأییدنشده",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    color = if (suspicious) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        actions.take(maxHints.coerceAtLeast(1)).forEach { action ->
            val title = when (action.type) {
                MessageActionType.TRACKING_CODE -> "کد پیگیری"
                MessageActionType.PHONE_NUMBER -> "شماره تلفن"
                MessageActionType.DATE -> "تاریخ"
            }
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(9.dp)) {
                Text("$title: ${action.value}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
