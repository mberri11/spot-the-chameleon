package com.simobr.spotthechameleon.core.audio

import androidx.annotation.RawRes
import com.simobr.spotthechameleon.R

/** Every sound effect (docs/SOUND.md). The name is the file name in res/raw. */
enum class Sfx(@param:RawRes val res: Int) {
    TAP_UI(R.raw.sfx_tap_ui),
    POP_TONGUE(R.raw.sfx_pop_tongue),
    THUD_SOFT(R.raw.sfx_thud_soft),
    TICK(R.raw.sfx_tick),
    TICK_HIGH(R.raw.sfx_tick_high),
    WHOOSH(R.raw.sfx_whoosh),
    SQUINT(R.raw.sfx_squint),
    STING_DOWN(R.raw.sfx_sting_down),
    FANFARE(R.raw.sfx_fanfare),
    CHIME(R.raw.sfx_chime),
    CRICKET(R.raw.sfx_cricket),
}
