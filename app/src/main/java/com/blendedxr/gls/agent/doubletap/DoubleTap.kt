package com.blendedxr.gls.agent.doubletap

import android.content.Context
import android.provider.Settings
import com.blendedxr.gls.agent.config.AgentSettings
import com.blendedxr.gls.agent.BuildConfig

object DoubleTap {
    private const val TAG = "${BuildConfig.AGENT_NAME}:DoubleTap"

    fun currentBoot(context: Context): Int {
        return Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    }

    fun isOff(context: Context, settings: AgentSettings): Boolean {
        return settings.doubleTapOffBoot != -1 && settings.doubleTapOffBoot == currentBoot(context)
    }
}