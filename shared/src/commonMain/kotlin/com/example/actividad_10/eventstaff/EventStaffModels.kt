package com.example.actividad_10.eventstaff

import kotlinx.serialization.Serializable

enum class StaffRole(val displayName: String) {
    Waiter("Mesero"),
    Receptionist("Recepcionista"),
    Manager("Encargado")
}

enum class LoginType { Staff, Client }

data class StaffMember(
    val id: String,
    val name: String,
    val role: StaffRole,
    val available: Boolean
)

data class RestaurantEvent(
    val id: String,
    val name: String,
    val location: String,
    val dateTime: String,
    val requiredWaiters: Int,
    val managerName: String
)

data class EventAssignment(
    val event: RestaurantEvent,
    val staff: List<StaffMember>
)

data class EventStaffNotification(
    val title: String,
    val message: String
)

data class ProcessStatus(
    val process: EventStaffProcess,
    val title: String,
    val detail: String
)

enum class EventStaffProcess(val label: String) {
    ContentProvider("Proveedores de contenido"),
    WebService("Acceso a servicios web"),
    BackgroundTask("Tareas en segundo plano"),
    Notification("Notificaciones"),
    Staff("Gestion de personal"),
    Tables("Asignacion de mesas"),
    Reservations("Reservaciones"),
    Arrival("Registro de llegada")
}

data class TableAssignment(
    val tableNumber: Int,
    val waiterName: String,
    val guestCount: Int,
    val time: String,
    val status: String
)

data class ReservationMessage(
    val guestName: String,
    val phone: String,
    val guestCount: Int,
    val dateTime: String,
    val notes: String = ""
)

data class StaffComplaint(
    val from: String,
    val description: String,
    val status: String
)

data class StaffArrival(
    val name: String,
    val role: String,
    val arrivalTime: String,
    val onTime: Boolean
)

@Serializable
data class RemoteTodoDto(
    val userId: Int = 0,
    val id: Int = 0,
    val title: String = "",
    val completed: Boolean = false
)

data class RemoteEventSummary(
    val remoteId: Int,
    val eventName: String,
    val status: String,
    val rawTitle: String
)

@Serializable
data class SharedAssignmentDto(
    val id: String,
    val sourceDevice: String,
    val eventName: String,
    val location: String,
    val dateTime: String,
    val managerName: String,
    val staffNames: List<String>,
    val selectedContact: String = "Sin contacto seleccionado",
    val selectedImage: String = "Sin imagen seleccionada",
    val createdAt: Long
)
