package com.blendedxr.gls.agent.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import com.blendedxr.gls.agent.BuildConfig
import com.blendedxr.gls.agent.R
import com.blendedxr.gls.agent.accessibility.AgentAccessibilityService
import com.blendedxr.gls.agent.actions.DeviceActions
import com.blendedxr.gls.agent.hub.HubClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import com.blendedxr.gls.agent.config.AgentSettings
import com.blendedxr.gls.agent.debugging.WirelessDebuggingKeeper

class AgentService : Service() {

    private val onCreateMessage = "AgentService created"

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        hubClient = HubClient(AgentSettings(this), DeviceActions(this))
        scope.launch { hubClient.run() }

        debuggingKeeper = WirelessDebuggingKeeper(this,AgentSettings(this), scope)
        debuggingKeeper.start()

        Log.i(TAG, onCreateMessage)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(TAG, "AgentService started, pid=${android.os.Process.myPid()}")

        Handler(Looper.getMainLooper()).postDelayed({
            val target = AgentSettings(this).autoLaunchPackage
            if (target.isNullOrBlank()) {
                Log.i(TAG, "No auto-launch app configured")
                return@postDelayed
            }
            val ok = AgentAccessibilityService.instance?.launchPackage(target)
            Log.i(TAG, "launch result $target:$ok")
        },LAUNCH_DELAY_MS)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        hubClient.stop()
        debuggingKeeper.stop()
        scope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                NOTIFICATION_NAME, NotificationManager.IMPORTANCE_LOW
            )
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(BuildConfig.AGENT_NAME)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .build()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var hubClient: HubClient
    private lateinit var debuggingKeeper: WirelessDebuggingKeeper
    companion object {
        private const val TAG = "${BuildConfig.AGENT_NAME}:Service"
        private const val CHANNEL_ID = "agent"
        private const val NOTIFICATION_NAME = "${BuildConfig.AGENT_NAME}"
        private const val NOTIFICATION_ID = 69
        private const val LAUNCH_DELAY_MS = 20_000L
        // methods
        fun start(context: Context) {
            context.startForegroundService(
                Intent(
                    context, AgentService::class.java))
        }

    }
}