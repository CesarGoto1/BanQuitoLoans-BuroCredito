#!/bin/sh
set -eu
psql -v ON_ERROR_STOP=1 --username postgres --dbname "$POSTGRES_DB" <<'SQL'
\getenv clave APP_PASSWORD
CREATE ROLE ms_buro LOGIN PASSWORD :'clave';

GRANT USAGE, CREATE ON SCHEMA public TO ms_buro;
SQL
