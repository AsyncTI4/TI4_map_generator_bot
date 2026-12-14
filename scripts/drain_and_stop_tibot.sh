#!/usr/bin/env bash
# Drains and stops one tibot container. A container that does not answer the drain call is
# treated as hung: its logs and thread dumps are saved on the host, then it is force-stopped.
set -euo pipefail

container="${1:?Usage: drain_and_stop_tibot.sh <container-id>}"
drain_timeout_seconds="${DRAIN_TIMEOUT_SECONDS:-20}"
ready_timeout_seconds="${READY_TIMEOUT_SECONDS:-20}"
stop_timeout_seconds="${STOP_TIMEOUT_SECONDS:-600}"
hung_stop_timeout_seconds="${HUNG_STOP_TIMEOUT_SECONDS:-60}"
diagnostics_dir="${DIAGNOSTICS_DIR:-$HOME/tibot-diagnostics}"
diagnostics_to_keep="${DIAGNOSTICS_TO_KEEP:-5}"
diagnostics_log_lines="${DIAGNOSTICS_LOG_LINES:-20000}"

limited() {
  local seconds="$1"
  shift
  timeout --kill-after=5 "$seconds" "$@"
}

timed_out() {
  [ "$1" -eq 124 ] || [ "$1" -eq 137 ]
}

request_drain() {
  limited "$drain_timeout_seconds" docker exec "$container" \
    wget -qO- --post-data="" http://127.0.0.1:8081/api/public/deploy/drain
}

wait_until_not_ready() {
  limited "$ready_timeout_seconds" docker exec "$container" sh -c \
    'for i in $(seq 1 15); do wget -q -O - http://127.0.0.1:8081/api/public/ready >/dev/null 2>&1 || break; sleep 1; done' || true
}

save_diagnostics() {
  local target
  target="$diagnostics_dir/$(date -u +%Y%m%dT%H%M%SZ)-${container:0:12}"
  (umask 077 && mkdir -p "$target") || return 0
  echo "Saving logs and thread dumps of $container to $target on the host"

  # SIGQUIT prints platform threads to the container log. jcmd also covers virtual threads,
  # which run the button handlers, but needs the JVM to still accept attach requests.
  limited 10 docker kill --signal=QUIT "$container" >/dev/null || true
  limited 30 docker exec "$container" sh -c \
    'jcmd 1 Thread.dump_to_file -overwrite /tmp/threads.txt >/dev/null && cat /tmp/threads.txt' \
    > "$target/threads.txt" 2> "$target/threads-error.txt" || true
  sleep 2
  limited 60 docker logs --timestamps --tail "$diagnostics_log_lines" "$container" \
    > "$target/container.log" 2>&1 || true

  ls -1d "$diagnostics_dir"/*/ 2>/dev/null | sort -r | tail -n "+$((diagnostics_to_keep + 1))" \
    | while IFS= read -r old; do rm -rf -- "$old"; done || true
}

echo "Draining tibot container $container"
drain_status=0
request_drain || drain_status=$?
echo

if timed_out "$drain_status"; then
  echo "Container $container did not answer the drain call within ${drain_timeout_seconds}s; treating it as hung." >&2
  save_diagnostics
  stop_timeout_seconds="$hung_stop_timeout_seconds"
else
  wait_until_not_ready
fi

echo "Stopping tibot container $container, giving it ${stop_timeout_seconds}s to shut down"
docker stop --timeout "$stop_timeout_seconds" "$container"
