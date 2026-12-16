#!/bin/sh
set -eu
cd "$(dirname "$0")"

NEED_BUILD=0
if [ ! -f "target/classes/judge/JudgeWebServer.class" ] || [ ! -f "target/classes/LabLiveServer.class" ] || [ ! -f "target/classes/LabServerAdapter.class" ] || [ ! -f "target/dependency/gson-2.11.0.jar" ]; then
  NEED_BUILD=1
fi

for arg in "$@"; do
  if [ "$arg" = "--rebuild" ]; then
    NEED_BUILD=1
  fi
done

if [ "$NEED_BUILD" -eq 1 ]; then
  sh ./mvnw -q compile
fi

exec java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp 'target/classes:target/dependency/*' judge.JudgeWebServer "$@"
