#!/usr/bin/env bash
set -euo pipefail
# SDK source/binaries stay external. No Gateway process or broker login is started.
: "${JAVA_HOME:?Set JAVA_HOME to a JDK 21 installation}"
: "${SDK_WORK:?Set SDK_WORK to a new absolute external task directory}"
: "${MVN:=mvn}"
case "$SDK_WORK" in /*) ;; *) echo 'SDK_WORK must be absolute' >&2; exit 2;; esac
SDK_WORK=$(realpath -m -- "$SDK_WORK")
probe=$SDK_WORK
while [ "$probe" != / ]; do
  if [ -e "$probe/.git" ]; then echo 'SDK_WORK must be outside source checkouts' >&2; exit 2; fi
  probe=$(dirname -- "$probe")
done
if [ -e "$SDK_WORK" ]; then echo 'SDK_WORK must not already exist' >&2; exit 2; fi
mkdir -m 700 -p "$SDK_WORK" "$SDK_WORK/home" "$SDK_WORK/cache" "$SDK_WORK/data"
curl --fail --location --retry 2 'https://download2.interactivebrokers.com/installers/tws-api/stable/tws-api-stable-linux-x64.sh' -o "$SDK_WORK/installer.sh"
printf '%s  %s\n' 'd92c9111a5adefd8187c0f65d5ed6f4496e6f9af3f685d9e809bf632703a34d4' "$SDK_WORK/installer.sh" | sha256sum --check --status
# The stable URL is mutable; a changed upstream package must fail checksum review.
INSTALL4J_NO_DB=1 INSTALL4J_ADD_VM_PARAMS="-Djava.awt.headless=true -Duser.home=$SDK_WORK/home" \
  INSTALL4J_JAVA_HOME_OVERRIDE="$JAVA_HOME" XDG_CACHE_HOME="$SDK_WORK/cache" XDG_DATA_HOME="$SDK_WORK/data" \
  sh "$SDK_WORK/installer.sh" -q -dir "$SDK_WORK/sdk"
grep -qx 'API_Version=1050.02' "$SDK_WORK/sdk/API_VersionNum.txt" || test "$(cat "$SDK_WORK/sdk/API_VersionNum.txt")" = 'API_Version=1050.02'
printf '%s  %s\n' '955d6613f55e48159638086bd0ae40b476ae41842645c8bcda2f506929ca4389' "$SDK_WORK/sdk/source/javaclient/TwsApi.jar" | sha256sum --check --status
"$MVN" -B org.apache.maven.plugins:maven-install-plugin:3.1.4:install-file \
  -Dfile="$SDK_WORK/sdk/source/javaclient/TwsApi.jar" -DgroupId=com.ib -DartifactId=tws-api -Dversion=1050.02 -Dpackaging=jar
