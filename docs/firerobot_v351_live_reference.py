
import cv2
import numpy as np
import mss
import math
import time
import os
import csv
from datetime import datetime

# ---------------- SETTINGS ----------------

ROI = {
    "left": 550,
    "top": 0,
    "width": 820,
    "height": 1080
}

PIVOT_X = 135
PIVOT_Y = 941

WINDOW_NAME = "FireRobot Live"

FRAME_DELAY = 0.05

OUTPUT_ROOT = r"C:\FireRobot\v351_results"

# ------------------------------------------

timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
output_dir = os.path.join(OUTPUT_ROOT, timestamp)
os.makedirs(output_dir, exist_ok=True)

csv_path = os.path.join(output_dir, "live_angles.csv")

csv_file = open(csv_path, "w", newline="", encoding="utf-8")
csv_writer = csv.writer(csv_file)

csv_writer.writerow([
    "time",
    "angle",
    "detected"
])


def point_to_segment_distance(px, py, x1, y1, x2, y2):
    vx = x2 - x1
    vy = y2 - y1

    length_sq = vx * vx + vy * vy

    if length_sq == 0:
        return math.hypot(px - x1, py - y1)

    t = ((px - x1) * vx + (py - y1) * vy) / length_sq
    t = max(0.0, min(1.0, t))

    closest_x = x1 + t * vx
    closest_y = y1 + t * vy

    return math.hypot(px - closest_x, py - closest_y)


def detect_hose(frame):

    hsv = cv2.cvtColor(frame, cv2.COLOR_BGR2HSV)

    lower = np.array([0, 0, 45])
    upper = np.array([179, 20, 135])

    mask = cv2.inRange(hsv, lower, upper)

    lines = cv2.HoughLinesP(
        mask,
        1,
        np.pi / 180,
        threshold=35,
        minLineLength=45,
        maxLineGap=20
    )

    if lines is None:
        return None, None, mask

    best_line = None
    best_score = -1

    for line in lines:

        values = np.asarray(line).reshape(-1)

        if len(values) != 4:
            continue

        x1, y1, x2, y2 = map(int, values)

        length = math.hypot(x2 - x1, y2 - y1)

        if length < 45:
            continue

        distance = point_to_segment_distance(
            PIVOT_X, PIVOT_Y,
            x1, y1, x2, y2
        )

        if distance > 45:
            continue

        # Endpoint farther from the pivot
        d1 = math.hypot(x1 - PIVOT_X, y1 - PIVOT_Y)
        d2 = math.hypot(x2 - PIVOT_X, y2 - PIVOT_Y)

        if d1 > d2:
            tip_x, tip_y = x1, y1
        else:
            tip_x, tip_y = x2, y2

        dx = tip_x - PIVOT_X
        dy = PIVOT_Y - tip_y

        angle = math.degrees(math.atan2(dy, dx))

        if not (-5 <= angle <= 95):
            continue

        score = length - distance * 2

        if score > best_score:
            best_score = score
            best_line = (tip_x, tip_y, angle, x1, y1, x2, y2)

    if best_line is None:
        return None, None, mask

    tip_x, tip_y, angle, x1, y1, x2, y2 = best_line

    return (tip_x, tip_y, x1, y1, x2, y2), angle, mask


def main():

    frame_count = 0
    start_time = time.time()

    print("FIRE ROBOT V3.5.1")
    print("==========================")
    print("One window mode")
    print("No mouse control")
    print("No automatic shooting")
    print("Press ESC to exit")
    print("==========================")

    # Create the window ONLY ONCE
    cv2.namedWindow(WINDOW_NAME, cv2.WINDOW_NORMAL)
    cv2.resizeWindow(WINDOW_NAME, 615, 810)

    try:

        with mss.MSS() as sct:

            while True:

                loop_start = time.time()

                screenshot = sct.grab(ROI)

                frame = np.array(screenshot)
                frame = cv2.cvtColor(frame, cv2.COLOR_BGRA2BGR)

                frame_count += 1

                line, angle, mask = detect_hose(frame)

                display = frame.copy()

                # Draw fixed pivot
                cv2.circle(
                    display,
                    (PIVOT_X, PIVOT_Y),
                    7,
                    (255, 0, 255),
                    -1
                )

                if line is not None:

                    tip_x, tip_y, x1, y1, x2, y2 = line

                    cv2.line(
                        display,
                        (PIVOT_X, PIVOT_Y),
                        (tip_x, tip_y),
                        (0, 255, 0),
                        3
                    )

                    cv2.circle(
                        display,
                        (tip_x, tip_y),
                        7,
                        (0, 0, 255),
                        -1
                    )

                    status = f"ANGLE: {angle:.1f} deg"
                    detected = 1

                    cv2.putText(
                        display,
                        status,
                        (20, 45),
                        cv2.FONT_HERSHEY_SIMPLEX,
                        0.9,
                        (0, 255, 0),
                        2
                    )

                else:

                    angle = None
                    detected = 0

                    cv2.putText(
                        display,
                        "HOSE NOT DETECTED",
                        (20, 45),
                        cv2.FONT_HERSHEY_SIMPLEX,
                        0.8,
                        (0, 0, 255),
                        2
                    )

                elapsed = time.time() - start_time

                cv2.putText(
                    display,
                    f"Frames: {frame_count}",
                    (20, 85),
                    cv2.FONT_HERSHEY_SIMPLEX,
                    0.65,
                    (255, 255, 255),
                    2
                )

                # Update the SAME window every frame
                cv2.imshow(WINDOW_NAME, display)

                csv_writer.writerow([
                    round(elapsed, 3),
                    round(angle, 2) if angle is not None else "",
                    detected
                ])

                if frame_count % 20 == 0:
                    csv_file.flush()

                key = cv2.waitKey(1) & 0xFF

                if key == 27:
                    print("ESC pressed. Stopping.")
                    break

                processing_time = time.time() - loop_start
                remaining = FRAME_DELAY - processing_time

                if remaining > 0:
                    time.sleep(remaining)

    except KeyboardInterrupt:
        print("Stopped by keyboard.")

    finally:

        csv_file.flush()
        csv_file.close()

        cv2.destroyAllWindows()

        print("==========================")
        print("Frames:", frame_count)
        print("CSV:", csv_path)
        print("FireRobot stopped safely.")


if __name__ == "__main__":
    main()
