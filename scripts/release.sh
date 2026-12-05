#!/usr/bin/env bash
# 票08：GitHub Releases 侧载更新通道（SPEC §8）
# 用法：
#   ./scripts/release.sh            构建 release APK → dist/（文件名含版本号+git SHA，可追溯）
#   ./scripts/release.sh --publish  追加 git tag + gh release create 上传（需 gh CLI 已登录）
set -euo pipefail
cd "$(dirname "$0")/.."

VER=$(sed -n 's/.*versionName = "\([^"]*\)".*/\1/p' app/build.gradle.kts | head -1)
CODE=$(sed -n 's/.*versionCode = \([0-9]*\).*/\1/p' app/build.gradle.kts | head -1)
SHA=$(git rev-parse --short HEAD)
if [[ -n $(git status --porcelain) ]]; then DIRTY="-dirty"; else DIRTY=""; fi
# 按 CPU 架构分包（splits.abi）：本次产出的包名前缀，实际文件为 *-{abi}.apk 四份
APK_PREFIX="hggtv-v${VER}+${CODE}-g${SHA}${DIRTY}"
TAG="v${VER}"

if [[ ! -f keystore/hgtv-release.properties ]]; then
    echo "!! 缺 keystore/hgtv-release.properties —— 将以 debug 签名出包（仅自装可用）"
    echo "   正式发布请先按 scripts/README-release.md 生成密钥"
    read -r -p "仍继续? [y/N] " ans
    [[ "${ans:-n}" == "y" ]] || exit 1
fi

echo "== 构建 release（v${VER} / ${CODE} / g${SHA}${DIRTY}）"
./gradlew --no-daemon assembleRelease

mkdir -p dist
# splits.abi 产出 app-<abi>-release.apk，逐个按发布命名规则复制
shopt -s nullglob
apks=()
for apk in app/build/outputs/apk/release/app-*-release.apk; do
    abi=$(basename "$apk" | sed 's/^app-\(.*\)-release\.apk$/\1/')
    cp "$apk" "dist/${APK_PREFIX}-${abi}.apk"
    apks+=("dist/${APK_PREFIX}-${abi}.apk")
done
[[ ${#apks[@]} -gt 0 ]] || { echo "!! 未找到 split APK（app-*-release.apk），检查 splits.abi 配置"; exit 1; }
echo "== 已产出 ${apks[*]}"

if [[ "${1:-}" == "--publish" ]]; then
    command -v gh >/dev/null 2>&1 || { echo "!! 缺 gh CLI（https://cli.github.com/），请安装后重试或手动上传 ${apks[*]}"; exit 1; }
    if git rev-parse -q --verify "refs/tags/${TAG}" >/dev/null; then
        echo "!! tag ${TAG} 已存在，先删除或改版本号"; exit 1
    fi
    git tag "${TAG}"
    git push origin "${TAG}"
    gh release create "${TAG}" "${apks[@]}" \
        --title "红果果短剧 ${TAG}" \
        --notes "版本 ${VER}（build ${CODE}，commit ${SHA}${DIRTY}）。Android TV 侧载 APK，minSdk 21，按 CPU 架构分包：armeabi-v7a（多数电视，含 BRAVIA）/ arm64-v8a / x86 / x86_64（模拟器）。"
    echo "== 已发布 GitHub Releases ${TAG}"
fi
