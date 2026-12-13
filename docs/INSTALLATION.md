# Installation

## Prerequisites
JDK 21, Maven 3.9+, optional MySQL 8. For camera/voice: a desktop machine with a webcam/microphone.
Replit (and other headless hosts) can run the backend but cannot run the JavaFX camera/microphone client, and MySQL must be external.

## Backend
    mvn -q test
    # without MySQL
    mvn spring-boot:run -Dspring-boot.run.profiles=h2
    # with MySQL
    export EMOTRIX_DB_URL='jdbc:mysql://localhost:3306/emotrix?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC'
    export EMOTRIX_DB_USER=emotrix EMOTRIX_DB_PASSWORD=...
    mvn spring-boot:run

Optional first admin: set `EMOTRIX_ADMIN_EMAIL` and `EMOTRIX_ADMIN_PASSWORD` before first start.
Password reset tokens are written to the server log (no mail server configured).

## Desktop client
    export EMOTRIX_CASCADE_PATH=/path/to/haarcascade_frontalface_default.xml   # from an OpenCV distribution
    export EMOTRIX_FER_MODEL_PATH=/path/to/emotion-ferplus-8.onnx              # optional, ONNX Model Zoo
    mvn exec:java

If JavaFX modules are not found, run via your IDE with the JavaFX SDK on the module path.
Without the cascade the camera tab reports it is unavailable; without the model it shows face detection only.

## Engine smoke test (JDK only, no Maven)
    ./scripts/engine-smoke.sh
