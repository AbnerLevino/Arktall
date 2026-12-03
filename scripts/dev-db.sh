#!/bin/sh
# Sobe o Postgres 16 de desenvolvimento num container Podman (sem sudo), na porta 5433, com os dados num volume.
# Primeira vez: cria o usuário e o banco "arktall" (scripts/dev-db-init.sql). Depois: só liga o container.
# Apagar tudo e recomeçar: podman rm -f arktall-db && podman volume rm arktall-db-data
set -e
cd "$(dirname "$0")"
if podman container exists arktall-db; then
  podman start arktall-db >/dev/null
else
  podman run -d --name arktall-db -p 5433:5432 \
    -e POSTGRES_PASSWORD=postgres \
    -v arktall-db-data:/var/lib/postgresql/data \
    -v "$PWD/dev-db-init.sql:/docker-entrypoint-initdb.d/init.sql:ro,Z" \
    docker.io/library/postgres:16 >/dev/null
fi
until podman exec arktall-db pg_isready -U arktall -d arktall >/dev/null 2>&1; do sleep 1; done
echo "Postgres de desenvolvimento pronto em localhost:5433 (banco arktall, usuário arktall)."
