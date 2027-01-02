package com.lumi.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumi.core.common.LumiDates
import com.lumi.core.designsystem.component.EstimateBadge
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiPrimaryButton
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.component.LumiSecondaryButton
import com.lumi.core.designsystem.component.SelectChip
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.model.CyclePhase
import com.lumi.domain.model.EstimateConfidence
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiState
import com.lumi.domain.model.Mood
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun HomeScreen(
    onOpenAccount: () -> Unit = {},
    onOpenCheckIn: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    /** "Take care of me" opens the real breathing screen, not a dialog telling her to breathe. */
    onOpenBreathing: () -> Unit = {},
    onShareLastCrash: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extra by viewModel.extra.collectAsStateWithLifecycle()
    HomeBody(
        state = state,
        extra = extra,
        onSetLumiState = viewModel::setLumiState,
        onSaveMood = viewModel::saveMood,
        onTalk = viewModel::talk,
        onSignOut = viewModel::signOut,
        onDeleteAccount = viewModel::deleteAccount,
        onAddLastPeriodStart = viewModel::addLastPeriodStart,
        onSetPhoto = viewModel::setPhoto,
        onSetOverlay = viewModel::setOverlayEnabled,
        onOpenCheckIn = onOpenCheckIn,
        onOpenAccount = onOpenAccount,
        onOpenHelp = onOpenHelp,
        onOpenSearch = onOpenSearch,
        onOpenSettings = onOpenSettings,
        onOpenBreathing = onOpenBreathing,
        onShareLastCrash = onShareLastCrash
    )
}

