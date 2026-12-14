package com.custom.odialer

import android.content.Context
import android.provider.CallLog
import android.provider.ContactsContract

data class CallLogEntry(
    val id: Long,
    val number: String,
    val cachedName: String?,
    val type: Int,
    val date: Long,
    val duration: Long
)

data class ContactEntry(
    val id: Long,
    val name: String,
    val number: String
)

class CallLogRepository(private val context: Context) {

    fun getIndividualCallLogs(limit: Int = 200): List<CallLogEntry> {
        val logs = mutableListOf<CallLogEntry>()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION
        )

        try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)

                while (cursor.moveToNext() && logs.size < limit) {
                    logs.add(
                        CallLogEntry(
                            id = cursor.getLong(idIdx),
                            number = cursor.getString(numIdx) ?: "Unknown",
                            cachedName = cursor.getString(nameIdx),
                            type = cursor.getInt(typeIdx),
                            date = cursor.getLong(dateIdx),
                            duration = cursor.getLong(durIdx)
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            // Permission not yet granted
        }
        return logs
    }

    /** Deletes ONLY the single call entry matching the unique CallLog _ID */
    fun deleteSingleCallEntry(callId: Long): Boolean {
        return try {
            val deleted = context.contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} = ?",
                arrayOf(callId.toString())
            )
            deleted > 0
        } catch (_: SecurityException) {
            false
        }
    }

    fun getContacts(): List<ContactEntry> {
        val contacts = mutableListOf<ContactEntry>()
        val seen = mutableSetOf<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)

                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx) ?: "Unnamed"
                    val number = cursor.getString(numIdx)?.trim() ?: continue
                    val key = "$name|${number.replace(Regex("[^0-9+]"), "")}"
                    if (seen.add(key)) {
                        contacts.add(ContactEntry(cursor.getLong(idIdx), name, number))
                    }
                }
            }
        } catch (_: SecurityException) {
            // Permission not yet granted
        }
        return contacts
    }

    fun lookupContactName(phoneNumber: String?): String? {
        if (phoneNumber.isNullOrBlank()) return null
        return try {
            val uri = android.net.Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                android.net.Uri.encode(phoneNumber)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
