package com.example.actividad_10

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay

class EventStaffSyncWorker(
    appContext: Context,
    workerParameters: WorkerParameters
) : CoroutineWorker(appContext, workerParameters) {
    override suspend fun doWork(): Result {
        delay(1_500)

        return Result.success(
            workDataOf(
                OUTPUT_MESSAGE to "Sincronizacion completada: personal y eventos actualizados."
            )
        )
    }

    companion object {
        const val OUTPUT_MESSAGE = "eventstaff_result"
    }
}
