#!/bin/sh
# Downloads the pinned embedding model into models/ and verifies it. Safe to run repeatedly.
set -eu

root=$(cd "$(dirname "$0")/.." && pwd)
dir="$root/models/all-MiniLM-L6-v2"
path="models/spring-ai-transformers/src/main/resources/onnx/all-MiniLM-L6-v2"
tag="v2.1.0"

mkdir -p "$dir"
cd "$dir"

if shasum -a 256 -c "$root/scripts/model.sha256" >/dev/null 2>&1; then
  echo "Model already present and verified."
  exit 0
fi

curl -sSfL --retry 4 -o model.onnx \
  "https://media.githubusercontent.com/media/spring-projects/spring-ai/$tag/$path/model.onnx"
curl -sSfL --retry 4 -o tokenizer.json \
  "https://raw.githubusercontent.com/spring-projects/spring-ai/$tag/$path/tokenizer.json"

shasum -a 256 -c "$root/scripts/model.sha256"
