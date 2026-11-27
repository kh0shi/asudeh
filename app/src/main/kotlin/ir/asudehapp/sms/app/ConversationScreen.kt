@file:OptIn(ExperimentalFoundationApi::class)

package ir.asudehapp.sms.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import ir.asudehapp.sms.R
import ir.asudehapp.sms.ui.BubblePalette
import androidx.compose.runtime.staticCompositionLocalOf
import ir.asudehapp.sms.classifier.LinkGuard
import ir.asudehapp.sms.classifier.LinkSpan
import ir.asudehapp.sms.classifier.OtpCode
import ir.asudehapp.sms.data.MessageEntity
import ir.asudehapp.sms.data.MessageKey
import ir.asudehapp.sms.data.ScheduleState
import ir.asudehapp.sms.data.ScheduledMessageEntity
import ir.asudehapp.sms.data.SendStatus
import ir.asudehapp.sms.model.Folder
import ir.asudehapp.sms.model.QuickReplies
import ir.asudehapp.sms.persian.CopyKind
import ir.asudehapp.sms.persian.BubbleMeta
import ir.asudehapp.sms.persian.CopyableNumbers
import ir.asudehapp.sms.persian.DayLabel
import ir.asudehapp.sms.persian.EmojiOnly
import ir.asudehapp.sms.persian.MessageGrouping
import ir.asudehapp.sms.persian.SendSchedule
import ir.asudehapp.sms.persian.SmsLength
import ir.asudehapp.sms.telephony.DelayedSend
import ir.asudehapp.sms.telephony.SimCard
import ir.asudehapp.sms.telephony.SimCards
import ir.asudehapp.sms.telephony.ThreadChannels
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** رنگ حباب پیامک‌های فرستادهٔ همین گفتگو؛ بیرون از فهرست گفتگو رنگ پوسته است. */
private val LocalOutgoingBubble = staticCompositionLocalOf<Color?> { null }

/** گالری پیوست‌ها (E9) و رنگ حباب این گفتگو (E8)، از منوی گفتگو. */
@Composable
private fun ThreadExtrasDialogs(model: AsudehViewModel, state: ConversationUiState, extra: ThreadExtra?, onClose: () -> Unit) {
    when (extra) {
        ThreadExtra.GALLERY -> AttachmentGallery(model, state.messages, onClose)
        ThreadExtra.EXPORT -> ExportConversation(model, state, onClose)
        ThreadExtra.RENAME -> GroupNameDialog(state.title, onSave = { model.setThreadTitle(state.threadId, it) }, onDismiss = onClose)
        ThreadExtra.BUBBLE_COLOR -> ThreadBubbleColorDialog(
            selected = state.bubbleColor,
            globalColor = model.settings.collectAsState().value.bubbleColor,
            onPick = { model.setThreadBubbleColor(state.threadId, it) },
            onDismiss = onClose,
        )
        null -> Unit
    }
}

private enum class ThreadExtra { GALLERY, BUBBLE_COLOR, RENAME, EXPORT }

/** نام گروه (PARITY §ب-۸) و گالری پیوست‌ها (§ب-۶)، فقط وقتی معنی دارند. */
@Composable
private fun ExtrasMenuItems(state: ConversationUiState, onPick: (ThreadExtra) -> Unit) {
    if (state.isGroup) {
        DropdownMenuItem(text = { Text(stringResource(R.string.group_name)) }, onClick = { onPick(ThreadExtra.RENAME) })
    }
    if (state.messages.any { it.kind == MessageEntity.KIND_MMS && it.attachments > 0 }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.attachments_gallery)) },
            onClick = { onPick(ThreadExtra.GALLERY) },
        )
    }
    // خروجی متنی گفتگو (PARITY §ب-۹).
    if (state.messages.isNotEmpty()) {
        DropdownMenuItem(text = { Text(stringResource(R.string.export_conversation)) }, onClick = { onPick(ThreadExtra.EXPORT) })
    }
}

/**
 * انتخاب جای فایل با SAF، مثل پشتیبان؛ پنجرهٔ انتخاب همین که باز شد، کار این
 * تکه تمام است و فایل را VM می‌نویسد.
 */
@Composable
private fun ExportConversation(model: AsudehViewModel, state: ConversationUiState, onDone: () -> Unit) {
    val title = state.title.ifEmpty { Texts.participants(state.participants) }
    val labels = AsudehViewModel.ExportLabels(
        title = title,
        me = stringResource(R.string.export_me),
        attachment = stringResource(R.string.export_attachment),
        jalali = LocalUseJalali.current,
    )
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        uri?.let { model.exportConversation(it, labels) }
        onDone()
    }
    LaunchedEffect(Unit) { launcher.launch("$title.txt") }
}

/** نام گفتگوی گروهی؛ خالی کردنش نام طرف‌ها را برمی‌گرداند. */
@Composable
private fun GroupNameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.group_name)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.group_name_hint)) },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(name)
                    onDismiss()
                },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** یک تکه از گفتگو: یا یک پیامک دیده‌شده، یا نوار جمع‌شدهٔ `HiddenRun`. */
private sealed interface ConversationItem {
    /** کلید پایدار ردیف در `LazyColumn`؛ `(kind, providerId)` کلید اصلی پیامک است. */
    val listKey: String

    data class Visible(val message: MessageEntity) : ConversationItem {
        override val listKey: String get() = "v:${message.kind}:${message.providerId}"
    }

    /**
     * پیامک‌های پنهانِ پشت‌سرهم **از یک پوشه**، سر جای زمانی خودشان، به یک نوار
     * جمع‌شده تبدیل می‌شوند (ADR-0005، D43). تبلیغ و کلاهبرداری هرگز در یک نوار
     * نیستند.
     */
    data class Hidden(val folder: Folder, val messages: List<MessageEntity>) : ConversationItem {
        override val listKey: String get() = "h:${messages.first().kind}:${messages.first().providerId}"
    }
}

