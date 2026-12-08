package com.fixi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fixi")
public class FixiPathsProperties {

    /**
     * Nested {@code fixi.frontend.dir} — absolute path to the live {@code frontend/} folder
     * (recommended on Windows/IntelliJ when Maven packaging was skipped).
     */
    private final Frontend frontend = new Frontend();

    private final Upload upload = new Upload();

    public Frontend getFrontend() {
        return frontend;
    }

    public Upload getUpload() {
        return upload;
    }

    /** Convenience for callers that want the configured directory string (may be blank). */
    public String getFrontendDir() {
        return frontend.getDir();
    }

    public static class Frontend {
        /**
         * Absolute path preferred (e.g. {@code C:/Users/You/fixi/frontend}).
         * Blank → auto-detect or classpath:/static/ from a Maven-built jar.
         */
        private String dir = "";

        public String getDir() {
            return dir;
        }

        public void setDir(String dir) {
            this.dir = dir;
        }
    }

    public static class Upload {
        /** Absolute path preferred; relative paths resolve against user.home/.fixi when not absolute. */
        private String dir = "";

        public String getDir() {
            return dir;
        }

        public void setDir(String dir) {
            this.dir = dir;
        }
    }
}
