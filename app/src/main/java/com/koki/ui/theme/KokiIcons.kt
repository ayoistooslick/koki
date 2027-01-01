package com.koki.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.koki.R

/**
 * Small, app-owned Material Symbols-inspired outline set.
 *
 * Each icon is a single vector drawable. This avoids pulling the full
 * material-icons-extended artifact into the APK and keeps icon rendering
 * crisp at every density.
 */
object KokiIcons {
    val Add: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_add)
    val Close: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_close)
    val History: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_history)
    val Settings: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_settings)
    val Today: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_today)
    val Cancel: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_cancel)
    val CheckCircle: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_check_circle)
    val Delete: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_delete)
    val AccessTime: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_access_time)
    val NotificationsOff: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_notifications_off)
    val VerifiedUser: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_verified_user)
    val Layers: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_layers)
    val Notifications: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_notifications)
    val Shield: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_shield)
    val SportsEsports: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_sports_esports)
    val Alarm: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_alarm)
    val Timer: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_timer)
    val Bedtime: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_bedtime)
    val WbSunny: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_wb_sunny)
    val Check: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_check)
    val Edit: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_edit)
    val Repeat: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_repeat)
    val Snooze: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_snooze)
    val Remove: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_remove)
    val CalendarMonth: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_calendar_month)
    val ArrowBack: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_arrow_back)
    val DeleteOutline: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_delete_outline)
    val KeyboardArrowDown: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_keyboard_arrow_down)
    val KeyboardArrowUp: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_keyboard_arrow_up)
    val OpenInNew: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_open_in_new)
    val Undo: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.koki_ic_undo)
}
