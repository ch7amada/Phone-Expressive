package org.fossify.phone.activities

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.postDelayed
import org.fossify.commons.extensions.getFormattedDuration
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.MINUTE_SECONDS
import org.fossify.commons.helpers.isOreoMr1Plus
import org.fossify.commons.helpers.isOreoPlus
import org.fossify.phone.R
import org.fossify.phone.compose.components.AudioRouteBottomSheet
import org.fossify.phone.compose.screens.call.CallScreen
import org.fossify.phone.compose.screens.call.CallUiState
import org.fossify.phone.compose.theme.PhoneExpressiveTheme
import org.fossify.phone.extensions.audioManager
import org.fossify.phone.extensions.config
import org.fossify.phone.extensions.getAvailableSIMCardLabels
import org.fossify.phone.extensions.getCallDuration
import org.fossify.phone.extensions.getHandleToUse
import org.fossify.phone.extensions.getStateCompat
import org.fossify.phone.extensions.hasCapability
import org.fossify.phone.extensions.isConference
import org.fossify.phone.helpers.CallManager
import org.fossify.phone.helpers.CallManagerListener
import org.fossify.phone.helpers.NoCall
import org.fossify.phone.helpers.SingleCall
import org.fossify.phone.helpers.TwoCalls
import org.fossify.phone.helpers.getCallContact
import org.fossify.phone.models.AudioRoute
import org.fossify.phone.models.CallContact

