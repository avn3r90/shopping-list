package pl.shoplist.ui.theme

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private enum class ThemeColorSlot(
    val title: String,
    val description: String
) {
    BACKGROUND(
        title = "Tło aplikacji",
        description = "Główne tło ekranów: lista zakupów, przepisy, ustawienia oraz pasek stanu systemu."
    ),
    SURFACE(
        title = "Karty i paski",
        description = "Tło kafelków z produktami na liście, kart w Ustawieniach oraz dolnego paska dodawania."
    ),
    PRIMARY(
        title = "Kolor główny (akcent)",
        description = "Przyciski akcji, wybrana lista na górnym pasku, kółeczka produktów i gest „Kupione”."
    ),
    TEXT(
        title = "Tekst główny",
        description = "Nazwy produktów, nagłówki i etykiety pod pozycjami (ilość i autor dopasują się automatycznie)."
    ),
    SECONDARY(
        title = "Kolor pomocniczy",
        description = "Dodatkowe wyróżnienia, nieaktywne etykiety pomocnicze i tło gestu „Przywróć”."
    )
}

private val SWATCH_PALETTE: List<Long> = listOf(
    0xFF000000L, // Pure black
    0xFF121316L, // Graphite
    0xFF161822L, // Deep navy
    0xFF1E293BL, // Slate
    0xFF2D1B3DL, // Plum dark
    0xFF102A24L, // Forest dark
    0xFFF5F7FAL, // Soft off-white
    0xFFFFFFFFL, // White
    0xFF6EA8FEL, // Blue soft
    0xFF1D5FD6L, // Royal blue
    0xFF38BDF8L, // Cyan
    0xFF10B981L, // Emerald
    0xFF1B8A4BL, // Forest green
    0xFFE06B14L, // Warm orange
    0xFFFFE600L, // Vivid yellow
    0xFFEC4899L, // Pink
    0xFF8B5CF6L, // Violet
    0xFFEF4444L  // Red
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeCreatorScreen(
    initialColors: CustomThemeColors,
    onBack: () -> Unit,
    onApply: (CustomThemeColors) -> Unit
) {
    BackHandler(onBack = onBack)
    var draft by remember { mutableStateOf(initialColors) }
    var activeSlot by remember { mutableStateOf(ThemeColorSlot.PRIMARY) }

    val selectedArgb = draft.getSlotArgb(activeSlot)
    var hexInput by remember(activeSlot, selectedArgb) {
        mutableStateOf(formatHex(selectedArgb))
    }

    val hsv = remember(selectedArgb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(selectedArgb.toInt(), it) }
    }

    val bgContrast = contrastRatio(Color(draft.textArgb), Color(draft.backgroundArgb))
    val cardContrast = contrastRatio(Color(draft.textArgb), Color(draft.surfaceArgb))
    val lowContrast = bgContrast < 3.0f || cardContrast < 3.0f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                    }
                },
                title = { Text("Kreator własnego motywu") },
                actions = {
                    TextButton(onClick = { onApply(draft) }) {
                        Text("Zastosuj")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live preview in local MaterialTheme
            Text(
                text = "Podgląd na żywo",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ThemeLivePreviewCard(colors = draft)

            if (lowContrast) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Niski kontrast tekstu względem tła lub kart",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Napisy mogą być słabo czytelne.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        TextButton(
                            onClick = {
                                val avgLight = (Color(draft.backgroundArgb).luminance() +
                                    Color(draft.surfaceArgb).luminance()) / 2f
                                val readableText = if (avgLight > 0.45f) 0xFF14171CL else 0xFFFFFFFFL
                                draft = draft.copy(textArgb = readableText)
                            }
                        ) {
                            Text("Popraw")
                        }
                    }
                }
            }

            // 2. Quick base preset loader
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Zacznij od gotowej bazy",
                    style = MaterialTheme.typography.titleSmall
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppTheme.entries.filter { it != AppTheme.CUSTOM }) { preset ->
                        OutlinedButton(
                            onClick = { draft = presetThemeColors(preset) }
                        ) {
                            Text(preset.label)
                        }
                    }
                }
            }

            // 3. Slot selector with role explanations
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Wybierz element do zmiany (5 kolorów)",
                    style = MaterialTheme.typography.titleSmall
                )
                ThemeColorSlot.entries.forEach { slot ->
                    val slotColor = Color(draft.getSlotArgb(slot))
                    val selected = slot == activeSlot
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeSlot = slot },
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) {
                            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        } else null,
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(slotColor)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slot.title,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = slot.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 4. Color editor for the active slot
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Edytujesz: ${activeSlot.title}",
                        style = MaterialTheme.typography.titleMedium
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SWATCH_PALETTE.forEach { swatchArgb ->
                            val isChosen = (swatchArgb and 0xFFFFFFL) == (selectedArgb and 0xFFFFFFL)
                            val swatchColor = Color(swatchArgb)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isChosen) 2.5.dp else 1.dp,
                                        color = if (isChosen) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        draft = draft.withSlotArgb(activeSlot, swatchArgb)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isChosen) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = contrastingOnColor(swatchColor),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    HsvSliderRow(
                        label = "Odcień (${hsv[0].roundToInt()}°)",
                        value = hsv[0],
                        valueRange = 0f..360f,
                        onValueChange = { newHue ->
                            val next = android.graphics.Color.HSVToColor(floatArrayOf(newHue, hsv[1], hsv[2]))
                            draft = draft.withSlotArgb(activeSlot, 0xFF000000L or (next.toLong() and 0xFFFFFFL))
                        }
                    )
                    HsvSliderRow(
                        label = "Nasycenie (${(hsv[1] * 100f).roundToInt()}%)",
                        value = hsv[1],
                        valueRange = 0f..1f,
                        onValueChange = { newSat ->
                            val next = android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], newSat, hsv[2]))
                            draft = draft.withSlotArgb(activeSlot, 0xFF000000L or (next.toLong() and 0xFFFFFFL))
                        }
                    )
                    HsvSliderRow(
                        label = "Jasność (${(hsv[2] * 100f).roundToInt()}%)",
                        value = hsv[2],
                        valueRange = 0f..1f,
                        onValueChange = { newVal ->
                            val next = android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], hsv[1], newVal))
                            draft = draft.withSlotArgb(activeSlot, 0xFF000000L or (next.toLong() and 0xFFFFFFL))
                        }
                    )

                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw.uppercase()
                            parseHexColor(raw)?.let { parsed ->
                                draft = draft.withSlotArgb(activeSlot, parsed)
                            }
                        },
                        label = { Text("Kod HEX (np. #10B981)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Button(
                onClick = { onApply(draft) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Zapisz i użyj tego motywu")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HsvSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun ThemeLivePreviewCard(colors: CustomThemeColors) {
    val previewScheme = buildCustomColorScheme(colors)
    MaterialTheme(colorScheme = previewScheme) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = true,
                        onClick = {},
                        label = { Text("Zakupy (2)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    FilterChip(
                        selected = false,
                        onClick = {},
                        label = { Text("Weekend") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mleko owsiane",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "2 l • Ania",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Chleb żytni",
                            textDecoration = TextDecoration.LineThrough,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {},
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Dodaj produkt")
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Przywróć",
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun CustomThemeColors.getSlotArgb(slot: ThemeColorSlot): Long = when (slot) {
    ThemeColorSlot.BACKGROUND -> backgroundArgb
    ThemeColorSlot.SURFACE -> surfaceArgb
    ThemeColorSlot.PRIMARY -> primaryArgb
    ThemeColorSlot.TEXT -> textArgb
    ThemeColorSlot.SECONDARY -> secondaryArgb
}

private fun CustomThemeColors.withSlotArgb(slot: ThemeColorSlot, argb: Long): CustomThemeColors =
    when (slot) {
        ThemeColorSlot.BACKGROUND -> copy(backgroundArgb = argb)
        ThemeColorSlot.SURFACE -> copy(surfaceArgb = argb)
        ThemeColorSlot.PRIMARY -> copy(primaryArgb = argb)
        ThemeColorSlot.TEXT -> copy(textArgb = argb)
        ThemeColorSlot.SECONDARY -> copy(secondaryArgb = argb)
    }

private fun formatHex(argb: Long): String =
    String.format("#%06X", (argb and 0xFFFFFFL))

internal fun parseHexColor(raw: String): Long? {
    val clean = raw.trim().removePrefix("#")
    if (clean.length != 6) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return 0xFF000000L or rgb
}