/** کارهای نوار بالای گفتگو: سنجاق، `Unsub11` و خوانده‌نشده. */
@Composable
fun ConversationActions(model: AsudehViewModel, state: ConversationUiState, folder: Folder) {
    var menu by remember { mutableStateOf(false) }
    var confirmUnsub by remember { mutableStateOf(false) }
    var pickDay by remember { mutableStateOf(false) }
    var extra by remember { mutableStateOf<ThreadExtra?>(null) }
    IconButton(onClick = { menu = true }) {
        Icon(Icons.Default.MoreVert, stringResource(R.string.more))
    }
    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
        // جستجو داخل همین گفتگو و «پرش به تاریخ» (PARITY §ب-۵، ROADMAP E6).
        if (state.threadId > 0) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.search_in_thread)) },
                onClick = {
                    menu = false
                    model.openSearch(state.threadId)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.jump_to_date)) },
                onClick = {
                    menu = false
                    pickDay = true
                },
            )
            ExtrasMenuItems(state) {
                menu = false
                extra = it
            }
        }
        if (state.threadId > 0) {
            DropdownMenuItem(
                text = { Text(stringResource(if (state.pinned) R.string.unpin else R.string.pin)) },
                onClick = {
                    menu = false
                    model.setPinned(state.threadId, !state.pinned)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(if (state.muted) R.string.unmute else R.string.mute)) },
                onClick = {
                    menu = false
                    model.setMuted(state.threadId, !state.muted)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(if (state.archived) R.string.unarchive else R.string.archive)) },
                onClick = {
                    menu = false
                    model.setArchived(state.threadId, !state.archived)
                    if (!state.archived) model.back()
                },
            )
            // صدای جدا برای همین گفتگو (E4): کانالش همین حالا ساخته می‌شود و
            // تنظیم صدا در صفحهٔ خود اندروید است.
            if (ThreadChannels.supported) {
                val context = LocalContext.current
                val name = Texts.participants(state.participants)
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.thread_sound)) },
                    onClick = {
                        menu = false
                        ThreadChannels.settingsIntent(context, state.threadId, name)?.let { intent ->
                            runCatching { context.startActivity(intent) }
                        }
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.bubble_color)) },
                onClick = {
                    menu = false
                    extra = ThreadExtra.BUBBLE_COLOR
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.mark_unread)) },
                onClick = {
                    menu = false
                    model.markUnread(state.threadId, folder)
                    model.back()
                },
            )
        }
        // `Unsub11` فقط برای خطوط انبوه، و همیشه با تأیید صریح (D28).
        if (state.isAdLine) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.unsub)) },
                onClick = {
                    menu = false
                    confirmUnsub = true
                },
            )
        }
    }
    ThreadExtrasDialogs(model, state, extra) { extra = null }
    if (confirmUnsub) {
        AlertDialog(
            onDismissRequest = { confirmUnsub = false },
            title = { Text(stringResource(R.string.unsub_confirm_title)) },
            text = { Text(stringResource(R.string.unsub_confirm_body, Texts.sender(state.address))) },
            confirmButton = {
                TextButton(onClick = {
                    confirmUnsub = false
                    model.unsubscribe()
                }) { Text(stringResource(R.string.unsub_send)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmUnsub = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (pickDay) {
        JumpToDateDialog(onDismiss = { pickDay = false }) { epochDay ->
            pickDay = false
            model.jumpToDay(epochDay)
        }
    }
}

/** انتخاب روز برای «پرش به تاریخ»؛ روز آینده انتخاب‌شدنی نیست. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JumpToDateDialog(onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    val now = remember { System.currentTimeMillis() }
    val zone = ZoneId.systemDefault()
    val dayState = rememberDatePickerState(
        initialSelectedDateMillis = now,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                SendSchedule.epochDayOfUtcMillis(utcTimeMillis) <= SendSchedule.today(now, zone)
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { onPick(SendSchedule.epochDayOfUtcMillis(dayState.selectedDateMillis ?: now)) },
                enabled = dayState.selectedDateMillis != null,
            ) { Text(stringResource(R.string.jump_to_date)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) {
        DatePicker(dayState)
    }
}

@Composable
fun ConversationScreen(model: AsudehViewModel, isDefaultApp: Boolean) {
    val state by model.conversation.collectAsState()
    val draft by model.draft.collectAsState()
    val attachments by model.attachments.collectAsState()
    val preparing by model.preparingAttachment.collectAsState()
    val sendError by model.sendError.collectAsState()
    val settings by model.settings.collectAsState()
    val sims by model.sims.collectAsState()
    val selected by model.selectedMessages.collectAsState()
    val scheduled by model.scheduledHere.collectAsState()
    var expandedRuns by remember { mutableStateOf(setOf<Long>()) }
    var reasonFor by remember { mutableStateOf<MessageEntity?>(null) }
    var detailsFor by remember { mutableStateOf<MessageEntity?>(null) }
    // انتخاب بخشی از متن در جای خودِ پیامک انجام می‌شود، نه در یک مودال؛ این
    // فقط می‌گوید کدام پیامک الان در آن حال است (هر بار یکی). با عوض شدن
    // گفتگو از نو شروع می‌شود.
    var pickingTextIn by remember(state.threadId) { mutableStateOf<MessageKey?>(null) }
    // راهنمای «با کشیدن دستگیره‌ها…» فقط بار اول؛ بعد از آن خودِ دستگیره‌ها
    // پیداست و فقط «تمام» می‌ماند.
    val hintSeen by model.textPickHintSeen.collectAsState()
    var showPickHint by remember { mutableStateOf(false) }
    val pickText = { key: MessageKey ->
        pickingTextIn = key
        showPickHint = !hintSeen
        model.markTextPickHintSeen()
    }
    // چون مودالی در کار نیست، «بازگشت» باید همین حال را ببندد؛ پیش از
    // BackHandlerِ صفحهٔ اصلی می‌نشیند، پس انتخاب پیامک دست‌نخورده می‌ماند.
    BackHandler(enabled = pickingTextIn != null) { pickingTextIn = null }

    val items = remember(state.messages, state.folder) {
        buildItems(state.messages, state.folder)
    }
    // نشان سیم فقط وقتی معنی دارد که پیامک‌ها از بیش از یک سیم آمده باشند (D27).
    val multiSim = remember(state.messages, sims) {
        sims.size > 1 || state.messages.map { it.subId }.filter { it >= 0 }.distinct().size > 1
    }
    // جداکنندهٔ روز و دسته‌های حباب (ROADMAP D3)، با منطقهٔ زمانی گوشی.
    val zone = remember { ZoneId.systemDefault() }
    val sections = remember(items) { daySections(items, zone) }
    val runEnds = remember(items) { runEnds(items, zone) }
    // خط «پیام‌های تازه» بالای نخستین پیامکی که هنگام باز شدن خوانده‌نشده بود
    // (ROADMAP D4)؛ با بیرون رفتن از گفتگو از نو حساب می‌شود.
    val unreadAtOpen by model.unreadAtOpen.collectAsState()
    val firstNew = remember(items, unreadAtOpen) { firstNewPosition(items, unreadAtOpen) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val atBottom by remember { derivedStateOf { listState.isAtBottom() } }
    // پیامک تازه فقط وقتی فهرست را پایین می‌برد که کاربر خودش پایین بوده باشد.
    var followBottom by remember(state.threadId) { mutableStateOf(true) }
    var placedNewLine by remember(state.threadId) { mutableStateOf(false) }
    var seenItems by remember(state.threadId) { mutableIntStateOf(0) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress) followBottom = atBottom
    }
    LaunchedEffect(atBottom, items.size) {
        if (atBottom) seenItems = items.size
    }
    val lastIndex = items.size + sections.size + scheduled.size - 1
    // نتیجهٔ جستجو یا «پرش به تاریخ» (E6): گفتگو روی همان پیامک باز می‌شود و
    // دیگر خودش پایین نمی‌رود.
    val jumpTo by model.jumpTo.collectAsState()
    LaunchedEffect(jumpTo, items.size) {
        val target = jumpTo ?: return@LaunchedEffect
        if (items.isEmpty()) return@LaunchedEffect
        val position = items.indexOfFirst { it.endMillis() >= target }.takeIf { it >= 0 } ?: items.lastIndex
        followBottom = false
        placedNewLine = true
        listState.scrollToItem(lazyIndexOf(position, sections))
        model.consumeJump()
    }
    LaunchedEffect(items.size, scheduled.size, firstNew) {
        if (lastIndex < 0 || jumpTo != null) return@LaunchedEffect
        if (firstNew != null && !placedNewLine) {
            placedNewLine = true
            listState.scrollToItem(lazyIndexOf(firstNew, sections))
        } else if (followBottom) {
            listState.scrollToItem(lastIndex)
        }
    }

    // جای کیبورد از خود Compose گرفته می‌شود، چون پنجره تا لبه‌ها کشیده شده و
    // با باز شدن کیبورد کوچک نمی‌شود (MainActivity). فاصلهٔ نوار ناوبری را
    // `Scaffold` داده و `consumeWindowInsets` آن را کم کرده است، پس اینجا دو
    // بار حساب نمی‌شود.
    Column(
        Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        // اندازهٔ متن گفتگو روی فونت خود گوشی ضرب می‌شود و فقط به فهرست پیامک‌ها
        // می‌رسد، نه به جعبهٔ نوشتن (ROADMAP D7).
        val density = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(density.density, density.fontScale * settings.conversationTextScale),
            // رنگ حباب: اول رنگ همین گفتگو، بعد رنگ سراسری، بعد رنگ پوسته (ROADMAP E8).
            LocalOutgoingBubble provides outgoingBubbleColor(BubblePalette.resolve(state.bubbleColor, settings.bubbleColor)),
        ) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(Modifier.fillMaxSize(), state = listState) {
                    for (section in sections) {
                        stickyHeader { DayHeader(section.firstMillis) }
                        // کلید پایدار هر ردیف تا پیامک تازه با پویانمایی وارد شود و
                        // بقیه سر جایشان بلغزند، نه اینکه کل فهرست دوباره چیده شود (ROADMAP E8).
                        items(section.size, key = { offset -> items[section.start + offset].listKey }) { offset ->
                            Column(Modifier.fillMaxWidth().animateItem()) {
                                val position = section.start + offset
                                if (position == firstNew) NewMessagesLine()
                                when (val item = items[position]) {
                                    is ConversationItem.Visible -> MessageBubble(
                                        model = model,
                                        message = item.message,
                                        dimmed = false,
                                        showSender = state.isGroup,
                                        showSim = multiSim,
                                        showReason = settings.showReasonEverywhere,
                                        showClock = settings.showMessageClock,
                                        selected = MessageKey(item.message.kind, item.message.providerId) in selected,
                                        selectionMode = selected.isNotEmpty(),
                                        pickingText = pickingTextIn == MessageKey(item.message.kind, item.message.providerId),
                                        showPickHint = showPickHint,
                                        isDefaultApp = isDefaultApp,
                                        onWhy = { reasonFor = item.message },
                                        onDetails = { detailsFor = item.message },
                                        onPickText = {
                                            pickText(MessageKey(item.message.kind, item.message.providerId))
                                        },
                                        onDonePickingText = { pickingTextIn = null },
                                        onResend = { model.resend(item.message) },
                                        lastInRun = runEnds[position],
                                    )

                                    is ConversationItem.Hidden -> {
                                        val key = item.messages.first().providerId
                                        val expanded = key in expandedRuns
                                        HiddenRunBar(
                                            folder = item.folder,
                                            count = item.messages.size,
                                            expanded = expanded,
                                            onToggle = {
                                                expandedRuns =
                                                    if (expanded) expandedRuns - key else expandedRuns + key
                                            },
                                        )
                                        if (expanded && item.folder == Folder.SCAM) {
                                            Text(
                                                stringResource(R.string.scam_rescue_hint),
                                                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                        if (expanded) {
                                            for (hidden in item.messages) {
                                                MessageBubble(
                                                    model = model,
                                                    message = hidden,
                                                    dimmed = true,
                                                    showSender = state.isGroup,
                                                    showSim = multiSim,
                                                    showReason = true,
                                                    showClock = settings.showMessageClock,
                                                    selected = MessageKey(hidden.kind, hidden.providerId) in selected,
                                                    selectionMode = selected.isNotEmpty(),
                                                    pickingText = pickingTextIn == MessageKey(hidden.kind, hidden.providerId),
                                                    showPickHint = showPickHint,
                                                    isDefaultApp = isDefaultApp,
                                                    onWhy = { reasonFor = hidden },
                                                    onDetails = { detailsFor = hidden },
                                                    onPickText = { pickText(MessageKey(hidden.kind, hidden.providerId)) },
                                                    onDonePickingText = { pickingTextIn = null },
                                                    // پیامک مشکوک به کلاهبرداری با یک لمس برنمی‌گردد؛
                                                    // اول باید دلیلش دیده شود (D44).
                                                    onRescue = if (hidden.folder == Folder.PROMO) {
                                                        { model.rescue(hidden) }
                                                    } else {
                                                        null
                                                    },
                                                    onResend = { model.resend(hidden) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(scheduled.size) { position ->
                        ScheduledRow(
                            message = scheduled[position],
                            enabled = isDefaultApp,
                            onCancel = { model.cancelScheduled(scheduled[position]) },
                            onSendNow = { model.sendScheduledNow(scheduled[position]) },
                        )
                    }
                }
                if (!atBottom && lastIndex >= 0) {
                    JumpToBottom(
                        unseen = (items.size - seenItems).coerceAtLeast(0),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                        onClick = { scope.launch { listState.animateScrollToItem(lastIndex) } },
                    )
                }
            }
        }
        HorizontalDivider()
        Composer(
            model = model,
            state = state,
            draft = draft,
            attachments = attachments,
            preparing = preparing,
            sims = sims,
            multiSim = multiSim,
            // بدون MMS، گفتگوی گروهی فرستادنی نیست: گروه در هر حال MMS است (D26).
            enabled = isDefaultApp && state.participants.isNotEmpty() &&
                (!state.isGroup || settings.mmsSending),
            isDefaultApp = isDefaultApp,
            mmsSending = settings.mmsSending,
        )
    }

    if (sendError) {
        AlertDialog(
            onDismissRequest = model::dismissSendError,
            text = { Text(stringResource(R.string.send_error)) },
            confirmButton = {
                TextButton(onClick = model::dismissSendError) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    reasonFor?.let { message ->
        ReasonSheet(
            message = message,
            isAdLine = state.isAdLine,
            onDismiss = { reasonFor = null },
            onRescue = {
                reasonFor = null
                model.rescue(message)
            },
            onBlock = {
                reasonFor = null
                model.block(message.address)
            },
        )
    }

    detailsFor?.let { message ->
        DetailsDialog(message = message, onDismiss = { detailsFor = null })
    }
}

@Composable
private fun Composer(
    model: AsudehViewModel,
    state: ConversationUiState,
    draft: String,
    attachments: List<PendingAttachment>,
    preparing: Boolean,
    sims: List<SimCard>,
    multiSim: Boolean,
    enabled: Boolean,
    isDefaultApp: Boolean,
    mmsSending: Boolean,
) {
    val context = LocalContext.current
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(model::attach)
    }
    // ویدیو، صدا و کارت مخاطب: انتخابگر فایل عمومی اندروید، بدون مجوز تازه.
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let(model::attach)
    }
    var simMenu by remember { mutableStateOf(false) }
    var sendMenu by remember { mutableStateOf(false) }
    val quickReplies by model.quickReplies.collectAsState()
    // متن کادر همان پیش‌نویس ViewModel است؛ فقط جای مکان‌نما اینجا نگه داشته
    // می‌شود تا پاسخ آماده همان‌جا بنشیند (ADR-0017). عیناً کاری است که نسخهٔ
    // `String` خود `BasicTextField` در درونش می‌کند.
    var field by remember(state.threadId) { mutableStateOf(TextFieldValue(draft, TextRange(draft.length))) }
    val fieldValue = field.copy(text = draft)
    SideEffect {
        if (fieldValue.selection != field.selection || fieldValue.composition != field.composition) {
            field = fieldValue
        }
    }
    var lastText by remember(draft) { mutableStateOf(draft) }
    // تا کاربر خودش در کادر جایی را انتخاب نکرده، پاسخ به آخر متن می‌رود، نه به
    // ابتدای پیش‌نویسی که تازه بازگردانده شده.
    var placedCursor by remember(state.threadId) { mutableStateOf(false) }
    val phonePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            model.refreshSims()
            simMenu = true
        }
    }

    Column(Modifier.fillMaxWidth().padding(8.dp)) {
        if (!isDefaultApp) {
            Text(
                stringResource(R.string.send_not_default),
                Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
            )
        }
        if (state.isGroup && enabled) {
            Text(
                stringResource(R.string.new_conversation_group_hint),
                Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
            )
        }
        if (state.isGroup && isDefaultApp && !mmsSending) {
            Text(
                stringResource(R.string.mms_sending_off),
                Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (preparing) {
            Text(stringResource(R.string.attachment_preparing), style = MaterialTheme.typography.labelSmall)
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        if (attachments.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(attachments) { attachment ->
                    Box {
                        val bitmap = remember(attachment) {
                            if (!attachment.part.contentType.startsWith("image/")) return@remember null
                            runCatching {
                                android.graphics.BitmapFactory.decodeByteArray(attachment.part.data, 0, attachment.part.data.size)
                                    ?.asImageBitmap()
                            }.getOrNull()
                        }
                        if (bitmap != null) {
                            androidx.compose.foundation.Image(
                                bitmap,
                                null,
                                Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            // ویدیو، صدا یا کارت مخاطب: به‌جای پیش‌نمایش، فقط نام فایل.
                            Box(
                                Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    attachment.part.name.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        IconButton(
                            onClick = { model.removeAttachment(attachment) },
                            modifier = Modifier.size(28.dp).align(Alignment.TopEnd),
                        ) {
                            Icon(Icons.Default.Close, stringResource(R.string.remove_attachment))
                        }
                    }
                }
            }
        }
        // انتخاب سیم فقط وقتی بیش از یک سیم هست (D27). بدون اجازهٔ خواندن
        // سیم‌کارت‌ها، از روی پیامک‌های همین گفتگو حدس زده می‌شود.
        if (enabled && multiSim) {
            val current = sims.firstOrNull { it.subscriptionId == state.subscriptionId }
            val slot = current?.slot ?: SimCards.slotOf(context, state.subscriptionId)
            Box {
                AssistChip(
                    onClick = {
                        if (SimCards.canRead(context)) {
                            model.refreshSims()
                            simMenu = true
                        } else {
                            phonePermission.launch(Manifest.permission.READ_PHONE_STATE)
                        }
                    },
                    label = {
                        Text(
                            stringResource(
                                R.string.send_from_sim,
                                slot?.let { Texts.digits(stringResource(R.string.sim_label, it)) }
                                    ?: stringResource(R.string.choose_sim),
                            ),
                        )
                    },
                )
                DropdownMenu(expanded = simMenu, onDismissRequest = { simMenu = false }) {
                    for (sim in sims) {
                        DropdownMenuItem(
                            text = {
                                Text(Texts.digits(stringResource(R.string.sim_label, sim.slot)) + " · " + sim.label)
                            },
                            onClick = {
                                simMenu = false
                                model.chooseSim(sim.subscriptionId)
                            },
                        )
                    }
                }
            }
        }
        val pending by model.pendingSend.collectAsState()
        pending?.takeIf { it.threadId == state.threadId }?.let { PendingSendRow(it, model::cancelPendingSend) }
        val sendWithEnter = model.settings.collectAsState().value.sendWithEnter
        val canSend = enabled && !preparing && (draft.isNotBlank() || attachments.isNotEmpty())
        val hasInlineActions = quickReplies.isNotEmpty() || mmsSending
        val showInlineActions = hasInlineActions && field.text.isEmpty() && draft.isEmpty()
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = fieldValue,
                onValueChange = { next ->
                    field = next
                    placedCursor = true
                    val changed = lastText != next.text
                    lastText = next.text
                    if (changed) model.updateDraft(next.text)
                },
                // «ارسال با Enter» (D8): کلید صفحه‌کلید و Enter صفحه‌کلید سخت‌افزاری؛
                // Shift+Enter همچنان خط تازه است.
                modifier = Modifier
                    .weight(1f)
                    .onPreviewKeyEvent { event ->
                        val send = sendWithEnter && canSend && event.type == KeyEventType.KeyDown &&
                            event.key == Key.Enter && !event.isShiftPressed
                        if (send) model.send()
                        send
                    },
                keyboardOptions = if (sendWithEnter) KeyboardOptions(imeAction = ImeAction.Send) else KeyboardOptions.Default,
                keyboardActions = KeyboardActions(onSend = { if (canSend) model.send() }),
                enabled = enabled,
                placeholder = { Text(stringResource(R.string.compose_hint)) },
                trailingIcon = if (showInlineActions) {
                    {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 4.dp),
                        ) {
                            if (quickReplies.isNotEmpty()) {
                                QuickReplyButton(
                                    replies = quickReplies,
                                    enabled = enabled,
                                    onPick = { reply ->
                                        val at = if (placedCursor) fieldValue.selection else TextRange(draft.length)
                                        val inserted = QuickReplies.insert(draft, at.start, at.end, reply)
                                        field = TextFieldValue(inserted.text, TextRange(inserted.cursor))
                                        lastText = inserted.text
                                        placedCursor = true
                                        // فقط کادر پر می‌شود؛ فرستادن همچنان با دکمهٔ «ارسال» است.
                                        model.updateDraft(inserted.text)
                                    },
                                    onManage = { model.navigate(Destination.QuickReplyList) },
                                )
                            }
                            // پیوست یعنی MMS؛ با خاموش بودن MMS این دکمه هم نیست.
                            if (mmsSending) {
                                AttachButton(
                                    enabled = enabled && !preparing,
                                    onPickImage = {
                                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                    },
                                    onPickFile = { pickFile.launch("*/*") },
                                )
                            }
                        }
                    }
                } else {
                    null
                },
                // «۱۲۰/۱۳۴ · ۲ پیامک» (ROADMAP D2)؛ پیوست MMS است و تکه نمی‌شود.
                supportingText = if (draft.isNotEmpty() && attachments.isEmpty()) {
                    { SmsCounter(draft) }
                } else {
                    null
                },
                maxLines = 5,
            )
            SendButton(
                enabled = canSend,
                // «بعداً بفرست» فقط برای متن است؛ پیوست زمان‌بندی نمی‌شود (ADR-0011).
                canSchedule = enabled && !preparing && draft.isNotBlank() && attachments.isEmpty(),
                menuOpen = sendMenu,
                onSend = model::send,
                onOpenMenu = { sendMenu = true },
                onDismissMenu = { sendMenu = false },
                onSchedule = {
                    sendMenu = false
                    model.requestSchedule()
                },
            )
        }
    }
}

