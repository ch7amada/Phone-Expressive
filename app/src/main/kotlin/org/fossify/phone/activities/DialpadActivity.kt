package org.fossify.phone.activities

import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.Telephony.Sms.Intents.SECRET_CODE_ACTION
import android.telephony.TelephonyManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.fossify.commons.extensions.checkAppSideloading
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.isDefaultDialer
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.KeypadHelper
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.REQUEST_CODE_SET_DEFAULT_DIALER
import org.fossify.commons.helpers.isOreoPlus
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.compose.screens.dialpad.DialpadScreen
import org.fossify.phone.compose.theme.PhoneExpressiveTheme
import org.fossify.phone.extensions.areMultipleSIMsAvailable
import org.fossify.phone.extensions.config
import org.fossify.phone.extensions.startAddContactIntent
import org.fossify.phone.extensions.startCallWithConfirmationCheck
import org.fossify.phone.extensions.startContactDetailsIntent
import org.fossify.phone.helpers.DIALPAD_TONE_LENGTH_MS
import org.fossify.phone.helpers.RecentsHelper
import org.fossify.phone.helpers.ToneGeneratorHelper
import org.fossify.phone.models.SpeedDial
import java.util.Locale

class DialpadActivity : SimpleActivity() {
    private companion object {
        const val DIALED_INPUT = "dialed_input"
    }

    private var allContacts = ArrayList<Contact>()
    private var speedDialValues = ArrayList<SpeedDial>()
    private var privateCursor: Cursor? = null
    private var toneGeneratorHelper: ToneGeneratorHelper? = null
    private val pressedKeys = mutableSetOf<Char>()
    private var hasRussianLocale = false

    private var dialedInput by mutableStateOf("")
    private var matchedContacts by mutableStateOf<List<Contact>>(emptyList())

