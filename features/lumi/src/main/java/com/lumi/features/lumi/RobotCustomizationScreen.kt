package com.lumi.features.lumi

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lumi.core.designsystem.component.LumiCard
import com.lumi.core.designsystem.component.LumiRobot
import com.lumi.core.designsystem.component.LumiTextButton
import com.lumi.core.designsystem.component.RobotPalette
import com.lumi.core.designsystem.component.SelectChip
import com.lumi.domain.model.Language
import com.lumi.domain.model.LumiState
import com.lumi.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Screen 22: the robot's own settings.
 *
 * Colour, backdrop, how it greets her, and what she calls it. The shape never changes: the
 * silhouette is what makes it Lumi, and the rest is hers.
 */
data class RobotLook(
    val color: String = "default",
    val background: String = "cream",
    val greeting: String = "gentle",
    val name: String = "",
    /** Nothing by default: the original Lumi design is the starting point, not a look. */
    val accessory: String = "none",
    val outfit: String = "none"
) {
    val palette: RobotPalette
        get() = when (color) {
            "teal" -> RobotPalette.Teal
            "peach" -> RobotPalette.Peach
            "mint" -> RobotPalette.Mint
            else -> RobotPalette.Default
        }

    val accessoryValue: com.lumi.core.designsystem.component.RobotAccessory
        get() = when (accessory) {
            "flower" -> com.lumi.core.designsystem.component.RobotAccessory.FLOWER
            "bow" -> com.lumi.core.designsystem.component.RobotAccessory.BOW
            "scarf" -> com.lumi.core.designsystem.component.RobotAccessory.SCARF
            "star" -> com.lumi.core.designsystem.component.RobotAccessory.STAR
            else -> com.lumi.core.designsystem.component.RobotAccessory.NONE
        }

    val backdrop: Color
        get() = when (background) {
            "lilac" -> Color(0xFFF1EAFB)
            "mint" -> Color(0xFFE8F4EA)
            else -> Color(0xFFFBF3EA)
        }
}

@HiltViewModel
class RobotCustomizationViewModel @Inject constructor(
    private val preferences: PreferencesRepository
) : ViewModel() {

    private val _look = MutableStateFlow(RobotLook())
    val look: StateFlow<RobotLook> = _look.asStateFlow()

    val language: StateFlow<Language> = preferences.observe()
        .map { it.language }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Language.ARABIC)

    /** Quiet mode: the robot stays, and stops starting conversations on its own. */
    val quiet: StateFlow<Boolean> = preferences.observe()
        .map { it.quietMode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setQuiet(enabled: Boolean) {
        viewModelScope.launch { preferences.setQuietMode(enabled) }
    }

    init {
        viewModelScope.launch {
            preferences.observe().collect { prefs ->
                _look.value = RobotLook(
                    color = prefs.robotColor,
                    background = prefs.robotBackground,
                    greeting = prefs.robotGreeting,
                    name = prefs.robotName,
                    accessory = prefs.robotAccessory,
                    outfit = prefs.robotOutfit
                )
            }
        }
    }

    fun update(look: RobotLook) {
        _look.value = look
        viewModelScope.launch {
            preferences.setRobotLook(look.color, look.background, look.greeting, look.name, look.accessory, look.outfit)
        }
    }
}

