package org.fossify.phone.compose.screens.main

import android.content.Context
import android.provider.CallLog.Calls
import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.google.i18n.phonenumbers.Phonenumber
import com.google.i18n.phonenumbers.geocoding.PhoneNumberOfflineGeocoder
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.helpers.TAB_CALL_HISTORY
import org.fossify.commons.helpers.TAB_CONTACTS
import org.fossify.commons.helpers.TAB_FAVORITES
import org.fossify.commons.helpers.VIEW_TYPE_GRID
import org.fossify.commons.helpers.getProperText
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.extensions.getDayCode
import org.fossify.phone.models.RecentCall
import org.joda.time.DateTime
import java.util.Locale

enum class MainTab(val mask: Int, val labelRes: Int) {
    CONTACTS(TAB_CONTACTS, R.string.contacts_tab),
    FAVORITES(TAB_FAVORITES, R.string.favorites_tab),
    RECENTS(TAB_CALL_HISTORY, R.string.call_history_tab),
}

data class RecentsDayGroup(
    val dayCode: String,
    val title: String,
    val calls: List<RecentCall>,
)

data class ContactsLetterGroup(
    val letter: String,
    val contacts: List<Contact>,
)

data class MainUiState(
    val visibleTabs: List<MainTab> = listOf(MainTab.CONTACTS, MainTab.FAVORITES, MainTab.RECENTS),
    val contacts: List<Contact> = emptyList(),
    val favorites: List<Contact> = emptyList(),
    val recentCalls: List<RecentCall> = emptyList(),
    val isLoadingContacts: Boolean = true,
    val isLoadingRecents: Boolean = true,
    val hasContactsPermission: Boolean = false,
    val hasCallLogPermission: Boolean = false,
    val areMultipleSimsAvailable: Boolean = false,
    val favoritesViewType: Int = VIEW_TYPE_GRID,
    val favoritesColumnCount: Int = 3,
    val formatPhoneNumbers: Boolean = false,
    val isCustomFavoritesOrder: Boolean = false,
    val isGooglePlayBuild: Boolean = false,
    val sourcesFiltered: Boolean = false,
    val searchQuery: String = "",
)

/**
 * Keeps only missed calls. A row can stand for several calls of mixed types, so this looks inside each group:
 * the row becomes its missed calls, with the newest one in front, and its count and actions cover only those.
 */
fun filterMissedCalls(calls: List<RecentCall>): List<RecentCall> {
    return calls.mapNotNull { row -> row.retainCalls { it.type == Calls.MISSED_TYPE } }
}

/** Removes single calls, also from inside grouped rows. */
fun removeCalls(calls: List<RecentCall>, ids: Set<Int>): List<RecentCall> {
    return calls.mapNotNull { row -> row.retainCalls { it.id !in ids } }
}

private fun RecentCall.retainCalls(predicate: (RecentCall) -> Boolean): RecentCall? {
    val members = groupedCalls ?: return takeIf(predicate)
    val retained = members.filter(predicate)
    return when (retained.size) {
        members.size -> this
        0 -> null
        1 -> retained.first()
        else -> retained.first().copy(groupedCalls = retained.toMutableList())
    }
}

fun buildRecentsDayGroups(
    context: Context,
    calls: List<RecentCall>,
    query: String,
): List<RecentsDayGroup> {
    val trimmed = query.trim().replace("\\s+".toRegex(), " ")
    val filtered = if (trimmed.isEmpty()) {
        calls
    } else {
        calls.filter {
            it.name.contains(trimmed, ignoreCase = true) || it.doesContainPhoneNumber(trimmed)
        }.sortedWith(
            compareByDescending<RecentCall> { it.dayCode }
                .thenByDescending { it.name.startsWith(trimmed, ignoreCase = true) }
                .thenByDescending { it.startTS },
        )
    }

    if (filtered.isEmpty()) return emptyList()

    val now = DateTime.now()
    val todayCode = now.millis.getDayCode()
    val yesterdayCode = now.minusDays(1).millis.getDayCode()

    val groups = LinkedHashMap<String, MutableList<RecentCall>>()
    val timestamps = HashMap<String, Long>()
    for (call in filtered) {
        groups.getOrPut(call.dayCode) { mutableListOf() }.add(call)
        timestamps.putIfAbsent(call.dayCode, call.startTS)
    }

    return groups.map { (dayCode, groupCalls) ->
        val label = when (dayCode) {
            todayCode -> context.getString(R.string.today)
            yesterdayCode -> context.getString(R.string.yesterday)
            else -> (timestamps[dayCode] ?: 0L).formatDateOrTime(
                context = context,
                hideTimeOnOtherDays = true,
                showCurrentYear = false,
            )
        }
        RecentsDayGroup(dayCode = dayCode, title = label, calls = groupCalls)
    }
}

