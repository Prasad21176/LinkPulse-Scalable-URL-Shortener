#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
echo 'LinkPulse starting at http://localhost:8080'
echo 'Local dashboard key: local-dev-key (unless ADMIN_KEY is set).'
exec java -jar demo/linkpulse-1.0.0.jar
