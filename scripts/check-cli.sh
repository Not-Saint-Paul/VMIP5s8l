#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

full=false
case "$#:${1:-}" in
  0:) ;;
  1:--full) full=true ;;
  *) printf 'Использование: %s [--full]\n' "$0" >&2; exit 2 ;;
esac

app_jar=target/app-all.jar
if [[ ! -f "$app_jar" ]]; then
  printf 'Сначала соберите приложение командой bash ./scripts/build.sh.\n' >&2
  exit 1
fi

check_imports() {
  local layer="$1"
  local forbidden="$2"
  local folder="src/main/kotlin/lab1/$layer"
  local status=0
  grep -rE --include='*.kt' "^[[:space:]]*import[[:space:]]+($forbidden)" "$folder" || status=$?
  case "$status" in
    0) printf 'FAIL: недопустимая зависимость в пакете %s\n' "$layer" >&2; exit 1 ;;
    1) ;;
    *) printf 'FAIL: не удалось проверить импорты в %s\n' "$folder" >&2; exit "$status" ;;
  esac
}
check_imports domain 'lab1\.(application|infrastructure|presentation)|org\.springframework\.|java\.|kotlinx\.'
check_imports application 'lab1\.(infrastructure|presentation)|java\.|kotlinx\.'
check_imports presentation 'lab1\.infrastructure'
check_imports infrastructure 'lab1\.presentation'
printf 'Правила зависимостей между слоями соблюдены.\n'

java_options=(-XX:TieredStopAtLevel=1 -XX:-UsePerfData)
if [[ -n "${LAB_JACOCO_AGENT_OPTION:-}" ]]; then
  java_options+=("$LAB_JACOCO_AGENT_OPTION")
fi

stage="$(mktemp -d target/.cli.XXXXXX)"
trap 'rm -rf -- "$stage"' EXIT

seed="$PWD/$stage/access"
export LAB_DB_PATH="$seed"

sql_file="$stage/test-change.sql"
apply_sql() {
  printf '%s\n' "$2" > "$sql_file"
  java -Dloader.main=org.h2.tools.RunScript -cp "$app_jar" org.springframework.boot.loader.launch.PropertiesLauncher \
    -url "jdbc:h2:file:$1" -user sa -script "$sql_file"
}

pass=0
total=0
workers=()
parallel=false

expected_output() {
  local scenario="$1"
  [[ ! -s "$scenario/stderr" ]] || return 1
  case "$2" in
    1) grep -q '^Использование:' "$scenario/stdout" ;;
    7) [[ ! -s "$scenario/stdout" ]] || grep -q '^Использование:' "$scenario/stdout" ;;
    *) [[ ! -s "$scenario/stdout" ]] ;;
  esac
}

run_check() {
  local scenario="$stage/case-$1"
  local database="$2"
  local expected="$3"
  local description="$4"
  local actual=0
  shift 4
  mkdir "$scenario"

  if [[ "$parallel" == true && "$database" == "$seed" ]]; then
    cp -- "$seed.mv.db" "$scenario/access.mv.db"
    database="$PWD/$scenario/access"
  fi
  LAB_DB_PATH="$database" LAB_LOG_FILE="$PWD/$scenario/access.log" \
    java "${java_options[@]}" -jar "$app_jar" "$@" >"$scenario/stdout" 2>"$scenario/stderr" || actual=$?
  if [[ "$actual" -eq "$expected" ]] && expected_output "$scenario" "$expected"; then
    printf 'OK   %s\n' "$description"
  else
    printf 'FAIL %s (ожидалось %s, получено %s, проверка вывода)\n' "$description" "$expected" "$actual"
    cat "$scenario/stdout" "$scenario/stderr"
    return 1
  fi
}

wait_for_checks() {
  local worker
  for worker in "${workers[@]}"; do
    if wait "$worker"; then pass=$((pass + 1)); fi
  done
  workers=()
}

