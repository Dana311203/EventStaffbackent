package com.example.actividad_10.eventstaff

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EventStaffServiceTest {
    @Test
    fun buildCurrentAssignmentUsesAvailableStaff() {
        val service = EventStaffService(FakeEventStaffApi())

        val assignment = service.buildCurrentAssignment()

        assertEquals("Cena privada terraza", assignment.event.name)
        assertEquals(3, assignment.staff.size)
        assertTrue(assignment.staff.all { it.available })
    }
}

private class FakeEventStaffApi : EventStaffApi {
    override suspend fun fetchNextEvent(): RemoteEventSummary {
        return RemoteEventSummary(
            remoteId = 1,
            eventName = "Evento de prueba",
            status = "Confirmado",
            rawTitle = "fixture"
        )
    }
}
