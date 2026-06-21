import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class CompletionService {
    private static final List<String> COMPLETABLE_BUILTINS = List.of("echo", "exit");

    public String completeFirstWord(String prefix) {
        Set<String> matches = new LinkedHashSet<>();

        for (String builtin : COMPLETABLE_BUILTINS) {
            if (builtin.startsWith(prefix)) {
                matches.add(builtin);
            }
        }

        matches.addAll(findExecutableCompletions(prefix));

        if (matches.size() == 1) {
            return matches.iterator().next() + " ";
        }

        return null;
    }

    private List<String> findExecutableCompletions(String prefix) {
        List<String> matches = new ArrayList<>();
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isBlank()) {
            return matches;
        }

        Set<String> seen = new LinkedHashSet<>();
        for (String directory : pathEnv.split(File.pathSeparator)) {
            if (directory.isEmpty()) {
                continue;
            }

            Path dir = Paths.get(directory);
            if (!Files.isDirectory(dir)) {
                continue;
            }

            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
                for (Path entry : stream) {
                    if (Files.isDirectory(entry) || !Files.isExecutable(entry)) {
                        continue;
                    }

                    String name = entry.getFileName().toString();
                    if (!name.startsWith(prefix)) {
                        continue;
                    }

                    if (seen.add(name)) {
                        matches.add(name);
                    }
                }
            } catch (IOException ignored) {
                // Skip directories that cannot be read.
            }
        }

        return matches;
    }
}