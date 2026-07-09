package com.example.actividad_10

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.actividad_10.eventstaff.EventStaffProcess
import com.example.actividad_10.eventstaff.EventStaffService
import com.example.actividad_10.eventstaff.ProcessStatus
import com.example.actividad_10.eventstaff.ReservationMessage
import com.example.actividad_10.eventstaff.StaffArrival
import com.example.actividad_10.eventstaff.StaffComplaint
import com.example.actividad_10.eventstaff.StaffRole
import com.example.actividad_10.eventstaff.TableAssignment
import com.example.actividad_10.eventstaff.createEventStaffSyncApi
import com.example.actividad_10.eventstaff.createDefaultEventStaffService
import com.example.actividad_10.UiColors
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {
    private val contentGateway by lazy { AndroidContentProviderGateway(this) }
    private val backgroundScheduler by lazy { AndroidBackgroundTaskScheduler(this) }
    private val storage by lazy { AndroidEventStaffStorage(this) }
    private val locationProvider by lazy { AndroidLocationProvider(this) }

    private lateinit var eventStaffService: EventStaffService
    private lateinit var notificationGateway: AndroidNotificationGateway

    private lateinit var rosterStatus: TextView
    private lateinit var contentStatus: TextView
    private lateinit var webStatus: TextView
    private lateinit var backgroundStatus: TextView
    private lateinit var storageStatus: TextView
    private lateinit var serverStatus: TextView
    private lateinit var transferStatus: TextView
    private lateinit var notificationStatus: TextView
    private lateinit var locationStatus: TextView
    private lateinit var scheduleStatus: TextView

    private lateinit var scrollView: ScrollView
    private val sectionCards = mutableListOf<View>()

    private val imagePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) {
            renderStatus(
                contentStatus,
                ProcessStatus(
                    process = EventStaffProcess.ContentProvider,
                    title = "Operacion cancelada",
                    detail = "No se selecciono ningun archivo."
                )
            )
        } else {
            val image = contentGateway.selectedImageInfo(uri)
            storage.saveSelectedImage(image.summary, image.uri)
            renderStatus(contentStatus, contentGateway.describeSelectedImage(uri))
        }
    }

    private val contactPicker = registerForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri == null) {
            renderStatus(
                contentStatus,
                ProcessStatus(
                    process = EventStaffProcess.ContentProvider,
                    title = "Operacion cancelada",
                    detail = "No se selecciono ningun contacto."
                )
            )
        } else {
            val contact = contentGateway.selectedContactInfo(uri)
            storage.saveSelectedContact(contact.summary, contact.uri)
            renderStatus(contentStatus, contentGateway.describeSelectedContact(uri))
        }
    }

    private val contactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            contactPicker.launch(null)
        } else {
            renderStatus(
                contentStatus,
                ProcessStatus(
                    process = EventStaffProcess.ContentProvider,
                    title = "Permiso de contactos pendiente",
                    detail = "La app no importara contactos hasta que el usuario lo autorice."
                )
            )
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            sendAssignmentNotification()
        } else {
            renderStatus(
                notificationStatus,
                ProcessStatus(
                    process = EventStaffProcess.Notification,
                    title = "Permiso de notificacion pendiente",
                    detail = "El aviso quedo preparado, pero Android no permite mostrarlo."
                )
            )
        }
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            currentLocation()
        } else {
            renderStatus(
                locationStatus,
                ProcessStatus(
                    process = EventStaffProcess.ContentProvider,
                    title = "Permiso de ubicacion pendiente",
                    detail = "Concede el permiso para obtener la ubicacion del dispositivo."
                )
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!storage.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        notificationGateway = AndroidNotificationGateway(this)
        notificationGateway.createChannel()
        eventStaffService = createDefaultEventStaffService()
        intent.getStringExtra(EXTRA_SERVER_URL)?.let { storage.saveServerUrl(it) }

        setContentView(buildScreen())
        renderCurrentAssignment()
        renderStoredData()
        renderServerStatus()
    }

    private fun buildScreen(): View {
        scrollView = ScrollView(this).apply {
            setBackgroundColor(UiColors.Page)
            isFillViewport = true
            setPadding(0, 0, 0, systemBarHeight("navigation_bar_height"))
            clipToPadding = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(18),
                systemBarHeight("status_bar_height") + dp(12),
                dp(18),
                systemBarHeight("navigation_bar_height") + dp(26)
            )
        }

        scrollView.addView(
            root,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        root.addView(buildHeader())
        root.addView(buildMetricsRow())
        root.addView(buildSectionNav())

        rosterStatus = statusText("Preparando asignacion local...")
        buildProcessCard("01", "Resumen operativo", "Equipo y evento activo", rosterStatus).also {
            root.addView(it); sectionCards.add(it)
        }

        contentStatus = statusText(buildContentSummary())
        buildProcessCard("02", "Proveedores de contenido", "Seleccion de imagen y contacto",
            contentStatus,
            actionButton("Seleccionar imagen", R.drawable.ic_event_image) { imagePicker.launch("image/*") },
            actionButton("Seleccionar contacto", R.drawable.ic_event_contacts, outlined = true) { requestContactsOrRead() }
        ).also { root.addView(it); sectionCards.add(it) }

        webStatus = statusText("Sin consulta remota activa.")
        buildProcessCard("03", "Servicios web", "API REST compartida con Ktor",
            webStatus,
            actionButton("Consultar API", R.drawable.ic_event_cloud) { fetchRemoteEvent() }
        ).also { root.addView(it); sectionCards.add(it) }

        backgroundStatus = statusText("No hay sincronizacion en curso.")
        buildProcessCard("04", "Segundo plano", "Sincronizacion manual con WorkManager",
            backgroundStatus,
            actionButton("Sincronizar", R.drawable.ic_event_sync) { scheduleBackgroundSync() }
        ).also { root.addView(it); sectionCards.add(it) }

        storageStatus = statusText("Sin datos guardados en este dispositivo.")
        buildProcessCard("05", "Almacenamiento local", "Persistencia con SharedPreferences",
            storageStatus,
            actionButton("Guardar resumen", R.drawable.ic_event_save) { saveLocalSnapshot() },
            actionButton("Leer guardado", R.drawable.ic_event_storage, outlined = true) { renderStoredData() }
        ).also { root.addView(it); sectionCards.add(it) }

        serverStatus = statusText("Servidor actual: ${storage.loadServerUrl()}")
        buildProcessCard("06", "Modo de intercambio", "Local, USB o red LAN",
            serverStatus,
            actionButton("Usar local", R.drawable.ic_event_save) { useLocalMode() },
            actionButton("Usar USB", R.drawable.ic_event_storage, outlined = true) { useUsbServer() },
            actionButton("Usar LAN", R.drawable.ic_event_cloud, outlined = true) { useLanServer() }
        ).also { root.addView(it); sectionCards.add(it) }

        transferStatus = statusText("Sin intercambio entre dispositivos todavia.")
        buildProcessCard("07", "Intercambio entre dispositivos", "Envio y recepcion por servicio REST",
            transferStatus,
            actionButton("Enviar asignacion", R.drawable.ic_event_send) { sendAssignmentToServer() },
            actionButton("Recibir asignaciones", R.drawable.ic_event_cloud, outlined = true) { fetchSharedAssignments() }
        ).also { root.addView(it); sectionCards.add(it) }

        notificationStatus = statusText("Los avisos se envian solo por accion del usuario.")
        buildProcessCard("08", "Notificaciones", "Avisos locales de baja interrupcion",
            notificationStatus,
            actionButton("Enviar aviso", R.drawable.ic_event_bell) { requestNotificationOrSend() }
        ).also { root.addView(it); sectionCards.add(it) }

        locationStatus = statusText(storage.loadLastLocation() ?: "Ubicacion no consultada aun.")
        buildProcessCard("09", "Ubicación", "Localizacion del dispositivo",
            locationStatus,
            actionButton("Obtener ubicación", R.drawable.ic_event_cloud) { requestLocation() }
        ).also { root.addView(it); sectionCards.add(it) }

        scheduleStatus = statusText(buildScheduleSummary())
        buildProcessCard("10", "Horarios disponibles", "Disponibilidad del personal",
            scheduleStatus,
            actionButton("Ver horarios", R.drawable.ic_event_sync) { renderSchedule() }
        ).also { root.addView(it); sectionCards.add(it) }

        addRoleSpecificCards(root)

        return scrollView
    }

    private fun addRoleSpecificCards(root: LinearLayout) {
        val role = storage.loadLoginRole() ?: return
        when (role) {
            "Mesero" -> addWaiterCards(root)
            "Recepcionista" -> addReceptionistCards(root)
            "Encargado" -> addManagerCards(root)
        }
    }

    private fun addWaiterCards(root: LinearLayout) {
        val tables = listOf(
            TableAssignment(5, "Ana Lopez", 4, "20:00", "Servida"),
            TableAssignment(8, "Carlos Ruiz", 2, "20:30", "Pendiente"),
            TableAssignment(3, "Ana Lopez", 6, "19:00", "Servida"),
            TableAssignment(12, "Ana Lopez", 3, "21:00", "Pendiente")
        )

        val tableDetail = tables.joinToString("\n\n") { t ->
            "Mesa ${t.tableNumber} | ${t.guestCount} pers. | ${t.time}\n${t.status} | Mesero: ${t.waiterName}"
        }

        val status = statusText(tableDetail.ifEmpty { "Sin asignaciones." })
        buildProcessCard("11", "Asignacion de mesas", "Mesas asignadas",
            status
        ).also { root.addView(it); sectionCards.add(it) }
    }

    private fun addReceptionistCards(root: LinearLayout) {
        val reservations = listOf(
            ReservationMessage("Pedro Infante", "555-1111", 4, "Sabado 20:00", "Bodas de oro"),
            ReservationMessage("Maria Garcia", "555-2222", 2, "Domingo 14:00", ""),
            ReservationMessage("Luis Hernandez", "555-3333", 6, "Viernes 21:00", "Cumpleanos")
        )

        val detail = reservations.joinToString("\n\n") { r ->
            "${r.guestName} | ${r.phone}\n${r.guestCount} pers. | ${r.dateTime}" +
                if (r.notes.isNotBlank()) "\nNotas: ${r.notes}" else ""
        }

        val status = statusText(detail)
        buildProcessCard("11", "Reservaciones", "Mensajes de reservacion",
            status,
            actionButton("Llamar", R.drawable.ic_event_cloud) {
                val intent = android.content.Intent(android.content.Intent.ACTION_DIAL).apply {
                    data = android.net.Uri.parse("tel:555-1234-5678")
                }
                startActivity(intent)
            }
        ).also { root.addView(it); sectionCards.add(it) }

        buildLocationMapCard(root)
    }

    private fun buildLocationMapCard(root: LinearLayout) {
        val card = MaterialCardView(this).apply {
            radius = dp(12).toFloat()
            cardElevation = 2f
            strokeColor = UiColors.Border
            strokeWidth = dp(1)
            setCardBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).also { lp ->
                lp.topMargin = dp(12)
                lp.bottomMargin = dp(4)
            }
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = blockLayout(bottom = 10)
        }

        header.addView(
            TextView(this).apply {
                text = "Ubicacion del restaurante"
                textSize = 15f
                setTextColor(UiColors.Primary)
                setTypeface(typeface, Typeface.BOLD)
            }
        )

        header.addView(
            TextView(this).apply {
                text = "Av. Central 123, Col. Centro"
                textSize = 12f
                setTextColor(UiColors.Muted)
            }
        )

        container.addView(header)

        val mapView = RestaurantMapView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(260)
            )
        }
        container.addView(mapView)

        card.addView(container)
        root.addView(card)
        sectionCards.add(card)
    }

    private fun addManagerCards(root: LinearLayout) {
        val arrivals = listOf(
            StaffArrival("Ana Lopez", "Mesero", "09:50", true),
            StaffArrival("Carlos Ruiz", "Mesero", "10:05", false),
            StaffArrival("Miguel Torres", "Encargado", "09:55", true),
            StaffArrival("Lucia Gomez", "Recepcionista", "10:00", true)
        )

        val arrivalDetail = arrivals.joinToString("\n") { a ->
            "${if (a.onTime) "\u2713" else "\u2717"} ${a.name} (${a.role}) - ${a.arrivalTime}"
        }

        buildProcessCard("11", "Registro de llegada", "Puntualidad del personal",
            statusText(arrivalDetail)
        ).also { root.addView(it); sectionCards.add(it) }

        val complaints = listOf(
            StaffComplaint("Cliente anonimo", "Ruido excesivo en la cocina", "Pendiente"),
            StaffComplaint("Carlos Ruiz", "Falta de insumos de limpieza", "Resuelto")
        )

        val complaintDetail = complaints.joinToString("\n\n") { c ->
            "${c.from}: ${c.description} [${c.status}]"
        }

        buildProcessCard("12", "Quejas del personal", "Incidencias reportadas",
            statusText(complaintDetail)
        ).also { root.addView(it); sectionCards.add(it) }
    }

    private fun buildHeader(): View {
        val card = MaterialCardView(this).apply {
            radius = dp(8).toFloat()
            cardElevation = 0f
            strokeWidth = 0
            setCardBackgroundColor(UiColors.PrimaryDark)
            layoutParams = blockLayout(top = 0)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(20))
        }

        val userName = storage.loadLoginName() ?: "Usuario"
        val userRole = storage.loadLoginRole() ?: ""

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        topRow.addView(
            chipText(
                text = "$userName · $userRole · Panel operativo",
                textColor = UiColors.PrimaryDark,
                fillColor = UiColors.HeaderChip,
                layoutWeight = 1f
            )
        )

        topRow.addView(
            MaterialButton(this).apply {
                text = "Salir"
                isAllCaps = false
                textSize = 11f
                minHeight = dp(28)
                cornerRadius = dp(14)
                setTextColor(UiColors.Primary)
                iconTint = ColorStateList.valueOf(UiColors.Primary)
                backgroundTintList = ColorStateList.valueOf(Color.WHITE)
                strokeColor = ColorStateList.valueOf(UiColors.Primary)
                strokeWidth = dp(1)
                rippleColor = ColorStateList.valueOf(UiColors.PrimarySoft)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(28)
                ).apply { marginStart = dp(8) }
                setOnClickListener { logout() }
            }
        )

        container.addView(topRow)

        container.addView(
            TextView(this).apply {
                text = "EventStaff"
                textSize = 30f
                setTextColor(Color.WHITE)
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(12), 0, 0)
            }
        )

        container.addView(
            TextView(this).apply {
                text = "Administraci\u00f3n de meseros, encargados y eventos para restaurante."
                textSize = 15f
                setTextColor(UiColors.HeaderText)
                setLineSpacing(3f, 1f)
                setPadding(0, dp(4), 0, 0)
            }
        )

        card.addView(container)
        return card
    }

    private fun buildMetricsRow(): View {
        val assignment = eventStaffService.buildCurrentAssignment()
        val availableWaiters = eventStaffService.staffRoster.count {
            it.role == StaffRole.Waiter && it.available
        }
        val availableManagers = eventStaffService.staffRoster.count {
            it.role == StaffRole.Manager && it.available
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = blockLayout(top = 12)
        }

        row.addView(
            buildMetricCard(
                label = "Meseros",
                value = availableWaiters.toString(),
                detail = "disponibles",
                accentColor = UiColors.Primary
            )
        )
        row.addView(
            buildMetricCard(
                label = "Encargados",
                value = availableManagers.toString(),
                detail = "activos",
                accentColor = UiColors.Success
            )
        )
        row.addView(
            buildMetricCard(
                label = "Evento",
                value = assignment.event.dateTime.substringAfterLast(" "),
                detail = "proximo",
                accentColor = UiColors.Accent
            )
        )

        return row
    }

    private fun buildSectionNav(): View {
        val sections = mutableListOf(
            "01" to "Resumen", "02" to "Contenido", "03" to "Web",
            "04" to "2ºPlano", "05" to "Almacén", "06" to "Intercambio",
            "07" to "Dispositivos", "08" to "Notif.", "09" to "Ubicación", "10" to "Horarios"
        )

        when (storage.loadLoginRole()) {
            "Mesero" -> sections.add("11" to "Mesas")
            "Recepcionista" -> sections.addAll(listOf("11" to "Reservas", "12" to "Mapa"))
            "Encargado" -> sections.addAll(listOf("11" to "Llegada", "12" to "Quejas"))
        }

        val navRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = blockLayout(top = 12)
        }

        val hScroll = HorizontalScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            setPadding(dp(2), 0, dp(2), 0)
        }

        sections.forEachIndexed { index, (num, label) ->
            val chip = MaterialCardView(this).apply {
                radius = dp(8).toFloat()
                cardElevation = 0f
                strokeColor = UiColors.Primary
                strokeWidth = dp(1)
                isClickable = true
                isFocusable = true
                setCardBackgroundColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(36)
                ).apply { marginEnd = dp(6) }

                val text = TextView(context).apply {
                    this.text = "$num $label"
                    textSize = 11f
                    gravity = Gravity.CENTER
                    setTextColor(UiColors.Primary)
                    setTypeface(typeface, Typeface.BOLD)
                    setPadding(dp(10), 0, dp(10), 0)
                }
                addView(text)

                setOnClickListener { scrollToSection(index) }
            }
            navRow.addView(chip)
        }

        hScroll.addView(navRow)
        return hScroll
    }

    private fun scrollToSection(index: Int) {
        scrollView.post {
            if (index < sectionCards.size) {
                val target = sectionCards[index]
                val parent = target.parent as? View ?: return@post
                val y = parent.top + target.top - dp(60)
                scrollView.smoothScrollTo(0, y.coerceAtLeast(0))
            }
        }
    }

    private fun logout() {
        storage.logout()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun buildMetricCard(
        label: String,
        value: String,
        detail: String,
        accentColor: Int
    ): View {
        val card = MaterialCardView(this).apply {
            radius = dp(8).toFloat()
            cardElevation = 0f
            strokeColor = UiColors.Border
            strokeWidth = dp(1)
            setCardBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(10), dp(12))
        }

        container.addView(
            TextView(this).apply {
                text = label
                textSize = 11f
                setTextColor(UiColors.Muted)
                setTypeface(typeface, Typeface.BOLD)
            }
        )

        container.addView(
            TextView(this).apply {
                text = value
                textSize = 22f
                setTextColor(accentColor)
                setTypeface(typeface, Typeface.BOLD)
                includeFontPadding = false
                setPadding(0, dp(5), 0, 0)
            }
        )

        container.addView(
            TextView(this).apply {
                text = detail
                textSize = 11f
                setTextColor(UiColors.Muted)
                setPadding(0, dp(4), 0, 0)
            }
        )

        card.addView(container)
        return card
    }

    private fun buildProcessCard(
        number: String,
        title: String,
        subtitle: String,
        statusView: TextView,
        vararg actions: View
    ): View {
        val card = MaterialCardView(this).apply {
            radius = dp(8).toFloat()
            cardElevation = 0f
            strokeColor = UiColors.Border
            strokeWidth = dp(1)
            setCardBackgroundColor(Color.WHITE)
            layoutParams = blockLayout(top = 12)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        header.addView(
            TextView(this).apply {
                text = number
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(UiColors.Primary)
                setTypeface(typeface, Typeface.BOLD)
                background = roundedBackground(UiColors.PrimarySoft, 8)
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(32))
            }
        )

        val titles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        titles.addView(
            TextView(this).apply {
                text = title
                textSize = 17f
                setTextColor(UiColors.Text)
                setTypeface(typeface, Typeface.BOLD)
            }
        )

        titles.addView(
            TextView(this).apply {
                text = subtitle
                textSize = 12f
                setTextColor(UiColors.Muted)
                setPadding(0, dp(2), 0, 0)
            }
        )

        header.addView(titles)
        container.addView(header)
        container.addView(statusView)

        actions.forEach { action ->
            container.addView(action)
        }

        card.addView(container)
        return card
    }

    private fun statusText(initialText: String): TextView {
        return TextView(this).apply {
            text = initialText
            textSize = 14f
            setTextColor(UiColors.Text)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setLineSpacing(4f, 1f)
            background = roundedBackground(
                fillColor = UiColors.StatusFill,
                radiusDp = 8,
                strokeColor = UiColors.StatusBorder,
                strokeWidthDp = 1
            )
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
                bottomMargin = dp(4)
            }
        }
    }

    private fun actionButton(
        label: String,
        @DrawableRes iconRes: Int,
        outlined: Boolean = false,
        onClick: () -> Unit
    ): MaterialButton {
        return MaterialButton(this).apply {
            text = label
            isAllCaps = false
            minHeight = dp(48)
            cornerRadius = dp(8)
            iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
            iconPadding = dp(8)
            setIconResource(iconRes)
            setTypeface(typeface, Typeface.BOLD)
            setOnClickListener { onClick() }

            if (outlined) {
                setTextColor(UiColors.Primary)
                iconTint = ColorStateList.valueOf(UiColors.Primary)
                backgroundTintList = ColorStateList.valueOf(Color.WHITE)
                strokeColor = ColorStateList.valueOf(UiColors.Primary)
                strokeWidth = dp(1)
                rippleColor = ColorStateList.valueOf(UiColors.PrimarySoft)
            } else {
                setTextColor(Color.WHITE)
                iconTint = ColorStateList.valueOf(Color.WHITE)
                backgroundTintList = ColorStateList.valueOf(UiColors.Primary)
                rippleColor = ColorStateList.valueOf(UiColors.PrimaryDark)
            }

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
            }
        }
    }

    private fun chipText(
        text: String,
        textColor: Int,
        fillColor: Int,
        layoutWeight: Float = 0f
    ): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 12f
            setTextColor(textColor)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = roundedBackground(fillColor, 16)
            if (layoutWeight > 0f) {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, layoutWeight)
            }
        }
    }

    private fun renderCurrentAssignment() {
        val assignment = eventStaffService.buildCurrentAssignment()
        val assignedStaff = assignment.staff.joinToString(separator = "\n") {
            "- ${it.name} | ${it.role.displayName}"
        }

        rosterStatus.text = buildString {
            append(eventStaffService.buildSharedSummary())
            append("\n\nEvento: ${assignment.event.name}")
            append("\nLugar: ${assignment.event.location}")
            append("\nHorario: ${assignment.event.dateTime}")
            append("\n\nEquipo asignado:\n")
            append(assignedStaff)
        }
    }

    private fun requestContactsOrRead() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            contactPicker.launch(null)
        } else {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    private fun buildContentSummary(): String {
        return "Imagen: ${selectedImageSummary()}\nContacto: ${selectedContactSummary()}"
    }

    private fun selectedImageSummary(): String {
        return storage.loadSelectedImage() ?: "Sin imagen seleccionada"
    }

    private fun selectedContactSummary(): String {
        return storage.loadSelectedContact() ?: "Sin contacto seleccionado"
    }

    private fun fetchRemoteEvent() {
        webStatus.text = "Consultando API REST con Ktor..."
        lifecycleScope.launch {
            val status = try {
                withContext(Dispatchers.IO) {
                    eventStaffService.loadRemoteEventStatus()
                }
            } catch (exception: Exception) {
                ProcessStatus(
                    process = EventStaffProcess.WebService,
                    title = "No se pudo consultar la API",
                    detail = "La app mantiene la informacion local y puede reintentar. Error: ${exception.message ?: exception::class.simpleName}."
                )
            }
            renderStatus(webStatus, status)
        }
    }

    private fun scheduleBackgroundSync() {
        val scheduled = backgroundScheduler.scheduleRosterSync()
        renderStatus(backgroundStatus, scheduled.status)

        WorkManager.getInstance(this)
            .getWorkInfoByIdLiveData(scheduled.workId)
            .observe(this) { workInfo ->
                if (workInfo != null) {
                    backgroundStatus.text = describeWorkInfo(workInfo)
                }
            }
    }

    private fun saveLocalSnapshot() {
        val assignment = eventStaffService.buildCurrentAssignment()
        val savedValue = buildString {
            append("Evento guardado: ${assignment.event.name}")
            append("\nLugar: ${assignment.event.location}")
            append("\nHorario: ${assignment.event.dateTime}")
            append("\nEquipo: ")
            append(assignment.staff.joinToString { it.name })
            append("\nContacto seleccionado: ${selectedContactSummary()}")
            append("\nImagen seleccionada: ${selectedImageSummary()}")
            append("\nDispositivo: ${deviceLabel()}")
        }

        storage.saveSnapshot(savedValue)
        storageStatus.text = "Datos guardados correctamente.\n$savedValue"
    }

    private fun renderStoredData() {
        storageStatus.text = storage.loadSnapshot()
            ?: "Sin datos guardados en este dispositivo."
        if (::contentStatus.isInitialized) {
            contentStatus.text = buildContentSummary()
        }
        if (::transferStatus.isInitialized) {
            transferStatus.text = storage.loadTransfer()
                ?: "Sin intercambio entre dispositivos todavia."
        }
        if (::locationStatus.isInitialized) {
            locationStatus.text = storage.loadLastLocation()
                ?: "Ubicacion no consultada aun."
        }
        if (::scheduleStatus.isInitialized) {
            val saved = storage.loadSchedule()
            if (saved != null) scheduleStatus.text = saved
        }
    }

    private fun renderServerStatus() {
        if (::serverStatus.isInitialized) {
            serverStatus.text = when (storage.loadServerUrl()) {
                LOCAL_MODE -> "Modo actual: local/offline. No requiere red ni servidor."
                USB_SERVER_URL -> "Modo actual: USB. Usa adb reverse y no requiere Wi-Fi."
                LAN_SERVER_URL -> "Modo actual: LAN. Requiere misma red y puerto 8080 abierto."
                else -> "Servidor actual: ${storage.loadServerUrl()}"
            }
        }
    }

    private fun useUsbServer() {
        storage.saveServerUrl(USB_SERVER_URL)
        renderServerStatus()
    }

    private fun useLocalMode() {
        storage.saveServerUrl(LOCAL_MODE)
        renderServerStatus()
        transferStatus.text = "Modo local activo. La asignacion se guarda y lee solo en este dispositivo."
    }

    private fun useLanServer() {
        storage.saveServerUrl(LAN_SERVER_URL)
        renderServerStatus()
        transferStatus.text = "Modo LAN activo. Debe funcionar solo si ambos celulares pueden acceder a $LAN_SERVER_URL por Wi-Fi y Windows permite el puerto 8080."
    }

    private fun sendAssignmentToServer() {
        val serverUrl = storage.loadServerUrl()
        if (serverUrl == LOCAL_MODE) {
            val payload = eventStaffService.buildSharePayload(
                sourceDevice = deviceLabel(),
                createdAt = System.currentTimeMillis(),
                selectedContact = selectedContactSummary(),
                selectedImage = selectedImageSummary()
            )
            val localValue = "Asignacion local guardada\n${payload.sourceDevice}: ${payload.eventName}\n${payload.dateTime} | ${payload.staffNames.joinToString()}\nContacto: ${payload.selectedContact}\nImagen: ${payload.selectedImage}"
            storage.saveTransfer(localValue)
            transferStatus.text = localValue
            return
        }

        transferStatus.text = "Enviando asignacion a $serverUrl..."
        lifecycleScope.launch {
            val status = try {
                withContext(Dispatchers.IO) {
                    eventStaffService.sendAssignmentToServer(
                        syncApi = createEventStaffSyncApi(serverUrl),
                        sourceDevice = deviceLabel(),
                        createdAt = System.currentTimeMillis(),
                        selectedContact = selectedContactSummary(),
                        selectedImage = selectedImageSummary()
                    )
                }
            } catch (exception: Exception) {
                ProcessStatus(
                    process = EventStaffProcess.WebService,
                    title = "No se pudo enviar la asignacion",
                    detail = connectionHelp(serverUrl, exception)
                )
            }

            renderStatus(transferStatus, status)
            storage.saveTransfer("${status.title}\n${status.detail}")
        }
    }

    private fun fetchSharedAssignments() {
        val serverUrl = storage.loadServerUrl()
        if (serverUrl == LOCAL_MODE) {
            transferStatus.text = storage.loadTransfer()
                ?: "No hay asignaciones locales guardadas en este dispositivo."
            return
        }

        transferStatus.text = "Recibiendo asignaciones de $serverUrl..."
        lifecycleScope.launch {
            val status = try {
                withContext(Dispatchers.IO) {
                    eventStaffService.loadSharedAssignments(createEventStaffSyncApi(serverUrl))
                }
            } catch (exception: Exception) {
                ProcessStatus(
                    process = EventStaffProcess.WebService,
                    title = "No se pudieron recibir asignaciones",
                    detail = connectionHelp(serverUrl, exception)
                )
            }

            renderStatus(transferStatus, status)
            storage.saveTransfer("${status.title}\n${status.detail}")
        }
    }

    private fun describeWorkInfo(workInfo: WorkInfo): String {
        val state = when (workInfo.state) {
            WorkInfo.State.ENQUEUED -> "En cola"
            WorkInfo.State.RUNNING -> "En proceso"
            WorkInfo.State.SUCCEEDED -> "Completado"
            WorkInfo.State.FAILED -> "Fallo"
            WorkInfo.State.BLOCKED -> "Bloqueado"
            WorkInfo.State.CANCELLED -> "Cancelado"
        }

        val detail = when (workInfo.state) {
            WorkInfo.State.ENQUEUED -> "El trabajo quedo preparado."
            WorkInfo.State.RUNNING -> "Sincronizando personal y eventos."
            WorkInfo.State.SUCCEEDED -> workInfo.outputData.getString(EventStaffSyncWorker.OUTPUT_MESSAGE)
                ?: "Sincronizacion completada."
            WorkInfo.State.FAILED -> "La sincronizacion no se completo."
            WorkInfo.State.BLOCKED -> "El trabajo espera una condicion previa."
            WorkInfo.State.CANCELLED -> "La sincronizacion fue cancelada."
        }

        return "WorkManager: $state\n$detail"
    }

    private fun requestNotificationOrSend() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            sendAssignmentNotification()
        }
    }

    private fun sendAssignmentNotification() {
        val status = notificationGateway.showAssignmentNotification(
            eventStaffService.buildAssignmentNotification()
        )
        renderStatus(notificationStatus, status)
    }

    private fun requestLocation() {
        if (locationProvider.hasLocationPermission()) {
            currentLocation()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private fun currentLocation() {
        locationStatus.text = "Obteniendo ubicacion..."
        val status = locationProvider.getDeviceLocation()
        renderStatus(locationStatus, status)
        storage.saveLastLocation("${status.title}\n${status.detail}")
    }

    private fun buildScheduleSummary(): String {
        val assignment = eventStaffService.buildCurrentAssignment()
        val schedule = storage.loadSchedule()
        if (schedule != null) return schedule

        return buildString {
            appendLine("Horarios del personal:")
            appendLine()
            val shifts = listOf(
                "Ana Lopez" to "Lun-Vie 14:00-22:00",
                "Carlos Ruiz" to "Lun-Sab 16:00-23:00",
                "Sofia Perez" to "Vie-Dom 18:00-02:00",
                "Miguel Torres" to "Lun-Dom 12:00-20:00"
            )
            for ((name, hours) in shifts) {
                appendLine("- $name: $hours")
            }
            appendLine()
            append("Proximo evento: ${assignment.event.name} (${assignment.event.dateTime})")
        }
    }

    private fun renderSchedule() {
        val summary = buildScheduleSummary()
        scheduleStatus.text = summary
        storage.saveSchedule(summary)
    }

    private fun renderStatus(target: TextView, status: ProcessStatus) {
        target.text = "${status.title}\n${status.detail}"
    }

    private fun blockLayout(top: Int = 0, bottom: Int = 0): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        }
    }

    private fun roundedBackground(
        fillColor: Int,
        radiusDp: Int,
        strokeColor: Int? = null,
        strokeWidthDp: Int = 0
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(fillColor)
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeColor != null && strokeWidthDp > 0) {
                setStroke(dp(strokeWidthDp), strokeColor)
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).roundToInt()
    }

    private fun systemBarHeight(resourceName: String): Int {
        val resourceId = resources.getIdentifier(resourceName, "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private fun deviceLabel(): String {
        return "${Build.MANUFACTURER} ${Build.MODEL}".trim()
    }

    private fun connectionHelp(serverUrl: String, exception: Exception): String {
        val error = exception.message ?: exception::class.simpleName.orEmpty()
        return when (serverUrl) {
            USB_SERVER_URL -> "Modo USB: verifica que ambos celulares esten conectados por cable y que adb reverse tcp:8080 tcp:8080 este activo. Error: $error."
            LAN_SERVER_URL -> "Modo LAN: la computadora debe aceptar conexiones en $LAN_SERVER_URL. Si falla, revisa que los celulares esten en la misma Wi-Fi y que Windows Firewall permita el puerto 8080. Error: $error."
            else -> "No se pudo conectar con $serverUrl. Error: $error."
        }
    }
}

private const val USB_SERVER_URL = "http://127.0.0.1:8080"
private const val LAN_SERVER_URL = "http://192.168.1.115:8080"
private const val LOCAL_MODE = "local"
private const val EXTRA_SERVER_URL = "server_url"
