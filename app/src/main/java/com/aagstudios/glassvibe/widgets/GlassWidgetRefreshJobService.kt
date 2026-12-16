package com.aagstudios.glassvibe.widgets

import android.app.job.JobParameters
import android.app.job.JobService
import com.aagstudios.glassvibe.repository.NetworkDataRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Battery-aware periodic refresh job for installed home-screen widgets.
 * Refreshes weather/crypto caches (if online) and updates active widgets cleanly,
 * then immediately cancels itself if no widgets remain installed.
 */
class GlassWidgetRefreshJobService : JobService() {

    private var currentJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        if (!GlassWidgetStore.hasAnyActiveWidgets(applicationContext)) {
            GlassWidgetLogger.info(applicationContext, "GlassWidgetRefreshJob", "No active widgets; cancelling periodic job")
            GlassWidgetFlowTicker.cancelRefreshJob(applicationContext)
            IosWidgetUpdateScheduler.cancelAll(applicationContext)
            WidgetMotionService.stop(applicationContext)
            return false
        }

        GlassWidgetLogger.info(applicationContext, "GlassWidgetRefreshJob", "Starting scheduled widget refresh")
        currentJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                NetworkDataRepository.refreshAllIfStale(applicationContext)
                val updated = GlassWidgetFlowTicker.updateAllWidgetsNow(applicationContext)
                IosWidgetUpdateScheduler.rescheduleAll(applicationContext)
                WidgetMotionService.ensureRunning(applicationContext)
                GlassWidgetLogger.info(applicationContext, "GlassWidgetRefreshJob", "Completed refresh updated=$updated widgets")
            } catch (e: Exception) {
                GlassWidgetLogger.error(applicationContext, "GlassWidgetRefreshJob", "Scheduled refresh failed", e)
            } finally {
                try {
                    jobFinished(params, false)
                } catch (_: Exception) {
                }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        GlassWidgetLogger.warn(applicationContext, "GlassWidgetRefreshJob", "Job stopped before completion")
        currentJob?.cancel()
        return false
    }
}
