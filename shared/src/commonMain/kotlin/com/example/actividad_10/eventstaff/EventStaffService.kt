package com.example.actividad_10.eventstaff

class EventStaffService(
    private val api: EventStaffApi
) {
    val staffRoster = listOf(
        StaffMember("M-001", "Ana Lopez", StaffRole.Waiter, available = true),
        StaffMember("M-002", "Carlos Ruiz", StaffRole.Waiter, available = true),
        StaffMember("M-003", "Sofia Perez", StaffRole.Waiter, available = false),
        StaffMember("E-001", "Miguel Torres", StaffRole.Manager, available = true),
        StaffMember("R-001", "Lucia Gomez", StaffRole.Receptionist, available = true)
    )

    val upcomingEvent = RestaurantEvent(
        id = "EV-2026-01",
        name = "Cena privada terraza",
        location = "Restaurante Central",
        dateTime = "Viernes 20:00",
        requiredWaiters = 2,
        managerName = "Miguel Torres"
    )

    fun buildCurrentAssignment(): EventAssignment {
        val assignedStaff = staffRoster
            .filter { it.available }
            .sortedBy { it.role.ordinal }
            .take(upcomingEvent.requiredWaiters + 1)

        return EventAssignment(
            event = upcomingEvent,
            staff = assignedStaff
        )
    }

    suspend fun loadRemoteEventStatus(): ProcessStatus {
        val remoteEvent = api.fetchNextEvent()
        return ProcessStatus(
            process = EventStaffProcess.WebService,
            title = "API REST consultada con Ktor",
            detail = "GET remoto: ${remoteEvent.eventName}. Estado: ${remoteEvent.status}. Dato recibido: ${remoteEvent.rawTitle}."
        )
    }

    fun buildSharePayload(
        sourceDevice: String,
        createdAt: Long,
        selectedContact: String = "Sin contacto seleccionado",
        selectedImage: String = "Sin imagen seleccionada"
    ): SharedAssignmentDto {
        val assignment = buildCurrentAssignment()
        return SharedAssignmentDto(
            id = "${assignment.event.id}-$sourceDevice-$createdAt",
            sourceDevice = sourceDevice,
            eventName = assignment.event.name,
            location = assignment.event.location,
            dateTime = assignment.event.dateTime,
            managerName = assignment.event.managerName,
            staffNames = assignment.staff.map { "${it.name} (${it.role.displayName})" },
            selectedContact = selectedContact,
            selectedImage = selectedImage,
            createdAt = createdAt
        )
    }

    suspend fun sendAssignmentToServer(
        syncApi: EventStaffSyncApi,
        sourceDevice: String,
        createdAt: Long,
        selectedContact: String = "Sin contacto seleccionado",
        selectedImage: String = "Sin imagen seleccionada"
    ): ProcessStatus {
        val sent = syncApi.sendAssignment(
            buildSharePayload(
                sourceDevice = sourceDevice,
                createdAt = createdAt,
                selectedContact = selectedContact,
                selectedImage = selectedImage
            )
        )
        return ProcessStatus(
            process = EventStaffProcess.WebService,
            title = "Asignacion enviada al servidor",
            detail = "${sent.sourceDevice} compartio ${sent.eventName} con ${sent.staffNames.size} integrante(s).\nContacto: ${sent.selectedContact}\nImagen: ${sent.selectedImage}"
        )
    }

    suspend fun loadSharedAssignments(syncApi: EventStaffSyncApi): ProcessStatus {
        val assignments = syncApi.fetchAssignments().sortedByDescending { it.createdAt }
        val detail = if (assignments.isEmpty()) {
            "No hay asignaciones compartidas todavia."
        } else {
            assignments.joinToString(separator = "\n\n") { assignment ->
                "${assignment.sourceDevice}: ${assignment.eventName}\n${assignment.dateTime} | ${assignment.staffNames.joinToString()}\nContacto: ${assignment.selectedContact}\nImagen: ${assignment.selectedImage}"
            }
        }

        return ProcessStatus(
            process = EventStaffProcess.WebService,
            title = "Asignaciones recibidas del servidor",
            detail = detail
        )
    }

    fun buildAssignmentNotification(): EventStaffNotification {
        return EventStaffNotification(
            title = "Asignacion EventStaff",
            message = "${upcomingEvent.name}: ${upcomingEvent.requiredWaiters} meseros, recepcionista y encargado ${upcomingEvent.managerName}."
        )
    }

    fun buildSharedSummary(): String {
        val availableWaiters = staffRoster.count { it.role == StaffRole.Waiter && it.available }
        val receptionists = staffRoster.count { it.role == StaffRole.Receptionist && it.available }
        val managers = staffRoster.count { it.role == StaffRole.Manager && it.available }
        return "Disponibles: $availableWaiters meseros, $receptionists recepcionista(s) y $managers encargado(s) para ${upcomingEvent.name}."
    }
}
