# AR Measure — v0.2 development

This branch replaces the ARCore-dependent app shell with a local camera and IMU capture foundation. The prior version, including its working ARCore measurement screens, remains on the original branch.

## Alpha 01

- Full-screen rear camera preview and central aiming reticle.
- Thumb-accessible length, height, area and centroid mode selector.
- Explicit camera permission, low-light guidance and sensor readiness status.
- CameraX preview and latest-frame YUV analyzer; timestamped, bounded accelerometer and gyroscope sample buffer.
- Engine-independent metric centroid calculation retained.
- Point placement intentionally disabled until metric pose and depth are available. Sensor availability alone is not tracking accuracy.

## Next milestones

1. Validate frame timestamps, intrinsics, camera-to-IMU extrinsics and synchronization on the Galaxy S26.
2. Implement and benchmark local depth inference (Depth Anything 3 candidate; verify model size, operator support, metric scale, and Vulkan backend before selecting it).
3. Estimate metric poses with visual-inertial tracking and fuse depth observations. Do not assume that monocular relative depth or accelerometer integration alone gives metric position.
4. Expose world-space points, plane snapping and uncertainty to the UI, then enable point placement, undo, reset and measurement history.
5. Benchmark accuracy, latency, sustained thermal load and recovery against v0.1 using known dimensions.

## Build

Use Android SDK 35, JDK 17, and the checked-in Gradle wrapper:
`./gradlew :app:testDebugUnitTest :app:assembleDebug`.
The existing Android APK CI workflow remains available.

Original app: [maulik22995/AR-Measure](https://github.com/maulik22995/AR-Measure).

### Alpha 02: engine groundwork

The analyzer now produces owned RGB frames at up to 5 Hz, including rotation and sensor-to-buffer transforms, raw camera calibration when supplied by the device, and recent IMU readings only if the camera declares a comparable monotonic clock. The data are retained in a single latest-frame slot, not uploaded.

The engine defines a depth backend interface and tested pinhole unprojection and world-frame geometry. Physical measurement remains gated on metric depth and pose; the provisional confidence gate is not a calibrated error bound. No neural backend or Vulkan inference is included yet.

DA3-SMALL (80M weights, Apache-2.0) outputs relative depth and poses. It needs an independently established metric scale. DA3METRIC-LARGE (350M, Apache-2.0) provides focal-aware metric depth but may be too slow for mobile. Candidate GPU path: export a fixed-shape DA3-SMALL ONNX graph and verify support, numerical agreement and profiling under ncnn Vulkan on the S26; do not claim support until this works.

Model reference: https://github.com/ByteDance-Seed/depth-anything-3

### Native Vulkan experiment

Prefer the MIT-licensed [depth-anything.cpp](https://github.com/localai-org/depth-anything.cpp) GGML port over writing a bespoke export pipeline first. It exposes depth, confidence, and multi-view pose/cloud APIs and supports a Vulkan build. The pinned-source Android NDK cross-build workflow is an independent experiment; it does not claim a working Android runtime or package the library into the app yet. Next device gate: load the library with JNI, run DA3-SMALL on a known frame, compare CPU/GPU output and time, then test multi-view alignment and metric calibration.
