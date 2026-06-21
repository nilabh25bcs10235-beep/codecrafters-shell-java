import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

public final class RedirectHelper {
    private RedirectHelper() {}

    public static Path resolvePath(Path currentDir, String path) {
        Path filePath = Paths.get(path);
        if (filePath.isAbsolute()) {
            return filePath.normalize();
        }
        return currentDir.resolve(path).normalize();
    }

    public static File resolveFile(Path currentDir, String path) {
        return resolvePath(currentDir, path).toFile();
    }

    public static void applyToProcess(ProcessBuilder processBuilder, Path currentDir, Redirection redirection) {
        if (redirection.hasStdoutRedirect()) {
            File file = resolveFile(currentDir, redirection.stdoutFile);
            if (redirection.appendStdout) {
                processBuilder.redirectOutput(ProcessBuilder.Redirect.appendTo(file));
            } else {
                processBuilder.redirectOutput(ProcessBuilder.Redirect.to(file));
            }
        } else {
            processBuilder.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        }

        if (redirection.hasStderrRedirect()) {
            File file = resolveFile(currentDir, redirection.stderrFile);
            if (redirection.appendStderr) {
                processBuilder.redirectError(ProcessBuilder.Redirect.appendTo(file));
            } else {
                processBuilder.redirectError(ProcessBuilder.Redirect.to(file));
            }
        } else {
            processBuilder.redirectError(ProcessBuilder.Redirect.INHERIT);
        }

        processBuilder.redirectInput(ProcessBuilder.Redirect.INHERIT);
    }

    public static void applyBuiltinStderr(Redirection redirection, Path currentDir) throws IOException {
        if (!redirection.hasStderrRedirect()) {
            return;
        }

        Path file = resolvePath(currentDir, redirection.stderrFile);
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        if (redirection.appendStderr) {
            Files.writeString(
                    file,
                    "",
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } else {
            Files.writeString(file, "");
        }
    }
}