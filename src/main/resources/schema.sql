
-- 1. Post Office Branches
CREATE TABLE branches (
                          id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
                          name VARCHAR(100) NOT NULL,
                          code VARCHAR(20) NOT NULL UNIQUE, -- e.g., 'PO-08001'
                          last_ticket_number BIGINT UNSIGNED NOT NULL DEFAULT 0,
                          is_active BOOLEAN NOT NULL DEFAULT TRUE,
                          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Service Types (Dynamic lookup instead of ENUM so admins can add services later)
CREATE TABLE services (
                          id TINYINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
                          name VARCHAR(50) NOT NULL,         -- e.g., 'Send Letter', 'Receive Package'
                          prefix CHAR(1) NOT NULL,           -- e.g., 'L' for Letters (L001), 'P' for Packages (P001)
                          is_active BOOLEAN NOT NULL DEFAULT TRUE,
                          UNIQUE KEY unique_service_prefix (prefix)
);

-- 3. Desks / Counters inside a branch
CREATE TABLE desks (
                       id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
                       branch_id INT UNSIGNED NOT NULL,
                       desk_number SMALLINT UNSIGNED NOT NULL,  -- e.g., '1', '2', 'A1'
                       status ENUM('CLOSED', 'IDLE', 'BUSY', 'PAUSED') NOT NULL DEFAULT 'CLOSED',
                       FOREIGN KEY (branch_id) REFERENCES branches(id) ON DELETE CASCADE,
                       UNIQUE KEY unique_branch_desk (branch_id, desk_number)
);

-- 4. Which services each desk can handle
CREATE TABLE desk_services (
                               desk_id INT UNSIGNED NOT NULL,
                               service_id TINYINT UNSIGNED NOT NULL,
                               PRIMARY KEY (desk_id, service_id),
                               FOREIGN KEY (desk_id) REFERENCES desks(id) ON DELETE CASCADE,
                               FOREIGN KEY (service_id) REFERENCES services(id) ON DELETE CASCADE
);

-- 5. Kiosk Tickets (The main queue table)
CREATE TABLE tickets (
    -- 1. Database-generated unique primary key (never resets)
                         id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,

                         branch_id INT UNSIGNED NOT NULL,
                         service_id TINYINT UNSIGNED NOT NULL,
                         desk_id INT UNSIGNED NULL,

                         queue_date DATE NOT NULL,
                         session_period ENUM('AM', 'PM') NOT NULL,

    -- Public number is unique and increasing within a branch; service prefix is shown alongside it.
                         ticket_number BIGINT UNSIGNED NOT NULL,

                         done BOOLEAN NOT NULL DEFAULT FALSE,

                         created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         called_at TIMESTAMP NULL DEFAULT NULL,

                         FOREIGN KEY (branch_id) REFERENCES branches(id),
                         FOREIGN KEY (service_id) REFERENCES services(id),
                         FOREIGN KEY (desk_id) REFERENCES desks(id) ON DELETE SET NULL,

                         UNIQUE KEY unique_branch_ticket (branch_id, ticket_number),
                         INDEX idx_active_queue (branch_id, done, called_at, created_at)
);