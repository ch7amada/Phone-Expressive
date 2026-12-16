package org.fossify.phone.helpers

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager.IMPORTANCE_DEFAULT
import android.app.NotificationManager.IMPORTANCE_HIGH
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.telecom.Call
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.graphics.drawable.IconCompat
import org.fossify.commons.extensions.isCredentialStorageAvailable
import org.fossify.commons.extensions.notificationManager
import org.fossify.phone.R
import org.fossify.phone.activities.CallActivity
import org.fossify.phone.compose.theme.phoneColorScheme
import org.fossify.phone.compose.theme.phoneSemanticColors
import org.fossify.phone.extensions.config
import org.fossify.phone.models.CallContact
import org.fossify.phone.receivers.CallActionReceiver

class CallNotificationManager(
    private val context: Context,
    private val onNotify: (Int, Notification, () -> Notification) -> Unit = { id, notification, _ ->
        context.notificationManager.notify(id, notification)
    },
    private val onCancel: (Int) -> Unit = { id ->
        context.notificationManager.cancel(id)
    },
) {
    companion object {
        const val CALL_NOTIFICATION_ID = 42
        private const val ACCEPT_CALL_CODE = 0
        private const val DECLINE_CALL_CODE = 1
        private const val CHANNEL_HIGH_PRIORITY = "simple_dialer_call_high_priority"
        private const val CHANNEL_DEFAULT = "simple_dialer_call"
    }

    private val notificationManager = context.notificationManager
    private val callContactAvatarHelper = CallContactAvatarHelper(context)

    @SuppressLint("NewApi")
    fun setupNotification(lowPriority: Boolean = false) {
        val primaryCall = CallManager.getPrimaryCall()
        val callState = CallManager.getState()
        getCallContact(context.applicationContext, primaryCall) { callContact ->
            if (CallManager.getPhoneState() == NoCall || CallManager.getState() != callState) {
                return@getCallContact
            }

            val isHighPriority = callState == Call.STATE_RINGING && !lowPriority
            val channelId = if (isHighPriority) CHANNEL_HIGH_PRIORITY else CHANNEL_DEFAULT
            createNotificationChannel(isHighPriority, channelId)

            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val openAppIntent = CallActivity.getStartIntent(context)
            val openAppPendingIntent = PendingIntent.getActivity(context, 0, openAppIntent, pendingFlags)

            val acceptCallIntent = Intent(context, CallActionReceiver::class.java).apply {
                action = ACCEPT_CALL
            }
            val acceptPendingIntent = PendingIntent.getBroadcast(
                context,
                ACCEPT_CALL_CODE,
                acceptCallIntent,
                pendingFlags,
            )

            val declineCallIntent = Intent(context, CallActionReceiver::class.java).apply {
                action = DECLINE_CALL
            }
            val declinePendingIntent = PendingIntent.getBroadcast(
                context,
                DECLINE_CALL_CODE,
                declineCallIntent,
                pendingFlags,
            )

            val callerName = callContact.name.ifBlank { context.getString(R.string.unknown_caller) }
            val contentText = buildContentText(callContact, callerName, callState)
            val avatarBitmap = callContactAvatarHelper.getCallNotificationAvatar(callContact, callerName)
            val connectTimeMillis = primaryCall?.details?.connectTimeMillis ?: 0L

            val colors = resolveNotificationColors()
            val notification = buildCallStyleNotification(
                channelId = channelId,
                isHighPriority = isHighPriority,
                callState = callState,
                callerName = callerName,
                contentText = contentText,
                avatarBitmap = avatarBitmap,
                connectTimeMillis = connectTimeMillis,
                colors = colors,
                openAppPendingIntent = openAppPendingIntent,
                acceptPendingIntent = acceptPendingIntent,
                declinePendingIntent = declinePendingIntent,
            )
            val fallbackBuilder = {
                buildFallbackNotification(
                    channelId = channelId,
                    isHighPriority = isHighPriority,
                    callState = callState,
                    callerName = callerName,
                    contentText = contentText,
                    avatarBitmap = avatarBitmap,
                    connectTimeMillis = connectTimeMillis,
                    accentColor = colors.accent,
                    openAppPendingIntent = openAppPendingIntent,
                    acceptPendingIntent = acceptPendingIntent,
                    declinePendingIntent = declinePendingIntent,
                )
            }

            if (CallManager.getPhoneState() != NoCall && CallManager.getState() == callState) {
                onNotify(CALL_NOTIFICATION_ID, notification, fallbackBuilder)
            }
        }
    }

    fun createNotificationChannel(isHighPriority: Boolean, channelId: String) {
        val name = if (isHighPriority) {
            context.getString(R.string.call_notification_channel_high_priority)
        } else {
            context.getString(R.string.call_notification_channel)
        }

        val importance = if (isHighPriority) IMPORTANCE_HIGH else IMPORTANCE_DEFAULT
        NotificationChannel(channelId, name, importance).apply {
            setSound(null, null)
            notificationManager.createNotificationChannel(this)
        }
    }

    fun cancelNotification() {
        onCancel(CALL_NOTIFICATION_ID)
    }

    private fun buildContentText(
        callContact: CallContact,
        callerName: String,
        callState: Int?,
    ): String {
        return when (callState) {
            Call.STATE_RINGING -> {
                val number = callContact.number.trim()
                when {
                    number.isNotEmpty() && number != callerName && callContact.numberLabel.isNotEmpty() -> {
                        "$number • ${callContact.numberLabel}"
                    }
                    number.isNotEmpty() && number != callerName -> number
                    else -> context.getString(R.string.incoming_call)
                }
            }
            Call.STATE_DIALING, Call.STATE_CONNECTING -> context.getString(R.string.dialing)
            Call.STATE_HOLDING -> context.getString(R.string.call_on_hold)
            Call.STATE_DISCONNECTED -> context.getString(R.string.call_ended)
            Call.STATE_DISCONNECTING -> context.getString(R.string.call_ending)
            else -> context.getString(R.string.ongoing_call)
        }
    }

    private fun resolveNotificationColors(): NotificationColors {
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val appearance = if (context.isCredentialStorageAvailable) {
            context.config.appearance
        } else {
            PhoneAppearance()
        }
        val darkTheme = appearance.mode.isDark(systemDark)
        val colorScheme = context.phoneColorScheme(appearance.palette, darkTheme)
        val semanticColors = phoneSemanticColors(darkTheme)
        return NotificationColors(
            accent = colorScheme.primary.toArgb(),
            answerHint = semanticColors.acceptCallContainer.toArgb(),
            declineHint = semanticColors.declineCallContainer.toArgb(),
        )
    }

    @Suppress("LongParameterList")
    private fun buildCallStyleNotification(
        channelId: String,
        isHighPriority: Boolean,
        callState: Int?,
        callerName: String,
        contentText: String,
        avatarBitmap: Bitmap,
        connectTimeMillis: Long,
        colors: NotificationColors,
        openAppPendingIntent: PendingIntent,
        acceptPendingIntent: PendingIntent,
        declinePendingIntent: PendingIntent,
    ): Notification {
        val caller = Person.Builder()
            .setName(callerName)
            .setIcon(IconCompat.createWithBitmap(avatarBitmap))
            .setImportant(true)
            .build()

        val callStyle = if (callState == Call.STATE_RINGING) {
            NotificationCompat.CallStyle.forIncomingCall(
                caller,
                declinePendingIntent,
                acceptPendingIntent,
            )
                .setAnswerButtonColorHint(colors.answerHint)
                .setDeclineButtonColorHint(colors.declineHint)
        } else {
            NotificationCompat.CallStyle.forOngoingCall(
                caller,
                declinePendingIntent,
            )
                .setDeclineButtonColorHint(colors.declineHint)
        }

        val builder = createBaseBuilder(
            channelId = channelId,
            isHighPriority = isHighPriority,
            callState = callState,
            callerName = callerName,
            contentText = contentText,
            avatarBitmap = avatarBitmap,
            connectTimeMillis = connectTimeMillis,
            accentColor = colors.accent,
            openAppPendingIntent = openAppPendingIntent,
        )
            .setStyle(callStyle)

        return builder.build()
    }

    @Suppress("LongParameterList")
    private fun buildFallbackNotification(
        channelId: String,
        isHighPriority: Boolean,
        callState: Int?,
        callerName: String,
        contentText: String,
        avatarBitmap: Bitmap,
        connectTimeMillis: Long,
        accentColor: Int,
        openAppPendingIntent: PendingIntent,
        acceptPendingIntent: PendingIntent,
        declinePendingIntent: PendingIntent,
    ): Notification {
        val builder = createBaseBuilder(
            channelId = channelId,
            isHighPriority = isHighPriority,
            callState = callState,
            callerName = callerName,
            contentText = contentText,
            avatarBitmap = avatarBitmap,
            connectTimeMillis = connectTimeMillis,
            accentColor = accentColor,
            openAppPendingIntent = openAppPendingIntent,
        )

        if (callState == Call.STATE_RINGING) {
            builder.addAction(
                R.drawable.ic_phone_down_vector,
                context.getString(R.string.decline),
                declinePendingIntent,
            )
            builder.addAction(
                R.drawable.ic_phone_vector,
                context.getString(R.string.accept),
                acceptPendingIntent,
            )
        } else {
            builder.addAction(
                R.drawable.ic_phone_down_vector,
                context.getString(R.string.end_call),
                declinePendingIntent,
            )
        }

        return builder.build()
    }

    @Suppress("LongParameterList")
    private fun createBaseBuilder(
        channelId: String,
        isHighPriority: Boolean,
        callState: Int?,
        callerName: String,
        contentText: String,
        avatarBitmap: Bitmap,
        connectTimeMillis: Long,
        accentColor: Int,
        openAppPendingIntent: PendingIntent,
    ): NotificationCompat.Builder {
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_phone_vector)
            .setContentTitle(callerName)
            .setContentText(contentText)
            .setLargeIcon(avatarBitmap)
            .setContentIntent(openAppPendingIntent)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(if (isHighPriority) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(accentColor)
            .setOngoing(true)
            .setOnlyAlertOnce(!isHighPriority)

        if (callState == Call.STATE_ACTIVE) {
            val startedAt = connectTimeMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
            builder.setUsesChronometer(true)
            builder.setWhen(startedAt)
            builder.setShowWhen(true)
        }

        if (isHighPriority) {
            builder.setFullScreenIntent(openAppPendingIntent, true)
        }

        return builder
    }

    private data class NotificationColors(
        val accent: Int,
        val answerHint: Int,
        val declineHint: Int,
    )
}
