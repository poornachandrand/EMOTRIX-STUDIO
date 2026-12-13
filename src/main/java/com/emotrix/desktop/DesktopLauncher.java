package com.emotrix.desktop;

import javafx.application.Application;

/** Separate main class so the JavaFX app can start from a plain classpath. Run: mvn exec:java or your IDE. */
public final class DesktopLauncher {
    public static void main(String[] args) { Application.launch(EmotrixDesktopApp.class, args); }
}
