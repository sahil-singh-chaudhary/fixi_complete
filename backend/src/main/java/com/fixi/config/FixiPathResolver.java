package com.fixi.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.CodeSource;
import java.util.LinkedHashSet;
import java.util.Set;

@Component
public class FixiPathResolver {

    private static final Logger log = LoggerFactory.getLogger(FixiPathResolver.class);

    private final FixiPathsProperties properties;

    public FixiPathResolver(FixiPathsProperties properties) {
        this.properties = properties;
    }

    /**
     * Resolves upload root to an absolute directory.
     * Default: {@code ${user.home}/.fixi/uploads} when property blank.
     * Relative configured values are resolved under {@code ${user.home}/.fixi/}.
     */
    public Path uploadRoot() {
        String configured = properties.getUpload().getDir();
        if (configured == null || configured.isBlank()) {
            return Paths.get(System.getProperty("user.home"), ".fixi", "uploads").toAbsolutePath().normalize();
        }
        Path path = Paths.get(configured);
        if (!path.isAbsolute()) {
            path = Paths.get(System.getProperty("user.home"), ".fixi").resolve(path);
        }
        return path.toAbsolutePath().normalize();
    }

    /**
     * Frontend directory for static pages (HTML/CSS/JS).
     * <ol>
     *   <li>{@code fixi.frontend.dir} (application.yml / env {@code FIXI_FRONTEND_DIR})</li>
     *   <li>{@code FIXI_HOME/frontend} when {@code FIXI_HOME} is set</li>
     *   <li>Auto-detect beside the running jar/classes (IntelliJ / Windows-friendly)</li>
     *   <li>Walk up from {@code user.dir} looking for {@code frontend/}</li>
     *   <li>otherwise {@code null} — classpath {@code /static/} from a Maven-built jar only</li>
     * </ol>
     */
    public Path frontendOverrideOrNull() {
        Path fromConfig = resolveConfiguredFrontend();
        if (fromConfig != null) {
            log.info("Serving frontend from fixi.frontend.dir / env: {}", fromConfig);
            return fromConfig;
        }
        Path discovered = discoverRepoFrontendOrNull();
        if (discovered != null) {
            log.info("Serving live frontend from {}", discovered);
            return discovered;
        }
        log.warn("No live frontend directory found. Pages must be packaged via "
                + "`mvn -DskipTests clean package` (classpath:/static/) "
                + "or set fixi.frontend.dir / FIXI_FRONTEND_DIR to an absolute path.");
        return null;
    }

    private Path resolveConfiguredFrontend() {
        String configured = firstNonBlank(
                properties.getFrontendDir(),
                System.getenv("FIXI_FRONTEND_DIR"),
                System.getProperty("fixi.frontend.dir")
        );
        if (configured != null) {
            Path path = Paths.get(expandUserHome(configured.trim())).toAbsolutePath().normalize();
            if (isFrontendDir(path)) {
                return path;
            }
            log.warn("fixi.frontend.dir / FIXI_FRONTEND_DIR is set but is not a FIXI frontend folder: {}", path);
        }

        String home = firstNonBlank(System.getenv("FIXI_HOME"), System.getProperty("FIXI_HOME"));
        if (home != null) {
            Path path = Paths.get(expandUserHome(home.trim()), "frontend").toAbsolutePath().normalize();
            if (isFrontendDir(path)) {
                return path;
            }
            log.warn("FIXI_HOME is set but {}/frontend is missing track.html: {}", home, path);
        }
        return null;
    }

    /**
     * Discover the source-tree {@code frontend/} folder for IDE and unzipped-repo runs
     * (Windows IntelliJ included — does not rely only on CWD).
     */
    public Path discoverRepoFrontendOrNull() {
        Set<Path> seeds = new LinkedHashSet<>();

        // 1) Working directory and parents (IntelliJ module dir is often .../backend)
        String userDir = System.getProperty("user.dir", ".");
        Path cwd = Paths.get(userDir).toAbsolutePath().normalize();
        seeds.add(cwd);
        addParents(seeds, cwd, 6);

        // 2) Location of this class / running jar (works when CWD is wrong on Windows)
        Path codeLoc = codeSourceDirectoryOrNull();
        if (codeLoc != null) {
            seeds.add(codeLoc);
            addParents(seeds, codeLoc, 8);
        }

        // 3) Common relative guesses from each seed
        for (Path seed : new LinkedHashSet<>(seeds)) {
            Path hit = findFrontendNear(seed);
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }

    private Path findFrontendNear(Path seed) {
        if (seed == null) {
            return null;
        }
        Path[] relatives = new Path[] {
                seed.resolve("frontend"),
                seed.resolve("../frontend"),
                seed.resolve("../../frontend"),
                seed.resolve("../../../frontend"),
                // Unzipped zip layout: fixi/frontend next to fixi/backend
                seed.getFileName() != null && "backend".equalsIgnoreCase(seed.getFileName().toString())
                        && seed.getParent() != null
                        ? seed.getParent().resolve("frontend")
                        : null,
                // target/classes or target → repo root
                seed.getFileName() != null && "classes".equalsIgnoreCase(seed.getFileName().toString())
                        && seed.getParent() != null && seed.getParent().getParent() != null
                        ? seed.getParent().getParent().resolve("frontend")
                        : null,
                seed.getFileName() != null && "target".equalsIgnoreCase(seed.getFileName().toString())
                        && seed.getParent() != null && seed.getParent().getParent() != null
                        ? seed.getParent().getParent().resolve("frontend")
                        : null
        };
        for (Path candidate : relatives) {
            if (candidate == null) {
                continue;
            }
            Path normalized = candidate.toAbsolutePath().normalize();
            if (isFrontendDir(normalized)) {
                return normalized;
            }
        }
        return null;
    }

    private static void addParents(Set<Path> seeds, Path start, int maxLevels) {
        Path p = start;
        for (int i = 0; i < maxLevels && p != null; i++) {
            seeds.add(p);
            p = p.getParent();
        }
    }

    private Path codeSourceDirectoryOrNull() {
        try {
            CodeSource cs = FixiPathResolver.class.getProtectionDomain().getCodeSource();
            if (cs == null) {
                return null;
            }
            URL loc = cs.getLocation();
            if (loc == null) {
                return null;
            }
            URI uri = loc.toURI();
            Path path = Paths.get(uri).toAbsolutePath().normalize();
            // jar:file:/.../fixi-backend-1.0.0.jar → parent dir; classes dir → as-is
            if (Files.isRegularFile(path) && path.getFileName().toString().endsWith(".jar")) {
                return path.getParent();
            }
            if (Files.isDirectory(path)) {
                return path;
            }
        } catch (Exception ex) {
            log.debug("Could not resolve code source for frontend discovery: {}", ex.toString());
        }
        return null;
    }

    static boolean isFrontendDir(Path path) {
        return path != null
                && Files.isDirectory(path)
                && Files.isRegularFile(path.resolve("index.html"))
                && Files.isRegularFile(path.resolve("pages").resolve("customer").resolve("track.html"));
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }

    private static String expandUserHome(String path) {
        if (path.startsWith("~/") || path.startsWith("~\\")) {
            return System.getProperty("user.home") + path.substring(1);
        }
        return path;
    }
}
