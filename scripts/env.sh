# Usage: source scripts/env.sh
# Selects Java 21 and Colima for this shell only. Nothing global is changed.
_jdk="$HOME/.local/share/jdks/temurin-21/Contents/Home"
if [ -d "$_jdk" ]; then
  export JAVA_HOME="$_jdk"
  export PATH="$JAVA_HOME/bin:$PATH"
fi

if [ -d "$HOME/.local/bin" ]; then
  export PATH="$HOME/.local/bin:$PATH"
fi

_sock="$HOME/.colima/default/docker.sock"
if [ -S "$_sock" ]; then
  export DOCKER_HOST="unix://$_sock"
  export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
fi

# A leftover "credsStore": "desktop" in ~/.docker/config.json breaks image pulls when
# Docker Desktop is not installed. Use a private config for this shell instead of editing it.
if grep -q '"credsStore": *"desktop"' "$HOME/.docker/config.json" 2>/dev/null \
  && ! command -v docker-credential-desktop >/dev/null 2>&1; then
  export DOCKER_CONFIG="$HOME/.config/roamly/docker"
  mkdir -p "$DOCKER_CONFIG"
  printf '{"cliPluginsExtraDirs":["%s/.docker/cli-plugins"]}\n' "$HOME" > "$DOCKER_CONFIG/config.json"
fi
