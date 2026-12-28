package com.liquidglass.widgets.core.data

import com.liquidglass.widgets.core.glass.GlassMaterial
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class CustomBlockType(val label: String) {
    TEXT("Text"),
    DATE("Date"),
    TIME("Live Time"),
    ICON("Icon"),
    IMAGE("Photo"),
    PROGRESS("Progress"),
    BATTERY("Battery"),
    WEATHER("Weather"),
    COUNTDOWN("Countdown")
}

@Serializable
enum class BlockLayoutOrientation(val label: String) {
    VERTICAL("Vertical"),
    HORIZONTAL("Horizontal")
}

@Serializable
enum class BlockAlignment(val label: String) {
    START("Start"),
    CENTER("Center"),
    END("End")
}

@Serializable
data class CustomBlock(
    val id: String,
    val type: CustomBlockType,
    val text: String = "",
    val iconKey: String = "spark",
    val progressPct: Int = 65,
    val sizeSp: Int = 14,
    val bold: Boolean = false
)

/**
 * Strictly validated declarative schema for Custom Builder 2.0 (Phase 5).
 * Zero executable scripts, zero arbitrary intents, zero untrusted network calls.
 */
@Serializable
data class CustomCardTemplateV2(
    val id: String = "tpl_default",
    val name: String = "Default Card",
    val schemaVersion: Int = CustomBuilderValidator.SCHEMA_VERSION,
    val orientation: BlockLayoutOrientation = BlockLayoutOrientation.VERTICAL,
    val alignment: BlockAlignment = BlockAlignment.START,
    val paddingDp: Int = 16,
    val spacingDp: Int = 6,
    val accentKey: String = "Mint",
    val materialOverride: GlassMaterial? = null,
    val tapAction: CustomWidgetTapAction = CustomWidgetTapAction.OPEN_APP,
    val photoUri: String? = null,
    val blocks: List<CustomBlock> = listOf(
        CustomBlock("b1", CustomBlockType.TEXT, text = "CUSTOM CARD", sizeSp = 10, bold = true),
        CustomBlock("b2", CustomBlockType.TIME, sizeSp = 28, bold = true),
        CustomBlock("b3", CustomBlockType.TEXT, text = "Tap to edit in Builder 2.0", sizeSp = 12)
    )
) {
    fun toLegacyV1(): CustomWidgetTemplate {
        val kicker = blocks.firstOrNull { it.type == CustomBlockType.TEXT }?.text ?: name
        val primary = blocks.firstOrNull { it.type != CustomBlockType.TEXT } ?: blocks.firstOrNull()
        val metric = when (primary?.type) {
            CustomBlockType.TIME -> CustomWidgetMetric.CLOCK
            CustomBlockType.DATE -> CustomWidgetMetric.DATE
            CustomBlockType.BATTERY -> CustomWidgetMetric.BATTERY
            CustomBlockType.WEATHER -> CustomWidgetMetric.WEATHER
            else -> CustomWidgetMetric.CUSTOM_TEXT
        }
        val subtitle = blocks.drop(1).firstOrNull { it.type == CustomBlockType.TEXT }?.text
            ?: "Declarative Builder 2.0"
        return CustomWidgetTemplate(
            title = kicker.take(32),
            subtitle = subtitle.take(64),
            metric = metric,
            customValue = primary?.text.orEmpty().ifBlank { name }.take(40),
            showKicker = kicker.isNotBlank(),
            tapAction = tapAction
        )
    }
}

fun CustomWidgetTemplate.toDeclarativeV2(id: String = "tpl_migrated"): CustomCardTemplateV2 {
    val primaryBlock = when (metric) {
        CustomWidgetMetric.CLOCK -> CustomBlock("b2", CustomBlockType.TIME, sizeSp = 28, bold = true)
        CustomWidgetMetric.DATE -> CustomBlock("b2", CustomBlockType.DATE, sizeSp = 22, bold = true)
        CustomWidgetMetric.BATTERY -> CustomBlock("b2", CustomBlockType.BATTERY, sizeSp = 24, bold = true)
        CustomWidgetMetric.WEATHER -> CustomBlock("b2", CustomBlockType.WEATHER, sizeSp = 24, bold = true)
        CustomWidgetMetric.NOTE -> CustomBlock("b2", CustomBlockType.TEXT, text = customValue.ifBlank { "Saved note" }, sizeSp = 18)
        CustomWidgetMetric.CUSTOM_TEXT -> CustomBlock("b2", CustomBlockType.TEXT, text = customValue.ifBlank { title }, sizeSp = 24, bold = true)
    }
    val blocks = buildList {
        if (showKicker && title.isNotBlank()) add(CustomBlock("b1", CustomBlockType.TEXT, text = title, sizeSp = 10, bold = true))
        add(primaryBlock)
        if (subtitle.isNotBlank()) add(CustomBlock("b3", CustomBlockType.TEXT, text = subtitle, sizeSp = 12))
    }
    return CustomCardTemplateV2(
        id = id,
        name = title.ifBlank { "Migrated Card" }.take(28),
        tapAction = tapAction,
        blocks = blocks
    )
}

object CustomBuilderValidator {
    const val SCHEMA_VERSION = 2
    const val MAX_TEMPLATES = 24
    const val MAX_BLOCKS = 6
    const val MAX_TEXT_LEN = 80
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun sanitize(template: CustomCardTemplateV2): CustomCardTemplateV2 {
        val safeBlocks = template.blocks.take(MAX_BLOCKS).mapIndexed { i, b ->
            b.copy(
                id = b.id.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "b${i + 1}" }.take(16),
                text = b.text.trim().filterNot { it.isISOControl() }.take(MAX_TEXT_LEN),
                iconKey = b.iconKey.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "spark" }.take(20),
                progressPct = b.progressPct.coerceIn(0, 100),
                sizeSp = b.sizeSp.coerceIn(10, 38)
            )
        }.ifEmpty { listOf(CustomBlock("b1", CustomBlockType.TEXT, text = "Glascend", sizeSp = 18)) }

        // Only allow local content:// Photo Picker URIs, never arbitrary http/file/intent URIs
        val safePhoto = template.photoUri?.takeIf { it.startsWith("content://") }

        return template.copy(
            id = template.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "tpl_default" }.take(32),
            name = template.name.trim().filterNot { it.isISOControl() }.ifBlank { "Custom Card" }.take(32),
            schemaVersion = SCHEMA_VERSION,
            paddingDp = template.paddingDp.coerceIn(8, 28),
            spacingDp = template.spacingDp.coerceIn(2, 16),
            photoUri = safePhoto,
            blocks = safeBlocks
        )
    }

    fun exportJson(template: CustomCardTemplateV2): String = json.encodeToString(sanitize(template))
}
