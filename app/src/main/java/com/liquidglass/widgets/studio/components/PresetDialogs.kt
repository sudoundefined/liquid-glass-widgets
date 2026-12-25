package com.liquidglass.widgets.studio.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.liquidglass.widgets.core.data.PresetValidator
import com.liquidglass.widgets.core.data.SavedGlassPreset
import com.liquidglass.widgets.studio.LocalStudioColors

sealed class PresetModalState {
    data object Save : PresetModalState()
    data class Rename(val preset: SavedGlassPreset) : PresetModalState()
    data object Import : PresetModalState()
    data class Share(val preset: SavedGlassPreset) : PresetModalState()
    data class Delete(val preset: SavedGlassPreset) : PresetModalState()
}

@Composable
fun PresetModalHost(
    state: PresetModalState?,
    onDismiss: () -> Unit,
    onSaveNew: (String) -> Unit,
    onRename: (SavedGlassPreset, String) -> Unit,
    onImport: (SavedGlassPreset) -> Unit,
    onShareCopied: () -> Unit,
    onDelete: (SavedGlassPreset) -> Unit
) {
    if (state == null) return
    val c = LocalStudioColors.current
    val clipboard = LocalClipboardManager.current

    val initialText = remember(state) {
        when (state) {
            is PresetModalState.Save -> "My glass look"
            is PresetModalState.Rename -> state.preset.name
            is PresetModalState.Share -> PresetValidator.encodeShareJson(state.preset)
            is PresetModalState.Import -> ""
            is PresetModalState.Delete -> ""
        }
    }

    var textValue by remember(state) { mutableStateOf(initialText) }
    var errorText by remember(state) { mutableStateOf("") }

    val (title, desc, actionLabel) = when (state) {
        is PresetModalState.Save -> Triple("Save glass preset", "Give this look a name.", "Save")
        is PresetModalState.Rename -> Triple("Rename preset", "Give this look a name.", "Save")
        is PresetModalState.Import -> Triple("Import preset code", "Paste the JSON preset shared with you.", "Import")
        is PresetModalState.Share -> Triple("Share preset code", "Copy this code into another device's preset importer.", "Copy")
        is PresetModalState.Delete -> Triple("Delete preset?", "Remove “${state.preset.name}” from your saved presets.", "Delete")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = c.surface,
            border = BorderStroke(1.dp, c.edge),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(text = title, style = MaterialTheme.typography.titleLarge, color = c.ink)
                Text(text = desc, style = MaterialTheme.typography.bodyMedium, color = c.sub)

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = c.bg,
                    unfocusedContainerColor = c.bg,
                    focusedBorderColor = c.mint,
                    unfocusedBorderColor = c.edge,
                    focusedTextColor = c.ink,
                    unfocusedTextColor = c.ink,
                    cursorColor = c.mint
                )

                when (state) {
                    is PresetModalState.Save, is PresetModalState.Rename -> {
                        OutlinedTextField(
                            value = textValue,
                            onValueChange = {
                                if (it.length <= 60) {
                                    textValue = it
                                    errorText = ""
                                }
                            },
                            placeholder = { Text("Preset name", color = c.sub) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is PresetModalState.Import -> {
                        OutlinedTextField(
                            value = textValue,
                            onValueChange = {
                                textValue = it
                                errorText = ""
                            },
                            placeholder = { Text("Paste preset JSON", color = c.sub) },
                            minLines = 5,
                            maxLines = 8,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is PresetModalState.Share -> {
                        val qrBitmap = androidx.compose.runtime.remember(textValue) {
                            if (com.liquidglass.widgets.core.util.QrCodeGenerator.canEncode(textValue)) {
                                runCatching {
                                    com.liquidglass.widgets.core.util.QrCodeGenerator.renderQrBitmap(textValue, 440)
                                }.getOrNull()
                            } else null
                        }
                        if (qrBitmap != null) {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Preset share QR code",
                                    modifier = Modifier
                                        .size(180.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        } else {
                            Text(
                                text = "Preset JSON exceeds QR limit (${com.liquidglass.widgets.core.util.QrCodeGenerator.MAX_PAYLOAD_BYTES} bytes). Copy code below.",
                                fontSize = 11.sp,
                                color = c.sub
                            )
                        }
                        OutlinedTextField(
                            value = textValue,
                            onValueChange = {},
                            readOnly = true,
                            minLines = 4,
                            maxLines = 8,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is PresetModalState.Delete -> Unit
                }

                if (errorText.isNotEmpty()) {
                    Text(text = errorText, fontSize = 12.sp, color = c.errorSoft)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioGhostButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    StudioPrimaryButton(
                        text = actionLabel,
                        minHeight = 42.dp,
                        cornerRadius = 15.dp,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            when (state) {
                                is PresetModalState.Save -> {
                                    val clean = textValue.trim()
                                    if (clean.isEmpty()) errorText = "Enter a preset name."
                                    else onSaveNew(clean)
                                }
                                is PresetModalState.Rename -> {
                                    val clean = textValue.trim()
                                    if (clean.isEmpty()) errorText = "Enter a preset name."
                                    else onRename(state.preset, clean)
                                }
                                is PresetModalState.Import -> {
                                    PresetValidator.parseAndValidate(textValue)
                                        .onSuccess { onImport(it) }
                                        .onFailure { errorText = it.message ?: "Paste a valid JSON preset." }
                                }
                                is PresetModalState.Share -> {
                                    clipboard.setText(AnnotatedString(textValue))
                                    onShareCopied()
                                }
                                is PresetModalState.Delete -> onDelete(state.preset)
                            }
                        }
                    )
                }
            }
        }
    }
}