check() {
  total=$((total + 1))
  if [[ "$parallel" == true ]]; then
    run_check "$total" "$LAB_DB_PATH" "$@" &
    workers+=("$!")
    if (( ${#workers[@]} == 4 )); then wait_for_checks; fi
  elif run_check "$total" "$LAB_DB_PATH" "$@"; then
    pass=$((pass + 1))
  fi
}

alice=(--login alice --password qwerty)
bob=(--login bob --password 12345)
carol=(--login carol --password secret)

check 0 'Flyway создаёт новую базу и alice получает унаследованное право' "${alice[@]}" -a read -r A.B.C -v 10
if [[ ! -s "$seed.mv.db" ]]; then
  printf 'FAIL: первый запуск не создал файловую базу H2.\n' >&2
  exit 1
fi

parallel=true
check 1 'длинный флаг справки' --help
check 5 'bob не может писать в A.B.C' "${bob[@]}" -a write -r A.B.C -v 1
check 8 'лимит вложенного ресурса превышен' "${alice[@]}" -a read -r A.B.C -v 11
check 127 'неизвестная опция возвращает код 127 без вывода' --unknown
check 2 'значение опции -- передаётся парсеру без изменений' -l alice -p -- -a read -r A -v 1
LAB_DB_PATH="$PWD/$stage/invalid;path" check 9 'неверный путь даёт ошибку подключения' "${alice[@]}" -a read -r A -v 1

invalid_schema="$PWD/$stage/invalid-schema"
apply_sql "$invalid_schema" 'CREATE TABLE access_users (id INT);'
LAB_DB_PATH="$invalid_schema" check 10 'конфликт миграции даёт ошибку базы' "${alice[@]}" -a read -r A -v 1

if [[ "$full" == true ]]; then
  check 1 'короткий флаг справки' -h
  check 2 'неверный пароль' -l alice -p wrong -a read -r A -v 1
  check 3 'несуществующий логин' -l nobody -p wrong -a read -r A -v 1
  check 4 'неизвестное действие' "${alice[@]}" -a fly -r A -v 1
  check 6 'несуществующий ресурс' "${alice[@]}" -a read -r A.B.X -v 1
  check 7 'неверный символ в сегменте' "${alice[@]}" -a read -r A.B-C -v 1
  check 0 'alice выполняет действие на A.B' "${alice[@]}" -a execute -r A.B -v 50
  check 0 'bob читает A' "${bob[@]}" -a read -r A -v 100
  check 0 'carol наследует запись в D.E' "${carol[@]}" -a write -r D.E -v 20
  check 0 'alice наследует execute в A.B.C' "${alice[@]}" -a execute -r A.B.C -v 0
  check 7 'пропущен обязательный параметр' "${alice[@]}" -a read -r A
  check 7 'отрицательный объём' "${alice[@]}" -a read -r A -v -1
  check 7 'пустой сегмент пути' "${alice[@]}" -a read -r A..B -v 1
  check 0 'действие в верхнем регистре' "${alice[@]}" -a READ -r A -v 1
  check 5 'права другой ветки отсутствуют' "${alice[@]}" -a read -r D -v 1
  check 8 'лимит дочернего ресурса D.E' "${carol[@]}" -a write -r D.E -v 21
  check 7 'формат проверяется до действия' "${alice[@]}" -a fly -r A..B -v 1
  check 4 'действие проверяется до логина' -l nobody -p wrong -a fly -r A -v 1
  check 2 'пароль проверяется до существования ресурса' -l alice -p wrong -a read -r X -v 1
  check 5 'права проверяются раньше лимита' "${bob[@]}" -a write -r A.B.C -v 11
  check 127 'нецелый объём возвращает код 127 без вывода' "${alice[@]}" -a read -r A -v abc
  check 127 'повтор флага через второй псевдоним' "${alice[@]}" -l alice -a read -r A -v 1
  check 127 'одиночный -- обрабатывается парсером приложения' --
fi

wait_for_checks
parallel=false
if [[ "$full" == true ]]; then
  apply_sql "$seed" "UPDATE access_resources SET max_volume = 7 WHERE resource_path = 'A.B.C';"
  check 8 'лимит берётся из файла после изменения SQL' "${alice[@]}" -a read -r A.B.C -v 10
  LAB_LOG_FILE="$PWD/$stage/init.log" bash ./scripts/init-db.sh
  check 8 'повторная инициализация сохраняет изменённый лимит' "${alice[@]}" -a read -r A.B.C -v 10
fi

if ! grep -rFq --include=access.log 'CLI completed with exit code 0' "$stage" ||
  grep -rFq --include=access.log 'qwerty' "$stage"; then
  printf 'FAIL: ожидается журнал CLI без пароля.\n' >&2
  exit 1
fi

printf '%s/%s проверок CLI прошло.\n' "$pass" "$total"
[[ "$pass" -eq "$total" ]]
