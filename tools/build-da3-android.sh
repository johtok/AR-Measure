#!/usr/bin/env bash
# Isolated cross-build experiment: the app is not linked to this library yet.
set -euo pipefail
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to an Android NDK}"
root="$(cd "$(dirname "$0")/.." && pwd)"
work="${DA3_BUILD_DIR:-$root/build/da3-native}"
src="$work/depth-anything.cpp"
commit=14f7461d1f704761a038ac9f50dbde8fdb7275e2
mkdir -p "$work"
if [[ ! -d "$src/.git" ]]; then
  git clone --no-checkout https://github.com/localai-org/depth-anything.cpp.git "$src"
fi
git -C "$src" fetch origin "$commit"
git -C "$src" checkout --detach "$commit"
git -C "$src" submodule update --init --recursive
# glslc has to run on the build host; libvulkan comes from the target NDK sysroot.
glslc="$(command -v glslc || true)"
if [[ -z "$glslc" ]]; then
  echo "Host glslc is required" >&2; exit 1
fi
cmake -S "$src" -B "$work/arm64-v8a" -G Ninja \
  -DCMAKE_BUILD_TYPE=Release \
  -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 \
  -DANDROID_STL=c++_shared \
  -DDA_SHARED=ON -DDA_BUILD_CLI=OFF -DDA_BUILD_TESTS=OFF \
  -DDA_GGML_LLAMAFILE=OFF -DDA_GGML_VULKAN=ON \
  -DGGML_NATIVE=OFF -DGGML_OPENMP=OFF \
  -DVulkan_GLSLC_EXECUTABLE="$glslc"
cmake --build "$work/arm64-v8a" --target depthanything --parallel "${DA3_BUILD_JOBS:-2}"
lib="$work/arm64-v8a/libdepthanything.so"
test -f "$lib"
file "$lib"
readelf -h "$lib"
readelf -Ws "$lib" | grep -E 'da_capi_(load|depth_dense|points_multi|free)$'
