-- EventStaff - Datos de ejemplo
USE eventstaff;

-- Personal
INSERT INTO staff_members (id, name, role_id, available) VALUES
    ('M-001', 'Ana Lopez', 1, TRUE),
    ('M-002', 'Carlos Ruiz', 1, TRUE),
    ('M-003', 'Sofia Perez', 1, FALSE),
    ('E-001', 'Miguel Torres', 3, TRUE),
    ('R-001', 'Lucia Gomez', 2, TRUE);

-- Eventos
INSERT INTO events (id, name, location, date_time, required_waiters, manager_name) VALUES
    ('EV-2026-01', 'Cena privada terraza', 'Restaurante Central', 'Viernes 20:00', 2, 'Miguel Torres'),
    ('EV-2026-02', 'Boda Garcia', 'Salon Events', 'Sabado 18:00', 4, 'Miguel Torres');

-- Asignaciones de evento
INSERT INTO event_assignments (event_id, staff_id) VALUES
    ('EV-2026-01', 'M-001'),
    ('EV-2026-01', 'M-002'),
    ('EV-2026-01', 'E-001'),
    ('EV-2026-01', 'R-001');

-- Asignaciones de mesa
INSERT INTO table_assignments (event_id, table_number, waiter_id, guest_count, time, status) VALUES
    ('EV-2026-01', 1, 'M-001', 4, '20:15', 'Ocupada'),
    ('EV-2026-01', 2, 'M-002', 2, '20:30', 'Libre');

-- Reservaciones
INSERT INTO reservations (event_id, guest_name, phone, guest_count, date_time, notes) VALUES
    ('EV-2026-01', 'Roberto Diaz', '555-0101', 4, 'Viernes 20:00', 'Mesa junto a la ventana'),
    ('EV-2026-01', 'Laura Sanchez', '555-0102', 2, 'Viernes 20:30', 'Aniversario');

-- Llegadas
INSERT INTO staff_arrivals (staff_id, event_id, arrival_time, on_time) VALUES
    ('M-001', 'EV-2026-01', '19:45', TRUE),
    ('M-002', 'EV-2026-01', '19:50', TRUE),
    ('R-001', 'EV-2026-01', '19:30', TRUE);

-- Usuarios
INSERT INTO users (login_name, login_role, login_type, password_hash) VALUES
    ('admin', 'Encargado', 'Staff', SHA2('admin123', 256)),
    ('mesero1', 'Mesero', 'Staff', SHA2('mesero123', 256)),
    ('cliente1', 'Cliente', 'Client', NULL);
