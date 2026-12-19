# FireRobot Android V0.9.0

This source tree is rebuilt from the supplied V0.8.0 archive. It retains the existing Android/Kotlin application structure and OpenCV 4.10.0 dependency.

## Key modules
- `FrameAnalyzer`: existing HSV/contour/geometry classes plus alpha-beta point tracking.
- `HoseAlignment`: low-saturation HSV mask, morphology, pivot-centred Hough search, normalized Pivot calibration and temporal alignment confirmation.
- `CoordinateTransform`: capture crop offset to display pixel mapping with bounds checks.
- `RobotAccessibilityService`: serialized gesture dispatch with optional coordinate validation.
- `PerformanceMonitor`: FPS, latency and Java/native heap telemetry.

## Build requirements
JDK 17, Android SDK Platform 35, Android Gradle Plugin as pinned in the project build configuration, and Gradle compatible with that plugin. Run:

```bash
gradle --no-daemon :app:testDebugUnitTest :app:assembleRelease
```

The project does not include a release signing key. An installable signed APK must be signed by the project owner.

## Accuracy status
No trained model or labeled dataset was present in the input archive. YOLO, instance segmentation and learned keypoint detection are not implemented. Existing class detection remains heuristic. The dataset folder provides an annotation/evaluation protocol only; it is not a dataset. Claims of >90% Precision/Recall or <2° error require an independent held-out test set and device measurements.

See `VERSION_0.9.0.md` for the detailed change and test status.
