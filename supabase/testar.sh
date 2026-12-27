#!/bin/sh
# Roda teste.sql num Postgres temporário. Precisa ser root (usa o usuário postgres).
set -e; cd "$(dirname "$0")"; D=$(mktemp -d); B=$(ls -d /usr/lib/postgresql/*/bin | tail -1); cp ./*.sql "$D/"; chown -R postgres "$D"
trap 'su postgres -c "$B/pg_ctl -D $D/d -m fast stop" >/dev/null 2>&1; rm -rf "$D"' EXIT
su postgres -c "$B/initdb -D $D/d -A trust >/dev/null && $B/pg_ctl -D $D/d -l $D/log -o '-k $D -c listen_addresses=' -w start >/dev/null && psql -h $D -q -v ON_ERROR_STOP=1 -o /dev/null -f $D/teste.sql"
