package com.lumi.features.lumi

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.component.SelectChip
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.ChatMessage
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiState

@Composable
fun LumiScreen(
    onOpenHelp: () -> Unit = {},
    viewModel: LumiViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf(0) }

    when (screen) {
        1 -> ConversationBody(
            state = state,
            onSend = viewModel::send,
            onBack = { screen = 0 },
            onKeepMemory = viewModel::keepMemory,
            onDismissMemory = viewModel::dismissMemory,
            onForgetMemory = viewModel::forgetMemory,
            onCloseMemoryList = viewModel::closeMemoryList,
            onOpenHelp = onOpenHelp
        )
        2 -> NotificationSettingsBody(
            state = state,
            onEnable = viewModel::setCheckInsEnabled,
            onToggleSlot = viewModel::toggleSlot,
            onPrivacy = viewModel::setLockScreenPrivate,
            onAdaptive = viewModel::setAdaptive,
            onAi = viewModel::setAiReplies,
            onBack = { screen = 0 }
        )
        else -> LumiHomeBody(
            state = state,
            onStart = { screen = 1 },
            onTopic = { topic ->
                viewModel.send(topic)
                screen = 1
            },
            onSettings = { screen = 2 },
            onOpenHelp = onOpenHelp
        )
    }
}

/** The notification settings, reachable on their own from Settings. */
@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    viewModel: LumiViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NotificationSettingsBody(
        state = state,
        onEnable = viewModel::setCheckInsEnabled,
        onToggleSlot = viewModel::toggleSlot,
        onPrivacy = viewModel::setLockScreenPrivate,
        onAdaptive = viewModel::setAdaptive,
        onAi = viewModel::setAiReplies,
        onBack = onBack
    )
}

