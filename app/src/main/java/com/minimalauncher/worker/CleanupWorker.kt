package com.minimalauncher.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.minimalauncher.repository.AppRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class CleanupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repo: AppRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        repo.pruneOldData()
        return Result.success()
    }
}
