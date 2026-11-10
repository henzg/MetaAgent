package com.blendedxr.gls.agent.hub

import android.util.Log
import com.microsoft.signalr.HubConnection
import com.microsoft.signalr.HubConnectionBuilder
import com.microsoft.signalr.HubConnectionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.rx3.await
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

import com.blendedxr.gls.agent.BuildConfig
import com.blendedxr.gls.agent.actions.DeviceActions
import com.blendedxr.gls.agent.config.AgentSettings

class HubClient(private val settings: AgentSettings,
                private val actions: DeviceActions) {

    private var connection: HubConnection? = null
    private var connectedUrl: String? = null
    private val connectedLogMessage = "Connected to hub and said Hello"
    private val failedConnectionMessage = "Hub connection failed"
    private val hubClientNotConfiguredMessage = "Not configured yet, waiting"

    //init {
    //    connection?.on("Launch", { packageName:String ->
    //        val result = actions.launch(packageName)
    //        Log.i(TAG, "Launch: $result")
    //    }, String::class.java)
    //}
    private fun buildConnection(url: String): HubConnection {
        val built = HubConnectionBuilder.create(url).build()
        built.on("Launch", { packageName: String ->
            Log.i(TAG, "Launch: ${actions.launch(packageName)}")
        }, String::class.java)
        built.onClosed { HubStatus.connected = false }
        return built
    }
    private suspend fun connect(url: String, id: String, name: String) {
        connection?.stop()
        val fresh = buildConnection(url)
        connection = fresh
        try {
            fresh.start().await()
            fresh.invoke("Hello", id, name, "").await()
            connectedUrl = url
            HubStatus.connected = true
            Log.i(TAG, connectedLogMessage)
        } catch (e: Exception) {
            if (e is CancellationException) {
                throw e
            }
            Log.e(TAG, failedConnectionMessage + ": ${e.message}", e)
            HubStatus.connected = false
        }
    }

    suspend fun run() {
        while (true) {
            val url = settings.hubUrl
            val id = settings.deviceId
            if (!settings.isConfigured || url == null || id == null) {
                Log.i(TAG, hubClientNotConfiguredMessage)
            } else {
                val current = connection
                val needsConnected = current == null ||
                        current.connectionState != HubConnectionState.CONNECTED
                if (needsConnected) {
                    connect(url, id, settings.deviceName ?: id)
                }
            }
            delay(RETRY_DELAY)
        }
    }
    fun stop() {
        connection?.stop()
        HubStatus.connected = false
    }

    companion object {
        private const val TAG = "${BuildConfig.AGENT_NAME}:Hub"
        private val RETRY_DELAY = 5.seconds
    }
}