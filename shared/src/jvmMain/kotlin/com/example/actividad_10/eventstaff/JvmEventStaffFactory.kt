package com.example.actividad_10.eventstaff

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

actual fun createDefaultEventStaffService(): EventStaffService {
    return EventStaffService(
        api = KtorEventStaffApi(createHttpClient())
    )
}

actual fun createEventStaffSyncApi(baseUrl: String): EventStaffSyncApi {
    return KtorEventStaffSyncApi(
        httpClient = createHttpClient(),
        baseUrl = baseUrl
    )
}

private fun createHttpClient(): HttpClient {
    return HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                }
            )
        }
    }
}
