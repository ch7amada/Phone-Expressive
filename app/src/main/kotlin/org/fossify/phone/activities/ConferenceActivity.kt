package org.fossify.phone.activities

import android.os.Bundle
import android.telecom.Call
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.phone.R
import org.fossify.phone.compose.screens.conference.ConferenceParticipant
import org.fossify.phone.compose.screens.conference.ConferenceScreen
import org.fossify.phone.compose.theme.PhoneExpressiveTheme
import org.fossify.phone.extensions.hasCapability
import org.fossify.phone.helpers.CallManager
import org.fossify.phone.helpers.getCallContact

class ConferenceActivity : SimpleActivity() {
    private val callMap = LinkedHashMap<String, Call>()
    private var participants by mutableStateOf<List<ConferenceParticipant>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialCalls = CallManager.getConferenceCalls()
        initialCalls.forEachIndexed { index, call ->
            val key = "${System.identityHashCode(call)}_$index"
            callMap[key] = call
        }

        participants = callMap.entries.map { (key, call) ->
            ConferenceParticipant(
                key = key,
                name = getString(R.string.unknown_caller),
                photoUri = null,
                canSeparate = call.hasCapability(Call.Details.CAPABILITY_SEPARATE_FROM_CONFERENCE),
                canDisconnect = call.hasCapability(Call.Details.CAPABILITY_DISCONNECT_FROM_CONFERENCE),
            )
        }

        callMap.forEach { (key, call) ->
            getCallContact(applicationContext, call) { contact ->
                runOnUiThread {
                    participants = participants.map { item ->
                        if (item.key == key) {
                            item.copy(
                                name = contact.name.ifEmpty { getString(R.string.unknown_caller) },
                                photoUri = contact.photoUri.takeIf { it.isNotBlank() },
                            )
                        } else {
                            item
                        }
                    }
                }
            }
        }

        setContent {
            PhoneExpressiveTheme {
                ConferenceScreen(
                    participants = participants,
                    onNavigateBack = { finish() },
                    onSplitParticipant = { participant ->
                        callMap.remove(participant.key)?.splitFromConference()
                        participants = participants.filterNot { it.key == participant.key }
                        if (participants.size <= 1) finish()
                    },
                    onDisconnectParticipant = { participant ->
                        callMap.remove(participant.key)?.disconnect()
                        participants = participants.filterNot { it.key == participant.key }
                        if (participants.size <= 1) finish()
                    },
                )
            }
        }
    }
}
