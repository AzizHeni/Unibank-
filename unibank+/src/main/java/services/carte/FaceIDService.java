package services.carte;

import org.bytedeco.opencv.global.opencv_core;
import org.bytedeco.opencv.global.opencv_imgcodecs;
import org.bytedeco.opencv.global.opencv_imgproc;
import org.bytedeco.opencv.opencv_core.*;
import org.bytedeco.opencv.opencv_objdetect.CascadeClassifier;

import java.io.File;

/**
 * Facial recognition service for card transaction verification.
 * Uses OpenCV (Bytedeco) to compare a captured face against a stored reference.
 */
public class FaceIDService {

    /**
     * Resolves the cascade XML path: first tries classpath (inside JAR/resources),
     * falls back to the compiled target/classes path.
     */
    private static String getCascadePath() {
        try {
            java.net.URL url = FaceIDService.class.getResource("/haarcascade_frontalface_default.xml");
            if (url != null) {
                // Extract to a temp file if it's inside a JAR
                if (url.getProtocol().equals("jar")) {
                    java.io.InputStream in = FaceIDService.class.getResourceAsStream("/haarcascade_frontalface_default.xml");
                    File tmp = File.createTempFile("haarcascade", ".xml");
                    tmp.deleteOnExit();
                    try (java.io.FileOutputStream out = new java.io.FileOutputStream(tmp)) {
                        byte[] buf = new byte[8192]; int n;
                        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                    }
                    return tmp.getAbsolutePath();
                }
                return new java.io.File(url.toURI()).getAbsolutePath();
            }
        } catch (Exception e) { /* fall through */ }
        return "target/classes/haarcascade_frontalface_default.xml";
    }

    /**
     * Verifies a captured face image against the stored face for the given user.
     *
     * @param userId       The user ID whose reference face is stored in faces/user_{userId}.jpg
     * @param capturedFile Path to the captured face image
     * @return true if faces match within similarity threshold
     */
    public boolean verifyFace(int userId, File capturedFile) {
        File storedFile = new File("faces/user_" + userId + ".jpg");
        if (!storedFile.exists()) {
            System.out.println("[FaceID] Stored face not found for user " + userId);
            return false;
        }

        Mat storedImage   = opencv_imgcodecs.imread(storedFile.getAbsolutePath());
        Mat capturedImage = opencv_imgcodecs.imread(capturedFile.getAbsolutePath());

        // Convert to grayscale
        opencv_imgproc.cvtColor(storedImage,   storedImage,   opencv_imgproc.COLOR_BGR2GRAY);
        opencv_imgproc.cvtColor(capturedImage, capturedImage, opencv_imgproc.COLOR_BGR2GRAY);

        CascadeClassifier faceDetector = new CascadeClassifier(getCascadePath());

        RectVector storedFaces   = new RectVector();
        RectVector capturedFaces = new RectVector();

        faceDetector.detectMultiScale(storedImage,   storedFaces);
        faceDetector.detectMultiScale(capturedImage, capturedFaces);

        if (storedFaces.size() == 0 || capturedFaces.size() == 0) {
            System.out.println("[FaceID] No face detected in one of the images.");
            return false;
        }

        // Crop first face
        Mat storedFace   = new Mat(storedImage,   storedFaces.get(0));
        Mat capturedFace = new Mat(capturedImage, capturedFaces.get(0));

        // Resize to same size
        opencv_imgproc.resize(storedFace,   storedFace,   new Size(200, 200));
        opencv_imgproc.resize(capturedFace, capturedFace, new Size(200, 200));

        // Compare
        Mat diff = new Mat();
        opencv_core.absdiff(storedFace, capturedFace, diff);
        Scalar sum = opencv_core.sumElems(diff);
        double similarity = sum.get(0);
        System.out.println("[FaceID] Similarity value: " + similarity);

        return similarity < 5_000_000; // adjustable threshold
    }
}
