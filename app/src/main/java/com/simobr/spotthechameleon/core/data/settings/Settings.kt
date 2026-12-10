package com.simobr.spotthechameleon.core.data.settings

import kotlinx.serialization.Serializable

/** LOGIC L10 Settings. Defaults as drawn on 23 Settings: sound and haptics on, the other two off. */
@Serializable
data class Settings(
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val cvdFriendly: Boolean = false,
    val brightnessBoost: Boolean = false,
) {
    companion object {
        const val FILE = "settings.json"
    }
}
