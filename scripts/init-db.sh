#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

app_jar=target/app-all.jar
if [[ ! -f "$app_jar" ]]; then
  printf 'Сначала соберите приложение командой bash ./scripts/build.sh.\n' >&2
  exit 1
fi

java -Dlab.db.initialize-only=true -jar "$app_jar"
printf 'Flyway проверил миграции базы данных.\n'
