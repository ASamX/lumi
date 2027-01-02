package com.lumi.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.theme.LocalLumiStrings
import com.lumi.domain.auth.LumiPolicy
import com.lumi.domain.model.Language
import com.lumi.domain.model.ThemeChoice
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsState(
    val language: Language = Language.ARABIC,
    val theme: ThemeChoice = ThemeChoice.LIGHT,
    val checkInsEnabled: Boolean = true,
    val lockScreenPrivate: Boolean = true
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: PreferencesRepository
) : ViewModel() {

    val state: StateFlow<SettingsState> = preferences.observe()
        .map { prefs ->
            SettingsState(
                language = prefs.language,
                theme = prefs.theme,
                checkInsEnabled = prefs.checkInsEnabled,
                lockScreenPrivate = prefs.lockScreenPrivate
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsState())

    fun setTheme(theme: ThemeChoice) = viewModelScope.launch { preferences.setTheme(theme) }
    fun setLanguage(language: Language) = viewModelScope.launch { preferences.setLanguage(language) }
    fun setCheckIns(enabled: Boolean) = viewModelScope.launch { preferences.setCheckInsEnabled(enabled) }

    fun setLockScreenPrivate(value: Boolean) = viewModelScope.launch {
        preferences.setLockScreenPrivate(value)
    }
}

/**
 * Screen 30: settings.
 *
 * Every row here opens a screen that exists. Nothing is a switch that changes a value nothing
 * reads, and nothing is a row that goes nowhere.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenRobotLook: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAppLock: () -> Unit,
    onShareLastCrash: () -> Unit,
    versionName: String,
    versionCode: Int,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsBody(
        state = state,
        versionName = versionName,
        versionCode = versionCode,
        onBack = onBack,
        onTheme = viewModel::setTheme,
        onLanguage = viewModel::setLanguage,
        onCheckIns = viewModel::setCheckIns,
        onLockScreen = viewModel::setLockScreenPrivate,
        onOpenRobotLook = onOpenRobotLook,
        onOpenNotifications = onOpenNotifications,
        onOpenPrivacy = onOpenPrivacy,
        onOpenLibrary = onOpenLibrary,
        onOpenSearch = onOpenSearch,
        onOpenHelp = onOpenHelp,
        onOpenAppLock = onOpenAppLock,
        onShareLastCrash = onShareLastCrash
    )
}

/** Renders the settings screen from a fixed state, for screenshots and previews. */
@Composable
fun SettingsPreview(state: SettingsState = SettingsState(), versionName: String = "0.1.3") {
    SettingsBody(
        state = state,
        versionName = versionName,
        versionCode = 4,
        onBack = {},
        onTheme = {},
        onLanguage = {},
        onCheckIns = {},
        onLockScreen = {},
        onOpenRobotLook = {},
        onOpenNotifications = {},
        onOpenPrivacy = {},
        onOpenLibrary = {},
        onOpenSearch = {},
        onOpenHelp = {},
        onOpenAppLock = {},
        onShareLastCrash = {}
    )
}

@Composable
private fun SettingsBody(
    state: SettingsState,
    versionName: String,
    versionCode: Int,
    onOpenAppLock: () -> Unit,
    onShareLastCrash: () -> Unit,
    onBack: () -> Unit,
    onTheme: (ThemeChoice) -> Unit,
    onLanguage: (Language) -> Unit,
    onCheckIns: (Boolean) -> Unit,
    onLockScreen: (Boolean) -> Unit,
    onOpenRobotLook: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenHelp: () -> Unit
) {
    val strings = LocalLumiStrings.current
    val arabic = state.language == Language.ARABIC
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LumiTextButton(text = strings.backLabel, onClick = onBack)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (arabic) "الإعدادات" else "Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(12.dp))

        // Appearance.
        SectionLabel(if (arabic) "الشكل" else "Appearance")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                ThemeChoice.LIGHT to (if (arabic) "فاتح" else "Light"),
                ThemeChoice.DARK to (if (arabic) "غامق" else "Dark"),
                ThemeChoice.SYSTEM to (if (arabic) "زي التليفون" else "Like the phone")
            ).forEach { (choice, label) ->
                FilterChip(
                    selected = state.theme == choice,
                    onClick = { onTheme(choice) },
                    label = { Text(label) }
                )
            }
        }
        RowCard(
            title = if (arabic) "شكل لومي" else "How Lumi looks",
            onClick = onOpenRobotLook
        )

        // Language.
        SectionLabel(if (arabic) "اللغة" else "Language")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.language == Language.ENGLISH,
                onClick = { onLanguage(Language.ENGLISH) },
                label = { Text("English") }
            )
            FilterChip(
                selected = state.language == Language.ARABIC,
                onClick = { onLanguage(Language.ARABIC) },
                label = { Text("العربية") }
            )
        }

        // Notifications.
        SectionLabel(if (arabic) "التنبيهات" else "Notifications")
        SwitchCard(
            title = if (arabic) "لومي يسأل عنك" else "Lumi checks in",
            checked = state.checkInsEnabled,
            onChange = onCheckIns
        )
        SwitchCard(
            title = if (arabic) "خصوصية شاشة القفل" else "Lock-screen privacy",
            checked = state.lockScreenPrivate,
            onChange = onLockScreen
        )
        RowCard(
            title = if (arabic) "مواعيد التنبيهات" else "Check-in times",
            onClick = onOpenNotifications
        )

        // The lock: on the same screen as the privacy rows, because that is where she looks
        // when she is deciding who can open this phone.
        SectionLabel(if (arabic) "القفل" else "Lock")
        RowCard(
            title = if (arabic) "قفل التطبيق" else "App lock",
            subtitle = if (arabic) {
                "المفكرة والذكريات والتصدير برقم سري"
            } else {
                "A PIN on the journal, the memories and export"
            },
            onClick = onOpenAppLock
        )

        // Privacy.
        SectionLabel(if (arabic) "الخصوصية" else "Privacy")
        RowCard(
            title = if (arabic) "الخصوصية" else "Privacy",
            subtitle = if (arabic) "إيه اللي بيطلع من التليفون وإيه اللي بيفضل" else "What leaves the phone and what stays",
            onClick = onOpenPrivacy
        )

        // If the app ever closed on her, the trace is here rather than lost.
        SectionLabel(if (arabic) "لو التطبيق قفل" else "If the app closed")
        RowCard(
            title = if (arabic) "آخر عطل" else "The last crash",
            subtitle = if (arabic) {
                "هتشوفي الملف الأول، ومفيش حاجة بتتبعت لوحدها"
            } else {
                "You see the file first, and nothing is sent on its own"
            },
            onClick = onShareLastCrash
        )

        // Data management: the export and the two deletes, which live on the same screen.
        SectionLabel(if (arabic) "إدارة البيانات" else "Data management")
        RowCard(
            title = if (arabic) "إدارة البيانات" else "Data management",
            subtitle = if (arabic) "تصدير سجلاتك ومسحها" else "Export your records or delete them",
            onClick = onOpenPrivacy
        )

        // Accessibility: the phone's own settings, which is where it is actually set.
        SectionLabel(if (arabic) "الوصول" else "Accessibility")
        RowCard(
            title = if (arabic) "إعدادات الوصول في التليفون" else "Your phone's accessibility settings",
            onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    )
                }
            }
        )

        // Help and support, named the way the blueprint names it.
        SectionLabel(if (arabic) "المساعدة والدعم" else "Help and support")
        RowCard(
            title = if (arabic) "محتاجة مساعدة؟" else "Need help now?",
            subtitle = if (arabic) "الأرقام الثابتة، من غير ما تكتبي حاجة" else "The fixed numbers, without typing anything",
            onClick = onOpenHelp
        )

        // Everything else.
        SectionLabel(if (arabic) "أكتر" else "More")
        RowCard(title = if (arabic) "المكتبة" else "The library", onClick = onOpenLibrary)
        RowCard(title = if (arabic) "بحث" else "Search", onClick = onOpenSearch)

        // About.
        SectionLabel(if (arabic) "عن لومي" else "About Lumi")
        LumiCard {
            Column {
                Text(
                    text = if (versionName.isBlank()) "Lumi" else "Lumi $versionName ($versionCode)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (arabic) {
                        "مجاني، من غير إعلانات. مفيش تتبع."
                    } else {
                        "Free, no ads. No trackers."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                // The numbers behind "it feels slow", so a report can carry one instead of a
                // feeling. Read once when this card composes; they change on the next launch.
                listOf(
                    (if (arabic) "بداية باردة" else "Cold start") to
                        com.lumi.core.common.AppTimings.coldStart(),
                    (if (arabic) "بداية دافئة" else "Warm start") to
                        com.lumi.core.common.AppTimings.warmStart(),
                    (if (arabic) "آخر تنقّل بين التابات" else "Last tab tap") to
                        com.lumi.core.common.AppTimings.tabSwitch()
                ).forEach { (label, ms) ->
                    Text(
                        text = when {
                            ms >= 0L -> "$label: $ms ms"
                            arabic -> "$label: لسه ما اتقاسش"
                            else -> "$label: not measured yet"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                LumiTextButton(
                    text = strings.authPrivacyLink,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(LumiPolicy.PRIVACY_URL)
                                )
                            )
                        }
                    }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Spacer(Modifier.height(14.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Start
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun RowCard(title: String, subtitle: String? = null, onClick: () -> Unit) {
    // The whole row is the target. It used to be only the small mark at the end of it, which is
    // what he was tapping at and missing.
    com.lumi.core.designsystem.component.LumiLinkRow(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SwitchCard(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    LumiCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
