import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class PathResolver {
    public String findExecutable(String command) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isBlank()) {
            return null;
        }

        for (String directory : pathEnv.split(File.pathSeparator)) {
            Path candidate = Paths.get(directory, command);
            if (Files.exists(candidate) && Files.isExecutable(candidate)) {
                return candidate.toString();
            }
        }

        return null;
    }

    public Path homeDirectory() {
        String home = System.getenv("HOME");
        if (home == null || home.isBlank()) {
            home = System.getProperty("user.home");
        }
        return Paths.get(home).toAbsolutePath().normalize();
    }

    public Path resolveCdTarget(Path currentDir, String targetArg) {
        if (targetArg.equals("~")) {
            return homeDirectory();
        }

        if (targetArg.startsWith("~/")) {
            return homeDirectory().resolve(targetArg.substring(2));
        }

        Path target = Paths.get(targetArg);
        if (target.isAbsolute()) {
            return target.normalize();
        }

        return currentDir.resolve(targetArg).normalize();
    }
}