/** Screen 20: the companion destination. */
@Composable
fun LumiHomeBody(
    state: LumiUiState,
    onStart: () -> Unit,
    onTopic: (String) -> Unit,
    onSettings: () -> Unit = {},
    onOpenHelp: () -> Unit = {}
) {
    val strings = LocalLumiStrings.current
    val topics = remember(state.language) { topicsFor(state.language) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        LumiRobot(
            state = state.robotState,
            size = 150.dp,
            palette = com.lumi.core.designsystem.component.robotPaletteFor(state.robotColor),
            accessory = com.lumi.core.designsystem.component.robotAccessoryFor(state.robotAccessory),
                    outfit = com.lumi.core.designsystem.component.robotOutfitFor(state.robotOutfit)
        )
        Spacer(Modifier.height(10.dp))
        Text(text = strings.tabLumi, style = MaterialTheme.typography.headlineSmall)
        LumiTextButton(text = strings.notifOpen, onClick = onSettings)
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (state.messages.isEmpty()) {
                strings.chatEmpty
            } else {
                // A line said before she switched language is shown in the one she is in now.
                com.lumi.domain.usecase.ReplyBank.localised(state.messages.last().text, state.language)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        LumiPrimaryButton(text = strings.chatStart, onClick = onStart, modifier = Modifier.fillMaxWidth())
        LumiTextButton(
            text = if (state.language == Language.ARABIC) "محتاجة مساعدة؟" else "Need help now?",
            onClick = onOpenHelp
        )
        Spacer(Modifier.height(16.dp))

        LumiCard {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = strings.chatTopicsTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                topics.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { topic ->
                            Box(modifier = Modifier.weight(1f)) {
                                SelectChip(
                                    text = topic,
                                    selected = false,
                                    onClick = { onTopic(topic) }
                                )
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (state.messages.isNotEmpty()) {
            LumiCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(text = strings.chatToday, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    state.messages.takeLast(3).forEach { message ->
                        Text(
                            text = (if (message.fromLumi) strings.appName + ": " else "") +
                                com.lumi.domain.usecase.ReplyBank.localised(message.text, state.language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}

/** Screen 21: the conversation itself. */
@Composable
fun ConversationBody(
    state: LumiUiState,
    onSend: (String) -> Unit,
    onBack: () -> Unit,
    onKeepMemory: () -> Unit = {},
    onDismissMemory: () -> Unit = {},
    onForgetMemory: (String) -> Unit = {},
    onCloseMemoryList: () -> Unit = {},
    onOpenHelp: () -> Unit = {}
) {
    val strings = LocalLumiStrings.current
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.typing) {
        val last = state.messages.size + if (state.typing) 1 else 0
        if (last > 0) listState.animateScrollToItem((last - 1).coerceAtLeast(0))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ChatHeader(state = state, onBack = onBack)
        // One tap to the fixed help block, beside every conversation, whatever she typed.
        LumiTextButton(
            text = if (state.language == Language.ARABIC) "محتاجة مساعدة؟" else "Need help now?",
            onClick = onOpenHelp,
            modifier = Modifier.padding(start = 12.dp)
        )

        if (state.messages.isEmpty() && !state.typing) {
            // weight, not fillMaxSize: inside this column a full-size child takes the whole
            // height and pushes the input row out of the screen, where the tab bar covers it.
            EmptyChat(state = state, onSend = onSend, modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item { DaySeparator(text = strings.chatToday) }
                itemsIndexed(state.messages) { index, message ->
                    val previous = state.messages.getOrNull(index - 1)
                    val next = state.messages.getOrNull(index + 1)
                    ChatBubble(
                        message = message,
                        firstOfRun = previous == null || previous.fromLumi != message.fromLumi,
                        lastOfRun = next == null || next.fromLumi != message.fromLumi,
                        language = state.language
                    )
                }
                if (state.typing) {
                    item { TypingBubble(state = state.robotState) }
                }
            }
        }

        if (state.quickReplies.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.quickReplies.forEach { reply ->
                    SelectChip(text = reply, selected = false, onClick = { onSend(reply) })
                }
            }
        }

        // A fact waiting for her tap. Nothing is stored until she keeps it.
        state.pendingMemory?.let { draftToKeep ->
            Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                com.lumi.features.home.MemoryConfirmCard(
                    draft = draftToKeep,
                    language = state.language,
                    onKeep = onKeepMemory,
                    onDismiss = onDismissMemory
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(strings.chatPlaceholder) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (draft.isNotBlank()) {
                        onSend(draft)
                        draft = ""
                    }
                })
            )
            Spacer(Modifier.width(8.dp))
            LumiPrimaryButton(
                text = strings.chatSend,
                onClick = {
                    if (draft.isNotBlank()) {
                        onSend(draft)
                        draft = ""
                    }
                }
            )
        }
    }

    // «انسي ده» opens the list itself. She deletes; Lumi never guesses.
    if (state.memoryListOpen) {
        androidx.compose.ui.window.Dialog(onDismissRequest = onCloseMemoryList) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background
            ) {
                MemoryListHost(
                    language = state.language,
                    onBack = onCloseMemoryList,
                    onForget = onForgetMemory
                )
            }
        }
    }
}

/** The list, with its own view model, so the chat screen does not carry memory state. */
@Composable
private fun MemoryListHost(
    language: Language,
    onBack: () -> Unit,
    onForget: (String) -> Unit
) {
    val viewModel: com.lumi.features.home.MemoryViewModel =
        androidx.hilt.navigation.compose.hiltViewModel()
    val records by viewModel.records.collectAsStateWithLifecycle()
    com.lumi.features.home.MemoryContent(
        records = records,
        language = language,
        onBack = onBack,
        onDelete = { id ->
            onForget(id)
            viewModel.forget(id)
        },
        onClearAll = { viewModel.forgetAll() }
    )
}

/** Who she is talking to, and that Lumi is there. */
@Composable
private fun ChatHeader(state: LumiUiState, onBack: () -> Unit) {
    val strings = LocalLumiStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LumiTextButton(text = strings.backLabel, onClick = onBack)
        Spacer(Modifier.width(4.dp))
        LumiRobot(
            state = state.robotState,
            size = 40.dp,
            palette = com.lumi.core.designsystem.component.robotPaletteFor(state.robotColor),
            accessory = com.lumi.core.designsystem.component.robotAccessoryFor(state.robotAccessory),
                    outfit = com.lumi.core.designsystem.component.robotOutfitFor(state.robotOutfit)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = strings.tabLumi,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = strings.chatHereWithYou,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DaySeparator(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

/** Nothing said yet: the robot, one line, and three ways in. */
@Composable
private fun EmptyChat(
    state: LumiUiState,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalLumiStrings.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            // The opening lines are taller than a small phone's space between the header and the
            // input, so they scroll rather than push the input down.
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LumiRobot(
            state = LumiState.GREETING,
            size = 150.dp,
            palette = com.lumi.core.designsystem.component.robotPaletteFor(state.robotColor),
            accessory = com.lumi.core.designsystem.component.robotAccessoryFor(state.robotAccessory),
                    outfit = com.lumi.core.designsystem.component.robotOutfitFor(state.robotOutfit)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = strings.chatEmptyTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = strings.chatEmptyBody,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        topicsFor(state.language).take(3).forEach { topic ->
            SelectChip(text = topic, selected = false, onClick = { onSend(topic) })
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    firstOfRun: Boolean,
    lastOfRun: Boolean,
    /** The language the app is in now, so a line said in the other one is shown translated. */
    language: com.lumi.domain.model.Language
) {
    val mine = !message.fromLumi
    val time = remember(message.atMillis) {
        java.time.format.DateTimeFormatter.ofPattern("HH:mm")
            .format(java.time.Instant.ofEpochMilli(message.atMillis).atZone(java.time.ZoneId.systemDefault()))
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = if (firstOfRun) 8.dp else 0.dp),
        horizontalArrangement = if (message.fromLumi) Arrangement.Start else Arrangement.End,
        verticalAlignment = Alignment.Bottom
    ) {
        if (message.fromLumi) {
            if (lastOfRun) {
                LumiRobot(state = message.state, size = 26.dp)
                Spacer(Modifier.width(6.dp))
            } else {
                Spacer(Modifier.width(32.dp))
            }
        }
        Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = if (message.fromLumi && !firstOfRun) 6.dp else 20.dp,
                    topEnd = if (mine && !firstOfRun) 6.dp else 20.dp,
                    bottomStart = if (message.fromLumi && !lastOfRun) 6.dp else 20.dp,
                    bottomEnd = if (mine && !lastOfRun) 6.dp else 20.dp
                ),
                color = if (message.fromLumi) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.primaryContainer,
                border = if (message.fromLumi) androidx.compose.foundation.BorderStroke(
                    1.dp, MaterialTheme.colorScheme.surfaceVariant
                ) else null
            ) {
                com.lumi.core.designsystem.component.DialableText(
                    text = com.lumi.domain.usecase.ReplyBank.localised(message.text, language),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
            if (lastOfRun) {
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                )
            }
        }
    }
}

/** Lumi is writing: three dots that move, in her own bubble. */
@Composable
private fun TypingBubble(state: LumiState) {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        LumiRobot(state = state, size = 26.dp)
        Spacer(Modifier.width(6.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(
                1.dp, MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                repeat(3) { index ->
                    val alpha by transition.animateFloat(
                        initialValue = 0.25f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(600),
                            repeatMode = RepeatMode.Reverse,
                            initialStartOffset = StartOffset(index * 150)
                        ),
                        label = "dot$index"
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha))
                    )
                }
            }
        }
    }
}

private fun topicsFor(language: Language): List<String> = if (language == Language.ARABIC) {
    listOf(
        "محتاجة حنية",
        "ساعديني أفهم الأعراض",
        "اقترحي أكل",
        "اقترحي مشروب",
        "مش قادرة أنام",
        "حاسة إن كل حاجة كتير",
        "عايزة أتكلم بس",
        "مفاجأة صغيرة"
    )
} else {
    listOf(
        "I need some comfort",
        "Help me understand my symptoms",
        "Recommend something to eat",
        "Recommend something to drink",
        "I can't sleep",
        "I feel overwhelmed",
        "I just want to talk",
        "Give me a little surprise"
    )
}

/** Renders the Lumi home from a fixed state, for screenshots and previews. */
@Composable
fun LumiHomePreview(state: LumiUiState) {
    LumiHomeBody(state = state, onStart = {}, onTopic = {})
}

/** Renders the conversation from a fixed state, for screenshots and previews. */
@Composable
fun LumiConversationPreview(state: LumiUiState) {
    ConversationBody(state = state, onSend = {}, onBack = {})
}

/** Screen 24: how Lumi is allowed to start conversations. */
@Composable
fun NotificationSettingsBody(
    state: LumiUiState,
    onEnable: (Boolean) -> Unit,
    onToggleSlot: (com.lumi.domain.model.CheckInTime) -> Unit,
    onPrivacy: (Boolean) -> Unit,
    onAdaptive: (Boolean) -> Unit,
    onAi: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalLumiStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = strings.notifTitle, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.weight(1f))
            LumiTextButton(text = strings.backLabel, onClick = onBack)
        }
        Spacer(Modifier.height(8.dp))

        SettingSwitch(
            title = strings.notifEnable,
            body = null,
            checked = state.checkInsEnabled,
            onChange = onEnable
        )

        Spacer(Modifier.height(12.dp))
        LumiCard {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = strings.notifTimes, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                com.lumi.domain.model.CheckInTime.entries.forEach { slot ->
                    val label = when (slot) {
                        com.lumi.domain.model.CheckInTime.MORNING -> strings.scheduleMorning
                        com.lumi.domain.model.CheckInTime.AFTERNOON -> strings.scheduleAfternoon
                        com.lumi.domain.model.CheckInTime.EVENING -> strings.scheduleEvening
                    }
                    SettingSwitch(
                        title = label,
                        body = null,
                        checked = slot in state.checkInSlots && state.checkInsEnabled,
                        enabled = state.checkInsEnabled,
                        onChange = { onToggleSlot(slot) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.notifQuiet + ": " + strings.notifQuietValue,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        LumiCard {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingSwitch(
                    title = strings.notifPrivacy,
                    body = strings.notifPrivacyBody,
                    checked = state.lockScreenPrivate,
                    onChange = onPrivacy
                )
                Spacer(Modifier.height(12.dp))
                SettingSwitch(
                    title = strings.notifAdaptive,
                    body = strings.notifAdaptiveBody,
                    checked = state.adaptiveCheckIns,
                    onChange = onAdaptive
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        LumiCard {
            SettingSwitch(
                title = strings.notifAi,
                body = strings.notifAiBody,
                checked = state.aiRepliesEnabled,
                onChange = onAi
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    body: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (body != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        androidx.compose.material3.Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onChange
        )
    }
}

/** Renders screen 24 from a fixed state, for screenshots and previews. */
@Composable
fun NotificationSettingsPreview(state: LumiUiState) {
    NotificationSettingsBody(
        state = state,
        onEnable = {},
        onToggleSlot = {},
        onPrivacy = {},
        onAdaptive = {},
        onAi = {},
        onBack = {}
    )
}
