// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui

import android.Manifest
import android.app.Application
import android.content.ContextWrapper
import android.app.NotificationManager
import android.app.job.JobInfo
import android.app.job.JobScheduler
import androidx.test.core.app.ApplicationProvider
import com.hongguotv.core.AppUpdate
import com.hongguotv.nativeapp.BuildConfig
import com.hongguotv.nativeapp.UpdateReminderJob
import com.hongguotv.nativeapp.UpdateReminders
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateReminderTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val phone = object : ContextWrapper(app) {
        override fun getPackageName() = AppUpdate.PACKAGE
    }
    private val scheduler = app.getSystemService(JobScheduler::class.java)
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val next = AppUpdate(BuildConfig.VERSION_CODE.toLong() + 1, "2.2.2-phone.46",
        23, "phone-v2.2.2-46", "Go.apk", 1000, "a".repeat(64), "测试", "")

    @Test fun disabledUntilGrantedAndExplicitlyEnabled() {
        assertFalse(UpdateReminders.enabled(app))
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(UpdateReminders.configure(phone, true))
        assertTrue(scheduler.allPendingJobs.isEmpty())
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(UpdateReminders.configure(phone, true))
        val job = scheduler.allPendingJobs.single()
        assertEquals(UpdateReminderJob::class.java.name, job.service.className)
        assertEquals(JobInfo.NETWORK_TYPE_ANY, job.networkType)
        assertTrue(job.isPeriodic && job.isPersisted)
        assertEquals(UpdateReminders.INTERVAL, job.intervalMillis)
        UpdateReminders.configure(phone, false)
        assertTrue(scheduler.allPendingJobs.isEmpty())
    }

    @Test fun onlyNewCompatibleReleaseNotifiesOnceAndOpensUpdateDialog() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        UpdateReminders.notifyIfNew(app, next)
        assertTrue(manager.activeNotifications.isEmpty())
        assertTrue(UpdateReminders.configure(phone, true))
        UpdateReminders.notifyIfNew(app, next.copy(versionCode = BuildConfig.VERSION_CODE.toLong()))
        UpdateReminders.notifyIfNew(app, next.copy(minSdk = 35))
        assertTrue(manager.activeNotifications.isEmpty())
        UpdateReminders.notifyIfNew(app, next)
        val notification = manager.activeNotifications.single().notification
        val intent = shadowOf(notification.contentIntent).savedIntent
        assertEquals(UpdateReminders.ACTION, intent.action)
        assertEquals(ComposeActivity::class.java.name, intent.component?.className)
        manager.cancelAll()
        UpdateReminders.notifyIfNew(app, next)
        assertTrue(manager.activeNotifications.isEmpty())
        UpdateReminders.notifyIfNew(app, next.copy(versionCode = next.versionCode + 1))
        assertEquals(1, manager.activeNotifications.size)
        UpdateReminders.configure(phone, false)
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test fun foregroundAcknowledgementSuppressesTheSameBackgroundReminder() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(UpdateReminders.configure(phone, true))
        UpdateReminders.acknowledge(app, next.versionCode)
        UpdateReminders.notifyIfNew(app, next)
        assertTrue(manager.activeNotifications.isEmpty())
        assertFalse(UpdateReminders.seen(app, next.versionCode + 1))
    }
}
