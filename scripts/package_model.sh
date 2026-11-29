#!/usr/bin/env bash
# 生成 ModelShelf 模型包清单并计算 packageDigest。
#
# packageDigest 的算法与 SDK 一致:按路径排序的文件数组做规范化 JSON 后取 SHA-256
# (见 ModelShelf core/PackageContentId.kt)。不依赖 JVM,便于在 CI 与本地复现。
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MODEL_DIR="${REPO_ROOT}/app/src/bundled/assets/sensevoice"
OUT_DIR="${REPO_ROOT}/dist/models/v1"

TOKENS_DIR="${REPO_ROOT}/app/src/main/assets/sensevoice"
MODEL_FILE="${MODEL_DIR}/model.int8.onnx"
TOKENS_FILE="${TOKENS_DIR}/tokens.txt"
[ -f "${MODEL_FILE}" ] || { echo "缺少模型文件:${MODEL_FILE};先跑 scripts/fetch_model.sh" >&2; exit 1; }
[ -f "${TOKENS_FILE}" ] || { echo "缺少词表:${TOKENS_FILE};先跑 scripts/fetch_model.sh" >&2; exit 1; }

mkdir -p "${OUT_DIR}"
python3 - "${MODEL_FILE}" "${TOKENS_FILE}" "${OUT_DIR}" <<'PY'
import hashlib, json, pathlib, shutil, sys

model_path = pathlib.Path(sys.argv[1])
tokens_path = pathlib.Path(sys.argv[2])
out_dir = pathlib.Path(sys.argv[3])
name = model_path.name


def sha256_of(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


# 包内两个文件:模型与词表。managed 变体不把任何模型资产放进 APK,词表也必须随包下发
files = sorted(
    [
        {"path": model_path.name, "sha256": sha256_of(model_path), "size": model_path.stat().st_size},
        {"path": tokens_path.name, "sha256": sha256_of(tokens_path), "size": tokens_path.stat().st_size},
    ],
    key=lambda f: f["path"],
)
size = sum(f["size"] for f in files)
digest = files[0]["sha256"]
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
shutil.copy2(model_path, out_dir / model_path.name)
shutil.copy2(tokens_path, out_dir / tokens_path.name)
print(f"files={','.join(f['path'] for f in files)} totalBytes={size}")
print(f"sha256={digest}")
print(f"packageDigest={package_digest}")
PY
