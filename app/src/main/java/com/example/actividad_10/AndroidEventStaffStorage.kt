package com.example.actividad_10

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AndroidEventStaffStorage(context: Context) {
    private val preferences = context.getSharedPreferences(STORE_NAME, Context.MODE_PRIVATE)

    fun saveSnapshot(value: String) {
        preferences.edit()
            .putString(KEY_SNAPSHOT, value)
            .putLong(KEY_SAVED_AT, System.currentTimeMillis())
            .apply()
    }

    fun loadSnapshot(): String? {
        val snapshot = preferences.getString(KEY_SNAPSHOT, null) ?: return null
        val savedAt = preferences.getLong(KEY_SAVED_AT, 0L)
        return if (savedAt > 0L) {
            "$snapshot\nGuardado local: ${formatTimestamp(savedAt)}"
        } else {
            snapshot
        }
    }

    fun saveTransfer(value: String) {
        preferences.edit()
            .putString(KEY_TRANSFER, value)
            .putLong(KEY_TRANSFER_AT, System.currentTimeMillis())
            .apply()
    }

    fun loadTransfer(): String? {
        val transfer = preferences.getString(KEY_TRANSFER, null) ?: return null
        val savedAt = preferences.getLong(KEY_TRANSFER_AT, 0L)
        return if (savedAt > 0L) {
            "$transfer\nUltima actualizacion local: ${formatTimestamp(savedAt)}"
        } else {
            transfer
        }
    }

    fun saveServerUrl(value: String) {
        preferences.edit()
            .putString(KEY_SERVER_URL, value.trim().removeSuffix("/"))
            .apply()
    }

    fun loadServerUrl(): String {
        return preferences.getString(KEY_SERVER_URL, DEFAULT_SERVER_URL) ?: DEFAULT_SERVER_URL
    }

    fun saveSelectedImage(summary: String, uri: String) {
        preferences.edit()
            .putString(KEY_IMAGE_SUMMARY, summary)
            .putString(KEY_IMAGE_URI, uri)
            .apply()
    }

    fun loadSelectedImage(): String? {
        return preferences.getString(KEY_IMAGE_SUMMARY, null)
    }

    fun saveSelectedContact(summary: String, uri: String) {
        preferences.edit()
            .putString(KEY_CONTACT_SUMMARY, summary)
            .putString(KEY_CONTACT_URI, uri)
            .apply()
    }

    fun loadSelectedContact(): String? {
        return preferences.getString(KEY_CONTACT_SUMMARY, null)
    }

    fun saveLoginUser(name: String, role: String, loginType: String = "Staff") {
        preferences.edit()
            .putString(KEY_LOGIN_NAME, name)
            .putString(KEY_LOGIN_ROLE, role)
            .putString(KEY_LOGIN_TYPE, loginType)
            .putLong(KEY_LOGIN_AT, System.currentTimeMillis())
            .apply()
    }

    fun loadLoginName(): String? {
        return preferences.getString(KEY_LOGIN_NAME, null)
    }

    fun loadLoginRole(): String? {
        return preferences.getString(KEY_LOGIN_ROLE, null)
    }

    fun loadLoginType(): String {
        return preferences.getString(KEY_LOGIN_TYPE, "Staff") ?: "Staff"
    }

    fun isLoggedIn(): Boolean {
        return preferences.contains(KEY_LOGIN_NAME)
    }

    fun logout() {
        preferences.edit()
            .remove(KEY_LOGIN_NAME)
            .remove(KEY_LOGIN_ROLE)
            .remove(KEY_LOGIN_TYPE)
            .remove(KEY_LOGIN_AT)
            .apply()
    }

    fun saveSchedule(scheduleData: String) {
        preferences.edit()
            .putString(KEY_SCHEDULE, scheduleData)
            .apply()
    }

    fun loadSchedule(): String? {
        return preferences.getString(KEY_SCHEDULE, null)
    }

    fun saveLastLocation(locationText: String) {
        preferences.edit()
            .putString(KEY_LOCATION, locationText)
            .putLong(KEY_LOCATION_AT, System.currentTimeMillis())
            .apply()
    }

    fun loadLastLocation(): String? {
        val location = preferences.getString(KEY_LOCATION, null) ?: return null
        val savedAt = preferences.getLong(KEY_LOCATION_AT, 0L)
        return if (savedAt > 0L) {
            "$location\nRegistrada: ${formatTimestamp(savedAt)}"
        } else {
            location
        }
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

    private fun formatTimestamp(millis: Long): String {
        return SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date(millis))
    }

    companion object {
        private const val STORE_NAME = "eventstaff_store"
        private const val KEY_SNAPSHOT = "snapshot"
        private const val KEY_SAVED_AT = "saved_at"
        private const val KEY_TRANSFER = "transfer"
        private const val KEY_TRANSFER_AT = "transfer_at"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_IMAGE_SUMMARY = "image_summary"
        private const val KEY_IMAGE_URI = "image_uri"
        private const val KEY_CONTACT_SUMMARY = "contact_summary"
        private const val KEY_CONTACT_URI = "contact_uri"
        private const val KEY_LOGIN_NAME = "login_name"
        private const val KEY_LOGIN_ROLE = "login_role"
        private const val KEY_LOGIN_TYPE = "login_type"
        private const val KEY_LOGIN_AT = "login_at"
        private const val KEY_SCHEDULE = "schedule"
        private const val KEY_LOCATION = "last_location"
        private const val KEY_LOCATION_AT = "location_at"
        private const val DEFAULT_SERVER_URL = "http://127.0.0.1:8080"
    }
}
