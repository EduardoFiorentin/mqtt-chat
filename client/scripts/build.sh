#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
mvn -DskipTests package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib
