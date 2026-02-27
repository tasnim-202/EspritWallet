package com.espritwallet.services;

import org.opencv.core.*;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

public class FaceService {
    private CascadeClassifier faceDetector;
    private List<Mat> trainedHistograms = new ArrayList<>();
    private boolean classifierReady = false;

    public FaceService() {
        try {
            nu.pattern.OpenCV.loadLocally();

            // ─── BULLETPROOF: Load cascade from classpath via getResourceAsStream ───
            // This works regardless of CWD, OneDrive, or Maven runtime quirks.
            String tempPath = extractCascadeFromClasspath();
            if (tempPath != null) {
                this.faceDetector = new CascadeClassifier(tempPath);
                if (!this.faceDetector.empty()) {
                    this.classifierReady = true;
                    System.out.println("✅ Classificateur chargé depuis classpath -> " + tempPath);
                    return;
                }
                System.err.println("⚠️ Fichier extrait mais CascadeClassifier.empty() = true");
            }

            System.err.println("❌ IMPOSSIBLE de charger le classificateur facial.");
        } catch (Exception e) {
            System.err.println("❌ FaceService init error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Extracts haarcascade_frontalface_alt.xml from the classpath (inside the JAR)
     * to a temp file, then returns the absolute path to the temp file.
     */
    private String extractCascadeFromClasspath() {
        try {
            // Load from classpath — the file is at /com/espritwallet/haarcascade_frontalface_alt.xml
            InputStream is = getClass().getResourceAsStream("/com/espritwallet/haarcascade_frontalface_alt.xml");
            if (is == null) {
                System.err.println("⚠️ Cascade pas trouvé dans le classpath, tentative fichier local...");
                // Fallback: try to read from the project root directly
                File localFile = new File("haarcascade_frontalface_alt.xml");
                if (!localFile.exists()) {
                    localFile = new File("C:\\Users\\sahli\\OneDrive\\Desktop\\EspritWallet\\haarcascade_frontalface_alt.xml");
                }
                if (localFile.exists()) {
                    is = new FileInputStream(localFile);
                    System.out.println("📁 Utilisation du fichier local: " + localFile.getAbsolutePath());
                } else {
                    System.err.println("❌ Aucun fichier cascade trouvé nulle part!");
                    return null;
                }
            } else {
                System.out.println("📦 Cascade trouvé dans le classpath.");
            }

            // Write to a clean temp directory (no spaces, no special chars)
            File tempDir = new File(System.getProperty("java.io.tmpdir"), "espritwallet_opencv");
            tempDir.mkdirs();
            File tempFile = new File(tempDir, "haarcascade_frontalface_alt.xml");

            try (OutputStream os = new FileOutputStream(tempFile)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = is.read(buffer)) != -1) {
                    os.write(buffer, 0, bytesRead);
                }
            }
            is.close();

            System.out.println("📄 Cascade écrit vers: " + tempFile.getAbsolutePath());
            System.out.println("📄 Taille du fichier: " + tempFile.length() + " bytes");

            if (tempFile.length() < 1000) {
                System.err.println("❌ Fichier cascade trop petit, probablement corrompu!");
                return null;
            }

            return tempFile.getAbsolutePath();

        } catch (Exception e) {
            System.err.println("❌ Extraction cascade échouée: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public boolean isReady() {
        return classifierReady;
    }

    public boolean detectFace(Mat frame, Rect faceRect) {
        if (!classifierReady) return false;

        MatOfRect faces = new MatOfRect();
        Mat gray = new Mat();
        Imgproc.cvtColor(frame, gray, Imgproc.COLOR_BGR2GRAY);
        Imgproc.equalizeHist(gray, gray);

        // Standard balanced detection — single pass
        faceDetector.detectMultiScale(gray, faces, 1.1, 3, 0, new Size(30, 30), new Size());

        gray.release();

        Rect[] facesArray = faces.toArray();
        if (facesArray.length > 0) {
            Rect detected = facesArray[0];
            faceRect.x = detected.x;
            faceRect.y = detected.y;
            faceRect.width = detected.width;
            faceRect.height = detected.height;
            return true;
        }
        return false;
    }

    public void trainModel(int userId, List<Mat> faces) {
        String folderPath = "models/user_" + userId + "/";
        File dir = new File(folderPath);
        if (!dir.exists()) dir.mkdirs();

        for (int i = 0; i < faces.size(); i++) {
            Mat hist = calculateHistogram(faces.get(i));
            String histPath = folderPath + "hist_" + i + ".png";
            Imgcodecs.imwrite(histPath, hist);
            hist.release();
        }
    }

    public void loadModel(String modelDir) {
        trainedHistograms.clear();
        File folder = new File(modelDir);
        System.out.println("📂 Chargement modèle: " + folder.getAbsolutePath());
        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles((dir, name) -> name.endsWith(".png"));
            if (files != null) {
                for (File file : files) {
                    Mat hist = Imgcodecs.imread(file.getAbsolutePath(), Imgcodecs.IMREAD_UNCHANGED);
                    if (hist != null && !hist.empty()) {
                        trainedHistograms.add(hist);
                    }
                }
                System.out.println("📊 " + trainedHistograms.size() + " histogrammes chargés.");
            }
        } else {
            System.err.println("❌ Dossier modèle introuvable: " + folder.getAbsolutePath());
        }
    }

    public boolean verify(Mat currentFace) {
        if (trainedHistograms.isEmpty()) return false;

        Mat currentHist = calculateHistogram(currentFace);
        double maxSimilarity = 0;

        for (Mat trainedHist : trainedHistograms) {
            double similarity = Imgproc.compareHist(currentHist, trainedHist, Imgproc.HISTCMP_CORREL);
            if (similarity > maxSimilarity) maxSimilarity = similarity;
        }

        currentHist.release();
        System.out.println("🔍 Similarité max: " + String.format("%.3f", maxSimilarity));
        return maxSimilarity > 0.5;
    }

    private Mat calculateHistogram(Mat face) {
        Mat gray = new Mat();
        if (face.channels() > 1) {
            Imgproc.cvtColor(face, gray, Imgproc.COLOR_BGR2GRAY);
        } else {
            face.copyTo(gray);
        }
        Imgproc.equalizeHist(gray, gray);

        Mat hist = new Mat();
        List<Mat> images = new ArrayList<>();
        images.add(gray);
        Imgproc.calcHist(images, new MatOfInt(0), new Mat(), hist, new MatOfInt(256), new MatOfFloat(0, 256));
        Core.normalize(hist, hist, 0, 1, Core.NORM_MINMAX);

        gray.release();
        return hist;
    }
}
