-- ============================================================
-- RBAC Migration Script (MySQL 8.0 compatible)
-- Run ONCE before restarting the backend with the new code
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

-- 1. Create colleges table
CREATE TABLE IF NOT EXISTS colleges (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL UNIQUE,
    description VARCHAR(1000),
    address VARCHAR(500),
    contact_email VARCHAR(255),
    contact_phone VARCHAR(50),
    created_at DATETIME(6),
    updated_at DATETIME(6),
    PRIMARY KEY (id)
);

-- 2. Create permissions table
CREATE TABLE IF NOT EXISTS permissions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL UNIQUE,
    description VARCHAR(500),
    PRIMARY KEY (id)
);

-- 3. Create roles table
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL UNIQUE,
    description VARCHAR(500),
    PRIMARY KEY (id)
);

-- 4. Create role_permissions join table
CREATE TABLE IF NOT EXISTS role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES roles (id),
    CONSTRAINT fk_rp_perm FOREIGN KEY (permission_id) REFERENCES permissions (id)
);

-- 5. Seed data
INSERT IGNORE INTO permissions (name) VALUES ('READ_ALL'), ('WRITE_ALL'), ('MANAGE_COLLEGE'), ('APPLY_COURSE');
INSERT IGNORE INTO roles (name) VALUES ('ROLE_SUPER_ADMIN'), ('ROLE_ADMIN'), ('ROLE_STUDENT');

INSERT IGNORE INTO role_permissions (role_id, permission_id)
    SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name = 'READ_ALL' WHERE r.name = 'ROLE_SUPER_ADMIN';
INSERT IGNORE INTO role_permissions (role_id, permission_id)
    SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name = 'WRITE_ALL' WHERE r.name = 'ROLE_SUPER_ADMIN';
INSERT IGNORE INTO role_permissions (role_id, permission_id)
    SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name = 'MANAGE_COLLEGE' WHERE r.name = 'ROLE_ADMIN';
INSERT IGNORE INTO role_permissions (role_id, permission_id)
    SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name = 'APPLY_COURSE' WHERE r.name = 'ROLE_STUDENT';

INSERT IGNORE INTO colleges (name, description, created_at, updated_at)
    VALUES ('Central University', 'Default college', NOW(), NOW());

-- 6. Add role_id to users if not present
SET @col_exists = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'role_id');
SET @sql = IF(@col_exists = 0, 'ALTER TABLE users ADD COLUMN role_id BIGINT', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 7. Add college_id to users if not present
SET @col_exists = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'college_id');
SET @sql = IF(@col_exists = 0, 'ALTER TABLE users ADD COLUMN college_id BIGINT', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 8. Add 2FA / security columns to users if not present
SET @col_exists = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'is_two_factor_enabled');
SET @sql = IF(@col_exists = 0,
    'ALTER TABLE users ADD COLUMN is_two_factor_enabled TINYINT(1) DEFAULT 0, ADD COLUMN two_factor_secret VARCHAR(255), ADD COLUMN two_factor_code VARCHAR(10), ADD COLUMN two_factor_expiry DATETIME(6), ADD COLUMN allowed_ips VARCHAR(500), ADD COLUMN slot_action_attempts INT DEFAULT 0',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 9. Migrate old enum `role` column to role_id FK
-- (Only works if the old `role` column still has ENUM values like 'ADMIN', 'STUDENT', 'SUPER_ADMIN')
SET @col_exists = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'role');
SET @sql = IF(@col_exists > 0,
    "UPDATE users u INNER JOIN roles r ON r.name = CONCAT('ROLE_', u.role) SET u.role_id = r.id WHERE u.role_id IS NULL AND u.role IS NOT NULL",
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 10. Assign ROLE_SUPER_ADMIN to default admin as fallback
UPDATE users u
    INNER JOIN roles r ON r.name = 'ROLE_SUPER_ADMIN'
SET u.role_id = r.id
WHERE u.role_id IS NULL AND u.email = 'vv6374717300vv@gmail.com';

-- 11. Assign ROLE_STUDENT to any remaining un-assigned users
UPDATE users u
    INNER JOIN roles r ON r.name = 'ROLE_STUDENT'
SET u.role_id = r.id
WHERE u.role_id IS NULL;

-- 12. Add FK on users.role_id (drop old if exists)
ALTER TABLE users
    ADD CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (id);
ALTER TABLE users
    ADD CONSTRAINT fk_users_college FOREIGN KEY (college_id) REFERENCES colleges (id);

-- 13. Add college_id to courses if not present
SET @col_exists = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'courses' AND COLUMN_NAME = 'college_id');
SET @sql = IF(@col_exists = 0, 'ALTER TABLE courses ADD COLUMN college_id BIGINT', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 14. Populate courses.college_id from old college_name string column (if it exists)
SET @col_exists = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'courses' AND COLUMN_NAME = 'college_name');
SET @sql = IF(@col_exists > 0,
    'UPDATE courses c INNER JOIN colleges col ON col.name = c.college_name SET c.college_id = col.id WHERE c.college_id IS NULL',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 15. Assign remaining courses to default college
UPDATE courses c
    INNER JOIN colleges col ON col.name = 'Central University'
SET c.college_id = col.id
WHERE c.college_id IS NULL;

-- 16. Add FK on courses.college_id
ALTER TABLE courses
    ADD CONSTRAINT fk_courses_college FOREIGN KEY (college_id) REFERENCES colleges (id);

SET FOREIGN_KEY_CHECKS = 1;

SELECT 'Migration complete!' AS status;
