package com.example.actividad_10.eventstaff

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

interface EventStaffApi {
    suspend fun fetchNextEvent(): RemoteEventSummary
}

interface EventStaffSyncApi {
    suspend fun sendAssignment(assignment: SharedAssignmentDto): SharedAssignmentDto
    suspend fun fetchAssignments(): List<SharedAssignmentDto>
}

class KtorEventStaffApi(
    private val httpClient: HttpClient,
    private val endpoint: String = "https://jsonplaceholder.typicode.com/todos/1"
) : EventStaffApi {
    override suspend fun fetchNextEvent(): RemoteEventSummary {
        val response = httpClient.get(endpoint).body<RemoteTodoDto>()
        return RemoteEventSummary(
            remoteId = response.id,
            eventName = "Evento remoto #${response.id}",
            status = if (response.completed) "Confirmado" else "Pendiente de asignacion",
            rawTitle = response.title
        )
    }
}

class KtorEventStaffSyncApi(
    private val httpClient: HttpClient,
    private val baseUrl: String = "http://127.0.0.1:8080"
) : EventStaffSyncApi {
    override suspend fun sendAssignment(assignment: SharedAssignmentDto): SharedAssignmentDto {
        return httpClient.post("$baseUrl/assignments") {
            contentType(ContentType.Application.Json)
            setBody(assignment)
        }.body()
    }

    override suspend fun fetchAssignments(): List<SharedAssignmentDto> {
        return httpClient.get("$baseUrl/assignments").body()
    }
}
