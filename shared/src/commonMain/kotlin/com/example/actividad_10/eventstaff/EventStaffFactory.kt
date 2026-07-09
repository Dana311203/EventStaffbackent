package com.example.actividad_10.eventstaff

expect fun createDefaultEventStaffService(): EventStaffService

expect fun createEventStaffSyncApi(baseUrl: String): EventStaffSyncApi
