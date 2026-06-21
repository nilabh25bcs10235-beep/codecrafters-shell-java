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
import java.util.TreeSet;

public class CompletionService {
    private static final List<String> COMPLETABLE_BUILTINS = List.of("echo", "exit");

    public List<String> findMatches(String prefix) {
        Set<String> matches = new TreeSet<>();

        for (String builtin : COMPLETABLE_BUILTINS) {
            if (builtin.startsWith(prefix)) {
                matches.add(builtin);
            }
        }

        matches.addAll(findExecutableCompletions(prefix));

        return new ArrayList<>(matches);
    }

    public List<String> findFilenameMatches(Path currentDir, String prefix) {
        String dirPart = "";
        String filePrefix = prefix;

        int lastSlash = prefix.lastIndexOf('/');
        if (lastSlash >= 0) {
            dirPart = prefix.substring(0, lastSlash + 1);
            filePrefix = prefix.substring(lastSlash + 1);
        }

        Path searchDir = dirPart.isEmpty()
                ? currentDir
                : currentDir.resolve(dirPart.substring(0, dirPart.length() - 1)).normalize();

        List<String> matches = new ArrayList<>();
        if (!Files.isDirectory(searchDir)) {
            return matches;
        }

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(searchDir)) {
            for (Path entry : stream) {
                if (!Files.isRegularFile(entry)) {
                    continue;
                }

                String name = entry.getFileName().toString();
                if (name.startsWith(filePrefix)) {
                    matches.add(dirPart + name);
                }
            }
        } catch (IOException ignored) {
            // Skip directories that cannot be read.
        }

        matches.sort(String::compareTo);
        return matches;
    }

    public String longestCommonPrefix(List<String> matches) {
        if (matches.isEmpty()) {
            return "";
        }

        String common = matches.get(0);
        for (int i = 1; i < matches.size(); i++) {
            String match = matches.get(i);
            int limit = Math.min(common.length(), match.length());
            int j = 0;
            while (j < limit && common.charAt(j) == match.charAt(j)) {
                j++;
            }
            common = common.substring(0, j);
            if (common.isEmpty()) {
                break;
            }
        }

        return common;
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