/**
 * دکمهٔ پیوست داخل کادر نوشتن (MMS). انتخاب بین تصویر/ویدیو یا فایل را
 * با یک منوی ساده باز می‌کند و با اولین نویسهٔ متن پنهان می‌شود.
 */
@Composable
private fun AttachButton(
    enabled: Boolean,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val attachFileLabel = stringResource(R.string.attach_file)
    Box(modifier) {
        IconButton(
            onClick = { open = true },
            enabled = enabled,
            modifier = Modifier.size(40.dp),
        ) {
            Text("📎", Modifier.semantics { contentDescription = attachFileLabel })
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.attach_image)) },
                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                onClick = {
                    open = false
                    onPickImage()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.attach_file)) },
                leadingIcon = { Text("📎") },
                onClick = {
                    open = false
                    onPickFile()
                },
            )
        }
    }
}

/**
 * دکمهٔ «پاسخ‌های آماده» داخل کادر نوشتن (ADR-0017). لمس یک پاسخ فقط آن را در
 * کادر می‌گذارد و هرگز چیزی نمی‌فرستد. با اولین نویسهٔ متن یا در صورت خالی
 * بودن فهرست پاسخ‌ها پنهان می‌شود.
 */
@Composable
private fun QuickReplyButton(
    replies: List<String>,
    enabled: Boolean,
    onPick: (String) -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (replies.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(
            onClick = { open = true },
            enabled = enabled,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.List, stringResource(R.string.quick_replies))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (reply in replies) {
                DropdownMenuItem(
                    text = {
                        Text(
                            reply,
                            Modifier.widthIn(max = QUICK_REPLY_MENU_WIDTH),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    onClick = {
                        open = false
                        onPick(reply)
                    },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.quick_replies_manage)) },
                onClick = {
                    open = false
                    onManage()
                },
            )
        }
    }
}

