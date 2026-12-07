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
