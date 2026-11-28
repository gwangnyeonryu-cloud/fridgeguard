package com.fridgeguard.app

import android.content.Context
import android.content.SharedPreferences

object Store {
    const val KEY_ITEMS = "items"
    const val KEY_API = "apiKey"
    const val KEY_NOTIFIED = "notifiedDay"

    fun prefs(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences("fridgeguard", Context.MODE_PRIVATE)
}
