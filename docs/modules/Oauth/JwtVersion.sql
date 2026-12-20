-- JwtVersion: run MANUALLY against MySQL (not executed by the app or by Claude).
-- Real names (Hibernate CamelCaseToUnderscores naming): table `users`,
-- User.requirePasswordChange -> `require_password_change`, User.tokenVersion -> `token_version`.

-- 1) Legacy NULL flags -> false, then forbid NULL.
UPDATE users SET require_password_change = 0 WHERE require_password_change IS NULL;
-- The entity maps it as columnDefinition "boolean default false" (MySQL TINYINT(1)); the spec's
-- BIT(1) also works with Hibernate, but BOOLEAN keeps the type ddl-auto originally created.
ALTER TABLE users MODIFY require_password_change BOOLEAN NOT NULL DEFAULT FALSE;

-- 2) JWT revocation counter.
-- NOTE: spring.jpa.hibernate.ddl-auto=update adds this column on the next app start. If the app has
-- already started with the new code, the column exists and this statement fails with
-- "Duplicate column name 'token_version'": skip it in that case (check with
-- SHOW COLUMNS FROM users LIKE 'token_version';).
ALTER TABLE users ADD COLUMN token_version INT NOT NULL DEFAULT 0;
