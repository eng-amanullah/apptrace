package com.apptrace.core.ui.permissions.overlay

import android.content.Context
import com.apptrace.core.ui.R

import java.util.Locale

/**
 * Localized manual navigation steps for different device manufacturers
 * when OS defaults to the general app list or App Details page.
 */
object OverlayManualInstructionProvider {

    fun getInstructions(context: Context): String {
        val appName = context.applicationInfo.loadLabel(context.packageManager).toString()
        val template = when {
            OemDetector.isXiaomiEcosystem() -> "Tap Other permissions → Display pop-up windows for %1\$s"
            OemDetector.isSamsung() -> "Settings → Apps → Special access → Appear on top → %1\$s"
            OemDetector.isOppo() || OemDetector.isRealme() -> "Settings → Apps → Special app access → Display over other apps → %1\$s"
            OemDetector.isVivoEcosystem() -> "Settings → Apps → Special app access → Display over other apps → %1\$s"
            OemDetector.isHuawei() || OemDetector.isHonor() -> "Settings → Apps → Draw over other apps → %1\$s"
            else -> context.getString(R.string.apptrace_perm_overlay_guidance_android11)
        }
        return String.format(Locale.US, template, appName)
    }
}