private val QUICK_REPLY_MENU_WIDTH = 280.dp

/**
 * پیامکی که منتظر «تأخیر پیش از ارسال» است، با شمارش معکوس و «لغو» (D8). تا
 * اینجا هنوز در `OUTBOX` نیست؛ متنش در پیش‌نویس گفتگو ذخیره شده است.
 */
@Composable
private fun PendingSendRow(pending: DelayedSend.Pending, onCancel: () -> Unit) {
    var left by remember(pending) { mutableIntStateOf((pending.delayMillis / MILLIS_PER_SECOND).toInt()) }
    LaunchedEffect(pending) {
        while (left > 0) {
            delay(MILLIS_PER_SECOND)
            left -= 1
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(8.dp))
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            Texts.digits(stringResource(R.string.send_delayed, left)),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        TextButton(onClick = onCancel) { Text(stringResource(R.string.send_cancel)) }
    }
}

private const val MILLIS_PER_SECOND = 1_000L

/**
 * دکمهٔ ارسال. «بعداً بفرست» دکمهٔ جدا ندارد: با نگه داشتن همین دکمه دیده
 * می‌شود، چون کار همیشگی فرستادن است و زمان‌بندی استثناست.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SendButton(
    enabled: Boolean,
    canSchedule: Boolean,
    menuOpen: Boolean,
    onSend: () -> Unit,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onSchedule: () -> Unit,
) {
    val view = LocalView.current
    Box {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .combinedClickable(
                    enabled = enabled || canSchedule,
                    onClick = {
                        if (enabled) {
                            Haptics.send(view)
                            onSend()
                        }
                    },
                    onLongClick = {
                        if (canSchedule) {
                            Haptics.longPress(view)
                            onOpenMenu()
                        }
                    },
                    role = Role.Button,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                stringResource(R.string.send),
                tint = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA)
                },
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = onDismissMenu) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.schedule_send)) },
                onClick = onSchedule,
            )
        }
    }
}

/** پررنگی دکمهٔ خاموش، همان عددی که Material 3 برای محتوای غیرفعال دارد. */
private const val DISABLED_ALPHA = 0.38f

