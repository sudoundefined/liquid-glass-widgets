package com.liquidglass.widgets.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.liquidglass.widgets.R
import com.liquidglass.widgets.core.data.BackupValidator
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.StylePackCodec
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.data.WidgetRegistry
import com.liquidglass.widgets.core.data.WidgetStylePack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class StyleTarget(val id: Int, val type: String, val title: String)

/** Hosted outside the lazy list. Never place file contents, card text or mapping choices in saved state. */
@Composable
internal fun rememberStyleTransfer(
    prefs: GlassPreferencesRepository,
    targets: List<StyleTarget>,
    onToast: (String) -> Unit,
    onApplied: () -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var selection by remember { mutableStateOf(listOf<StyleTarget>()) }
    var imported by remember { mutableStateOf<WidgetStylePack?>(null) }
    var mapping by remember { mutableStateOf(mapOf<Int, Int>()) }
    var cards by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }

    fun reset() {
        open = false
        pending = null
        cards = false
        imported = null
        selection = emptyList()
        mapping = emptyMap()
    }
    fun perform(error: Int, action: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                pending = null
                onToast(context.getString(error))
            } finally {
                busy = false
            }
        }
    }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val raw = pending
        pending = null
        if (uri != null && raw == null) onToast(context.getString(R.string.pack_write_error))
        if (uri != null && raw != null) perform(R.string.pack_write_error) {
            withContext(Dispatchers.IO) {
                checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use {
                    it.write(raw.toByteArray(Charsets.UTF_8))
                }
            }
            reset()
            onToast(context.getString(R.string.pack_saved))
        }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) perform(R.string.pack_read_error) {
            val pack = withContext(Dispatchers.IO) {
                val raw = checkNotNull(context.contentResolver.openInputStream(uri)).use { BackupValidator.readBounded(it) }
                StylePackCodec.decode(raw)
            }
            reset()
            imported = pack
            open = true
        }
    }

    val pack = imported
    val choices = pack?.items?.map { item -> targets.filter { it.type == item.profile.widgetTypeId } }.orEmpty()
    val ready = if (pack == null) selection.isNotEmpty() && selection.all { it in targets }
        else choices.indices.all { index -> choices[index].any { it.id == mapping[index] } } &&
            mapping.values.distinct().size == choices.size
    val allowCards = pack?.items?.any { it.template != null } ?: selection.any { it.type == "custom_builder" }

    if (open) AlertDialog(
        onDismissRequest = { if (!busy) reset() },
        title = { Text(stringResource(if (pack == null) R.string.pack_transfer else R.string.pack_target)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pack == null) {
                    TextButton(onClick = {
                        perform(R.string.pack_read_error) { load.launch(arrayOf("application/json", "text/plain")) }
                    }, enabled = !busy) {
                        Text(stringResource(R.string.pack_import))
                    }
                    Text(stringResource(R.string.pack_choose), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.pack_explain))
                    targets.forEach { target ->
                        val checked = target in selection
                        PackToggle(target.title, checked, !busy && (checked || selection.size < StylePackCodec.LIMIT)) {
                            selection = if (it) selection + target else selection - target
                            if (selection.none { item -> item.type == "custom_builder" }) cards = false
                        }
                    }
                } else {
                    Text(stringResource(R.string.pack_mapping))
                    if (allowCards) {
                        PackToggle(stringResource(R.string.pack_include), cards, !busy) { cards = it }
                        Text(stringResource(R.string.pack_warning), style = MaterialTheme.typography.bodySmall)
                    }
                    pack.items.forEachIndexed { index, item ->
                        val title = WidgetRegistry.catalog.first { it.id == item.profile.widgetTypeId }.title
                        Text(stringResource(R.string.pack_source, index + 1, title, item.profile.appearance.material.label),
                            style = MaterialTheme.typography.titleSmall)
                        if (cards) item.template?.blocks?.forEach { block ->
                            if (block.text.isNotBlank()) Text(block.text, style = MaterialTheme.typography.bodySmall)
                        }
                        if (choices[index].isEmpty()) Text(stringResource(R.string.pack_missing))
                        Column(Modifier.selectableGroup()) {
                            choices[index].forEach { target ->
                                val checked = mapping[index] == target.id
                                val enabled = !busy
                                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                                    selected = checked, enabled = enabled, role = Role.RadioButton,
                                    onClick = {
                                        mapping = mapping.filterValues { it != target.id } + (index to target.id)
                                    }
                                ), verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(checked, null, enabled = enabled)
                                    Text(target.title, Modifier.padding(start = 10.dp))
                                }
                            }
                        }
                    }
                }
                if (pack == null && allowCards) {
                    PackToggle(stringResource(R.string.pack_include), cards, !busy) { cards = it }
                    Text(stringResource(R.string.pack_warning), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { reset() }, enabled = !busy) { Text(stringResource(R.string.pack_cancel)) }
        },
        confirmButton = {
            TextButton(enabled = !busy && ready, onClick = {
                val include = cards && allowCards
                if (pack == null) {
                    val sources = selection.map { it.id to it.type }
                    perform(R.string.pack_write_error) {
                        pending = withContext(Dispatchers.IO) { prefs.exportStylePack(sources, include) }
                        save.launch("glascend-styles.json")
                    }
                } else {
                    val ids = pack.items.indices.map { mapping.getValue(it) }
                    perform(R.string.pack_apply_error) {
                        withContext(Dispatchers.IO) { prefs.importStylePack(pack, ids, include) }
                        reset()
                        onApplied()
                        val refreshed = ids.mapIndexed { i, id ->
                            val entry = WidgetRegistry.catalog.first { it.id == pack.items[i].profile.widgetTypeId }
                            runCatching { SyncWorkers.refreshSingleWidget(context, id, entry.providerClass) }.isSuccess
                        }
                        onToast(context.getString(if (refreshed.all { it }) R.string.pack_done else R.string.pack_refresh))
                    }
                }
            }) {
                Text(if (pack == null) stringResource(R.string.pack_export, selection.size)
                    else stringResource(R.string.pack_apply))
            }
        }
    )
    return { if (!busy) { reset(); open = true } }
}

@Composable
private fun PackToggle(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, enabled, Role.Checkbox, onChange),
        verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, null, enabled = enabled)
        Text(label, Modifier.padding(start = 10.dp))
    }
}
