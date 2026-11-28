#!/bin/bash
set -euo pipefail
REPO="$(cd "$(dirname "$0")/../.." && pwd)"
OUT="$(mkdir -p "${OUT_DIR:-./scans}" && cd "${OUT_DIR:-./scans}" && pwd)"
JAVA_HOME="${WEBGOAT_JAVA_HOME:-/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home}"
export JAVA_HOME

L=src/main/java/org/owasp/webgoat
docker run --rm -v "$REPO:/src" -v "$OUT:/out" -w /src semgrep/semgrep:1.140.0 \
  semgrep scan --metrics=off --json -o /out/semgrep.json \
  --config p/java --config p/owasp-top-ten --config security-audit/semgrep/injection.yml \
  "$L/lessons/sqlinjection" "$L/lessons/xxe" "$L/lessons/commandinjection" "$L/container" "$L/server"

(cd "$REPO" && ./mvnw -B -q org.cyclonedx:cyclonedx-maven-plugin:2.9.1:makeBom \
  -DincludeTestScope=false -DincludeProvidedScope=false -DincludeSystemScope=false \
  -DoutputFormat=json -DoutputName=sbom.cdx -DoutputDirectory="$OUT")

docker run --rm -v trivy-cache:/root/.cache/trivy -v "$OUT:/w" aquasec/trivy:0.67.2 \
  sbom --format json -o /w/trivy.json /w/sbom.cdx.json

docker run --rm -v "$REPO:/repo" -v "$OUT:/out" zricethezav/gitleaks:v8.28.0 \
  git /repo --redact=60 --report-format json --report-path /out/gitleaks.json --exit-code 0

echo "Звіти збережено в $OUT"
