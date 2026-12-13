package cc.ctkplayground.steamtracker.ui.gunpla

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cc.ctkplayground.steamtracker.R
import cc.ctkplayground.steamtracker.data.GunplaSavedColor

/**
 * Canonical runner color chips. Mirrors the web app's `lib/gunpla-colors.ts` so both
 * clients read and write the same "white / red" text.
 */
data class GunplaColorPreset(
    val id: String,
    val argb: Long,
    @StringRes val labelRes: Int,
    val bordered: Boolean = false,
    /** Alternate spellings (Thai/English) that map to this preset when parsing free text. */
    val aliases: List<String> = emptyList(),
)

val GUNPLA_COLOR_PRESETS: List<GunplaColorPreset> = listOf(
    GunplaColorPreset("white", 0xFFF4F4F5, R.string.gunpla_color_white, bordered = true, aliases = listOf("ขาว")),
    GunplaColorPreset("gray", 0xFFA1A1AA, R.string.gunpla_color_gray, aliases = listOf("grey", "เทา")),
    GunplaColorPreset(
        "darkGray", 0xFF3F3F46, R.string.gunpla_color_dark_gray,
        aliases = listOf("dark grey", "dark-gray", "เทาเข้ม", "black", "ดำ"),
    ),
    GunplaColorPreset("red", 0xFFDC2626, R.string.gunpla_color_red, aliases = listOf("แดง")),
    GunplaColorPreset("blue", 0xFF2563EB, R.string.gunpla_color_blue, aliases = listOf("น้ำเงิน", "ฟ้า")),
    GunplaColorPreset("yellow", 0xFFEAB308, R.string.gunpla_color_yellow, aliases = listOf("เหลือง")),
    GunplaColorPreset("green", 0xFF16A34A, R.string.gunpla_color_green, aliases = listOf("เขียว")),
    GunplaColorPreset("orange", 0xFFEA580C, R.string.gunpla_color_orange, aliases = listOf("ส้ม")),
    GunplaColorPreset("purple", 0xFF7C3AED, R.string.gunpla_color_purple, aliases = listOf("ม่วง")),
    GunplaColorPreset("pink", 0xFFDB2777, R.string.gunpla_color_pink, aliases = listOf("ชมพู")),
    GunplaColorPreset("brown", 0xFF92400E, R.string.gunpla_color_brown, aliases = listOf("น้ำตาล")),
    GunplaColorPreset(
        "clear", 0xFFE0F2FE, R.string.gunpla_color_clear, bordered = true,
        aliases = listOf("ใส", "translucent", "transparent"),
    ),
    GunplaColorPreset(
        "gold", 0xFFD4A017, R.string.gunpla_color_gold,
        aliases = listOf("ทอง", "chrome", "metallic"),
    ),
    GunplaColorPreset("silver", 0xFFC0C0C0, R.string.gunpla_color_silver, bordered = true, aliases = listOf("เงิน")),
)

private val PRESET_BY_KEY: Map<String, GunplaColorPreset> = buildMap {
    for (preset in GUNPLA_COLOR_PRESETS) {
        put(preset.id.lowercase(), preset)
        for (alias in preset.aliases) put(alias.lowercase(), preset)
    }
}

private val SEPARATORS = Regex("[/|,]+")
private val CUSTOM_WITH_HEX = Regex("^(.*?)\\s*#([0-9a-fA-F]{6})$")
private const val FALLBACK_SWATCH_HEX = "#A8A29E"

data class ParsedRunnerColors(
    val presetIds: List<String>,
    val custom: List<String>,
)

/** A color added by the user: a name plus an optional "#RRGGBB" value. */
data class CustomColor(
    /** Display name; falls back to the hex when left empty */
    val name: String,
    /** "#RRGGBB" uppercase, or null for legacy free text without a color */
    val hex: String?,
)

