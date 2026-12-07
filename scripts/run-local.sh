#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p .data/run
java_bin="${JAVA_HOME:+$JAVA_HOME/bin/}java"

if [[ "${1:-}" == stop ]]; then
    for pidfile in .data/run/*.pid; do
        [[ -f "$pidfile" ]] || continue
        service="$(basename "$pidfile" .pid)"
        pid="$(cat "$pidfile")"
        if ps -ww -p "$pid" -o args= | grep -Eq -- "($service/target/|[.]data/run/$service[.]jar)"; then
            kill "$pid"
        fi
    done
    for pidfile in .data/run/*.pid; do
        [[ -f "$pidfile" ]] || continue
        pid="$(cat "$pidfile")"
        for _ in $(seq 1 60); do
            state="$(ps -p "$pid" -o stat= | tr -d ' ' || true)"
            [[ -n "$state" && "$state" != Z* ]] || break
            sleep 1
        done
        if [[ -n "$state" && "$state" != Z* ]]; then
            printf 'Le processus %s est toujours actif.\n' "$pid" >&2
            exit 1
        fi
        rm "$pidfile"
    done
    exit
fi

start() {
    local service="$1" port="$2" jar
    jar="$service/target/$service-1.0.0-SNAPSHOT.jar"
    if [[ ! -f "$jar" ]]; then
        printf 'Archive manquante %s. Exécutez mvn package.\n' "$jar" >&2
        return 1
    fi
    if curl -fsS "http://localhost:$port/actuator/health" >/dev/null 2>&1; then
        printf 'Un service répond déjà sur le port %s.\n' "$port" >&2
        return 1
    fi
    cp "$jar" ".data/run/$service.jar"
    nohup "$java_bin" -Xmx350m -jar ".data/run/$service.jar" >".data/run/$service.log" 2>&1 </dev/null &
    local pid=$!
    printf '%s\n' "$pid" > ".data/run/$service.pid"
    for _ in $(seq 1 90); do
        if curl -fsS "http://localhost:$port/actuator/health" >/dev/null 2>&1; then
            printf '%s disponible sur %s\n' "$service" "$port"
            return
        fi
        kill -0 "$pid" 2>/dev/null || break
        sleep 1
    done
    tail -35 ".data/run/$service.log" >&2
    return 1
}

docker compose up -d --wait axon-server
export EUREKA_INSTANCE_IP_ADDRESS="${EUREKA_INSTANCE_IP_ADDRESS:-127.0.0.1}"
start discovery-service 8761
start config-service 8888
start beneficiary-service 8081
start transfer-service 8082
start chat-bot-service 8083
start gateway-service 8080

for _ in $(seq 1 45); do
    if curl -fsS http://127.0.0.1:8080/api/beneficiaries >/dev/null 2>&1 &&
        curl -fsS http://127.0.0.1:8080/api/transfers >/dev/null 2>&1; then
        printf 'Routes métier disponibles sur la Gateway.\n'
        exit 0
    fi
    sleep 1
done
printf 'Les routes métier ne répondent pas sur la Gateway.\n' >&2
exit 1
