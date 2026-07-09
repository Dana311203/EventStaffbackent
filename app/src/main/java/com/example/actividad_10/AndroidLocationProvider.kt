package com.example.actividad_10

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.actividad_10.eventstaff.EventStaffProcess
import com.example.actividad_10.eventstaff.ProcessStatus
import java.util.Locale

class AndroidLocationProvider(
    private val context: Context
) {
    fun getDeviceLocation(): ProcessStatus {
        if (!hasLocationPermission()) {
            return ProcessStatus(
                process = EventStaffProcess.ContentProvider,
                title = "Permiso de ubicacion pendiente",
                detail = "Concede ACCESS_FINE_LOCATION para obtener la ubicacion del dispositivo."
            )
        }

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) {
            return ProcessStatus(
                process = EventStaffProcess.ContentProvider,
                title = "Servicio de ubicacion no disponible",
                detail = "El dispositivo no cuenta con servicio de localizacion."
            )
        }

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )

        for (provider in providers) {
            try {
                val location = manager.getLastKnownLocation(provider) ?: continue
                val lat = String.format(Locale.US, "%.5f", location.latitude)
                val lng = String.format(Locale.US, "%.5f", location.longitude)
                val accuracy = if (location.hasAccuracy()) "${location.accuracy.toInt()} m" else "N/A"
                val providerName = when (provider) {
                    LocationManager.GPS_PROVIDER -> "GPS"
                    LocationManager.NETWORK_PROVIDER -> "Red"
                    else -> "Pasivo"
                }

                return ProcessStatus(
                    process = EventStaffProcess.ContentProvider,
                    title = "Ubicacion obtenida ($providerName)",
                    detail = "Latitud: $lat\nLongitud: $lng\nPrecision: $accuracy"
                )
            } catch (_: SecurityException) {
                continue
            }
        }

        return ProcessStatus(
            process = EventStaffProcess.ContentProvider,
            title = "Ubicacion no disponible",
            detail = "No hay una ubicacion reciente. Activa GPS o red y espera unos segundos."
        )
    }

    fun hasLocationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }
    }
}
