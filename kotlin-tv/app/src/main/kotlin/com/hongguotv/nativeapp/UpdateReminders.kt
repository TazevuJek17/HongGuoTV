// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.hongguotv.core.AppUpdate
import com.hongguotv.core.AppUpdateRepository
import com.hongguotv.nativeapp.ui.ComposeActivity
import kotlinx.coroutines.*

/** 用户主动开启后，系统只在有网络时调度检查。后台任务不下载 APK。 */
object UpdateReminders {
    const val ACTION = "com.x.hongguotv.review.OPEN_UPDATE"
    const val CHANNEL = "phone_updates"
    const val INTERVAL = 6 * 60 * 60 * 1000L
    private const val ID = 4501
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("phone_updates", Context.MODE_PRIVATE)
    fun enabled(ctx: Context) = prefs(ctx).getBoolean("enabled", false)

    fun permitted(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val manager = NotificationManagerCompat.from(ctx)
        if (!manager.areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < 26 || manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun configure(ctx: Context, enable: Boolean): Boolean {
        val scheduler = ctx.getSystemService(JobScheduler::class.java)
        if (!enable) {
            prefs(ctx).edit().putBoolean("enabled", false).apply()
            scheduler.cancel(ID)
            NotificationManagerCompat.from(ctx).cancel(ID)
            return true
        }
        if (ctx.packageName != AppUpdate.PACKAGE || !permitted(ctx)) return false
        if (Build.VERSION.SDK_INT >= 26) {
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "红果Go 版本更新", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val job = JobInfo.Builder(ID, ComponentName(ctx, UpdateReminderJob::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPersisted(true)
            .setPeriodic(INTERVAL)
            .build()
        val scheduled = runCatching { scheduler.schedule(job) == JobScheduler.RESULT_SUCCESS }.getOrDefault(false)
        prefs(ctx).edit().putBoolean("enabled", scheduled).apply()
        return scheduled
    }

    fun seen(ctx: Context, code: Long) = prefs(ctx).getLong("last", 0) >= code

    fun acknowledge(ctx: Context, code: Long) {
        if (!seen(ctx, code)) prefs(ctx).edit().putLong("last", code).apply()
        NotificationManagerCompat.from(ctx).cancel(ID)
    }

    fun notifyIfNew(ctx: Context, update: AppUpdate) {
        if (!enabled(ctx) || !permitted(ctx) || seen(ctx, update.versionCode) ||
            !update.newerThan(BuildConfig.VERSION_CODE.toLong(), Build.VERSION.SDK_INT)) return
        val intent = Intent(ctx, ComposeActivity::class.java).setAction(ACTION)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(ctx, ID, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("红果Go 有新版本")
            .setContentText("点击查看 ${update.versionName} 更新内容")
            .setContentIntent(pending).setAutoCancel(true).setOnlyAlertOnce(true).build()
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        NotificationManagerCompat.from(ctx).notify(ID, notification)
        prefs(ctx).edit().putLong("last", update.versionCode).apply()
    }
}

class UpdateReminderJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var running: Job? = null
    private var repo: AppUpdateRepository? = null

    override fun onStartJob(params: JobParameters): Boolean {
        if (packageName != AppUpdate.PACKAGE || !UpdateReminders.enabled(this) || !UpdateReminders.permitted(this)) return false
        val source = AppUpdateRepository()
        repo = source
        running = scope.launch {
            try {
                val update = withContext(Dispatchers.IO) { source.use { it.latest() } }
                UpdateReminders.notifyIfNew(this@UpdateReminderJob, update)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 网络或发布元数据暂时不可用，等待下一次周期检查。
            } finally {
                if (isActive) {
                    repo = null
                    jobFinished(params, false)
                }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        running?.cancel()
        repo?.cancel()
        repo = null
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        repo?.cancel()
        super.onDestroy()
    }
}
