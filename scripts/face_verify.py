
"""
Face Verification Script for EspritWallet 2FA — LBPH Version
Usage: python face_verify.py <model_dir> <cascade_path>

Uses OpenCV's LBPH FaceRecognizer for robust face verification.
- Prints "VERIFIED" and exits 0 on success.
- Prints "FAILED" and exits 1 on failure.
"""

import sys
import os
import time
import numpy as np

try:
    import cv2
except ImportError:
    print("ERROR:OpenCV not installed")
    sys.exit(2)


def main():
    if len(sys.argv) < 3:
        print("ERROR:Usage: python face_verify.py <model_dir> <cascade_path>")
        sys.exit(2)

    model_dir = sys.argv[1]
    cascade_path = sys.argv[2]

    # Load cascade
    face_cascade = cv2.CascadeClassifier(cascade_path)
    if face_cascade.empty():
        face_cascade = cv2.CascadeClassifier(cv2.data.haarcascades + "haarcascade_frontalface_alt.xml")
        if face_cascade.empty():
            print("ERROR:Cannot load cascade")
            sys.exit(2)
    print("INFO:Cascade loaded", flush=True)

    # Load LBPH model
    model_file = os.path.join(model_dir, "lbph_model.yml")
    if not os.path.isfile(model_file):
        print("ERROR:Model file not found: " + model_file)
        sys.exit(2)

    recognizer = cv2.face.LBPHFaceRecognizer_create()
    recognizer.read(model_file)
    print("INFO:LBPH model loaded from " + model_file, flush=True)

    # Load reference average histogram
    avg_hist_file = os.path.join(model_dir, "avg_hist.npy")
    avg_hist = None
    if os.path.isfile(avg_hist_file):
        avg_hist = np.load(avg_hist_file)
        print("INFO:Reference histogram loaded", flush=True)
    else:
        print("WARNING:Reference histogram not found. Skipping correlation check.", flush=True)

    # Open camera
    cap = cv2.VideoCapture(0)
    if not cap.isOpened():
        print("ERROR:Cannot open camera")
        sys.exit(2)
    print("INFO:Camera opened", flush=True)

    start_time = time.time()
    timeout = 25
    verified = False
    consecutive_matches = 0
    required_matches = 3
    # LBPH confidence: lower = better match. 
    # Adjusted to 60 to be strict but reliable.
    confidence_threshold = 60
    # Correlation threshold: higher = better match.
    # Adjusted to 0.70 to account for lighting variations.
    correlation_threshold = 0.70

    print("INFO:Starting verification (Dist < 60 AND Sim > 0.70)", flush=True)

    while time.time() - start_time < timeout:
        ret, frame = cap.read()
        if not ret:
            continue

        gray = cv2.cvtColor(frame, cv2.COLOR_BGR2GRAY)
        faces = face_cascade.detectMultiScale(cv2.equalizeHist(gray), 1.1, 3, minSize=(30, 30))

        if len(faces) > 0:
            x, y, w, h = max(faces, key=lambda f: f[2] * f[3])
            cv2.rectangle(frame, (x, y), (x + w, y + h), (0, 255, 0), 2)

            face_roi = cv2.resize(gray[y:y+h, x:x+w], (200, 200))
            label, confidence = recognizer.predict(face_roi)

            # Secondary Verification: Histogram Correlation
            corr_score = 0.0
            if avg_hist is not None:
                # Use RAW face for histogram to capture lighting/tone signature
                # Equalization is bad for histogram identity as it makes all faces look similar
                live_hist = cv2.calcHist([face_roi], [0], None, [256], [0, 256]).flatten()
                cv2.normalize(live_hist, live_hist, 0, 1, cv2.NORM_MINMAX)
                corr_score = cv2.compareHist(avg_hist, live_hist, cv2.HISTCMP_CORREL)

            # Dual criteria: Low LBPH distance AND High Correlation similarity
            if confidence < confidence_threshold and (avg_hist is None or corr_score > correlation_threshold):
                consecutive_matches += 1
                color = (0, 255, 0)
                text = "Match! (Dist:%.0f, Sim:%.2f) [%d/%d]" % (confidence, corr_score, consecutive_matches, required_matches)

                if consecutive_matches >= required_matches:
                    cv2.putText(frame, "VERIFIED!", (50, 50),
                                cv2.FONT_HERSHEY_SIMPLEX, 1.5, (0, 255, 0), 3)
                    cv2.imshow("Face Verification - EspritWallet", frame)
                    cv2.waitKey(1500)
                    verified = True
                    break
            else:
                consecutive_matches = 0
                color = (0, 165, 255)
                # Differentiate reasons for rejection
                if confidence >= confidence_threshold:
                    text = "Dist Fail: %.0f (need <60)" % confidence
                else:
                    text = "Sim Fail: %.2f (need >0.70)" % corr_score

            cv2.putText(frame, text, (x, y - 10),
                       cv2.FONT_HERSHEY_SIMPLEX, 0.6, color, 2)
        else:
            consecutive_matches = 0
            cv2.putText(frame, "No face detected", (10, 30),
                       cv2.FONT_HERSHEY_SIMPLEX, 0.7, (0, 0, 255), 2)

        remaining = timeout - (time.time() - start_time)
        cv2.putText(frame, "Time: %ds" % remaining, (frame.shape[1] - 120, 30),
                   cv2.FONT_HERSHEY_SIMPLEX, 0.7, (255, 255, 255), 2)

        cv2.imshow("Face Verification - EspritWallet", frame)
        if cv2.waitKey(1) & 0xFF == 27:
            break

    cap.release()
    cv2.destroyAllWindows()

    if verified:
        print("VERIFIED")
        sys.exit(0)
    else:
        print("FAILED")
        sys.exit(1)


if __name__ == "__main__":
    main()
