-- Seed: bootstrap super-admin so the platform is usable on a fresh DB.
-- The password hash below is BCrypt(strength 12) for the literal text:
--     ChangeMe!2026
-- ROTATE THIS IMMEDIATELY after first deploy.

INSERT INTO organizations (id, organization_name, description, status,
                           created_at, updated_at, created_by, updated_by, version)
VALUES ('00000000-0000-0000-0000-000000000001',
        'Stratosphere HQ',
        'Default seeded organization',
        'ACTIVE',
        NOW(), NOW(), 'system', 'system', 0)
ON CONFLICT (id) DO NOTHING;

INSERT INTO users (id, first_name, last_name, email, phone_number, password_hash,
                   role, status, organization_id, created_at, updated_at,
                   created_by, updated_by, version)
VALUES ('00000000-0000-0000-0000-000000000002',
        'Super',
        'Admin',
        'admin@stratosphere.local',
        NULL,
        '$2a$12$3J6vqUOmTzS6/JqGc8M7Y.SqEksMxhcaFcQzg27S07ze21mMxyXq6',  -- bcrypt(ChangeMe!2026)
        'SUPER_ADMIN',
        'ACTIVE',
        '00000000-0000-0000-0000-000000000001',
        NOW(), NOW(), 'system', 'system', 0)
ON CONFLICT (id) DO NOTHING;
