#!/usr/bin/env bash
set -euo pipefail
root=$(cd "$1" && pwd)
suite=$(cd "$(dirname "$0")" && pwd)
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
cp="$root/BookLatan/dist/lib/mysql-connector-j-9.3.0.jar:$root/BookLatan/dist/lib/dotenv-java-3.0.0.jar"
mkdir "$tmp/classes"
find "$root/BookLatan/src" -name '*.java' -print0 | xargs -0 java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -cp "$cp" -d "$tmp/classes"
java -m jdk.compiler/com.sun.tools.javac.Main -cp "$tmp/classes:$cp" -d "$tmp/classes" "$suite/src/test/java/sqa/IsolatedChecks.java"
cd "$tmp"
export DB_URL=jdbc:sqa:accounts DB_USER=fixture DB_PASSWORD=fixture
printf 'DB_URL=jdbc:sqa:accounts\nDB_USER=fixture\nDB_PASSWORD=fixture\n' > .env
java -cp "$tmp/classes:$cp" sqa.IsolatedChecks