/**
 * وقتی گفتگو از `Inbox` باز می‌شود، پیامک‌های پوشه‌های دیگر جمع می‌شوند. وقتی از
 * خود `PromoFolder` باز شود، فقط پیامک‌های همان پوشه دیده می‌شوند (ADR-0005).
 */
private fun buildItems(
    messages: List<MessageEntity>,
    folder: Folder,
): List<ConversationItem> {
    if (folder != Folder.INBOX) {
        return messages.filter { it.folder == folder }.map(ConversationItem::Visible)
    }
    val items = mutableListOf<ConversationItem>()
    val run = mutableListOf<MessageEntity>()
    fun flush() {
        if (run.isNotEmpty()) {
            items += ConversationItem.Hidden(run.first().folder, run.toList())
            run.clear()
        }
    }
    for (message in messages) {
        when {
            message.folder == Folder.INBOX -> {
                flush()
                items += ConversationItem.Visible(message)
            }
            run.isNotEmpty() && run.first().folder != message.folder -> {
                flush()
                run += message
            }
            else -> run += message
        }
    }
    flush()
    return items
}

/** نخستین جزئی که پیامک خوانده‌نشدهٔ لحظهٔ باز شدن را دارد. */
private fun firstNewPosition(items: List<ConversationItem>, unread: Set<MessageKey>): Int? {
    if (unread.isEmpty()) return null
    return items.indexOfFirst { item ->
        when (item) {
            is ConversationItem.Visible -> MessageKey(item.message.kind, item.message.providerId) in unread
            is ConversationItem.Hidden -> item.messages.any { MessageKey(it.kind, it.providerId) in unread }
        }
    }.takeIf { it >= 0 }
}

/** جای یک جزء در `LazyColumn`: هر بخش روز یک سرصفحه پیش از خود دارد. */
private fun lazyIndexOf(position: Int, sections: List<DaySection>): Int {
    val section = sections.indexOfFirst { position < it.start + it.size }.coerceAtLeast(0)
    return position + section + 1
}

private fun LazyListState.isAtBottom(): Boolean {
    val info = layoutInfo
    val last = info.visibleItemsInfo.lastOrNull() ?: return true
    return last.index >= info.totalItemsCount - 1 && last.offset + last.size <= info.viewportEndOffset + 1
}

@Composable
private fun NewMessagesLine() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
        Text(
            stringResource(R.string.new_messages),
            Modifier.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
    }
}

/** دکمهٔ «پایین» وقتی کاربر بالا رفته، با شمار پیامک‌هایی که از آن پس رسیده‌اند. */
@Composable
private fun JumpToBottom(unseen: Int, modifier: Modifier, onClick: () -> Unit) {
    val label = stringResource(R.string.jump_to_bottom)
    SmallFloatingActionButton(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = label },
    ) {
        Text(if (unseen > 0) Texts.digits("↓ $unseen") else "↓")
    }
}

/** بخش یک روز در گفتگو: [size] جزء از [start]، با زمان نخستینشان. */
private data class DaySection(val start: Int, val size: Int, val firstMillis: Long)

private fun ConversationItem.endMillis(): Long = when (this) {
    is ConversationItem.Visible -> message.dateReceived
    is ConversationItem.Hidden -> messages.last().dateReceived
}

private fun ConversationItem.millis(): Long = when (this) {
    is ConversationItem.Visible -> message.dateReceived
    is ConversationItem.Hidden -> messages.first().dateReceived
}

