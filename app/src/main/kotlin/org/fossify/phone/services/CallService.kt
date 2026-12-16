package org.fossify.phone.services

import android.annotation.SuppressLint
import android.app.Notification
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import androidx.core.app.ServiceCompat
import org.fossify.commons.extensions.canUseFullScreenIntent
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.extensions.isCredentialStorageAvailable
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.helpers.PERMISSION_POST_NOTIFICATIONS
import org.fossify.phone.activities.CallActivity
import org.fossify.phone.extensions.config
import org.fossify.phone.extensions.getStateCompat
import org.fossify.phone.extensions.isOutgoing
import org.fossify.phone.extensions.keyguardManager
import org.fossify.phone.extensions.powerManager
import org.fossify.phone.helpers.CallManager
import org.fossify.phone.helpers.CallNotificationManager
import org.fossify.phone.helpers.NoCall
import org.fossify.phone.models.Events
import org.greenrobot.eventbus.EventBus

class CallService : InCallService() {
    companion object {
        private const val PROXIMITY_WAKE_LOCK_TAG = "org.fossify.phone:proximity_wake_lock"
        private val OFF_HOOK_STATES = setOf(
            Call.STATE_ACTIVE,
            Call.STATE_DIALING,
            Call.STATE_CONNECTING,
            Call.STATE_HOLDING,
            Call.STATE_PULLING_CALL,
        )
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isServiceDestroyed = false
    private var isForeground = false
    private var proximityWakeLock: PowerManager.WakeLock? = null
    private var lastAudioState: CallAudioState? = null

    private val callNotificationManager by lazy {
        CallNotificationManager(
            context = this,
            onNotify = { notificationId, notification, fallback ->
                postCallNotification(notificationId, notification, fallback)
            },
            onCancel = { notificationId ->
                clearCallNotification(notificationId)
            },
        )
    }

    private val callListener = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            super.onStateChanged(call, state)
            updateProximitySensor()
            val primaryState = CallManager.getState()
            if (
                CallManager.getPhoneState() == NoCall ||
                primaryState == Call.STATE_DISCONNECTED ||
                primaryState == Call.STATE_DISCONNECTING
            ) {
                callNotificationManager.cancelNotification()
            } else {
                callNotificationManager.setupNotification()
            }
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.onCallAdded(call)
        CallManager.inCallService = this
        call.registerCallback(callListener)
        updateProximitySensor()

        // Incoming/Outgoing (locked): high priority (FSI)
        // Incoming (unlocked): if user opted in, low priority ➜ manual activity start, otherwise high priority (FSI)
        // Outgoing (unlocked): low priority ➜ manual activity start
        val isIncoming = !call.isOutgoing()
        val isDeviceLocked = !powerManager.isInteractive || keyguardManager.isDeviceLocked
        val lowPriority = when {
            isIncoming && isDeviceLocked -> false
            !isIncoming && isDeviceLocked -> false
            isIncoming && !isDeviceLocked -> config.alwaysShowFullscreen
            else -> true
        }

        callNotificationManager.setupNotification(lowPriority)
        if (
            lowPriority ||
            !hasPermission(PERMISSION_POST_NOTIFICATIONS) ||
            !canUseFullScreenIntent()
        ) {
            try {
                startActivity(CallActivity.getStartIntent(this))
            } catch (_: Exception) {
                // seems like startActivity can throw AndroidRuntimeException and
                // ActivityNotFoundException, not yet sure when and why, lets show a notification
                callNotificationManager.setupNotification()
            }
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callListener)
        val wasPrimaryCall = call == CallManager.getPrimaryCall()
        CallManager.onCallRemoved(call)
        updateProximitySensor()
        if (CallManager.getPhoneState() == NoCall) {
            CallManager.inCallService = null
            callNotificationManager.cancelNotification()
        } else {
            callNotificationManager.setupNotification()
            if (wasPrimaryCall) {
                startActivity(CallActivity.getStartIntent(this))
            }
        }

        EventBus.getDefault().post(Events.RefreshCallLog)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        lastAudioState = audioState
        if (audioState != null) {
            CallManager.onAudioStateChanged(audioState)
        }
        updateProximitySensor(audioState)
    }

    override fun onDestroy() {
        super.onDestroy()
        isServiceDestroyed = true
        releaseProximityWakeLock(waitForNoProximity = false)
        callNotificationManager.cancelNotification()
    }

    fun updateProximitySensor(audioState: CallAudioState? = lastAudioState) {
        if (isServiceDestroyed) {
            releaseProximityWakeLock(waitForNoProximity = false)
            return
        }

        val disableProximity = isCredentialStorageAvailable && config.disableProximitySensor
        val hasOffHookCall = hasOffHookCall()
        @Suppress("DEPRECATION")
        val route = audioState?.route ?: callAudioState?.route
        val isEarpieceRoute = route == null ||
            route == CallAudioState.ROUTE_EARPIECE ||
            route == CallAudioState.ROUTE_WIRED_OR_EARPIECE

        if (!disableProximity && hasOffHookCall && isEarpieceRoute) {
            acquireProximityWakeLock()
        } else {
            releaseProximityWakeLock(waitForNoProximity = !hasOffHookCall && !disableProximity)
        }
    }

    private fun hasOffHookCall(): Boolean {
        val activeCalls = calls.ifEmpty { listOfNotNull(CallManager.getPrimaryCall()) }
        return activeCalls.any { it.getStateCompat() in OFF_HOOK_STATES }
    }

    @SuppressLint("WakelockTimeout")
    private fun acquireProximityWakeLock() {
        if (proximityWakeLock?.isHeld == true) return
        if (!powerManager.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) return
        try {
            val wakeLock = proximityWakeLock ?: powerManager.newWakeLock(
                PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                PROXIMITY_WAKE_LOCK_TAG,
            ).apply {
                setReferenceCounted(false)
            }
            proximityWakeLock = wakeLock
            wakeLock.acquire()
        } catch (_: Exception) {
        }
    }

    private fun releaseProximityWakeLock(waitForNoProximity: Boolean) {
        val wakeLock = proximityWakeLock ?: return
        if (wakeLock.isHeld) {
            try {
                val flags = if (waitForNoProximity) PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY else 0
                wakeLock.release(flags)
            } catch (_: Exception) {
            }
        }
    }

    private fun postCallNotification(
        notificationId: Int,
        notification: Notification,
        fallback: () -> Notification,
    ) {
        mainHandler.post {
            if (isServiceDestroyed || CallManager.getPhoneState() == NoCall) {
                return@post
            }
            try {
                val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
                } else {
                    0
                }
                ServiceCompat.startForeground(this, notificationId, notification, foregroundServiceType)
                isForeground = true
            } catch (_: Exception) {
                try {
                    notificationManager.notify(notificationId, notification)
                } catch (_: Exception) {
                    notificationManager.notify(notificationId, fallback())
                }
            }
        }
    }

    private fun clearCallNotification(notificationId: Int) {
        val clearAction = {
            mainHandler.removeCallbacksAndMessages(null)
            if (isForeground) {
                try {
                    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                } catch (_: Exception) {
                }
                isForeground = false
            }
            notificationManager.cancel(notificationId)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            clearAction()
        } else {
            mainHandler.post(clearAction)
        }
    }
}
