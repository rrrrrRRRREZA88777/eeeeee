# FireRobot Android V0.9.0

- Version code/name: `10` / `0.9.0`.
- Kotlin, Android, OpenCV 4.10.0; minSdk 26, targetSdk 33, compileSdk 35; arm64-v8a (retained from V0.8.0).

## Implemented changes
- `FrameAnalyzer`: alpha-beta temporal point smoothing; resets tracking on target class changes and analysis misses. Detection remains the existing HSV/contour/geometry heuristic.
- `HoseDetector`: retained the exact low-saturation HSV threshold and HoughLinesP baseline; added a pivot-centred ROI to reduce unrelated lines and a normalized-coordinate Pivot calibration API.
- `AlignmentEngine`: angle smoothing and three-frame stability confirmation. The service now treats `aligned` as stable confirmation before dispatch.
- `CoordinateTransform`: crop offset support, finite/bounds validation and no silent coordinate clamping.
- `RobotAccessibilityService`: optional display bounds validation and minimum gesture displacement.
- `ScreenCaptureService`: dispatch gated by stable target, stable alignment, hose quality, valid screen points and in-flight/attempt guards.
- `PerformanceMonitor` / `DebugOverlayService`: FPS, processing latency, Java heap, native heap and coarse frame-stability telemetry.
- Added JUnit tests for point tracking and coordinate mapping; added dataset annotation protocol and a CSV IoU evaluator.

## Explicit limitations
- No trained YOLO/ONNX/LiteRT weights, segmentation network, keypoint model, or labeled training/test dataset were present in V0.8.0. None is fabricated or claimed in V0.9.0.
- Fire/cat/warning detection remains heuristic; hose detection remains HSV + morphology + Hough. No Precision/Recall >90% or <2° angular-error claim is made.
- Pivot calibration is exposed as an API; no touch-based calibration screen was added.
- Android gesture completion does not prove that the game/environment operation succeeded.
- Build, JUnit, APK generation and real-device profiling were not run in this environment because Gradle and Android SDK are unavailable. No APK is included.