private fun daySections(items: List<ConversationItem>, zone: ZoneId): List<DaySection> {
    val sections = mutableListOf<DaySection>()
    var start = 0
    for (index in 1..items.size) {
        val dayEnds = index == items.size ||
            !MessageGrouping.sameDay(items[index - 1].millis(), items[index].millis(), zone)
        if (dayEnds) {
            sections += DaySection(start, index - start, items[start].millis())
            start = index
        }
    }
    return sections
}

/** برای هر جزء: آیا آخرین حباب دسته‌اش است؟ فقط زیر آخرین حباب ساعت می‌آید. */
private fun runEnds(items: List<ConversationItem>, zone: ZoneId): List<Boolean> {
    fun meta(item: ConversationItem): BubbleMeta? = (item as? ConversationItem.Visible)?.message?.let {
        BubbleMeta(it.dateReceived, it.outgoing, it.address)
    }
    return items.indices.map { index ->
        val current = meta(items[index]) ?: return@map true
        val next = items.getOrNull(index + 1)?.let(::meta) ?: return@map true
        !MessageGrouping.sameRun(current, next, zone)
    }
}

/** جداکنندهٔ «امروز / دیروز / ۳ مهر» که بالای فهرست می‌چسبد (ROADMAP D3). */
@Composable
private fun DayHeader(millis: Long) {
    val label = when (MessageGrouping.label(millis, System.currentTimeMillis(), ZoneId.systemDefault())) {
        DayLabel.TODAY -> stringResource(R.string.day_today)
        DayLabel.YESTERDAY -> stringResource(R.string.day_yesterday)
        DayLabel.DATE -> Texts.dayDate(millis)
    }
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Text(
            label,
            Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun HiddenRunBar(folder: Folder, count: Int, expanded: Boolean, onToggle: () -> Unit) {
    // نوار یک‌خطی با رنگ خنثی (D43)؛ کلاهبرداری با رنگ هشدار.
    val scam = folder == Folder.SCAM
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onToggle)
            .background(
                if (scam) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            Texts.count(if (scam) R.plurals.hidden_scam_run else R.plurals.hidden_promo_run, count),
            Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(if (expanded) "▲" else "▼", style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * یک پیامک در گفتگو.
 *
 * لمس کوتاه منوی خود پیامک را باز می‌کند (کپی، اشتراک‌گذاری، حذف، «چرا
 * اینجاست؟»)، چون کاری که کاربر بیشتر می‌خواهد همین است. لمس طولانی مثل تلگرام
 * پیامک را انتخاب می‌کند، و لمس طولانیِ دوباره روی پیامکِ انتخاب‌شده، انتخاب
 * بخشی از متن را روشن می‌کند. در حالت انتخاب، لمس کوتاه هم فقط انتخاب را عوض
 * می‌کند و هیچ صفحهٔ دیگری باز نمی‌شود.
 *
 * با [pickingText] متنِ **همین حباب** دستگیرهٔ انتخاب می‌گیرد و هیچ مودالی باز
 * نمی‌شود: کاربر همان‌جا که متن را می‌بیند تکه‌اش را برمی‌دارد. تا وقتی این حال
 * روشن است، لمس روی حباب به خود متن می‌رسد نه به منو، وگرنه کشیدن دستگیره‌ها
 * ممکن نبود.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    model: AsudehViewModel,
    message: MessageEntity,
    dimmed: Boolean,
    showSender: Boolean,
    showSim: Boolean,
    showReason: Boolean,
    showClock: Boolean,
    selected: Boolean,
    selectionMode: Boolean,
    pickingText: Boolean,
    showPickHint: Boolean,
    isDefaultApp: Boolean,
    onWhy: () -> Unit,
    onDetails: () -> Unit,
    onPickText: () -> Unit,
    onDonePickingText: () -> Unit,
    onResend: () -> Unit,
    onRescue: (() -> Unit)? = null,
    lastInRun: Boolean = true,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val starredKeys by model.starredKeys.collectAsState()
    var menu by remember { mutableStateOf(false) }
    var openLink by remember { mutableStateOf<LinkSpan?>(null) }
    // روی `ScamFolder` و `Suspect` لینک شکل لینک ندارد و برگه‌اش فقط هشدار و کپی است.
    val riskyLinks = message.risk || message.folder == Folder.SCAM
    // ۱ تا ۳ ایموجی تنها: بزرگ و بی‌حباب (ROADMAP D7). پیامک مشکوک همیشه حباب دارد.
    val emojiOnly = remember(message.body) {
        message.kind == MessageEntity.KIND_SMS && !message.risk && EmojiOnly.count(message.body) != null
    }
    val optionsLabel = stringResource(if (selectionMode) R.string.a11y_select else R.string.a11y_message_options)
    val selectLabel = stringResource(if (selected) R.string.select_text else R.string.a11y_select)
    val spoken = listOfNotNull(
        Texts.sender(message.address).takeIf { !message.outgoing },
        Texts.timestamp(message.dateReceived, withClock = true),
        when (message.sendStatus) {
            SendStatus.FAILED -> stringResource(R.string.send_failed)
            SendStatus.PENDING -> stringResource(R.string.send_pending)
            SendStatus.SENT -> stringResource(R.string.sent)
            SendStatus.DELIVERED -> stringResource(R.string.delivered)
            SendStatus.NONE -> null
        },
    ).joinToString("، ")
    openLink?.let { link -> LinkSheet(link, risky = riskyLinks, onDismiss = { openLink = null }) }
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.background,
            )
            // حباب‌های یک دسته به هم نزدیک‌ترند (ROADMAP D3).
            .padding(horizontal = 12.dp, vertical = if (lastInRun) 6.dp else 1.dp),
        horizontalAlignment = if (message.outgoing) Alignment.End else Alignment.Start,
    ) {
        if (message.risk) {
            // نوار هشدار `Suspect` بالای پیامک (D46).
            Text(
                stringResource(R.string.suspect_warning),
                Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.errorContainer,
                        RoundedCornerShape(8.dp),
                    )
                    .padding(8.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        if (showSender && !message.outgoing) {
            Text(Texts.sender(message.address), style = MaterialTheme.typography.labelMedium)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = { model.toggleMessage(message) })
            }
            Box {
                val bubble = Modifier
                    .background(
                        if (emojiOnly) {
                            Color.Transparent
                        } else if (message.outgoing) {
                            LocalOutgoingBubble.current ?: MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        RoundedCornerShape(12.dp),
                    )
                Column(
                    if (pickingText) {
                        bubble.padding(12.dp)
                    } else {
                        bubble
                            .combinedClickable(
                                onClickLabel = optionsLabel,
                                onLongClickLabel = selectLabel,
                                onClick = {
                                    if (selectionMode) model.toggleMessage(message) else menu = true
                                },
                                // نگه داشتن: انتخاب. نگه داشتن روی پیامکِ انتخاب‌شده:
                                // برداشتن بخشی از متن (مثل تلگرام).
                                onLongClick = {
                                    Haptics.longPress(view)
                                    if (selected) onPickText() else model.toggleMessage(message)
                                },
                            )
                            // صفحه‌خوان پس از متن، فرستنده و زمان و وضعیت ارسال را
                            // با کلمه می‌گوید، نه با تیک (M5 در D68).
                            .semantics { stateDescription = spoken }
                            .padding(12.dp)
                    },
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (message.kind == MessageEntity.KIND_MMS) {
                        MmsContent(model, message)
                    }
                    if (message.body.isNotEmpty()) {
                        // `SelectionContainer` فقط در حال برداشتن متن دور متن
                        // می‌پیچد؛ وگرنه دستگیره‌هایش جلوی لمس حباب را می‌گرفت.
                        if (pickingText) {
                            SelectionContainer { MessageBody(message.body, dimmed) }
                        } else if (emojiOnly) {
                            Text(message.body, style = MaterialTheme.typography.displaySmall)
                        } else {
                            // D37: لینک با تشخیص خودمان لمس‌شدنی است و هرگز مستقیم باز
                            // نمی‌شود؛ اول برگه با دامنهٔ واقعی می‌آید.
                            val links = remember(message.body) { LinkGuard.spans(message.body) }
                            MessageBody(
                                message.body,
                                dimmed,
                                links = links,
                                plainLinks = riskyLinks,
                                onLink = { openLink = it },
                            )
                        }
                    }
                    // پیامک مشکوک یا کلاهبرداری تراشهٔ کپی و تماس نمی‌گیرد (D37).
                    if (!pickingText && !selectionMode && !riskyLinks) {
                        CopyChips(message.body)
                    }
                }
                MessageMenu(
                    expanded = menu,
                    message = message,
                    canDelete = isDefaultApp,
                    starred = MessageKey(message.kind, message.providerId) in starredKeys,
                    onDismiss = { menu = false },
                    onStar = { model.toggleStar(message) },
                    onRemind = { model.requestReminder(message) },
                    onCopy = { clipboard.setText(AnnotatedString(message.body)) },
                    onPickText = onPickText,
                    onShare = { shareText(context, message.body) },
                    onForward = { model.forward(message.body) },
                    onSelect = { model.toggleMessage(message) },
                    onDelete = {
                        model.toggleMessage(message)
                        model.requestDeleteSelectedMessages()
                    },
                    onWhy = onWhy,
                    onDetails = onDetails,
                )
            }
        }
        // راه بیرون آمدن، همان‌جا زیر حباب — به‌جای دکمهٔ «بستن» یک مودال.
        // راهنما فقط بار اول کنارش می‌آید.
        if (pickingText) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showPickHint) {
                    Text(
                        stringResource(R.string.select_text_hint),
                        Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                TextButton(onClick = onDonePickingText) {
                    Text(stringResource(R.string.select_text_done))
                }
            }
        }
        if (message.risk) {
            Text(stringResource(R.string.links_disabled), style = MaterialTheme.typography.labelSmall)
        }
        if (showReason && !message.outgoing) {
            Text(Texts.reason(message), style = MaterialTheme.typography.labelSmall)
        }
        // در میانهٔ یک دسته ساعت و تیک نمی‌آید، مگر چیزی باشد که نباید پنهان بماند:
        // ارسال ناموفق یا در حال ارسال، سیم یا «این تبلیغ نیست».
        val quietStatus = message.sendStatus == SendStatus.NONE || message.sendStatus == SendStatus.SENT ||
            message.sendStatus == SendStatus.DELIVERED
        val mustShow = !quietStatus || showSim || onRescue != null
        if (lastInRun || mustShow) Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // همین زمان در وصف حباب گفته شده است؛ دوباره خوانده نشود.
            Text(
                Texts.timestamp(message.dateReceived, withClock = showClock),
                Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.labelSmall,
            )
            if (showSim) {
                SimCards.slotOf(context, message.subId)?.let { slot ->
                    Text(
                        Texts.digits(stringResource(R.string.sim_label, slot)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            when (message.sendStatus) {
                // ارسال ناموفق هرگز بی‌صدا نیست.
                SendStatus.FAILED -> {
                    Text(
                        stringResource(R.string.send_failed),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = onResend) { Text(stringResource(R.string.resend)) }
                }
                SendStatus.PENDING -> Text(
                    stringResource(R.string.send_pending),
                    Modifier.clearAndSetSemantics {},
                    style = MaterialTheme.typography.labelSmall,
                )
                // یک تیک: فرستاده شد. دو تیک: به گیرنده رسید (D53).
                SendStatus.SENT -> Tick(SENT_TICK, dim = true)
                SendStatus.DELIVERED -> Tick(DELIVERED_TICK, dim = false)
                SendStatus.NONE -> Unit
            }
            if (onRescue != null) {
                TextButton(onClick = onRescue) { Text(stringResource(R.string.rescue)) }
            }
        }
    }
}

/** متن پیامک هرگز تغییر نمی‌کند: نه ارقامش و نه چیز دیگر (D50). */
@Composable
private fun MessageBody(
    body: String,
    dimmed: Boolean,
    links: List<LinkSpan> = emptyList(),
    plainLinks: Boolean = false,
    onLink: (LinkSpan) -> Unit = {},
) {
    val linkStyle = TextLinkStyles(
        style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
    )
    // متن نمایش‌داده‌شده دست نمی‌خورد (D50)؛ فقط بازهٔ لینک‌ها لمس‌شدنی می‌شود.
    val text = if (links.isEmpty()) {
        AnnotatedString(body)
    } else {
        buildAnnotatedString {
            append(body)
            for (link in links) {
                addLink(
                    LinkAnnotation.Clickable(
                        tag = link.openUrl,
                        styles = if (plainLinks) null else linkStyle,
                        linkInteractionListener = { onLink(link) },
                    ),
                    link.start,
                    link.end,
                )
            }
        }
    }
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (dimmed) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    )
}

/** شمار نویسه و تکهٔ پیامک در حال نوشتن (ROADMAP D2). */
@Composable
private fun SmsCounter(draft: String) {
    val length = remember(draft) { SmsLength.of(draft) }
    Text(
        Texts.digits(
            stringResource(R.string.sms_counter, length.used, length.capacity, length.segments),
        ),
    )
}

/**
 * تراشه‌های «کپی» برای رمز یکبار، شمارهٔ کارت، شبا و تلفن، و «تماس» برای تلفن
 * (ROADMAP D1). متن پیامک دست نمی‌خورد (D50)؛ کپی از راه
 * [LatinDigitsClipboard] با ارقام لاتین است (ADR-0013). «تماس» فقط شماره‌گیر را
 * باز می‌کند (`ACTION_DIAL`) و مجوزی نمی‌خواهد.
 */
@Composable
private fun CopyChips(body: String) {
    val numbers = remember(body) { CopyableNumbers.find(body) }
    val otp = remember(body, numbers) {
        OtpCode.extract(body)?.takeIf { code -> numbers.none { code in it.value } }
    }
    if (otp == null && numbers.isEmpty()) return
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        otp?.let { code ->
            AssistChip(
                onClick = { clipboard.setText(AnnotatedString(code)) },
                label = { Text(stringResource(R.string.chip_copy_code)) },
            )
        }
        for (number in numbers) {
            val label = when (number.kind) {
                CopyKind.CARD -> R.string.chip_copy_card
                CopyKind.SHEBA -> R.string.chip_copy_sheba
                CopyKind.PHONE -> R.string.chip_copy_phone
            }
            AssistChip(
                onClick = { clipboard.setText(AnnotatedString(number.value)) },
                label = { Text(stringResource(label)) },
            )
            if (number.kind == CopyKind.PHONE) {
                AssistChip(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${number.value}")))
                        }
                    },
                    label = { Text(stringResource(R.string.chip_call)) },
                )
            }
        }
    }
}

