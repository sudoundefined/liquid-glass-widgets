package com.liquidglass.widgets.studio

import androidx.lifecycle.ViewModel
import com.liquidglass.widgets.core.data.GlassPresetSnapshot
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.SurfaceFinish
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Pure Kotlin state holder for Glasora Studio's non-destructive draft editing
 * and bounded multi-step Undo/Redo history (20 snapshots).
 * Changes stay in memory until the user explicitly taps Apply globally or Apply to widget.
 */
data class StudioDraftState(
    val draft: GlassStyleConfig = GlassStyleConfig(),
    val baseline: GlassStyleConfig = GlassStyleConfig(),
    val undoStack: List<GlassPresetSnapshot> = emptyList(),
    val redoStack: List<GlassPresetSnapshot> = emptyList(),
    val isDirty: Boolean = false,
    val initialized: Boolean = false
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val previousSnapshot: GlassPresetSnapshot? get() = undoStack.lastOrNull()
}

class StudioViewModel : ViewModel() {

    companion object {
        const val MAX_HISTORY = 20
    }

    private val _state = MutableStateFlow(StudioDraftState())
    val state: StateFlow<StudioDraftState> = _state.asStateFlow()

    fun syncPersistedBaseline(persisted: GlassStyleConfig) {
        _state.update { cur ->
            if (!cur.initialized) {
                cur.copy(draft = persisted, baseline = persisted, initialized = true, isDirty = false)
            } else if (!cur.isDirty) {
                cur.copy(draft = persisted, baseline = persisted)
            } else {
                cur.copy(baseline = persisted)
            }
        }
    }

    fun updateDraft(updated: GlassStyleConfig, recordUndo: Boolean = false) {
        _state.update { cur ->
            val nextUndo = if (recordUndo) {
                val snap = GlassPresetSnapshot.fromConfig(cur.draft)
                if (cur.undoStack.lastOrNull() != snap) (cur.undoStack + snap).takeLast(MAX_HISTORY) else cur.undoStack
            } else cur.undoStack
            val nextRedo = if (recordUndo) emptyList() else cur.redoStack
            cur.copy(
                draft = updated,
                undoStack = nextUndo,
                redoStack = nextRedo,
                isDirty = updated != cur.baseline,
                initialized = true
            )
        }
    }

    fun pushUndoCheckpoint() {
        _state.update { cur ->
            val snap = GlassPresetSnapshot.fromConfig(cur.draft)
            if (cur.undoStack.lastOrNull() == snap) cur
            else cur.copy(
                undoStack = (cur.undoStack + snap).takeLast(MAX_HISTORY),
                redoStack = emptyList()
            )
        }
    }

    fun undo(): Boolean {
        var didUndo = false
        _state.update { cur ->
            val prev = cur.undoStack.lastOrNull() ?: return@update cur
            didUndo = true
            val currentSnap = GlassPresetSnapshot.fromConfig(cur.draft)
            val restored = prev.applyTo(cur.draft)
            cur.copy(
                draft = restored,
                undoStack = cur.undoStack.dropLast(1),
                redoStack = (cur.redoStack + currentSnap).takeLast(MAX_HISTORY),
                isDirty = restored != cur.baseline
            )
        }
        return didUndo
    }

    fun redo(): Boolean {
        var didRedo = false
        _state.update { cur ->
            val next = cur.redoStack.lastOrNull() ?: return@update cur
            didRedo = true
            val currentSnap = GlassPresetSnapshot.fromConfig(cur.draft)
            val restored = next.applyTo(cur.draft)
            cur.copy(
                draft = restored,
                undoStack = (cur.undoStack + currentSnap).takeLast(MAX_HISTORY),
                redoStack = cur.redoStack.dropLast(1),
                isDirty = restored != cur.baseline
            )
        }
        return didRedo
    }

    fun resetDraftToDefaults() {
        pushUndoCheckpoint()
        _state.update { cur ->
            val defaults = cur.draft.copy(
                opacity = 0.28f,
                blurRadiusPx = 26f,
                cornerRadiusDp = 24f,
                glassMaterial = GlassMaterial.ADAPTIVE,
                preset = GlassMaterial.ADAPTIVE.toLegacyPreset(),
                finish = SurfaceFinish.FROSTED,
                accentKey = "Dynamic",
                autoDayNight = false
            )
            cur.copy(draft = defaults, isDirty = defaults != cur.baseline)
        }
    }

    fun discardDraft() {
        _state.update { cur ->
            cur.copy(draft = cur.baseline, isDirty = false, undoStack = emptyList(), redoStack = emptyList())
        }
    }

    fun markApplied(applied: GlassStyleConfig) {
        _state.update { cur ->
            cur.copy(draft = applied, baseline = applied, isDirty = false)
        }
    }
}