fun filterContacts(contacts: List<Contact>, query: String): List<Contact> {
    val fixedText = query.trim().replace("\\s+".toRegex(), " ")
    if (fixedText.isEmpty()) return contacts

    val shouldNormalize = fixedText.normalizeString() == fixedText
    return contacts.filter { contact ->
        getProperText(contact.getNameToDisplay(), shouldNormalize).contains(fixedText, true) ||
            getProperText(contact.nickname, shouldNormalize).contains(fixedText, true) ||
            (fixedText.toLongOrNull() != null && contact.doesContainPhoneNumber(fixedText, true)) ||
            contact.emails.any { it.value.contains(fixedText, true) } ||
            contact.addresses.any { getProperText(it.value, shouldNormalize).contains(fixedText, true) } ||
            contact.IMs.any { it.value.contains(fixedText, true) } ||
            getProperText(contact.notes, shouldNormalize).contains(fixedText, true) ||
            getProperText(contact.organization.company, shouldNormalize).contains(fixedText, true) ||
            getProperText(contact.organization.jobPosition, shouldNormalize).contains(fixedText, true) ||
            contact.websites.any { it.contains(fixedText, true) }
    }.sortedBy {
        val nameToDisplay = it.getNameToDisplay()
        !getProperText(nameToDisplay, shouldNormalize).startsWith(fixedText, true) &&
            !nameToDisplay.contains(fixedText, true)
    }
}

fun filterFavorites(favorites: List<Contact>, query: String): List<Contact> {
    val fixedText = query.trim().replace("\\s+".toRegex(), " ")
    if (fixedText.isEmpty()) return favorites

    return favorites.filter {
        it.getNameToDisplay().contains(fixedText, true) ||
            it.name.contains(fixedText, true) ||
            (fixedText.toLongOrNull() != null && it.doesContainPhoneNumber(fixedText))
    }.sortedByDescending {
        it.getNameToDisplay().startsWith(fixedText, true)
    }
}

fun groupContactsByLetter(contacts: List<Contact>): List<ContactsLetterGroup> {
    if (contacts.isEmpty()) return emptyList()
    val groups = LinkedHashMap<String, MutableList<Contact>>()
    for (contact in contacts) {
        val firstChar = contact.getNameToDisplay().trim().firstOrNull()?.uppercaseChar()
        val key = if (firstChar != null && firstChar.isLetter()) {
            firstChar.toString()
        } else {
            "#"
        }
        groups.getOrPut(key) { mutableListOf() }.add(contact)
    }
    return groups.map { (letter, list) -> ContactsLetterGroup(letter, list) }
}

object CallLocationResolver {
    private val phoneNumberUtil = PhoneNumberUtil.getInstance()
    private val geocoder = PhoneNumberOfflineGeocoder.getInstance()
    private val cache = HashMap<String, String?>()

    fun resolve(phoneNumber: String, hasMatchingContact: Boolean): String? {
        val cacheKey = "$phoneNumber|$hasMatchingContact"
        if (cache.containsKey(cacheKey)) return cache[cacheKey]

        val locale = Locale.getDefault()
        val defaultCountryCode = locale.country
        val parsed = try {
            phoneNumberUtil.parse(phoneNumber, defaultCountryCode)
        } catch (_: NumberParseException) {
            null
        }

        val location = if (parsed != null) {
            geocoder.getDescriptionForNumber(parsed, locale, defaultCountryCode)?.takeIf { it.isNotBlank() }
        } else {
            null
        }

        val visible = parsed != null &&
            parsed.countryCodeSource != Phonenumber.PhoneNumber.CountryCodeSource.FROM_DEFAULT_COUNTRY &&
            (location != locale.displayCountry || !hasMatchingContact)

        val result = if (visible) location else null
        cache[cacheKey] = result
        return result
    }
}