@Composable
fun RobotCustomizationScreen(
    onBack: () -> Unit,
    viewModel: RobotCustomizationViewModel = hiltViewModel()
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val look by viewModel.look.collectAsStateWithLifecycle()
    val quiet by viewModel.quiet.collectAsStateWithLifecycle()
    RobotCustomizationContent(
        look = look,
        language = language,
        onBack = onBack,
        onChange = viewModel::update,
        quiet = quiet,
        onQuietChange = viewModel::setQuiet
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RobotCustomizationContent(
    look: RobotLook,
    language: Language,
    onBack: () -> Unit,
    onChange: (RobotLook) -> Unit,
    quiet: Boolean = false,
    onQuietChange: (Boolean) -> Unit = {}
) {
    val arabic = language == Language.ARABIC
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LumiTextButton(text = if (arabic) "رجوع" else "Back", onClick = onBack)
            Spacer(Modifier.weight(1f))
        }
        Text(
            text = if (arabic) "شكل لومي" else "How Lumi looks",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (arabic) {
                "الشكل نفسه بيفضل زي ما هو. اللون، والإضافة، والهدوم، والخلفية، والسلام، والاسم — كلهم بتوعك."
            } else {
                "The shape stays the same. The colour, the extra, the clothes, the backdrop, the greeting and the name are yours."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LumiCard(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .background(look.backdrop),
                contentAlignment = Alignment.Center
            ) {
                LumiRobot(
                    state = LumiState.GREETING,
                    size = 170.dp,
                    still = true,
                    palette = look.palette,
                    accessory = look.accessoryValue,
                    outfit = com.lumi.core.designsystem.component.robotOutfitFor(look.outfit)
                )
            }
        }

        // Her robot has faces, and she should see them here rather than discover them later.
        Text(
            text = if (arabic) "شكلها في كل حالة" else "Her face in each state",
            style = MaterialTheme.typography.titleSmall
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(
                LumiState.IDLE to (if (arabic) "ساكتة" else "Quiet"),
                LumiState.GREETING to (if (arabic) "بتسلّم" else "Greeting"),
                LumiState.THINKING to (if (arabic) "بتفكر" else "Thinking"),
                LumiState.COMFORTING to (if (arabic) "بتطمّن" else "Comforting")
            ).forEach { (robotState, label) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    LumiRobot(
                        state = robotState,
                        size = 64.dp,
                        still = true,
                        palette = look.palette,
                        accessory = look.accessoryValue,
                        outfit = com.lumi.core.designsystem.component.robotOutfitFor(look.outfit)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quiet mode: the robot is still there, it just stops starting things.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (arabic) "وضع الهدوء" else "Quiet mode",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = if (arabic) {
                        "لومي تفضل موجودة، بس مش بتبدأ كلام من نفسها. اللي إنتي تطلبيه بترد عليه."
                    } else {
                        "Lumi stays, and stops starting the conversation. What you ask for still answers."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.Switch(checked = quiet, onCheckedChange = onQuietChange)
        }

        Text(
            text = if (arabic) {
                "التسجيل اليومي اختياري: مفيش نقاط، ومفيش سلاسل، ومفيش حاجة تتحسب عليكي لو ماسجلتيش."
            } else {
                "The daily check-in is optional. No points, no streaks, and nothing counted against you for the days you skip."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(text = if (arabic) "اللون" else "Colour", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "default" to (if (arabic) "زي ما هو" else "Original"),
                "teal" to (if (arabic) "فيروزي" else "Teal"),
                "peach" to (if (arabic) "خوخي" else "Peach"),
                "mint" to (if (arabic) "نعناعي" else "Mint")
            ).forEach { (key, label) ->
                SelectChip(
                    text = label,
                    selected = look.color == key,
                    onClick = { onChange(look.copy(color = key)) }
                )
            }
        }

        Text(text = if (arabic) "إضافة صغيرة" else "A small extra", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "none" to (if (arabic) "من غير حاجة" else "Nothing"),
                "flower" to (if (arabic) "وردة" else "Flower"),
                "bow" to (if (arabic) "فيونكة" else "Bow"),
                "scarf" to (if (arabic) "كوفية" else "Scarf"),
                "star" to (if (arabic) "نجمة" else "Star")
            ).forEach { (key, label) ->
                SelectChip(
                    text = label,
                    selected = look.accessory == key,
                    onClick = { onChange(look.copy(accessory = key)) }
                )
            }
        }

        Text(text = if (arabic) "هدوم لومي" else "Lumi's clothes", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "none" to (if (arabic) "من غير لبس" else "Nothing"),
                "apron" to (if (arabic) "مريلة" else "Apron"),
                "collar" to (if (arabic) "ياقة" else "Collar"),
                "belt" to (if (arabic) "حزام" else "Belt")
            ).forEach { (key, label) ->
                SelectChip(
                    text = label,
                    selected = look.outfit == key,
                    onClick = { onChange(look.copy(outfit = key)) }
                )
            }
        }

        Text(text = if (arabic) "الخلفية" else "Backdrop", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "cream" to (if (arabic) "كريمي" else "Cream"),
                "lilac" to (if (arabic) "موف" else "Lilac"),
                "mint" to (if (arabic) "أخضر فاتح" else "Mint")
            ).forEach { (key, label) ->
                SelectChip(
                    text = label,
                    selected = look.background == key,
                    onClick = { onChange(look.copy(background = key)) }
                )
            }
        }

        Text(text = if (arabic) "طريقة السلام" else "How Lumi says hello", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "gentle" to (if (arabic) "هادي" else "Gentle"),
                "short" to (if (arabic) "قصير" else "Short"),
                "playful" to (if (arabic) "مرح" else "Playful")
            ).forEach { (key, label) ->
                SelectChip(
                    text = label,
                    selected = look.greeting == key,
                    onClick = { onChange(look.copy(greeting = key)) }
                )
            }
        }

        OutlinedTextField(
            value = look.name,
            onValueChange = { onChange(look.copy(name = it)) },
            label = { Text(if (arabic) "اسم تاني لو حبيتي" else "Another name, if you like") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Text(
            text = if (arabic) {
                "الاسم الأصلي لومي، وتقدري تسيبي الخانة فاضية وتفضل لومي."
            } else {
                "The name is Lumi. Leave this empty and it stays Lumi."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // One tap back to the Lumi she started with, so nothing here is a trap.
        LumiTextButton(
            text = if (arabic) "رجّعي لومي زي الأول" else "Put Lumi back as it was",
            onClick = { onChange(RobotLook()) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Render entry point: a chosen look, no view model. */
@Composable
fun RobotCustomizationPreview(look: RobotLook, language: Language) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        RobotCustomizationContent(look = look, language = language, onBack = {}, onChange = {})
    }
}
