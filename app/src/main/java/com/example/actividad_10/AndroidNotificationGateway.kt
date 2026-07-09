package com.example.actividad_10

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.actividad_10.eventstaff.EventStaffNotification
import com.example.actividad_10.eventstaff.EventStaffProcess
import com.example.actividad_10.eventstaff.ProcessStatus

class AndroidNotificationGateway(
    private val context: Context
) {
    fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "EventStaff",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Avisos no intrusivos de eventos y asignaciones"
            enableVibration(false)
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun showAssignmentNotification(notification: EventStaffNotification): ProcessStatus {
        createChannel()

        if (!canPostNotifications()) {
            return ProcessStatus(
                process = EventStaffProcess.Notification,
                title = "Permiso de notificacion pendiente",
                detail = "Android requiere aceptar POST_NOTIFICATIONS antes de mostrar la alerta."
            )
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or immutableFlag()
        )

        val androidNotification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(notification.title)
            .setContentText(notification.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.message))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, androidNotification)

        return ProcessStatus(
            process = EventStaffProcess.Notification,
            title = "Notificacion local enviada",
            detail = notification.message
        )
    }

    fun showSyncCompletedNotification(): ProcessStatus {
        return showAssignmentNotification(
            EventStaffNotification(
                title = "EventStaff sincronizado",
                message = "La lista de meseros, encargados y eventos se actualizo en segundo plano."
            )
        )
    }

    private fun canPostNotifications(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun immutableFlag(): Int {
        return PendingIntent.FLAG_IMMUTABLE
    }

    companion object {
        private const val CHANNEL_ID = "eventstaff_assignments"
        private const val NOTIFICATION_ID = 1001
    }
}
