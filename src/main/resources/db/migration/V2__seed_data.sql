-- ============================================================
--  V2 – Seed roles and a default admin account
--       Password: Admin@1234!  (BCrypt cost 12)
-- ============================================================

INSERT INTO roles (name) VALUES
    ('ROLE_USER'),
    ('ROLE_ADMIN'),
    ('ROLE_MODERATOR')
ON CONFLICT (name) DO NOTHING;

-- Default admin — change password immediately in production!
INSERT INTO users (username, email, password_hash, enabled, account_non_locked)
VALUES (
    'admin',
    'admin@example.com',
    '$2a$12$1QvI.WJQ2tBZ0vxrEZPlAuEFjqKRkHBFEf.7pvKKZfAlhvIE5FZRW',
    TRUE,
    TRUE
) ON CONFLICT (username) DO NOTHING;

-- Assign ROLE_ADMIN to the seeded admin
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM   users u
JOIN   roles r ON r.name = 'ROLE_ADMIN'
WHERE  u.username = 'admin'
ON CONFLICT DO NOTHING;