class CallActivity : SimpleActivity() {
    companion object {
        private const val DIALPAD_VISIBLE = "dialpad_visible"
        private const val DTMF_INPUT = "dtmf_input"

        fun getStartIntent(context: Context): Intent {
            return Intent(context, CallActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT or
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
        }
    }

    private var isSpeakerOn = false
    private var isMicrophoneOff = false
    private var isCallEnded = false
    private var callContact: CallContact? = null
    private var proximityWakeLock: PowerManager.WakeLock? = null
    private var screenOnWakeLock: PowerManager.WakeLock? = null
    private var callDuration = 0
    private val callDurationHandler = Handler(Looper.getMainLooper())

    private var uiState by mutableStateOf(CallUiState())
    private var showAudioRouteSheet by mutableStateOf(false)
    private var supportedRoutes by mutableStateOf<List<AudioRoute>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (CallManager.getPhoneState() == NoCall) {
            finish()
            return
        }

        uiState = CallUiState(
            disableSwipeToAnswer = config.disableSwipeToAnswer,
            isDialpadVisible = savedInstanceState?.getBoolean(DIALPAD_VISIBLE) ?: false,
            dtmfInput = savedInstanceState?.getString(DTMF_INPUT).orEmpty(),
        )

        audioManager.mode = AudioManager.MODE_IN_CALL
        addLockScreenFlags()
        CallManager.addListener(callCallback)
        updateCallContactInfo(CallManager.getPrimaryCall())

        setContent {
            PhoneExpressiveTheme(forceDarkSurface = true) {
                BackHandler(enabled = uiState.isDialpadVisible) {
                    uiState = uiState.copy(isDialpadVisible = false)
                }

                CallScreen(
                    state = uiState,
                    onAcceptCall = { CallManager.accept() },
                    onEndCall = { endCall() },
                    onToggleMute = { toggleMicrophone() },
                    onToggleAudioRoute = { changeCallAudioRoute() },
                    onToggleDialpad = {
                        uiState = uiState.copy(isDialpadVisible = !uiState.isDialpadVisible)
                    },
                    onToggleHold = { toggleHold() },
                    onAddCall = {
                        Intent(applicationContext, DialpadActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
                            startActivity(this)
                        }
                    },
                    onSwapCalls = { CallManager.swap() },
                    onMergeCalls = { CallManager.merge() },
                    onManageConference = {
                        startActivity(Intent(this@CallActivity, ConferenceActivity::class.java))
                    },
                    onKeypadChar = { char ->
                        CallManager.keypad(char)
                        uiState = uiState.copy(dtmfInput = uiState.dtmfInput + char)
                    },
                    onKeypadBackspace = {
                        if (uiState.dtmfInput.isNotEmpty()) {
                            uiState = uiState.copy(dtmfInput = uiState.dtmfInput.dropLast(1))
                        }
                    },
                )

                if (showAudioRouteSheet && supportedRoutes.isNotEmpty()) {
                    AudioRouteBottomSheet(
                        routes = supportedRoutes,
                        activeRoute = uiState.audioRoute,
                        onSelectRoute = { route ->
                            CallManager.setAudioRoute(route.route)
                        },
                        onDismiss = { showAudioRouteSheet = false },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        updateState()
    }

    override fun onResume() {
        super.onResume()
        updateState()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(DIALPAD_VISIBLE, uiState.isDialpadVisible)
        outState.putString(DTMF_INPUT, uiState.dtmfInput)
    }

    override fun onDestroy() {
        super.onDestroy()
        callDurationHandler.removeCallbacks(updateCallDurationTask)
        CallManager.removeListener(callCallback)
        disableProximitySensor()

        if (screenOnWakeLock?.isHeld == true) {
            screenOnWakeLock?.release()
        }
    }

    override fun onBackPressedCompat(): Boolean {
        if (uiState.isDialpadVisible) {
            uiState = uiState.copy(isDialpadVisible = false)
            return true
        }
        val callState = CallManager.getState()
        if (callState == Call.STATE_CONNECTING || callState == Call.STATE_DIALING) {
            toast(R.string.call_is_being_connected)
            return false
        }
        return false
    }

    private fun changeCallAudioRoute() {
        val routes = CallManager.getSupportedAudioRoutes().toList()
        if (routes.contains(AudioRoute.BLUETOOTH)) {
            supportedRoutes = routes
            showAudioRouteSheet = true
        } else {
            val nextSpeaker = !isSpeakerOn
            val newRoute = if (nextSpeaker) {
                CallAudioState.ROUTE_SPEAKER
            } else {
                CallAudioState.ROUTE_WIRED_OR_EARPIECE
            }
            CallManager.setAudioRoute(newRoute)
        }
    }

    private fun updateCallAudioState(route: AudioRoute?) {
        if (route == null) return
        isMicrophoneOff = audioManager.isMicrophoneMute
        isSpeakerOn = route == AudioRoute.SPEAKER
        val routes = CallManager.getSupportedAudioRoutes().toList()
        supportedRoutes = routes

        uiState = uiState.copy(
            isMicrophoneMuted = isMicrophoneOff,
            audioRoute = route,
            hasBluetoothRoute = routes.contains(AudioRoute.BLUETOOTH),
        )

        if (isSpeakerOn) {
            disableProximitySensor()
        } else {
            enableProximitySensor()
        }
    }

    private fun toggleMicrophone() {
        isMicrophoneOff = !isMicrophoneOff
        audioManager.isMicrophoneMute = isMicrophoneOff
        CallManager.inCallService?.setMuted(isMicrophoneOff)
        uiState = uiState.copy(isMicrophoneMuted = isMicrophoneOff)
    }

    private fun toggleHold() {
        val isOnHold = CallManager.toggleHold()
        uiState = uiState.copy(isOnHold = isOnHold)
    }

    private fun updateCallState(call: Call) {
        val state = call.getStateCompat()
        when (state) {
            Call.STATE_RINGING -> {
                uiState = uiState.copy(
                    isRinging = true,
                    statusText = getString(R.string.is_calling),
                )
            }

            Call.STATE_ACTIVE -> {
                enableProximitySensor()
                uiState = uiState.copy(isRinging = false, isOnHold = false)
                callDurationHandler.removeCallbacks(updateCallDurationTask)
                callDurationHandler.post(updateCallDurationTask)
            }

            Call.STATE_HOLDING -> {
                uiState = uiState.copy(isRinging = false, isOnHold = true)
            }

            Call.STATE_DISCONNECTED -> endCall()
            Call.STATE_CONNECTING, Call.STATE_DIALING -> {
                enableProximitySensor()
                uiState = uiState.copy(
                    isRinging = false,
                    statusText = getString(R.string.dialing),
                )
            }

            Call.STATE_SELECT_PHONE_ACCOUNT -> showPhoneAccountPicker()
        }

        uiState = uiState.copy(
            canManageConference = !isCallEnded && call.hasCapability(Call.Details.CAPABILITY_MANAGE_CONFERENCE),
            isTwoCallActionsEnabled = !isCallEnded && state == Call.STATE_ACTIVE,
        )
    }

    private fun updateState() {
        when (val phoneState = CallManager.getPhoneState()) {
            is SingleCall -> {
                updateCallState(phoneState.call)
                val state = phoneState.call.getStateCompat()
                val singleActionsEnabled = !isCallEnded && (
                    state == Call.STATE_ACTIVE ||
                        state == Call.STATE_DISCONNECTED ||
                        state == Call.STATE_DISCONNECTING ||
                        state == Call.STATE_HOLDING
                    )
                uiState = uiState.copy(
                    hasSecondCallOnHold = false,
                    onHoldCallerName = "",
                    isSingleCallActionsEnabled = singleActionsEnabled,
                )
            }

            is TwoCalls -> {
                updateCallState(phoneState.active)
                getCallContact(applicationContext, phoneState.onHold) { heldContact ->
                    runOnUiThread {
                        uiState = uiState.copy(
                            hasSecondCallOnHold = true,
                            onHoldCallerName = getContactNameOrNumber(heldContact),
                        )
                    }
                }
            }

            NoCall -> Unit
        }
        updateCallAudioState(CallManager.getCallAudioRoute())
    }

    private fun updateCallContactInfo(call: Call?) {
        getCallContact(applicationContext, call) { contact ->
            if (call != CallManager.getPrimaryCall()) {
                return@getCallContact
            }
            callContact = contact
            val avatar = if (!call.isConference()) contact.photoUri.takeIf { it.isNotBlank() } else null
            val numberDisplay = if (contact.number.isNotEmpty() && contact.number != contact.name) {
                if (contact.numberLabel.isNotEmpty()) {
                    "${contact.number} • ${contact.numberLabel}"
                } else {
                    contact.number
                }
            } else {
                ""
            }

            runOnUiThread {
                uiState = uiState.copy(
                    callerName = contact.name.ifEmpty { getString(R.string.unknown_caller) },
                    callerNumber = numberDisplay,
                    avatarUri = avatar,
                )
                checkCalledSIMCard()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun checkCalledSIMCard() {
        try {
            val simLabels = getAvailableSIMCardLabels()
            if (simLabels.size > 1) {
                val accountHandle = CallManager.getPrimaryCall()?.details?.accountHandle
                val matched = simLabels.firstOrNull { it.handle == accountHandle }
                if (matched != null) {
                    uiState = uiState.copy(simId = matched.id, simColor = matched.color)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun getContactNameOrNumber(contact: CallContact): String {
        return contact.name.ifEmpty {
            contact.number.ifEmpty { getString(R.string.unknown_caller) }
        }
    }

    private fun showPhoneAccountPicker() {
        val currentContact = callContact ?: return
        getHandleToUse(intent, currentContact.number) { handle ->
            CallManager.getPrimaryCall()?.phoneAccountSelected(handle, false)
        }
    }

    private fun endCall() {
        CallManager.reject()
        disableProximitySensor()
        showAudioRouteSheet = false

        if (isCallEnded) {
            safeFinishAndRemoveTask()
            return
        }

        try {
            audioManager.mode = AudioManager.MODE_NORMAL
        } catch (_: Exception) {
        }

        isCallEnded = true
        runOnUiThread {
            if (callDuration > 0) {
                val endedText = "${callDuration.getFormattedDuration()} (${getString(R.string.call_ended)})"
                uiState = uiState.copy(
                    isCallEnded = true,
                    isRinging = false,
                    statusText = endedText,
                )
                Handler(mainLooper).postDelayed(3000) {
                    safeFinishAndRemoveTask()
                }
            } else {
                uiState = uiState.copy(
                    isCallEnded = true,
                    isRinging = false,
                    statusText = getString(R.string.call_ended),
                )
                finish()
            }
        }
    }

    private fun safeFinishAndRemoveTask() {
        try {
            if (intent != null) {
                finishAndRemoveTask()
            } else {
                finish()
            }
        } catch (_: Exception) {
            finish()
        }
    }

    private val callCallback = object : CallManagerListener {
        override fun onStateChanged() {
            runOnUiThread { updateState() }
        }

        override fun onAudioStateChanged(audioState: AudioRoute) {
            runOnUiThread { updateCallAudioState(audioState) }
        }

        override fun onPrimaryCallChanged(call: Call) {
            callDurationHandler.removeCallbacks(updateCallDurationTask)
            updateCallContactInfo(call)
            runOnUiThread { updateState() }
        }
    }

    private val updateCallDurationTask = object : Runnable {
        override fun run() {
            callDuration = CallManager.getPrimaryCall().getCallDuration()
            if (!isCallEnded) {
                uiState = uiState.copy(statusText = callDuration.getFormattedDuration())
                callDurationHandler.postDelayed(this, 1000L)
            }
        }
    }

    @SuppressLint("NewApi")
    private fun addLockScreenFlags() {
        if (isOreoMr1Plus()) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            )
        }

        if (isOreoPlus()) {
            (getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
        }

        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            screenOnWakeLock = powerManager.newWakeLock(
                PowerManager.FULL_WAKE_LOCK,
                "org.fossify.phone:full_wake_lock",
            )
            screenOnWakeLock?.acquire(5 * 1000L)
        } catch (_: Exception) {
        }
    }

    private fun enableProximitySensor() {
        if (!config.disableProximitySensor && (proximityWakeLock == null || proximityWakeLock?.isHeld == false)) {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            proximityWakeLock = powerManager.newWakeLock(
                PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                "org.fossify.phone:wake_lock",
            )
            proximityWakeLock?.acquire(60 * MINUTE_SECONDS * 1000L)
        }
    }

    private fun disableProximitySensor() {
        if (proximityWakeLock?.isHeld == true) {
            proximityWakeLock?.release()
        }
    }
}
