package com.blendedxr.gls.agent.debugging

import android.content.Context
import android.content.SharedPreferences
import android.database.ContentObserver
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.blendedxr.gls.agent.BuildConfig
import com.blendedxr.gls.agent.config.AgentSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

class WirelessDebuggingKeeper(private val context: Context,
                              private val settings: AgentSettings,
                              private val scope: CoroutineScope
) {
    @Volatile private var wifiUp = false
    @Volatile private var promptLogged = false
    private var attempt: Job? = null

    // wifi up/down
    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            wifiUp = true
            promptLogged = false
            tryTurnOn()
        }

        override fun onLost(network: Network) {
            wifiUp = false
            attempt?.cancel()

        }
    }

    // option changed from headset switch or mdm
    private val settingsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key != AgentSettings.KEY_KEEP_WIRELESS_DEBUGGING) {
                return@OnSharedPreferenceChangeListener
        }
            if (settings.keepWirelessDebugging) {
                tryTurnOn()
            } else {
                attempt?.cancel()
                WirelessDebugging.set(context, false)
            }

        }

    // adb_wifi_enabled changed by anyone
    private val settingObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            if (wifiUp && settings.keepWirelessDebugging && !WirelessDebugging.isOn(context) && !promptLogged) {
                Log.i(TAG, "Quest turned wireless debugging off to ask for approval. Tap Allow in the headset.")
                promptLogged = true
            }
        }
    }

    private fun tryTurnOn() {
        if (!settings.keepWirelessDebugging || !wifiUp)
        {
            return
        }

        attempt?.cancel()
        attempt = scope.launch {
            delay(SETTLE_DELAY)
            if (settings.keepWirelessDebugging && !WirelessDebugging.isOn(context))
            {
                val ok = WirelessDebugging.set(context, true)
                Log.i(TAG, if (ok) "Wireless debugging turned on" else "Couldn't turn wireless debugging on")
            }
        }
    }

    fun start() {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()

        connectivity().registerNetworkCallback(request, wifiCallback)
        settings.addListener(settingsListener)
        context.contentResolver.registerContentObserver(
            WirelessDebugging.uri(), false, settingObserver)
    }

    fun stop() {
        attempt?.cancel()
        connectivity().unregisterNetworkCallback(wifiCallback)
        settings.removeListener(settingsListener)
        context.contentResolver.unregisterContentObserver(settingObserver)

    }

    private fun connectivity() = context.getSystemService(ConnectivityManager::class.java)

    companion object {
        private const val TAG = "${BuildConfig.AGENT_NAME}:WirelessDebuggingKeeper"
        private val SETTLE_DELAY= 2.seconds
    }
}