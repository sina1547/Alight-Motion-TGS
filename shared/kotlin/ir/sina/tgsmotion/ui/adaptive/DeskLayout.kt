package ir.sina.tgsmotion.ui.adaptive

import androidx.compose.runtime.getValue
import ir.sina.tgsmotion.globalState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ir.sina.tgsmotion.platform.PlatformFeatures

object DeskLayout {
    var detected by globalState { mutableStateOf(false) }

    val on: Boolean get() = PlatformFeatures.desktop || detected
}

val deskLayout: Boolean get() = DeskLayout.on
