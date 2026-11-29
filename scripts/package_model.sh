#!/usr/bin/env bash
# 生成 ModelShelf 模型包清单并计算 packageDigest。
#
# packageDigest 的算法与 SDK 一致:按路径排序的文件数组做规范化 JSON 后取 SHA-256
# (见 ModelShelf core/PackageContentId.kt)。不依赖 JVM,便于在 CI 与本地复现。
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MODEL_DIR="${REPO_ROOT}/app/src/bundled/assets/sensevoice"
OUT_DIR="${REPO_ROOT}/dist/models/v1"

MODEL_FILE="${MODEL_DIR}/model.int8.onnx"
[ -f "${MODEL_FILE}" ] || { echo "缺少模型文件:${MODEL_FILE};先跑 scripts/fetch_model.sh" >&2; exit 1; }

mkdir -p "${OUT_DIR}"
python3 - "${MODEL_FILE}" "${OUT_DIR}" <<'PY'
import hashlib, json, pathlib, shutil, sys

model_path = pathlib.Path(sys.argv[1])
out_dir = pathlib.Path(sys.argv[2])
name = model_path.name

h = hashlib.sha256()
with model_path.open("rb") as fh:
    for chunk in iter(lambda: fh.read(1 << 20), b""):
        h.update(chunk)
size = model_path.stat().st_size
digest = h.hexdigest()

files = [{"path": name, "sha256": digest, "size": size}]
canonical = json.dumps(files, sort_keys=False, separators=(",", ":"), ensure_ascii=False)
# 元素内键序固定为 path/sha256/size,与 SDK 的 modelFile.toJson 一致
canonical = '[' + ",".join(
    '{"path":%s,"sha256":%s,"size":%d}' % (json.dumps(f["path"]), json.dumps(f["sha256"]), f["size"])
    for f in files
) + ']'
package_digest = hashlib.sha256(canonical.encode()).hexdigest()

manifest = {
    "schemaVersion": 1,
    "modelId": "sensevoice-int8",
    "compatVersion": 1,
    "entry": name,
    "totalBytes": size,
    "files": files,
    "engine": {"name": "sherpa-onnx", "version": "1.13.0", "requiredAbis": ["arm64-v8a"]},
}
(out_dir / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n")
shutil.copy2(model_path, out_dir / name)
print(f"files={name} size={size}")
print(f"sha256={digest}")
print(f"packageDigest={package_digest}")
PY
