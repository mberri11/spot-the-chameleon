package com.simobr.spotthechameleon.core.ads

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.UserMessagingPlatform
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** 23 "Privacy & consent" (caption 23 / 04): shown only when UMP says privacy options are required. */
interface PrivacyOptions {
    /** UMP privacyOptionsRequirementStatus == REQUIRED (UNKNOWN until the P12 consent update has run). */
    fun required(): Boolean

    /** UserMessagingPlatform.showPrivacyOptionsForm(activity). */
    fun show(activity: Activity)
}

/** Reads UMP's cached status; the consent request itself (03 → 04) arrives in P12. */
@Singleton
class UmpPrivacyOptions @Inject constructor(@ApplicationContext private val context: Context) : PrivacyOptions {
    override fun required(): Boolean =
        UserMessagingPlatform.getConsentInformation(context).privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    override fun show(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { }
    }
}
