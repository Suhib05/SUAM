#!/bin/bash
# Runs once, the first time the database container starts with an empty volume.
set -euo pipefail
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" -v app_password="$SUAM_DB_PASSWORD" \
     -f /suam-sql/00_create_database.sql
for f in 01_schema.sql 02_grants.sql 03_sample_data.sql 05_accounts.sql 06_least_privilege.sql; do
  echo "SUAM: running $f"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" -d suam_db -f "/suam-sql/$f"
done
