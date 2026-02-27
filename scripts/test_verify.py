"""Quick test: verify live camera against .npy model"""
import cv2, os, numpy as np, time

models_dir = "models/user_3"

# Load .npy histograms
saved_hists = []
for f in sorted(os.listdir(models_dir)):
    if f.endswith(".npy"):
        h = np.load(os.path.join(models_dir, f)).astype(np.float32).flatten()
        cv2.normalize(h, h, 0, 1, cv2.NORM_MINMAX)
        saved_hists.append(h)
print("Loaded %d .npy histograms" % len(saved_hists))

cascade = cv2.CascadeClassifier(cv2.data.haarcascades + "haarcascade_frontalface_alt.xml")
cap = cv2.VideoCapture(0)
time.sleep(1)

for i in range(5):
    ret, frame = cap.read()
    if not ret:
        print("Frame %d: no frame" % (i+1))
        continue
    gray = cv2.cvtColor(frame, cv2.COLOR_BGR2GRAY)
    faces = cascade.detectMultiScale(cv2.equalizeHist(gray), 1.1, 3, minSize=(30, 30))
    if len(faces) > 0:
        x, y, w, h = max(faces, key=lambda f: f[2] * f[3])
        roi = cv2.resize(gray[y:y+h, x:x+w], (200, 200))
        roi_eq = cv2.equalizeHist(roi)
        live_hist = cv2.calcHist([roi_eq], [0], None, [256], [0, 256]).astype(np.float32).flatten()
        cv2.normalize(live_hist, live_hist, 0, 1, cv2.NORM_MINMAX)
        max_sim = max(
            cv2.compareHist(live_hist.reshape(-1,1), sh.reshape(-1,1), cv2.HISTCMP_CORREL)
            for sh in saved_hists
        )
        status = "PASS" if max_sim > 0.5 else "FAIL"
        print("Frame %d: similarity=%.3f  %s" % (i+1, max_sim, status))
    else:
        print("Frame %d: no face" % (i+1))
    time.sleep(0.5)

cap.release()
print("Test complete.")
