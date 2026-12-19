# Dataset and evaluation protocol

No annotated training or independent test dataset was included in the supplied V0.8.0 archive. No pretrained FireRobot model was present. This folder documents a reproducible dataset plan; it contains no fabricated examples or accuracy claims.

## Annotation requirements
Recommended detection classes: `fire`, `orange_cat`, `gray_cat`, `warning_object`, `hose`. Annotate a bounding box for each visible object. For hose work, additionally annotate a pixel segmentation mask and pivot/tip keypoints. Record Pivot keypoints and visibility. Keep all frames from a source gameplay/video sequence in one split to prevent near-duplicate leakage.

## Splits
Use independent source sequences: 70% train, 15% validation, 15% locked test. Cover lighting, scales, occlusion, hose angles, screen aspect ratios and confusing background objects. Tune thresholds only on train/validation. Report per-class Precision, Recall and F1 plus sample counts on test.

## Metrics
Detection: one-to-one matching at a stated IoU threshold. Hose/Pivot: endpoint pixel error and angular error in degrees. Coordinate transform: reprojection error in display pixels across display sizes and system-bar configurations. Gesture completion is not equivalent to task success.
