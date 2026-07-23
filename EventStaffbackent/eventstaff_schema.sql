-- EventStaff MySQL Database Schema
-- Base de datos para la administracion de personal de eventos

CREATE DATABASE IF NOT EXISTS eventstaff;
USE eventstaff;

-- =============================================
-- Tabla: roles (enum de StaffRole)
-- =============================================
CREATE TABLE roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(20) NOT NULL UNIQUE,
    display_name VARCHAR(30) NOT NULL
) ENGINE=InnoDB;

INSERT INTO roles (name, display_name) VALUES
    ('Waiter', 'Mesero'),
    ('Receptionist', 'Recepcionista'),
    ('Manager', 'Encargado');

-- =============================================
-- Tabla: staff_members
-- =============================================
CREATE TABLE staff_members (
    id VARCHAR(10) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    role_id INT NOT NULL,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (role_id) REFERENCES roles(id)
) ENGINE=InnoDB;

-- =============================================
-- Tabla: events
-- =============================================
CREATE TABLE events (
    id VARCHAR(20) PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    location VARCHAR(150) NOT NULL,
    date_time VARCHAR(50) NOT NULL,
    required_waiters INT NOT NULL DEFAULT 1,
    manager_name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- =============================================
-- Tabla: event_assignments (relacion evento <-> personal)
-- =============================================
CREATE TABLE event_assignments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(20) NOT NULL,
    staff_id VARCHAR(10) NOT NULL,
    assigned_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
    FOREIGN KEY (staff_id) REFERENCES staff_members(id) ON DELETE CASCADE,
    UNIQUE KEY unique_assignment (event_id, staff_id)
) ENGINE=InnoDB;

-- =============================================
-- Tabla: table_assignments (asignacion de mesas)
-- =============================================
CREATE TABLE table_assignments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(20) NOT NULL,
    table_number INT NOT NULL,
    waiter_id VARCHAR(10) NOT NULL,
    guest_count INT NOT NULL DEFAULT 1,
    time VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'Pendiente',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
    FOREIGN KEY (waiter_id) REFERENCES staff_members(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- =============================================
-- Tabla: reservations (reservaciones)
-- =============================================
CREATE TABLE reservations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(20) NOT NULL,
    guest_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    guest_count INT NOT NULL DEFAULT 1,
    date_time VARCHAR(50) NOT NULL,
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- =============================================
-- Tabla: staff_arrivals (registro de llegadas)
-- =============================================
CREATE TABLE staff_arrivals (
    id INT AUTO_INCREMENT PRIMARY KEY,
    staff_id VARCHAR(10) NOT NULL,
    event_id VARCHAR(20) NOT NULL,
    arrival_time VARCHAR(30) NOT NULL,
    on_time BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (staff_id) REFERENCES staff_members(id) ON DELETE CASCADE,
    FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- =============================================
-- Tabla: staff_complaints (quejas del personal)
-- =============================================
CREATE TABLE staff_complaints (
    id INT AUTO_INCREMENT PRIMARY KEY,
    from_staff_id VARCHAR(10) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'Abierta',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (from_staff_id) REFERENCES staff_members(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- =============================================
-- Tabla: shared_assignments (sincronizacion entre dispositivos)
-- =============================================
CREATE TABLE shared_assignments (
    id VARCHAR(60) PRIMARY KEY,
    source_device VARCHAR(50) NOT NULL,
    event_name VARCHAR(150) NOT NULL,
    location VARCHAR(150) NOT NULL,
    date_time VARCHAR(50) NOT NULL,
    manager_name VARCHAR(100) NOT NULL,
    staff_names JSON NOT NULL,
    selected_contact VARCHAR(150) DEFAULT 'Sin contacto seleccionado',
    selected_image VARCHAR(255) DEFAULT 'Sin imagen seleccionada',
    created_at BIGINT NOT NULL,
    synced_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- =============================================
-- Tabla: users (inicio de sesion)
-- =============================================
CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    login_name VARCHAR(100) NOT NULL,
    login_role VARCHAR(30) NOT NULL,
    login_type ENUM('Staff', 'Client') NOT NULL DEFAULT 'Staff',
    password_hash VARCHAR(255),
    google_id VARCHAR(100) UNIQUE,
    last_login TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY unique_user (login_name, login_type)
) ENGINE=InnoDB;
