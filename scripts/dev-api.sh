#!/bin/sh
# Sobe o backend em http://localhost:8080 com o perfil demo (dados de demonstração) no banco do scripts/dev-db.sh.
# Precisa do JDK 21 no JAVA_HOME (no Fedora o java padrão é o 25, que quebra o Boot 3.3 — ver README).
set -e
cd "$(dirname "$0")/.."
sh scripts/dev-db.sh
cd apps/api
SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:${DB_PORT:-5433}/arktall" \
  exec ./mvnw -q spring-boot:run -Dspring-boot.run.profiles=demo