private fun normalizeToken(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

/** Splits stored text into chip ids and custom tokens (raw, e.g. "pearl #E8E0D0"). */
fun parseRunnerColors(value: String?): ParsedRunnerColors {
    val tokens = (value ?: "").split(SEPARATORS).map(::normalizeToken).filter { it.isNotEmpty() }
    val presetIds = mutableListOf<String>()
    val custom = mutableListOf<String>()
    val seenPreset = mutableSetOf<String>()
    val seenCustom = mutableSetOf<String>()
    for (token in tokens) {
        val preset = PRESET_BY_KEY[token.lowercase()]
        if (preset != null) {
            if (seenPreset.add(preset.id)) presetIds += preset.id
            continue
        }
        if (seenCustom.add(token.lowercase())) custom += token
    }
    return ParsedRunnerColors(presetIds, custom)
}

/** Reads a custom token such as "pearl #E8E0D0" (or a legacy plain "pearl"). */
fun splitCustomColor(token: String): CustomColor {
    val trimmed = normalizeToken(token)
    val match = CUSTOM_WITH_HEX.find(trimmed) ?: return CustomColor(trimmed, null)
    val hex = "#" + match.groupValues[2].uppercase()
    val name = match.groupValues[1].trim().ifEmpty { hex }
    return CustomColor(name, hex)
}

/** Builds the stored token for a custom color: "name #RRGGBB" or just the name. */
fun formatCustomColor(color: CustomColor): String {
    val name = normalizeToken(color.name)
    val hex = color.hex?.uppercase() ?: return name
    return if (name.isEmpty()) hex else "$name $hex"
}

/** Stores as slash-separated preset ids followed by custom tokens. Matches the web format. */
fun formatRunnerColors(presetIds: List<String>, custom: List<String>): String {
    val parts = mutableListOf<String>()
    val seen = mutableSetOf<String>()
    for (id in presetIds) {
        val preset = GUNPLA_COLOR_PRESETS.firstOrNull { it.id == id } ?: continue
        if (seen.add(preset.id)) parts += preset.id
    }
    for (raw in custom) {
        val token = normalizeToken(raw)
        if (token.isEmpty()) continue
        val preset = PRESET_BY_KEY[token.lowercase()]
        if (preset != null) {
            if (seen.add(preset.id)) parts += preset.id
            continue
        }
        if (seen.add(token.lowercase())) parts += token
    }
    return parts.joinToString(" / ").take(200)
}

/** Color for a custom chip swatch, or the neutral fallback when there is no hex. */
fun customSwatchArgb(hex: String?): Long {
    val digits = hex?.removePrefix("#")?.takeIf { it.length == 6 }
        ?: FALLBACK_SWATCH_HEX.removePrefix("#")
    return 0xFF000000L or digits.toLong(16)
}

/** HSV (hue 0–360, saturation and value 0–1) to a Compose color. */
fun hsvToColor(hue: Float, saturation: Float, value: Float): Color =
    Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value)))

/** HSV to "#RRGGBB" uppercase. */
fun hsvToHex(hue: Float, saturation: Float, value: Float): String {
    val rgb = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
    return "#%06X".format(rgb and 0xFFFFFF)
}

private val HUE_COLORS = listOf(
    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red,
)

