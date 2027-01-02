package com.liquidglass.widgets.core.data

import com.liquidglass.widgets.core.glass.MeshWallpaperSpec
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Order is the transfer key. No launcher IDs, original names or photo grants cross devices. */
@Serializable
internal data class WidgetStylePack(val schema: String, val version: Int, val items: List<StylePackItem>)

@Serializable
internal data class StylePackItem(
    val profile: PortableWidgetProfile,
    val mesh: MeshWallpaperSpec? = null,
    val template: CustomCardTemplateV2? = null
)

internal object StylePackCodec {
    const val LIMIT = 12
    private const val SCHEMA = "glascend-widget-styles"
    private val json = Json { ignoreUnknownKeys = false; encodeDefaults = true }

    fun mesh(value: MeshWallpaperSpec): MeshWallpaperSpec = value.copy(
        id = "mesh", name = "Imported mesh",
        nodes = value.nodes.mapIndexed { index, node -> node.copy(id = "n$index") }
    ).sanitized()

    fun template(value: CustomCardTemplateV2): CustomCardTemplateV2 {
        require(value.blocks.none { it.type == CustomBlockType.IMAGE }) {
            "Photo blocks need local setup. Export without card text."
        }
        return CustomBuilderValidator.sanitize(value.copy(
            id = "card", name = "Imported card", tapAction = CustomWidgetTapAction.OPEN_APP, photoUri = null,
            blocks = value.blocks.mapIndexed { index, block ->
                block.copy(id = "b$index", text = if (block.type == CustomBlockType.TEXT) block.text else "")
            }
        ))
    }

    fun validate(pack: WidgetStylePack): WidgetStylePack {
        require(pack.schema == SCHEMA && pack.version == 1 && pack.items.size in 1..LIMIT)
        pack.items.forEach { item ->
            val profile = PortableWidgetProfileCodec.validate(item.profile)
            require(profile.content == null)
            item.template?.let { card ->
                require(profile.widgetTypeId == "custom_builder" && card.photoUri == null)
                require(card.accentKey.length <= 32 && card.accentKey.none { it.isISOControl() })
                require(card == template(card))
            }
            item.mesh?.let { spec ->
                require(spec.nodes.size in 1..MeshWallpaperSpec.MAX_NODES)
                require(listOf(spec.baseStartArgb, spec.baseEndArgb).all { it in 0L..0xffffffffL })
                require(spec.nodes.all { it.colorArgb in 0L..0xffffffffL })
                require(mesh(spec) == spec)
            }
        }
        return pack
    }

    fun encode(items: List<StylePackItem>): String {
        val raw = json.encodeToString(validate(WidgetStylePack(SCHEMA, 1, items)))
        require(raw.toByteArray(Charsets.UTF_8).size <= BackupValidator.MAX_BACKUP_BYTES)
        return raw
    }

    fun decode(raw: String): WidgetStylePack {
        require(raw.length <= BackupValidator.MAX_BACKUP_CHARS &&
            raw.toByteArray(Charsets.UTF_8).size <= BackupValidator.MAX_BACKUP_BYTES)
        BackupValidator.validateNesting(raw)
        return validate(json.decodeFromString(WidgetStylePack.serializer(), raw))
    }

    fun checkTargets(pack: WidgetStylePack, targets: List<Int>) {
        validate(pack)
        require(targets.size == pack.items.size && targets.all { it > 0 } &&
            targets.distinct().size == targets.size)
    }
}