/**
 * برگهٔ لینک (D37، PARITY §ب-۷): دامنهٔ واقعی را پیش از باز کردن نشان می‌دهد.
 * پیش‌نمایش لینک هرگز نداریم (`NoNet`). برای پیامک مشکوک یا کلاهبرداری فقط
 * هشدار و «کپی» دارد و مرورگر را باز نمی‌کند.
 */
@Composable
private fun LinkSheet(link: LinkSpan, risky: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ltr = TextStyle(textDirection = TextDirection.Ltr)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (risky) R.string.link_risky_title else R.string.link_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.link_real_domain), style = MaterialTheme.typography.labelMedium)
                Text(link.realHost, style = MaterialTheme.typography.titleMedium.merge(ltr))
                Text(
                    link.text,
                    style = MaterialTheme.typography.bodySmall.merge(ltr),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (link.deceptive) {
                    Text(stringResource(R.string.link_deceptive), color = MaterialTheme.colorScheme.error)
                }
                if (risky) {
                    Text(stringResource(R.string.link_risky_body), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (risky) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
            } else {
                TextButton(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.openUrl))) }
                        onDismiss()
                    },
                ) { Text(stringResource(R.string.link_open)) }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    clipboard.setText(AnnotatedString(link.text))
                    onDismiss()
                },
            ) { Text(stringResource(R.string.link_copy)) }
        },
    )
}