/** Renders the Home screen from a fixed state, for screenshots and previews. */
@Composable
fun HomePreview(state: HomeUiState, extra: HomeViewModel.Extra = HomeViewModel.Extra()) {
    HomeBody(
        state = state,
        extra = extra,
        onSetLumiState = {},
        onSaveMood = {},
        onTalk = {},
        onSignOut = {},
        onDeleteAccount = {},
        onAddLastPeriodStart = {},
        onSetPhoto = {},
        onSetOverlay = {},
        onOpenCheckIn = {},
        onOpenAccount = {},
        onOpenHelp = {},
        onOpenSearch = {},
        onOpenSettings = {},
        onOpenBreathing = {},
        onShareLastCrash = {}
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HomeBody(
    state: HomeUiState,
    extra: HomeViewModel.Extra,
    onSetLumiState: (LumiState) -> Unit,
    onSaveMood: (Mood) -> Unit,
    onTalk: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onAddLastPeriodStart: (java.time.LocalDate) -> Unit,
    onSetPhoto: (String?) -> Unit,
    onSetOverlay: (Boolean) -> Unit,
    onOpenCheckIn: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenBreathing: () -> Unit = {},
    onShareLastCrash: () -> Unit = {}
) {
    val strings = LocalLumiStrings.current
    val locale = if (state.language == Language.ARABIC) Locale("ar") else Locale.ENGLISH

    val forcedRobotState = com.lumi.core.common.screenshot.ScreenshotOverrides.robotState
    var showTalk by remember { mutableStateOf(false) }
    var showPeriodDialog by remember { mutableStateOf(false) }
    var showAccount by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        // If the app closed on her, this is the first thing she sees and the last thing she has to
        // hunt for. It disappears once she sends it or clears it.
        if (state.crashWaiting) {
            LumiCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                Column {
                    Text(
                        text = if (state.language == Language.ARABIC) {
                            "التطبيق قفل قبل كده"
                        } else {
                            "The app closed earlier"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (state.language == Language.ARABIC) {
                            "في تفاصيل محفوظة على التليفون. هتشوفيها الأول قبل ما تتبعت."
                        } else {
                            "There are details saved on this phone. You'll see the file before anything is sent."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LumiSecondaryButton(
                        text = if (state.language == Language.ARABIC) "شوفي التفاصيل" else "See the details",
                        onClick = onShareLastCrash,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Offline is a state, not a failure: everything here works, and the account copy catches up.
        if (!state.online) {
            LumiCard {
                Column {
                    Text(
                        text = if (state.language == com.lumi.domain.model.Language.ARABIC) {
                            "مفيش نت دلوقتي"
                        } else {
                            "No connection right now"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (state.language == com.lumi.domain.model.Language.ARABIC) {
                            "أنا هنا! التسجيل والوصفات المحفوظة بيشتغلوا من غير نت."
                        } else {
                            "I'm still here! Your tracking and saved recipes work without internet."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(14.dp))
        val greeting = when (state.partOfDay) {
            0 -> strings.goodMorning
            1 -> strings.goodAfternoon
            else -> strings.goodEvening
        }
        val name = state.userName?.trim().orEmpty()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // Her greeting style, in her words: gentle says her name, short says only the
                // time of day, friendly asks how she is. Nothing here counts her days.
                val greetingLine = when (state.greetingStyle) {
                    "short" -> greeting
                    "playful" -> if (name.isEmpty()) {
                        if (state.language == Language.ARABIC) "$greeting، إزيك النهاردة؟" else "$greeting, how are you today?"
                    } else {
                        if (state.language == Language.ARABIC) "$greeting، $name. إزيك النهاردة؟" else "$greeting, $name. How are you today?"
                    }
                    else -> if (name.isEmpty()) greeting else "$greeting, $name"
                }
                Text(
                    text = greetingLine,
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = com.lumi.core.common.LumiDates.formatMonthDay(
                        java.time.LocalDate.now(),
                        locale
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val photo = remember(state.photoThumb) {
                state.photoThumb?.let { encoded ->
                    runCatching {
                        val bytes = android.util.Base64.decode(encoded, android.util.Base64.NO_WRAP)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    }.getOrNull()
                }
            }
            androidx.compose.material3.IconButton(onClick = { showAccount = true }) {
                if (photo != null) {
                    Image(
                        bitmap = photo,
                        contentDescription = strings.authName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                    )
                } else {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = strings.authSignIn,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // Lumi hero
        LumiCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LumiRobot(
                    state = forcedRobotState ?: state.lumiState,
                    size = 150.dp,
                    palette = com.lumi.core.designsystem.component.robotPaletteFor(state.robotColor),
                    accessory = com.lumi.core.designsystem.component.robotAccessoryFor(state.robotAccessory),
                    outfit = com.lumi.core.designsystem.component.robotOutfitFor(state.robotOutfit)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = strings.lumiHello,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                LumiPrimaryButton(
                    text = strings.talkToLumi,
                    onClick = {
                        onSetLumiState(LumiState.GREETING)
                        showTalk = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Cycle estimate
        LumiCard {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = strings.cycleCardTitle, style = MaterialTheme.typography.titleLarge)
                    if (state.estimate.hasData) EstimateBadge(strings.estimateOnly)
                }
                Spacer(Modifier.height(10.dp))
                if (!state.estimate.hasData) {
                    Text(text = strings.noDataTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.noDataBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val days = state.estimate.daysUntilNext?.toInt() ?: 0
                    Text(
                        text = if (state.estimate.isLate) strings.lateBy(days) else strings.expectedIn(days),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    val windowStart = state.estimate.windowStart
                    val windowEnd = state.estimate.windowEnd
                    if (windowStart != null && windowEnd != null) {
                        // Her cycles disagree, so the screen gives a window rather than pretending
                        // to know the day.
                        Text(
                            text = if (state.language == Language.ARABIC) {
                                "بين ${LumiDates.formatShort(windowStart, locale)} و ${LumiDates.formatShort(windowEnd, locale)}"
                            } else {
                                "Between ${LumiDates.formatShort(windowStart, locale)} and ${LumiDates.formatShort(windowEnd, locale)}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.estimate.nextPeriodStart?.let { next ->
                            Text(
                                text = LumiDates.formatFull(next, locale),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (state.estimate.confidence) {
                            EstimateConfidence.BASED_ON_HISTORY -> strings.confidenceHistory(state.estimate.cyclesUsed)
                            EstimateConfidence.ROUGH -> strings.confidenceRough()
                            EstimateConfidence.NONE -> strings.estimateOnly
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (state.estimate.phase == CyclePhase.MENSTRUAL) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = phaseLabel(state.estimate.phase, strings),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    // A rolled-forward date from an old record says so, in the same place the date
                    // is: an unqualified prediction built on a period she stopped recording is the
                    // worst version of this bug.
                    if (state.estimate.staleRecord) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.language == Language.ARABIC) {
                                "آخر تسجيل عندك قديم، فالتاريخ ده تقدير تقريبي وممكن يكون بعيد."
                            } else {
                                "Your last record is old, so this date is a rough guess and may be off."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    state.estimate.pmsWindowStart?.let { pms ->
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.pmsAround(LumiDates.formatShort(pms, locale)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.todayMood?.let { strings.checkInDone(moodLabel(it, strings)) }
                        ?: strings.checkInPending,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                LumiSecondaryButton(
                    text = strings.addLastPeriod,
                    onClick = { showPeriodDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.estimateNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Quick check-in
        LumiCard {
            Column {
                Text(text = strings.checkInTitle, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 3
                ) {
                    Mood.entries.forEach { mood ->
                        SelectChip(
                            text = moodLabel(mood, strings),
                            selected = state.todayMood == mood,
                            onClick = { onSaveMood(mood) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                LumiTextButton(
                    text = strings.checkInOpenFull,
                    onClick = onOpenCheckIn,
                    modifier = Modifier.fillMaxWidth()
                )
                if (extra.checkInSaved) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = strings.checkInSaved,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Suggestion
        state.suggestion?.let { item ->
            LumiCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                Column {
                    Text(text = strings.suggestionTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.title(state.language),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${item.totalMinutes} ${strings.nourishMinutes}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.why(state.language),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    state.suggestionReason?.let { reason ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = strings.selfCareToday,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        LumiCard {
            Column {
                Text(text = strings.takeCare, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.careQuickBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                LumiSecondaryButton(
                    text = strings.careQuickCta,
                    onClick = onOpenBreathing,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        LumiTextButton(
            text = if (state.language == com.lumi.domain.model.Language.ARABIC) "الإعدادات" else "Settings",
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth()
        )

        LumiTextButton(
            text = if (state.language == com.lumi.domain.model.Language.ARABIC) "دوّري على حاجة" else "Search",
            onClick = onOpenSearch,
            modifier = Modifier.fillMaxWidth()
        )

        // A door that does not depend on her wording: quiet, always here, one tap to the fixed
        // help block for the country the phone is in.
        LumiTextButton(
            text = if (state.language == com.lumi.domain.model.Language.ARABIC) {
                "محتاجة مساعدة؟"
            } else {
                "Need help now?"
            },
            onClick = onOpenHelp,
            modifier = Modifier.fillMaxWidth()
        )

        // The navigation bar is drawn by the shell; this keeps the last card clear of it.
        Spacer(Modifier.height(96.dp))
    }

    if (showTalk) {
        ModalBottomSheet(
            onDismissRequest = { showTalk = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            TalkSheet(
                messages = extra.messages,
                onSend = onTalk,
                lumiState = state.lumiState,
                language = state.language,
                robotColor = state.robotColor,
                robotAccessory = state.robotAccessory
            )
        }
    }

    // The account is its own screen now, not a sheet. Navigating happens in an effect, not during
    // composition: writing state while the UI is being built is how a screen crashes on redraw.
    androidx.compose.runtime.LaunchedEffect(showAccount) {
        if (showAccount) {
            showAccount = false
            onOpenAccount()
        }
    }

    if (showPeriodDialog) {
        PeriodDialog(
            onDismiss = { showPeriodDialog = false },
            onConfirm = { date ->
                onAddLastPeriodStart(date)
                showPeriodDialog = false
            }
        )
    }
}

@Composable
private fun TalkSheet(
    messages: List<com.lumi.domain.model.LumiMessage>,
    onSend: (String) -> Unit,
    lumiState: LumiState,
    language: Language,
    robotColor: String = "default",
    robotAccessory: String = "none",
    robotOutfit: String = "none"
) {
    val strings = LocalLumiStrings.current
    var input by remember { mutableStateOf("") }
    Column(modifier = Modifier.padding(20.dp)) {
        Text(text = strings.lumiSheetTitle, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            text = strings.lumiOfflineNote,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            LumiRobot(
                state = lumiState,
                size = 120.dp,
                palette = com.lumi.core.designsystem.component.robotPaletteFor(robotColor),
                accessory = com.lumi.core.designsystem.component.robotAccessoryFor(robotAccessory),
                outfit = com.lumi.core.designsystem.component.robotOutfitFor(robotOutfit)
            )
        }
        messages.takeLast(3).forEach { message ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = message.text(language),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.medium)
                    .padding(12.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            placeholder = { Text(strings.sayAnything) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        )
        Spacer(Modifier.height(12.dp))
        LumiPrimaryButton(
            text = strings.send,
            onClick = {
                if (input.isNotBlank()) {
                    onSend(input)
                    input = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))
    }
}

/** Renders the account sheet from a fixed state, for screenshots and previews. */
@Composable
fun HomeAccountSheetPreview(overlayEnabled: Boolean) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AccountSheet(
            name = "Nour",
            hasPhoto = false,
            onSetPhoto = {},
            overlayEnabled = overlayEnabled,
            onSetOverlay = {},
            onSignOut = {},
            onDelete = {}
        )
    }
}

@Composable
private fun AccountSheet(
    name: String?,
    hasPhoto: Boolean,
    onSetPhoto: (String?) -> Unit,
    overlayEnabled: Boolean,
    onSetOverlay: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalLumiStrings.current
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var showOverlayPermission by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(false)
    }
    var overlayOpenFailed by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(false)
    }
    // Coming back from the settings screen is the moment to see whether she allowed it. Only
    // while the permission step is open, so a switch she turned off herself stays off.
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        if (showOverlayPermission && android.provider.Settings.canDrawOverlays(context)) {
            showOverlayPermission = false
            overlayOpenFailed = false
            onSetOverlay(true)
        }
    }
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) { photoToBase64(context, uri) }
                if (encoded != null) onSetPhoto(encoded)
            }
        }
    }
    Column(modifier = Modifier.padding(24.dp)) {
        Text(
            text = name?.takeIf { it.isNotBlank() } ?: strings.authName,
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(16.dp))
        LumiSecondaryButton(
            text = strings.changePhoto,
            onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (hasPhoto) {
            LumiTextButton(
                text = strings.removePhoto,
                onClick = { onSetPhoto(null) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = strings.overlayTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.overlayBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            androidx.compose.material3.Switch(
                checked = overlayEnabled,
                onCheckedChange = { want ->
                    if (want && !android.provider.Settings.canDrawOverlays(context)) {
                        overlayOpenFailed = false
                        showOverlayPermission = true
                        // One tap goes straight to the settings screen. If this phone will not
                        // open it, the dialog that is now on screen says where the switch is.
                        if (!OverlayPermission.open(context)) overlayOpenFailed = true
                    } else {
                        onSetOverlay(want)
                    }
                }
            )
        }
        Spacer(Modifier.height(20.dp))
        LumiSecondaryButton(text = strings.authSignOut, onClick = onSignOut, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        LumiTextButton(text = strings.authDeleteAccount, onClick = onDelete, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
    }

    if (showOverlayPermission) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showOverlayPermission = false },
            title = { Text(strings.overlayPermissionTitle) },
            text = {
                Text(
                    if (overlayOpenFailed) strings.overlayPermissionCannotOpen
                    else strings.overlayPermissionBody
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = { overlayOpenFailed = !OverlayPermission.open(context) }
                ) {
                    Text(strings.overlayPermissionOpen)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showOverlayPermission = false }) {
                    Text(strings.periodCancel)
                }
            }
        )
    }
}

/** Shrinks the chosen photo to a small square JPEG so the account copy stays tiny. */
private fun photoToBase64(context: android.content.Context, uri: android.net.Uri): String? = runCatching {
    val input = context.contentResolver.openInputStream(uri) ?: return null
    val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
    val side = minOf(original.width, original.height).coerceAtLeast(1)
    val scale = 128f / side
    val width = (original.width * scale).toInt().coerceAtLeast(1)
    val height = (original.height * scale).toInt().coerceAtLeast(1)
    val scaled = android.graphics.Bitmap.createScaledBitmap(original, width, height, true)
    val out = java.io.ByteArrayOutputStream()
    scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
    android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
}.getOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodDialog(onDismiss: () -> Unit, onConfirm: (java.time.LocalDate) -> Unit) {
    val strings = LocalLumiStrings.current
    val pickerState = androidx.compose.material3.rememberDatePickerState(
        selectableDates = object : androidx.compose.material3.SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= System.currentTimeMillis()
        }
    )
    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            LumiTextButton(text = strings.continueLabel, onClick = {
                val millis = pickerState.selectedDateMillis
                if (millis != null) {
                    onConfirm(
                        java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneOffset.UTC)
                            .toLocalDate()
                    )
                }
            })
        },
        dismissButton = { LumiTextButton(text = strings.backLabel, onClick = onDismiss) }
    ) {
        androidx.compose.material3.DatePicker(state = pickerState)
    }
}

@Composable
private fun moodLabel(mood: Mood, strings: com.lumi.core.designsystem.text.LumiStrings): String =
    when (mood) {
        Mood.CALM -> strings.moodCalm
        Mood.TIRED -> strings.moodTired
        Mood.LOW -> strings.moodLow
        Mood.IRRITABLE -> strings.moodIrritable
        Mood.BRIGHT -> strings.moodBright
    }

private fun phaseLabel(phase: CyclePhase, strings: com.lumi.core.designsystem.text.LumiStrings): String =
    when (phase) {
        CyclePhase.MENSTRUAL -> strings.phaseMenstrual
        CyclePhase.FOLLICULAR -> strings.phaseFollicular
        CyclePhase.OVULATION -> strings.phaseOvulation
        CyclePhase.LUTEAL -> strings.phaseLuteal
        CyclePhase.UNKNOWN -> ""
    }
