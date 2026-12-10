package org.fossify.phone.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.google.gson.Gson
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.getPhoneNumberTypeText
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.RadioSelectionBottomSheet
import org.fossify.phone.compose.screens.speeddial.ManageSpeedDialScreen
import org.fossify.phone.compose.screens.speeddial.SelectContactBottomSheet
import org.fossify.phone.compose.theme.PhoneExpressiveTheme
import org.fossify.phone.extensions.config
import org.fossify.phone.models.SpeedDial

class ManageSpeedDialActivity : SimpleActivity() {
    private var allContacts by mutableStateOf<List<Contact>>(emptyList())
    private var speedDialValues by mutableStateOf<List<SpeedDial>>(emptyList())
    private var pickingForSlot by mutableStateOf<SpeedDial?>(null)
    private var pickingPhoneFor by mutableStateOf<Pair<SpeedDial, Contact>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        speedDialValues = config.getSpeedDialValues().sortedBy { it.id }

        ContactsHelper(this).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
            val combined = ArrayList(contacts)
            val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
            combined.addAll(MyContactsContentProvider.getContacts(this, privateCursor))
            combined.sort()
            runOnUiThread {
                allContacts = combined
            }
        }

        setContent {
            PhoneExpressiveTheme {
                ManageSpeedDialScreen(
                    speedDials = speedDialValues,
                    onNavigateBack = { finish() },
                    onSlotClick = { slot ->
                        if (allContacts.isNotEmpty()) {
                            pickingForSlot = slot
                        }
                    },
                    onSlotClear = { slot ->
                        updateSlot(slot.id) {
                            it.copy(displayName = "", number = "", type = null, label = null)
                        }
                    },
                )

                val currentSlot = pickingForSlot
                if (currentSlot != null) {
                    SelectContactBottomSheet(
                        contacts = allContacts,
                        onSelect = { selectedContact ->
                            if (selectedContact.phoneNumbers.size > 1) {
                                pickingPhoneFor = currentSlot to selectedContact
                            } else {
                                val firstNumber = selectedContact.phoneNumbers.firstOrNull()
                                if (firstNumber != null) {
                                    updateSlot(currentSlot.id) {
                                        it.copy(
                                            displayName = selectedContact.getNameToDisplay(),
                                            number = firstNumber.value,
                                            type = firstNumber.type,
                                            label = firstNumber.label,
                                        )
                                    }
                                }
                            }
                        },
                        onDismiss = { pickingForSlot = null },
                    )
                }

                val phonePair = pickingPhoneFor
                if (phonePair != null) {
                    val (slot, contact) = phonePair
                    val options = contact.phoneNumbers.mapIndexed { idx, num ->
                        idx to "${num.value} (${getPhoneNumberTypeText(num.type, num.label)})"
                    }
                    val currentIndex = contact.phoneNumbers.indexOfFirst { it.value == slot.number }
                    RadioSelectionBottomSheet(
                        title = contact.getNameToDisplay().ifBlank { stringResource(R.string.speed_dial) },
                        options = options,
                        selectedId = currentIndex,
                        onSelect = { idx ->
                            val chosen = contact.phoneNumbers.getOrNull(idx)
                            if (chosen != null) {
                                updateSlot(slot.id) {
                                    it.copy(
                                        displayName = contact.getNameToDisplay(),
                                        number = chosen.value,
                                        type = chosen.type,
                                        label = chosen.label,
                                    )
                                }
                            }
                        },
                        onDismiss = { pickingPhoneFor = null },
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        config.speedDial = Gson().toJson(speedDialValues)
    }

    private fun updateSlot(slotId: Int, transform: (SpeedDial) -> SpeedDial) {
        speedDialValues = speedDialValues.map { item ->
            if (item.id == slotId) transform(item) else item
        }
        config.speedDial = Gson().toJson(speedDialValues)
    }
}
