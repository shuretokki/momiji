package io.github.shuretokki.sonnet.probe

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import io.github.shuretokki.sonnet.R

internal const val PROBE_TAG = "SonnetProbe"
private const val CHANNEL = "probe"

internal fun probeNotice(context: Context): Notification {
    val channel =
        NotificationChannel(
            CHANNEL,
            context.getString(R.string.probe_channel),
            NotificationManager.IMPORTANCE_LOW
        )
    context
        .getSystemService(NotificationManager::class.java)
        .createNotificationChannel(channel)
    return Notification
        .Builder(context, CHANNEL)
        .setSmallIcon(android.R.drawable.stat_sys_download)
        .setContentTitle(context.getString(R.string.probe_running))
        .setOngoing(true)
        .build()
}
