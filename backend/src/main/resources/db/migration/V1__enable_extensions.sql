-- Primera migración: extensiones de PostgreSQL que usa la aplicación.

-- unaccent: permite buscar ignorando tildes ("Martin" encuentra a "Martín").
-- Se usa en la búsqueda de socios.
CREATE EXTENSION IF NOT EXISTS unaccent;