/**
 * Preset color chips, custom colors (name plus picked color), and a draft row to add one.
 * The stored value is the same text the web app uses, so the two clients stay compatible.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RunnerColorPicker(
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    savedColors: List<GunplaSavedColor> = emptyList(),
    /** Runners using each preset id; with the saved colors' use counts it orders the dropdown. */
    presetUsage: Map<String, Int> = emptyMap(),
    onSaveColor: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val initial = parseRunnerColors(value)
    var selectedIds by remember { mutableStateOf(initial.presetIds) }
    var customs by remember { mutableStateOf(initial.custom.map(::splitCustomColor)) }

    // Draft for a new custom color.
    var draftName by remember { mutableStateOf("") }
    var hue by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(0f) }
    var brightness by remember { mutableFloatStateOf(0.72f) }
    val draftHex = hsvToHex(hue, saturation, brightness)
    val draftColor = hsvToColor(hue, saturation, brightness)

    fun emit() {
        onValueChange(formatRunnerColors(selectedIds, customs.map(::formatCustomColor)))
    }

    // Resync only when the stored value changes from outside (e.g. after a save or reset),
    // so the draft and in-progress edits are not overwritten.
    LaunchedEffect(value) {
        val current = formatRunnerColors(selectedIds, customs.map(::formatCustomColor))
        if (current != value) {
            val parsed = parseRunnerColors(value)
            selectedIds = parsed.presetIds
            customs = parsed.custom.map(::splitCustomColor)
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Existing colors (presets and saved ones) that are not on the runner yet.
        // Most used first; ties keep the presets' fixed order, then saved colors by name.
        val options = buildList<ColorOption> {
            GUNPLA_COLOR_PRESETS.filter { it.id !in selectedIds }
                .forEach { add(ColorOption.Preset(it, presetUsage[it.id] ?: 0)) }
            savedColors
                .filter { saved -> customs.none { it.name == saved.name && it.hex == saved.hex.uppercase() } }
                .sortedBy { it.name.lowercase() }
                .forEach { add(ColorOption.Saved(it, it.useCount)) }
        }.sortedByDescending { it.count }
        val noneLeft = options.isEmpty()
        var menuOpen by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = menuOpen,
            onExpandedChange = { if (enabled && !noneLeft) menuOpen = it },
        ) {
            OutlinedTextField(
                value = "",
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                enabled = enabled && !noneLeft,
                label = {
                    Text(
                        stringResource(
                            if (noneLeft) R.string.gunpla_color_none_left else R.string.gunpla_color_select,
                        ),
                    )
                },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOpen) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            val name = when (option) {
                                is ColorOption.Preset -> stringResource(option.preset.labelRes)
                                is ColorOption.Saved -> option.color.name
                            }
                            Text(
                                if (option.count > 0) {
                                    "$name · ${stringResource(R.string.gunpla_color_used, option.count)}"
                                } else {
                                    name
                                },
                            )
                        },
                        leadingIcon = {
                            when (option) {
                                is ColorOption.Preset -> ColorDot(Color(option.preset.argb), option.preset.bordered)
                                is ColorOption.Saved -> ColorDot(
                                    Color(customSwatchArgb(option.color.hex.uppercase())),
                                    bordered = true,
                                )
                            }
                        },
                        onClick = {
                            menuOpen = false
                            when (option) {
                                is ColorOption.Preset -> selectedIds = selectedIds + option.preset.id
                                is ColorOption.Saved ->
                                    customs = customs + CustomColor(option.color.name, option.color.hex.uppercase())
                            }
                            emit()
                        },
                    )
                }
            }
        }

        if (selectedIds.isNotEmpty() || customs.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                selectedIds.mapNotNull { id -> GUNPLA_COLOR_PRESETS.find { it.id == id } }.forEach { preset ->
                    InputChip(
                        selected = true,
                        enabled = enabled,
                        onClick = {
                            selectedIds = selectedIds - preset.id
                            emit()
                        },
                        label = { Text(stringResource(preset.labelRes)) },
                        leadingIcon = { ColorDot(Color(preset.argb), preset.bordered) },
                        trailingIcon = {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(R.string.gunpla_color_remove),
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
                customs.forEachIndexed { index, custom ->
                    InputChip(
                        selected = true,
                        enabled = enabled,
                        onClick = {
                            customs = customs.filterIndexed { i, _ -> i != index }
                            emit()
                        },
                        label = { Text(custom.name) },
                        leadingIcon = {
                            ColorDot(Color(customSwatchArgb(custom.hex)), bordered = true)
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(R.string.gunpla_color_remove),
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
            }
        }

        OutlinedTextField(
            value = draftName,
            onValueChange = { draftName = it },
            label = { Text(stringResource(R.string.gunpla_color_other)) },
            placeholder = { Text(stringResource(R.string.gunpla_color_custom_hint)) },
            singleLine = true,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(draftColor)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
            Text(draftHex, style = MaterialTheme.typography.bodySmall)
        }
        GradientSlider(
            value = hue / 360f,
            onValueChange = { hue = it * 360f },
            brush = Brush.horizontalGradient(HUE_COLORS),
            enabled = enabled,
            contentDescription = stringResource(R.string.gunpla_color_hue),
        )
        GradientSlider(
            value = saturation,
            onValueChange = { saturation = it },
            brush = Brush.horizontalGradient(
                listOf(hsvToColor(hue, 0f, brightness), hsvToColor(hue, 1f, brightness)),
            ),
            enabled = enabled,
            contentDescription = stringResource(R.string.gunpla_color_saturation),
        )
        GradientSlider(
            value = brightness,
            onValueChange = { brightness = it },
            brush = Brush.horizontalGradient(
                listOf(Color.Black, hsvToColor(hue, saturation, 1f)),
            ),
            enabled = enabled,
            contentDescription = stringResource(R.string.gunpla_color_brightness),
        )

        Button(
            onClick = {
                val name = draftName.trim()
                customs = customs + CustomColor(name, draftHex)
                draftName = ""
                emit()
                // Keep the color on the account so it shows up in the saved row next time.
                val alreadySaved = savedColors.any { it.hex.equals(draftHex, ignoreCase = true) && it.name == (name.ifEmpty { draftHex }) }
                if (!alreadySaved) onSaveColor(name, draftHex)
            },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text(stringResource(R.string.gunpla_color_add), Modifier.padding(start = 4.dp))
        }
    }
}

/** A color the dropdown can add, with how many runners already use it. */
private sealed interface ColorOption {
    val count: Int

    data class Preset(val preset: GunplaColorPreset, override val count: Int) : ColorOption
    data class Saved(val color: GunplaSavedColor, override val count: Int) : ColorOption
}

/**
 * Row of color swatches for a stored runner color string, without the names. Preset ids use
 * their fixed color; custom entries use their picked hex (gray when they have none).
 */
@Composable
fun RunnerColorDots(value: String, modifier: Modifier = Modifier) {
    val parsed = remember(value) { parseRunnerColors(value) }
    val presetDots = parsed.presetIds.mapNotNull { id ->
        GUNPLA_COLOR_PRESETS.firstOrNull { it.id == id }?.let { Color(it.argb) to it.bordered }
    }
    val customDots = parsed.custom.map { token ->
        val custom = splitCustomColor(token)
        Color(customSwatchArgb(custom.hex)) to true
    }
    Row(
        modifier = modifier.semantics { contentDescription = value },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        (presetDots + customDots).forEach { (color, bordered) ->
            ColorDot(color, bordered)
        }
    }
}

@Composable
private fun ColorDot(color: Color, bordered: Boolean) {
    Box(
        Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (bordered) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                else Modifier,
            ),
    )
}

/** Slider drawn over a gradient track, so the track itself shows the color range. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GradientSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    brush: Brush,
    enabled: Boolean,
    contentDescription: String,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(24.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(brush),
    ) {
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
            ),
        )
    }
}

/**
 * Hue, saturation and brightness editor for a single "#RRGGBB" value. Reports each change as
 * hex. It only re-reads [hex] when that value differs from what it last reported, so dragging
 * a slider to gray does not jump the hue back to zero.
 */
@Composable
fun HsvColorEditor(
    hex: String,
    enabled: Boolean,
    onHexChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var hue by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(0f) }
    var brightness by remember { mutableFloatStateOf(0.72f) }
    var current by remember { mutableStateOf("") }

    fun readFrom(value: String) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(customSwatchArgb(value).toInt(), hsv)
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
        current = hsvToHex(hue, saturation, brightness)
    }

    LaunchedEffect(hex) {
        if (!hex.equals(current, ignoreCase = true)) readFrom(hex)
    }

    fun update(newHue: Float = hue, newSaturation: Float = saturation, newBrightness: Float = brightness) {
        hue = newHue
        saturation = newSaturation
        brightness = newBrightness
        current = hsvToHex(hue, saturation, brightness)
        onHexChange(current)
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(hsvToColor(hue, saturation, brightness))
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
            Text(current, style = MaterialTheme.typography.bodySmall)
        }
        GradientSlider(
            value = hue / 360f,
            onValueChange = { update(newHue = it * 360f) },
            brush = Brush.horizontalGradient(HUE_COLORS),
            enabled = enabled,
            contentDescription = "",
        )
        GradientSlider(
            value = saturation,
            onValueChange = { update(newSaturation = it) },
            brush = Brush.horizontalGradient(
                listOf(hsvToColor(hue, 0f, brightness), hsvToColor(hue, 1f, brightness)),
            ),
            enabled = enabled,
            contentDescription = "",
        )
        GradientSlider(
            value = brightness,
            onValueChange = { update(newBrightness = it) },
            brush = Brush.horizontalGradient(listOf(Color.Black, hsvToColor(hue, saturation, 1f))),
            enabled = enabled,
            contentDescription = "",
        )
    }
}