    private val russianCharsMap by lazy {
        hashMapOf(
            'а' to 2, 'б' to 2, 'в' to 2, 'г' to 2,
            'д' to 3, 'е' to 3, 'ё' to 3, 'ж' to 3, 'з' to 3,
            'и' to 4, 'й' to 4, 'к' to 4, 'л' to 4,
            'м' to 5, 'н' to 5, 'о' to 5, 'п' to 5,
            'р' to 6, 'с' to 6, 'т' to 6, 'у' to 6,
            'ф' to 7, 'х' to 7, 'ц' to 7, 'ч' to 7,
            'ш' to 8, 'щ' to 8, 'ъ' to 8, 'ы' to 8,
            'ь' to 9, 'э' to 9, 'ю' to 9, 'я' to 9,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (checkAppSideloading()) {
            return
        }

        hasRussianLocale = Locale.getDefault().language == "ru"
        speedDialValues = config.getSpeedDialValues()
        privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
        toneGeneratorHelper = ToneGeneratorHelper(this, DIALPAD_TONE_LENGTH_MS)

        val restoredInput = savedInstanceState?.getString(DIALED_INPUT)
        if (restoredInput == null) {
            checkDialIntent()
        } else {
            dialedInput = restoredInput
        }

        ContactsHelper(this).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
            gotContacts(contacts)
        }

        setContent {
            PhoneExpressiveTheme {
                DialpadScreen(
                    input = dialedInput,
                    matchedContacts = matchedContacts,
                    hideDialpadNumbers = config.hideDialpadNumbers,
                    hasRussianLocale = hasRussianLocale,
                    dialpadVibration = config.dialpadVibration,
                    areMultipleSimsAvailable = areMultipleSIMsAvailable(),
                    onNavigateBack = { finish() },
                    onKeyPressDown = { char ->
                        updateInput(dialedInput + char)
                        startDialpadTone(char)
                    },
                    onKeyRelease = { char ->
                        stopDialpadTone(char)
                    },
                    onKeyLongPress = { char ->
                        performLongClick(char)
                    },
                    onBackspace = {
                        if (dialedInput.isNotEmpty()) {
                            updateInput(dialedInput.dropLast(1))
                        }
                    },
                    onClearAll = {
                        updateInput("")
                    },
                    onCallClick = {
                        initCall(dialedInput)
                    },
                    onCallLongClick = {
                        initCallWithSimSelector()
                    },
                    onAddContactClick = {
                        startAddContactIntent(dialedInput)
                    },
                    onContactClick = { contact ->
                        startCallWithConfirmationCheck(contact)
                        clearInputWithDelay()
                    },
                    onContactAvatarClick = { contact ->
                        startContactDetailsIntent(contact)
                    },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(DIALED_INPUT, dialedInput)
    }

    override fun onDestroy() {
        super.onDestroy()
        privateCursor?.close()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        if (requestCode == REQUEST_CODE_SET_DEFAULT_DIALER && isDefaultDialer()) {
            handleInputChanged(dialedInput)
        }
    }

    private fun checkDialIntent(): Boolean {
        return if (
            (intent.action == Intent.ACTION_DIAL || intent.action == Intent.ACTION_VIEW) &&
            intent.data != null &&
            intent.dataString?.contains("tel:") == true
        ) {
            val number = Uri.decode(intent.dataString).substringAfter("tel:")
            updateInput(number)
            true
        } else {
            false
        }
    }

    private fun gotContacts(newContacts: ArrayList<Contact>) {
        allContacts = newContacts
        val privateContacts = MyContactsContentProvider.getContacts(this, privateCursor)
        if (privateContacts.isNotEmpty()) {
            allContacts.addAll(privateContacts)
            allContacts.sort()
        }
        runOnUiThread {
            handleInputChanged(dialedInput)
        }
    }

    private fun updateInput(newValue: String) {
        dialedInput = newValue
        handleInputChanged(newValue)
    }

    private fun handleInputChanged(text: String) {
        if (text.isBlank()) {
            matchedContacts = emptyList()
            return
        }

        val len = text.length
        if (len > 8 && text.startsWith("*#*#") && text.endsWith("#*#*")) {
            val secretCode = text.substring(4, text.length - 4)
            if (isOreoPlus()) {
                if (isDefaultDialer()) {
                    getSystemService(TelephonyManager::class.java)?.sendDialerSpecialCode(secretCode)
                } else {
                    launchSetDefaultDialerIntent()
                }
            } else {
                val broadcast = Intent(SECRET_CODE_ACTION, "android_secret_code://$secretCode".toUri())
                sendBroadcast(broadcast)
            }
            return
        }

        matchedContacts = allContacts.filter { contact ->
            var convertedName = KeypadHelper.convertKeypadLettersToDigits(
                contact.name.normalizeString(),
            ).filterNot { it.isWhitespace() }

            if (hasRussianLocale) {
                val sb = StringBuilder()
                convertedName.lowercase(Locale.getDefault()).forEach { ch ->
                    sb.append(russianCharsMap.getOrElse(ch) { ch })
                }
                convertedName = sb.toString()
            }

            contact.doesContainPhoneNumber(text) || convertedName.contains(text, ignoreCase = true)
        }.sortedWith(
            compareBy { !it.doesContainPhoneNumber(text) },
        )
    }

    private fun initCall(number: String, name: String? = null) {
        if (number.isNotEmpty()) {
            startCallWithConfirmationCheck(number, name ?: number)
            clearInputWithDelay()
        } else {
            RecentsHelper(this).getRecentCalls(queryLimit = 1) { recents ->
                val mostRecent = recents.firstOrNull()?.phoneNumber
                if (!mostRecent.isNullOrEmpty()) {
                    runOnUiThread {
                        updateInput(mostRecent)
                    }
                }
            }
        }
    }

    private fun initCallWithSimSelector() {
        val number = dialedInput
        if (areMultipleSIMsAvailable() && number.isNotEmpty()) {
            startCallWithConfirmationCheck(
                recipient = number,
                name = number,
                forceSimSelector = true,
            )
        }
    }

    private fun clearInputWithDelay() {
        lifecycleScope.launch {
            delay(1000L)
            updateInput("")
        }
    }

    private fun performLongClick(char: Char) {
        if (char == '0') {
            if (dialedInput.endsWith('0')) {
                updateInput(dialedInput.dropLast(1) + '+')
            } else {
                updateInput(dialedInput + '+')
            }
        } else if (char.isDigit() && dialedInput.length == 1) {
            val speedDial = speedDialValues.firstOrNull { it.id == char.digitToInt() }
            if (speedDial?.isValid() == true) {
                stopDialpadTone(char)
                updateInput("")
                initCall(speedDial.number, speedDial.getName(this))
            }
        }
    }

    private fun startDialpadTone(char: Char) {
        if (config.dialpadBeeps) {
            pressedKeys.add(char)
            toneGeneratorHelper?.startTone(char)
        }
    }

    private fun stopDialpadTone(char: Char) {
        if (config.dialpadBeeps) {
            if (!pressedKeys.remove(char)) return
            if (pressedKeys.isEmpty()) {
                toneGeneratorHelper?.stopTone()
            } else {
                startDialpadTone(pressedKeys.last())
            }
        }
    }
}
