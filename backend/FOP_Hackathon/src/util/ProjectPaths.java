package util;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ProjectPaths {

    private ProjectPaths() {
    }

    public static Path getProjectRoot() {
        Path current = Path.of("").toAbsolutePath().normalize();
        Path candidate = current;
        while (candidate != null) {
            if (Files.isDirectory(candidate.resolve("backend").resolve("FOP_Hackathon"))) {
                return candidate;
            }
            candidate = candidate.getParent();
        }
        return current;
    }
}
