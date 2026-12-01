-- =====================================================================
--  Run ONCE as the PostgreSQL superuser (connected to the "postgres" db).
--  Creates a least-privilege login for the app and the suam_db database.
--
--      psql -U postgres -v app_password='choose-a-strong-password' -f database/00_create_database.sql
--
--  The password is passed on the command line, never stored in this file.
-- =====================================================================

-- A plain login: not a superuser, can't create databases or roles, can't bypass row security.
CREATE ROLE suam_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS
    PASSWORD :'app_password';

CREATE DATABASE suam_db
    WITH ENCODING 'UTF8'
         TEMPLATE template0;

-- Only the owner (postgres) and suam_app may connect.
REVOKE CONNECT ON DATABASE suam_db FROM PUBLIC;
GRANT  CONNECT ON DATABASE suam_db TO suam_app;
