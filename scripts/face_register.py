"""
Face Registration Script for EspritWallet 2FA — LBPH Version
Usage: python face_register.py <user_id> <cascade_path>

Uses OpenCV's LBPH FaceRecognizer for robust face recognition.
"""

import sys
import os
import time
import numpy as np

try:
    import cv2
except ImportError:
    print("ERROR:OpenCV not installed. Run: pip install opencv-python")
    sys.exit(2)

MAX_CAPTURES = 20
AUTO_CAPTURE_INTERVAL = 0.3


def main():
    if len(sys.argv) < 3:
        print("ERROR:Usage: python face_register.py <user_id> <cascade_path>")
        sys.exit(2)

    user_id = int(sys.argv[1])
    cascade_path = sys.argv[2]

    face_cascade = cv2.CascadeClassifier(cascade_path)
    if face_cascade.empty():
        face_cascade = cv2.CascadeClassifier(cv2.data.haarcascades + "haarcascade_frontalface_alt.xml")
        if face_cascade.empty():
            print("ERROR:Cannot load cascade")
            sys.exit(2)

    print("INFO:Cascade loaded", flush=True)

    faces_dir = os.path.join("faces", str(user_id))
    models_dir = os.path.join("models", "user_" + str(user_id))
    os.makedirs(faces_dir, exist_ok=True)
    os.makedirs(models_dir, exist_ok=True)

    cap = cv2.VideoCapture(0)
    if not cap.isOpened():
        print("ERROR:Cannot open camera")
        sys.exit(2)

    captured_faces = []
    labels = []
    last_capture_time = 0

    while True:
        ret, frame = cap.read()
        if not ret:
            continue

        gray = cv2.cvtColor(frame, cv2.COLOR_BGR2GRAY)
        faces = face_cascade.detectMultiScale(cv2.equalizeHist(gray), 1.1, 3, minSize=(30, 30))

        display = frame.copy()
        current_time = time.time()

        if len(faces) > 0:
            x, y, w, h = max(faces, key=lambda f: f[2] * f[3])
            cv2.rectangle(display, (x, y), (x + w, y + h), (0, 255, 0), 2)

            if current_time - last_capture_time >= AUTO_CAPTURE_INTERVAL and len(captured_faces) < MAX_CAPTURES:
                face_roi = cv2.resize(gray[y:y+h, x:x+w], (200, 200))
                captured_faces.append(face_roi)
                labels.append(user_id)
                last_capture_time = current_time
                cv2.imwrite(os.path.join(faces_dir, "face_%d.jpg" % len(captured_faces)), face_roi)
                cv2.rectangle(display, (0, 0), (display.shape[1], display.shape[0]), (0, 255, 0), 5)

        progress = len(captured_faces) / MAX_CAPTURES
        bar_w = display.shape[1] - 40
        cv2.rectangle(display, (20, display.shape[0]-40), (20 + bar_w, display.shape[0]-20), (50,50,50), -1)
        cv2.rectangle(display, (20, display.shape[0]-40), (20 + int(bar_w * progress), display.shape[0]-20), (0,255,0), -1)
        cv2.putText(display, "Captures: %d/%d" % (len(captured_faces), MAX_CAPTURES),
                   (10, 30), cv2.FONT_HERSHEY_SIMPLEX, 0.7, (255, 255, 255), 2)

        if len(captured_faces) >= MAX_CAPTURES:
            cv2.putText(display, "Training LBPH model...", (10, 60),
                       cv2.FONT_HERSHEY_SIMPLEX, 0.7, (0, 255, 0), 2)
            cv2.imshow("Face Registration - EspritWallet", display)
            cv2.waitKey(500)
            break

        cv2.imshow("Face Registration - EspritWallet", display)
        if cv2.waitKey(1) & 0xFF == 27:
            cap.release()
            cv2.destroyAllWindows()
            print("CANCELLED")
            sys.exit(1)

    cap.release()
    cv2.destroyAllWindows()

    # Train LBPH model
    print("INFO:Training LBPH model...", flush=True)
    recognizer = cv2.face.LBPHFaceRecognizer_create()
    recognizer.train(captured_faces, np.array(labels))
    model_file = os.path.join(models_dir, "lbph_model.yml")
    recognizer.write(model_file)
    print("INFO:Model saved to " + model_file, flush=True)

    # Calculate and save reference histograms for correlation check
    print("INFO:Saving reference histograms...", flush=True)
    hists = []
    for face in captured_faces:
        # Use RAW face for histogram to capture lighting/tone signature
        # Equalization is good for texture (LBPH) but bad for histogram identity
        hist = cv2.calcHist([face], [0], None, [256], [0, 256]).flatten()
        cv2.normalize(hist, hist, 0, 1, cv2.NORM_MINMAX)
        hists.append(hist)
    
    avg_hist = np.mean(hists, axis=0)
    cv2.normalize(avg_hist, avg_hist, 0, 1, cv2.NORM_MINMAX)
    np.save(os.path.join(models_dir, "avg_hist.npy"), avg_hist)
    print("INFO:Reference histograms saved to " + models_dir, flush=True)

    print("REGISTERED:" + models_dir + "/")
    sys.exit(0)


if __name__ == "__main__":
    main()
