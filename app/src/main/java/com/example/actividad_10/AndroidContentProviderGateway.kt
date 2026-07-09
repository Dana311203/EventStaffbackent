package com.example.actividad_10

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import android.provider.OpenableColumns
import com.example.actividad_10.eventstaff.EventStaffProcess
import com.example.actividad_10.eventstaff.ProcessStatus

class AndroidContentProviderGateway(
    private val context: Context
) {
    fun describeSelectedImage(uri: Uri): ProcessStatus {
        val image = selectedImageInfo(uri)
        return ProcessStatus(
            process = EventStaffProcess.ContentProvider,
            title = "Archivo recuperado con ContentResolver",
            detail = "Imagen: ${image.summary}\nURI: $uri"
        )
    }

    fun selectedImageInfo(uri: Uri): DeviceSelection {
        val resolver = context.contentResolver
        val details = resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.stringValue(OpenableColumns.DISPLAY_NAME) ?: "Imagen seleccionada"
                val size = cursor.longValue(OpenableColumns.SIZE)
                val sizeText = size?.let { "${it / 1024} KB" } ?: "tamano no disponible"
                "$name, $sizeText"
            } else {
                "Imagen seleccionada"
            }
        } ?: "Imagen seleccionada"

        val mimeType = resolver.getType(uri) ?: "tipo no informado"
        return DeviceSelection(
            summary = "$details, MIME: $mimeType",
            uri = uri.toString()
        )
    }

    fun describeSelectedContact(uri: Uri): ProcessStatus {
        val contact = selectedContactInfo(uri)
        return ProcessStatus(
            process = EventStaffProcess.ContentProvider,
            title = "Contacto seleccionado con ContentResolver",
            detail = contact.summary
        )
    }

    fun selectedContactInfo(uri: Uri): DeviceSelection {
        val resolver = context.contentResolver
        val contact = resolver.query(
            uri,
            arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.Contacts.HAS_PHONE_NUMBER
            ),
            null,
            null,
            null
        )?.use { cursor ->
            if (!cursor.moveToFirst()) {
                return@use DeviceSelection("Contacto seleccionado", uri.toString())
            }

            val id = cursor.stringValue(ContactsContract.Contacts._ID).orEmpty()
            val name = cursor.stringValue(ContactsContract.Contacts.DISPLAY_NAME)
                ?: "Contacto seleccionado"
            val hasPhone = cursor.stringValue(ContactsContract.Contacts.HAS_PHONE_NUMBER) == "1"
            val phone = if (hasPhone && id.isNotBlank()) {
                resolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                    arrayOf(id),
                    null
                )?.use { phones ->
                    if (phones.moveToFirst()) {
                        phones.stringValue(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    } else {
                        null
                    }
                }
            } else {
                null
            }

            DeviceSelection(
                summary = if (phone.isNullOrBlank()) name else "$name, $phone",
                uri = uri.toString()
            )
        }

        return contact ?: DeviceSelection("Contacto seleccionado", uri.toString())
    }

    fun countDeviceContacts(): ProcessStatus {
        val count = context.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts._ID),
            null,
            null,
            null
        )?.use { cursor ->
            cursor.count
        } ?: 0

        return ProcessStatus(
            process = EventStaffProcess.ContentProvider,
            title = "Contactos consultados con ContentResolver",
            detail = "El dispositivo tiene $count contacto(s) disponibles para importar como personal."
        )
    }
}

data class DeviceSelection(
    val summary: String,
    val uri: String
)

private fun Cursor.stringValue(columnName: String): String? {
    val index = getColumnIndex(columnName)
    return if (index >= 0 && !isNull(index)) getString(index) else null
}

private fun Cursor.longValue(columnName: String): Long? {
    val index = getColumnIndex(columnName)
    return if (index >= 0 && !isNull(index)) getLong(index) else null
}
