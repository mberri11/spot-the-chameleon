package com.simobr.spotthechameleon.feature.hide.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.audio.Sfx
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.hide.HideBooks
import com.simobr.spotthechameleon.core.data.hide.HideFinish
import com.simobr.spotthechameleon.core.domain.crickets.Crickets
import com.simobr.spotthechameleon.core.domain.fieldguide.NewSpecies
import com.simobr.spotthechameleon.core.domain.fieldguide.newSpecies
import com.simobr.spotthechameleon.core.domain.hide.HideRules
import com.simobr.spotthechameleon.core.domain.hide.TodaysHide
import com.simobr.spotthechameleon.core.domain.time.Clock
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 18. [results]: one per board played (true = found); [missed]: boards 1…20 not found (missed, or
 * never played when the hide was left). [nextHideMinutes] null = the hide is from an earlier day,
 * so today's is ready now.
 */
data class HideResultUiState(
    val day: Int,
    val results: List<Boolean>,
    val found: Int,
    val total: Int,
    val missed: List<Int>,
    val streak: Int,
    val crickets: Int,
    val nextHideMinutes: Long?,
    /** Sheet 15, once 18 has animated in; the next found species waits until this one closes. */
    val sheet: NewSpecies? = null,
)

/** Where 18 goes next. */
enum class HideResultExit {
    /** No hide to show (e.g. opened from the debug route list before any hide): → 05. */
    HOME,
}

/**
 * 18 Today's Hide – result. Opening it finishes the last hide started (idempotent: streak, total,
 * species, +10 once), so a hide left, finished or killed mid-way all end here. Fanfare + success
 * only on the open that finished it (not when 18 is opened again from Home).
 */
@HiltViewModel
class HideResultViewModel @Inject constructor(
    savedState: SavedStateHandle,
    books: HideBooks,
    content: ContentRepository,
    private val clock: Clock,
    private val audio: AudioController,
    private val haptics: Haptics,
) : ViewModel() {

    private val book = books.of(savedState)
    private val species = content.species
    private val finish = MutableStateFlow<HideFinish?>(null)
    private val sheet = MutableStateFlow<NewSpecies?>(null)
    private val queue = ArrayDeque<String>()
    private var entered = false
    private var introDone = false

    private val _exits = Channel<HideResultExit>(Channel.BUFFERED)
    val exits: Flow<HideResultExit> = _exits.receiveAsFlow()

    /** Minutes to local midnight, again at the start of every minute. */
    private val minutes: Flow<Long> = flow {
        while (true) {
            val now = clock.localNow()
            emit(HideRules.minutesToNextHide(now))
            delay((SECONDS_PER_MINUTE - now.second) * MS_PER_SECOND)
        }
    }

    /** Null until the hide is finished (one write). */
    val uiState: StateFlow<HideResultUiState?> = combine(finish, sheet, minutes) { f, open, mins ->
        f?.let { toUi(it, open, mins) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            val f = book.finish()
            if (f == null) {
                _exits.send(HideResultExit.HOME)
                return@launch
            }
            queue.addAll(f.newSpecies)
            finish.value = f
        }
    }

    /** Caption 18: success + fanfare, once, on the open that finished the hide. */
    fun onEntered() {
        val f = finish.value ?: return
        if (entered || !f.firstTime) return
        entered = true
        audio.play(Sfx.FANFARE)
        haptics.success()
    }

    /** The squares have filled: sheet 15 may show (never before this). */
    fun onIntroDone() {
        introDone = true
        showNext()
    }

    fun onSheetLater() = closeSheet()

    fun onSheetEquip() {
        val id = sheet.value?.id ?: return
        viewModelScope.launch { book.equip(id) }
        closeSheet()
    }

    private fun closeSheet() {
        sheet.value = null
        showNext()
    }

    private fun showNext() {
        if (!introDone || sheet.value != null) return
        val id = queue.removeFirstOrNull() ?: return
        sheet.value = species.newSpecies(id) ?: return showNext()
        // 15: bright chime + double tick.
        audio.play(Sfx.CHIME)
        haptics.doubleTick()
    }

    private fun toUi(f: HideFinish, open: NewSpecies?, mins: Long): HideResultUiState {
        val record = f.record
        return HideResultUiState(
            day = HideRules.dayNumber(f.stats.firstDate, record.date),
            results = record.results,
            found = record.found,
            total = TodaysHide.BOARDS,
            missed = HideRules.missed(record.results),
            streak = f.stats.streak,
            crickets = Crickets.HIDE_REWARD,
            nextHideMinutes = mins.takeIf { record.date == book.today() },
            sheet = open,
        )
    }

    private companion object {
        const val SECONDS_PER_MINUTE = 60L
        const val MS_PER_SECOND = 1_000L
    }
}
