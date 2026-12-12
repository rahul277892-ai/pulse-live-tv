package com.pulselivetv.app

import android.content.Context
import androidx.core.content.edit

object FavoriteStore {
    private const val PREFS = "pulse_live_tv"
    private const val KEY_FAVORITES = "favorite_urls"

    fun isFavorite(context: Context, url: String): Boolean =
        getFavorites(context).contains(url)

    fun toggle(context: Context, url: String) {
        val favorites = getFavorites(context).toMutableSet()
        if (!favorites.add(url)) favorites.remove(url)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putStringSet(KEY_FAVORITES, favorites)
        }
    }

    fun getFavorites(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()
}
