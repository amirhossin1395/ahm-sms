package com.ahm.sms.ui

import android.provider.Telephony
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ahm.sms.data.importer.SmsBackupXmlParser
import com.ahm.sms.data.importer.SmsHistoryImporter
import com.ahm.sms.data.importer.SmsImportReport
import com.ahm.sms.data.local.SmsMessageDao
import com.ahm.sms.data.local.SmsMessageEntity
import com.ahm.sms.intelligence.SmartMathEngine
import com.ahm.sms.messaging.SmsProviderWriter
import com.ahm.sms.messaging.SmsSendResult
import com.ahm.sms.messaging.SmsSender
import com.ahm.sms.security.LinkRisk
import com.ahm.sms.security.SmsLinkSafetyAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private enum class InboxSection(val label: String) {
    INBOX("همه پیام‌ها"),
    STARRED("ستاره‌دار"),
    ARCHIVED("بایگانی"),
    SPAM("هرزنامه")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    dao: SmsMessageDao,
    isDefaultSmsApp: Boolean,
    onRequestDefaultSmsApp: () -> Unit,
    notificationsAllowed: Boolean,
    onRequestNotifications: () -> Unit,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit
) {
    var search by rememberSaveable { mutableStateOf("") }
    var sectionName by rememberSaveable { mutableStateOf(InboxSection.INBOX.name) }
    var composerOpen by rememberSaveable { mutableStateOf(false) }
    var recipient by rememberSaveable { mutableStateOf("") }
    var draft by rememberSaveable { mutableStateOf("") }
    var sendStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var importReport by remember { mutableStateOf<SmsImportReport?>(null) }
    var importStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedThreadAddress by rememberSaveable { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val inbox by dao.observeInbox().collectAsStateWithLifecycle(initialValue = emptyList())
    val starred by dao.observeStarred().collectAsStateWithLifecycle(initialValue = emptyList())
    val archived by dao.observeArchived().collectAsStateWithLifecycle(initialValue = emptyList())
    val spam by dao.observeSpam().collectAsStateWithLifecycle(initialValue = emptyList())
    val section = InboxSection.entries.firstOrNull { it.name == sectionName } ?: InboxSection.INBOX
    val source = when (section) {
        InboxSection.INBOX -> inbox
        InboxSection.STARRED -> starred
        InboxSection.ARCHIVED -> archived
        InboxSection.SPAM -> spam
    }
    val filtered = remember(source, search) {
        val normalized = search.trim()
        if (normalized.isEmpty()) source
        else source.filter { it.address.contains(normalized, true) || it.body.contains(normalized, true) }
    }
    val conversations = remember(filtered) {
        filtered.groupBy { it.threadAddress }
            .mapNotNull { (_, thread) -> thread.maxByOrNull { it.dateMillis } }
            .sortedByDescending { it.dateMillis }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            importReport = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { SmsBackupXmlParser.parse(it) }
            }
            importStatus = null
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { composerOpen = true; sendStatus = null },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(22.dp)
            ) { Icon(Icons.Default.Add, contentDescription = "پیام جدید") }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(46.dp),
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Sms, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                Column(Modifier.weight(1f).padding(start = 11.dp)) {
                    Text("AHM SMS", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text("مرکز پیام‌های تو", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { settingsOpen = true }) {
                    Icon(Icons.Default.Settings, contentDescription = "تنظیمات")
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(25.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(
                    Modifier.background(
                        Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer)
                        )
                    ).padding(horizontal = 19.dp, vertical = 18.dp)
                ) {
                    Column {
                        Text("ارتباطاتت، مرتب و هوشمند", fontSize = 19.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("پیام‌ها را پیدا کن، گفتگوها را مدیریت کن و سریع پاسخ بده.",
                            modifier = Modifier.padding(top = 5.dp), fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f))
                        Row(Modifier.padding(top = 15.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("گفتگوها", conversations.size.toString())
                            MetricPill("ستاره‌دار", starred.size.toString())
                            if (!notificationsAllowed) {
                                Surface(
                                    modifier = Modifier.clickable(onClick = onRequestNotifications),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    shape = CircleShape
                                ) {
                                    Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Notifications, null, modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary)
                                        Text("اعلان‌ها", modifier = Modifier.padding(start = 5.dp),
                                            fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!isDefaultSmsApp) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("فعال‌سازی پیامک", fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("برای دریافت و ارسال کامل پیامک، AHM SMS را با اجازه خودت برنامه پیش‌فرض کن.",
                                modifier = Modifier.padding(top = 3.dp), fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        TextButton(onClick = onRequestDefaultSmsApp) { Text("فعال‌سازی") }
                    }
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth().padding(top = 15.dp),
                placeholder = { Text("جست‌وجوی نام، شماره یا متن پیام") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) IconButton(onClick = { search = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "پاک‌کردن جست‌وجو")
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(17.dp)
            )

            Row(
                Modifier.fillMaxWidth().padding(top = 15.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                InboxSection.entries.forEach { item ->
                    FilterChip(
                        selected = section == item,
                        onClick = { sectionName = item.name },
                        label = { Text(item.label, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(section.label, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.weight(1f))
                Text("${conversations.size} گفتگو", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (conversations.isEmpty()) {
                EmptyInboxState(section = section, searching = search.isNotBlank())
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(conversations, key = { it.threadAddress }) { message ->
                        ConversationCard(
                            message = message,
                            section = section,
                            onOpen = { selectedThreadAddress = message.threadAddress },
                            onStar = { scope.launch(Dispatchers.IO) { dao.setStarred(message.id, !message.isStarred) } },
                            onArchive = {
                                scope.launch(Dispatchers.IO) {
                                    dao.setArchived(message.threadAddress, section != InboxSection.ARCHIVED)
                                }
                            },
                            onSpam = {
                                scope.launch(Dispatchers.IO) {
                                    dao.setSpam(message.threadAddress, section != InboxSection.SPAM)
                                }
                            }
                        )
                    }
                    item { Spacer(Modifier.height(84.dp)) }
                }
            }
            importStatus?.let {
                Text(it, modifier = Modifier.padding(vertical = 5.dp), fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (settingsOpen) {
        AlertDialog(
            onDismissRequest = { settingsOpen = false },
            title = { Text("تنظیمات AHM SMS", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("حالت نمایش", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Text("پشتیبان‌گیری و انتقال", fontWeight = FontWeight.SemiBold)
                    Text("فایل XML خروجی برنامه‌های پشتیبان پیامک را انتخاب کن تا قبل از انتقال، پیش‌نمایش بگیری.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = { settingsOpen = false; filePicker.launch(arrayOf("application/xml", "text/xml", "*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("انتقال تاریخچه پیامک") }
                    if (!notificationsAllowed) {
                        Button(onClick = onRequestNotifications, modifier = Modifier.fillMaxWidth()) {
                            Text("فعال‌سازی اعلان‌ها")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { settingsOpen = false }) { Text("بستن") } }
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
            title = { Text("نوشتن پیام", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = recipient, onValueChange = { recipient = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("شماره گیرنده") },
                        singleLine = true, shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = draft, onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("متن پیام") },
                        minLines = 4, shape = RoundedCornerShape(14.dp)
                    )
                    suggestion?.let {
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                draft = draft.trimEnd() + " " + it.display
                            },
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(13.dp)
                        ) {
                            Text("پاسخ محاسباتی: ${it.display}  •  افزودن به پیام",
                                modifier = Modifier.padding(12.dp), fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    sendStatus?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        !isDefaultSmsApp -> sendStatus = "ابتدا AHM SMS را برنامه پیش‌فرض پیامک کن."
                        recipient.isBlank() -> sendStatus = "شماره گیرنده را وارد کن."
                        draft.isBlank() -> sendStatus = "متن پیام خالی است."
                        else -> when (val result = SmsSender(context).send(recipient.trim(), draft.trim())) {
                            SmsSendResult.QueuedBySystem -> {
                                val sent = SmsMessageEntity(
                                    address = recipient.trim(), threadAddress = recipient.trim(),
                                    body = draft.trim(), dateMillis = System.currentTimeMillis(),
                                    type = Telephony.Sms.MESSAGE_TYPE_SENT, read = true, seen = true
                                )
                                scope.launch(Dispatchers.IO) {
                                    SmsProviderWriter.insertSent(context, sent)
                                    dao.insert(sent)
                                }
                                composerOpen = false
                                recipient = ""
                                draft = ""
                                sendStatus = null
                            }
                            is SmsSendResult.Failed -> sendStatus = result.reason
                        }
                    }
                }) { Icon(Icons.Default.Send, null, modifier = Modifier.size(16.dp)); Text("  ارسال") }
            },
            dismissButton = { TextButton(onClick = { composerOpen = false }) { Text("انصراف") } }
        )
    }

    importReport?.let { report ->
        AlertDialog(
            onDismissRequest = { importReport = null },
            title = { Text("پیش‌نمایش انتقال پیام‌ها") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("پیام‌های قابل انتقال: ${report.messages.size}")
                    Text("موارد ردشده: ${report.skipped}")
                    Text("فرمت: پشتیبان XML پیامک")
                    Text("برای نوشتن تاریخچه در حافظه پیامک اندروید، AHM SMS باید برنامه پیش‌فرض باشد.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    report.warnings.take(3).forEach {
                        Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                    }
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
                                        address = it.address, threadAddress = it.address,
                                        body = it.body, dateMillis = it.dateMillis,
                                        type = it.type, read = it.read, seen = it.seen
                                    )
                                })
                            }
                            importStatus = "انتقال انجام شد: ${result.imported} واردشده، ${result.duplicates} تکراری، ${result.failed} ناموفق"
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
private fun MetricPill(label: String, value: String) {
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f), shape = CircleShape) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(value, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
            Text("  $label", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}

@Composable
private fun EmptyInboxState(section: InboxSection, searching: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(62.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Sms, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(27.dp))
            }
            Text(
                when {
                    searching -> "نتیجه‌ای پیدا نشد"
                    section == InboxSection.STARRED -> "هنوز پیام ستاره‌داری نداری"
                    section == InboxSection.ARCHIVED -> "بایگانی خالی است"
                    section == InboxSection.SPAM -> "هرزنامه‌ای ثبت نشده"
                    else -> "صندوق پیام‌ها خالی است"
                },
                modifier = Modifier.padding(top = 15.dp),
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                if (searching) "عبارت دیگری را امتحان کن."
                else "با دریافت یا نوشتن پیام جدید، گفتگوها اینجا نمایش داده می‌شوند.",
                modifier = Modifier.padding(top = 5.dp), fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ConversationCard(
    message: SmsMessageEntity,
    section: InboxSection,
    onOpen: () -> Unit,
    onStar: () -> Unit,
    onArchive: () -> Unit,
    onSpam: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(19.dp),
        shadowElevation = 1.dp
    ) {
        Row(
            Modifier.padding(start = 13.dp, end = 7.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    message.address.filter { it.isLetterOrDigit() }.takeLast(2).ifBlank { "؟" },
                    fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(message.address, fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (message.isStarred) {
                        Icon(Icons.Default.Star, contentDescription = "ستاره‌دار",
                            tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    message.body.ifBlank { " " },
                    modifier = Modifier.padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                MessageInsights(message.body)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(message.dateMillis)),
                    fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "گزینه‌های گفتگو",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(if (message.isStarred) "برداشتن ستاره" else "افزودن ستاره") },
                            leadingIcon = { Icon(if (message.isStarred) Icons.Default.StarBorder else Icons.Default.Star, null) },
                            onClick = { menuOpen = false; onStar() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (section == InboxSection.ARCHIVED) "بازگردانی به صندوق" else "بایگانی گفتگو") },
                            leadingIcon = { Icon(Icons.Default.Archive, null) },
                            onClick = { menuOpen = false; onArchive() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (section == InboxSection.SPAM) "خارج‌کردن از هرزنامه" else "گزارش هرزنامه") },
                            onClick = { menuOpen = false; onSpam() }
                        )
                    }
                }
            }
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
        title = {
            Column {
                Text(address, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                Text("${messages.size} پیام", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 390.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { message ->
                        val outgoing = message.type == Telephony.Sms.MESSAGE_TYPE_SENT
                        Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(0.88f),
                                shape = RoundedCornerShape(
                                    topStart = 17.dp, topEnd = 17.dp,
                                    bottomStart = if (outgoing) 17.dp else 5.dp,
                                    bottomEnd = if (outgoing) 5.dp else 17.dp
                                ),
                                color = if (outgoing) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(Modifier.padding(11.dp)) {
                                    Text(message.body, color = if (outgoing)
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                                    Text(
                                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                            .format(Date(message.dateMillis)),
                                        modifier = Modifier.padding(top = 5.dp),
                                        fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    MessageInsights(message.body)
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = draft, onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("نوشتن پاسخ") }, minLines = 2, maxLines = 4,
                    shape = RoundedCornerShape(14.dp)
                )
                status?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    !isDefaultSmsApp -> status = "برای ارسال، ابتدا AHM SMS را برنامه پیش‌فرض پیامک کن."
                    draft.isBlank() -> status = "متن پیام خالی است."
                    else -> when (val result = SmsSender(context).send(address, draft.trim())) {
                        SmsSendResult.QueuedBySystem -> {
                            val body = draft.trim()
                            val sent = SmsMessageEntity(
                                address = address, threadAddress = address, body = body,
                                dateMillis = System.currentTimeMillis(),
                                type = Telephony.Sms.MESSAGE_TYPE_SENT, read = true, seen = true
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
            }) { Icon(Icons.Default.Send, null, modifier = Modifier.size(16.dp)); Text("  ارسال") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

@Composable
private fun MessageInsights(body: String) {
    val math = SmartMathEngine.solveFromText(body)
    val links = SmsLinkSafetyAnalyzer.inspectText(body)
    if (math == null && links.isEmpty()) return
    Column(Modifier.padding(top = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        math?.let {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                Text("پاسخ محاسباتی: ${it.display}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        links.take(2).forEach { link ->
            val suspicious = link.risk == LinkRisk.SUSPICIOUS
            Surface(
                color = if (suspicious) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    if (suspicious) "هشدار: لینک مشکوک" else "لینک بررسی‌نشده",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    color = if (suspicious) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onTertiaryContainer,
                    fontSize = 10.sp, fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
