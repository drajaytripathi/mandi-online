package com.mandionline.app.data

import android.content.Context

/** Small on-device settings. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("mandi_prefs", Context.MODE_PRIVATE)

    var languageChosen: Boolean
        get() = sp.getBoolean("language_chosen", false)
        set(v) = sp.edit().putBoolean("language_chosen", v).apply()

    var consentAccepted: Boolean
        get() = sp.getBoolean("consent_accepted", false)
        set(v) = sp.edit().putBoolean("consent_accepted", v).apply()

    /** Last district the buyer looked at, so the app reopens there. */
    var lastDistrictCode: String?
        get() = sp.getString("last_district", null)
        set(v) = sp.edit().putString("last_district", v).apply()
}
