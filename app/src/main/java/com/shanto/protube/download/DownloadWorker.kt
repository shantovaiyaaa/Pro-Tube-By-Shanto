package com.shanto.protube.download

import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.shanto.protube.ProTubeApplication
import com.shanto.protube.R
import com.shanto.protube.data.local.DownloadEntity
import com.shanto.protube.data.local.DownloadStatus
import com.shanto.protube.data.remote.OkHttpDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class DownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val videoUrl = inputData.getString(KEY_VIDEO_URL) ?: return@withContext Result.failure()
        val videoId = inputData.getString(KEY_VIDEO_ID) ?: "media"
        val title = inputData.getString(KEY_TITLE) ?: "Pro Tube Media"
        val channelName = inputData.getString(KEY_CHANNEL_NAME).orEmpty()
        val thumbnailUrl = inputData.getString(KEY_THUMBNAIL_URL).orEmpty()
        val streamUrl = inputData.getString(KEY_STREAM_URL) ?: return@withContext Result.failure()
        val isAudioOnly = inputData.getBoolean(KEY_IS_AUDIO_ONLY, false)
        val qualityLabel = inputData.getString(KEY_QUALITY_LABEL) ?: if (isAudioOnly) "Audio" else "Video"
        val fileExt = inputData.getString(KEY_FILE_EXT) ?: if (isAudioOnly) "m4a" else "mp4"

        val app = applicationContext as ProTubeApplication
        val downloadDao = app.container.database.downloadDao()
        val notificationId = videoUrl.hashCode()

        val downloadsDir = File(applicationContext.filesDir, "downloads").apply { mkdirs() }
        val safeName = "${videoId}_${if (isAudioOnly) "audio" else qualityLabel}".replace(Regex("[^A-Za-z0-9_-]"), "_")
        val targetFile = File(downloadsDir, "$safeName.$fileExt")

        downloadDao.upsert(
            DownloadEntity(
                videoUrl = videoUrl,
                videoId = videoId,
                title = title,
                channelName = channelName,
                thumbnailUrl = thumbnailUrl,
                localFilePath = targetFile.absolutePath,
                isAudioOnly = isAudioOnly,
                qualityLabel = qualityLabel,
                status = DownloadStatus.DOWNLOADING,
                progress = 0,
            )
        )

        setForeground(createForegroundInfo(notificationId, title, 0))

        try {
            val request = Request.Builder()
                .url(streamUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                )
                .build()

            val response = OkHttpDownloader.instance.client.newCall(request).execute()
            if (!response.isSuccessful) {
                response.close()
                throw IllegalStateException("HTTP ${response.code}")
            }

            val body = response.body ?: throw IllegalStateException("Empty body")
            val totalBytes = body.contentLength()
            var downloadedBytes = 0L
            var lastReportedProgress = -1

            body.byteStream().use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        if (isStopped) {
                            targetFile.delete()
                            downloadDao.updateProgress(
                                videoUrl = videoUrl,
                                status = DownloadStatus.FAILED,
                                progress = 0,
                                fileSizeBytes = 0L,
                                localFilePath = "",
                            )
                            return@withContext Result.failure()
                        }
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        val progress = if (totalBytes > 0) {
                            ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            50
                        }
                        if (progress != lastReportedProgress && (progress % 5 == 0 || progress == 100)) {
                            lastReportedProgress = progress
                            setForeground(createForegroundInfo(notificationId, title, progress))
                            downloadDao.updateProgress(
                                videoUrl = videoUrl,
                                status = DownloadStatus.DOWNLOADING,
                                progress = progress,
                                fileSizeBytes = downloadedBytes,
                                localFilePath = targetFile.absolutePath,
                            )
                        }
                    }
                    output.flush()
                }
            }

            downloadDao.updateProgress(
                videoUrl = videoUrl,
                status = DownloadStatus.COMPLETED,
                progress = 100,
                fileSizeBytes = targetFile.length(),
                localFilePath = targetFile.absolutePath,
            )

            showCompletedNotification(notificationId + 1, title)
            Result.success()
        } catch (e: Exception) {
            targetFile.delete()
            downloadDao.updateProgress(
                videoUrl = videoUrl,
                status = DownloadStatus.FAILED,
                progress = 0,
                fileSizeBytes = 0L,
                localFilePath = "",
            )
            Result.failure()
        }
    }

    private fun createForegroundInfo(notificationId: Int, title: String, progress: Int): ForegroundInfo {
        val notification = NotificationCompat.Builder(
            applicationContext,
            ProTubeApplication.CHANNEL_DOWNLOADS
        )
            .setContentTitle(title)
            .setContentText("Downloading $progress%")
            .setSmallIcon(R.drawable.pro_tube_logo)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress, progress == 0)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    private fun showCompletedNotification(notificationId: Int, title: String) {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        val notification = NotificationCompat.Builder(
            applicationContext,
            ProTubeApplication.CHANNEL_DOWNLOADS
        )
            .setContentTitle(title)
            .setContentText("Download complete")
            .setSmallIcon(R.drawable.pro_tube_logo)
            .setAutoCancel(true)
            .build()
        manager?.notify(notificationId, notification)
    }

    companion object {
        const val KEY_VIDEO_URL = "video_url"
        const val KEY_VIDEO_ID = "video_id"
        const val KEY_TITLE = "title"
        const val KEY_CHANNEL_NAME = "channel_name"
        const val KEY_THUMBNAIL_URL = "thumbnail_url"
        const val KEY_STREAM_URL = "stream_url"
        const val KEY_IS_AUDIO_ONLY = "is_audio_only"
        const val KEY_QUALITY_LABEL = "quality_label"
        const val KEY_FILE_EXT = "file_ext"

        fun enqueue(
            context: Context,
            videoUrl: String,
            videoId: String,
            title: String,
            channelName: String,
            thumbnailUrl: String,
            streamUrl: String,
            isAudioOnly: Boolean,
            qualityLabel: String,
            fileExt: String,
        ) {
            val data = Data.Builder()
                .putString(KEY_VIDEO_URL, videoUrl)
                .putString(KEY_VIDEO_ID, videoId)
                .putString(KEY_TITLE, title)
                .putString(KEY_CHANNEL_NAME, channelName)
                .putString(KEY_THUMBNAIL_URL, thumbnailUrl)
                .putString(KEY_STREAM_URL, streamUrl)
                .putBoolean(KEY_IS_AUDIO_ONLY, isAudioOnly)
                .putString(KEY_QUALITY_LABEL, qualityLabel)
                .putString(KEY_FILE_EXT, fileExt)
                .build()

            val request = OneTimeWorkRequestBuilder<DownloadWorker>()
                .setInputData(data)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "download_${videoUrl.hashCode()}",
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
