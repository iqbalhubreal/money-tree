package com.moneytree.game.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import kotlin.math.round

/** Reads the last known *approximate* location, if the player allowed it. Nothing is stored or sent apart from the weather lookup. */
object LocationHelper {

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun approximate(context: Context): Pair<Double, Double>? {
        if (!hasPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        for (provider in listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)) {
            try {
                val loc = lm.getLastKnownLocation(provider)
                if (loc != null) {
                    // Round to ~10 km so we never use a precise position.
                    return round(loc.latitude * 10) / 10 to round(loc.longitude * 10) / 10
                }
            } catch (e: Exception) {
                // try the next provider
            }
        }
        return null
    }
}
