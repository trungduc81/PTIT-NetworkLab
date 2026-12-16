#!/bin/sh
set -eu
cd "$(dirname "$0")"
sh ./mvnw -q compile
exec java -cp 'target/classes:target/dependency/*' Lab "$@"
