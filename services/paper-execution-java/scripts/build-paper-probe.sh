#!/usr/bin/env bash
set -euo pipefail
: "${JAVA_HOME:?Set JAVA_HOME to JDK 21}"
: "${MVN:=mvn}"
: "${1:?Usage: build-paper-probe.sh ABSOLUTE_NEW_BUILD_DIRECTORY}"
case "$1" in /*) ;; *) echo 'Build directory must be absolute' >&2; exit 2;; esac
build_dir=$(realpath -m -- "$1")
probe=$build_dir
while [ "$probe" != / ]; do
  if [ -e "$probe/.git" ]; then echo 'Build outside source checkouts' >&2; exit 2; fi
  probe=$(dirname -- "$probe")
done
if [ -e "$build_dir" ]; then echo 'Build directory must not exist' >&2; exit 2; fi
project=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
repository=$(git -C "$project" rev-parse --show-toplevel)
if [ -n "$(git -C "$repository" status --porcelain)" ]; then echo 'Build from a clean reviewed source revision' >&2; exit 2; fi
mkdir -m 700 -p "$build_dir"
"$MVN" -B -f "$project/pom.xml" -Pibkr -Dmaven.test.skip=true \
  -Dpaper.build.directory="$build_dir" package \
  org.apache.maven.plugins:maven-dependency-plugin:3.8.1:build-classpath \
  -DincludeScope=runtime -Dmdep.outputFile="$build_dir/classpath.txt"
git -C "$repository" rev-parse HEAD > "$build_dir/source-revision.txt"
printf 'Built read-only Paper tool at %s\n' "$build_dir"
