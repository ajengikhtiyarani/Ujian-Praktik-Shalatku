package com.example.shalatku.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
interface LocationSource {
    suspend fun getLastLocation(): Pair<Double, Double>?
    suspend fun getLocationName(lat: Double, lon: Double): String
}
class LocationProvider(private val context: Context) : LocationSource {

    @SuppressLint("MissingPermission")
    override suspend fun getLastLocation(): Pair<Double, Double>? {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null

        val client = LocationServices.getFusedLocationProviderClient(context)
        val cancellation = CancellationTokenSource()
        val current: Location? = try {
            withTimeoutOrNull(10_000L) {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
                    .awaitOrNull()
            }
        } finally {
            cancellation.cancel()
        }
        val location = current ?: client.lastLocation.awaitOrNull()
        return location?.let { it.latitude to it.longitude }
    }
    override suspend fun getLocationName(lat: Double, lon: Double): String =
        withContext(Dispatchers.IO) {
            val coordinates = String.format(Locale.US, "%.3f, %.3f", lat, lon)
            try {
                @Suppress("DEPRECATION")
                val address = Geocoder(context, Locale.getDefault())
                    .getFromLocation(lat, lon, 1)
                    ?.firstOrNull()
                val city = address?.locality ?: address?.subAdminArea ?: address?.adminArea
                listOfNotNull(city, address?.countryName)
                    .joinToString(", ")
                    .ifBlank { coordinates }
            } catch (e: Exception) {
                coordinates
            }
        }

    private suspend fun <T> Task<T>.awaitOrNull(): T? = suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            if (cont.isActive) cont.resume(if (task.isSuccessful) task.result else null)
        }
    }

    companion object {
        val FALLBACK_LOCATION = -7.7956 to 110.3695
    }
}