/**
 * وضعیت ارسال، به‌صورت تیک. صفحه‌خوان خود تیک را نمی‌خواند؛ وضعیت با کلمه در
 * وصف حباب (`stateDescription`) گفته می‌شود.
 */
@Composable
private fun Tick(glyph: String, dim: Boolean) {
    Text(
        glyph,
        Modifier.clearAndSetSemantics {},
        style = MaterialTheme.typography.labelSmall,
        color = if (dim) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.primary
        },
    )
}

/** یک تیک برای «فرستاده شد» و دو تیک برای «تحویل شد». */
private const val SENT_TICK = "✓"
private const val DELIVERED_TICK = "✓✓"

/**
 * منوی خود پیامک، روی لمس کوتاه. فوروارد و حذف هم اینجا هستند و هم روی نوار
 * بالا در حالت انتخاب، چون کاربر هر دو راه را امتحان می‌کند.
 */
@Composable
private fun MessageMenu(
    expanded: Boolean,
    message: MessageEntity,
    canDelete: Boolean,
    starred: Boolean,
    onDismiss: () -> Unit,
    onStar: () -> Unit,
    onRemind: () -> Unit,
    onCopy: () -> Unit,
    onPickText: () -> Unit,
    onShare: () -> Unit,
    onForward: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onWhy: () -> Unit,
    onDetails: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (message.body.isNotEmpty()) {
            MessageMenuItem(stringResource(R.string.copy_message)) {
                onDismiss()
                onCopy()
            }
            MessageMenuItem(stringResource(R.string.select_text)) {
                onDismiss()
                onPickText()
            }
            MessageMenuItem(stringResource(R.string.forward)) {
                onDismiss()
                onForward()
            }
            MessageMenuItem(stringResource(R.string.share_message)) {
                onDismiss()
                onShare()
            }
        }
        MessageMenuItem(stringResource(if (starred) R.string.unstar else R.string.star)) {
            onDismiss()
            onStar()
        }
        MessageMenuItem(stringResource(R.string.remind_me)) {
            onDismiss()
            onRemind()
        }
        MessageMenuItem(stringResource(R.string.select)) {
            onDismiss()
            onSelect()
        }
        // حذف از provider فقط برای اپ پیش‌فرض ممکن است.
        if (canDelete) {
            MessageMenuItem(stringResource(R.string.delete)) {
                onDismiss()
                onDelete()
            }
        }
        if (!message.outgoing) {
            MessageMenuItem(stringResource(R.string.why_here)) {
                onDismiss()
                onWhy()
            }
        }
        MessageMenuItem(stringResource(R.string.message_details)) {
            onDismiss()
            onDetails()
        }
    }
}

/** یک گزینه در منوی پیامک. */
@Composable
private fun MessageMenuItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text) }, onClick = onClick)
}

/**
 * یک پیامک زمان‌بندی‌شده، زیر آخرین پیام گفتگو. تا وقتی فرستاده نشده، فقط
 * همین‌جاست: در Telephony Provider نوشته نمی‌شود، چون هنوز پیامکی نیست
 * (ADR-0011).
 */
@Composable
private fun ScheduledRow(
    message: ScheduledMessageEntity,
    enabled: Boolean,
    onCancel: () -> Unit,
    onSendNow: () -> Unit,
) {
    val missed = message.state == ScheduleState.MISSED
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Column(
            Modifier
                .background(
                    if (missed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    RoundedCornerShape(12.dp),
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                if (missed) stringResource(R.string.schedule_missed) else Texts.scheduledFor(message.sendAt),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(message.body, style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.schedule_cancel)) }
            TextButton(onClick = onSendNow, enabled = enabled) {
                Text(stringResource(R.string.schedule_send_now))
            }
        }
    }
}

/** برگهٔ «چرا اینجاست؟» با دکمه‌های `Rescue` و `Block` (D44). */
@Composable
private fun ReasonSheet(
    message: MessageEntity,
    isAdLine: Boolean,
    onDismiss: () -> Unit,
    onRescue: () -> Unit,
    onBlock: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.why_here)) },
        text = {
            Column {
                Text(Texts.reason(message))
                if (message.suggestMove) {
                    Text(
                        stringResource(R.string.reason_suggest_move),
                        Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text(
                    "${Texts.folderName(message.folder)} · ${Texts.sender(message.address)}",
                    style = MaterialTheme.typography.labelMedium,
                )
                if (isAdLine) {
                    Text(stringResource(R.string.unsub), style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            if (message.outgoing || message.isGroup) {
                Unit
            } else if (message.folder != Folder.INBOX) {
                TextButton(onClick = onRescue) { Text(stringResource(R.string.rescue)) }
            } else {
                TextButton(onClick = onBlock) { Text(stringResource(R.string.block)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/**
 * «جزئیات پیامک»: زمان دقیق ارسال و دریافت (بدون خلاصه شدن به فقط-ساعت)، سیم
 * فرستنده یا گیرنده، و نوع پیامک. همهٔ این‌ها روی `MessageEntity` هست؛ اینجا
 * فقط یک‌جا نشانشان می‌دهد.
 */
@Composable
private fun DetailsDialog(message: MessageEntity, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val slot = remember(message.subId) { SimCards.slotOf(context, message.subId) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.message_details)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val typeLabel = stringResource(
                    if (message.kind == MessageEntity.KIND_MMS) R.string.details_type_mms else R.string.details_type_sms,
                )
                DetailRow(stringResource(R.string.details_type), typeLabel)
                DetailRow(stringResource(R.string.details_sent_at), Texts.exactTimestamp(message.date))
                DetailRow(stringResource(R.string.details_received_at), Texts.exactTimestamp(message.dateReceived))
                if (slot != null) {
                    val simLabel = Texts.digits(stringResource(R.string.sim_label, slot))
                    DetailRow(stringResource(R.string.details_sim), simLabel)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** «اشتراک‌گذاری» متن پیامک با اپ‌های دیگر؛ خود اپ چیزی نمی‌فرستد. */
private fun shareText(context: android.content.Context, text: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
    runCatching { context.startActivity(Intent.createChooser(send, null)) }
}
