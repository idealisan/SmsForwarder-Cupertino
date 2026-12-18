package cn.ppps.forwarder.core

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ForwardWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val from = inputData.getString(KEY_FROM)
        val content = inputData.getString(KEY_CONTENT)
        if (from == null || content == null) return@withContext Result.failure()
        val message = MessageData(
            from = from,
            content = content,
            time = inputData.getLong(KEY_TIME, System.currentTimeMillis()),
            sim = inputData.getString(KEY_SIM).orEmpty()
        )
        return@withContext try {
            Forwarder.handle(applicationContext, message)
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }

    companion object {
        const val KEY_FROM = "from"
        const val KEY_CONTENT = "content"
        const val KEY_TIME = "time"
        const val KEY_SIM = "sim"
    }
}