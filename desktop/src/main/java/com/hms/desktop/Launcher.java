package com.hms.desktop;

/**
 * Entry point for the packaged jar. A main class that does not extend {@code Application}
 * lets JavaFX start from the classpath without module flags.
 */
public final class Launcher {
    public static void main(String[] args) {
        HmsApp.main(args);
    }
}
