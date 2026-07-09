package com.example.actividad_10

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.actividad_10.eventstaff.EventStaffProcess
import com.example.actividad_10.eventstaff.ProcessStatus
import java.util.UUID

class AndroidBackgroundTaskScheduler(
    private val context: Context
) {
    fun scheduleRosterSync(): ScheduledWorkStatus {
        val request = OneTimeWorkRequestBuilder<EventStaffSyncWorker>()
            .addTag(WORK_TAG)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )

        return ScheduledWorkStatus(
            workId = request.id,
            status = ProcessStatus(
                process = EventStaffProcess.BackgroundTask,
                title = "Sincronizacion programada con WorkManager",
                detail = "Se encolo un trabajo para actualizar meseros, encargados y eventos sin bloquear la interfaz."
            )
        )
    }

    companion object {
        private const val WORK_NAME = "eventstaff_roster_sync"
        private const val WORK_TAG = "eventstaff"
    }
}

data class ScheduledWorkStatus(
    val workId: UUID,
    val status: ProcessStatus
)
