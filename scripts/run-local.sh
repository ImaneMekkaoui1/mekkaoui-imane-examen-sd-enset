#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p .data/run
java_bin="${JAVA_HOME:+$JAVA_HOME/bin/}java"

if [[ "${1:-}" == stop ]]; then
    for pidfile in .data/run/*.pid; do
        [[ -f "$pidfile" ]] || continue
        pid="$(cat "$pidfile")"
        if ps -p "$pid" -o args= | grep -Fq -- "$(basename "$pidfile" .pid)/target/"; then
            kill "$pid"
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
    nohup "$java_bin" -Xmx350m -jar "$jar" >".data/run/$service.log" 2>&1 </dev/null &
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
start discovery-service 8761
start config-service 8888
start beneficiary-service 8081
start transfer-service 8082
start gateway-service 8080
start chat-bot-service 8083
