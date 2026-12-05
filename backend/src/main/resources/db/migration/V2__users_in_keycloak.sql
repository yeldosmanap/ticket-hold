-- Пользователи и роли теперь в Keycloak (OAuth2/OIDC). reservations.user_id хранит claim "sub" из JWT.
ALTER TABLE reservations DROP CONSTRAINT reservations_user_id_fkey;
DROP TABLE users;
