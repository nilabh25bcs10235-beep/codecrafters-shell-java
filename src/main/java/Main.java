import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Scanner;
import java.util.Set;
import java.util.stream.Collectors;

public class Main {
    private static final Set<String> BUILTINS = Set.of("echo", "exit", "type", "pwd", "cd");

    public static void main(String[] args) throws Exception {
        Path currentDir = Paths.get("").toAbsolutePath().normalize();
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine();
            if (input.isBlank()) {
                continue;
            }

            String[] parts = input.trim().split("\\s+");
            String command = parts[0];

            if (command.equals("exit")) {
                break;
            } else if (command.equals("echo")) {
                System.out.println(joinArgs(parts, 1));
            } else if (command.equals("type")) {
                if (parts.length < 2) {
                    continue;
                }
                handleType(parts[1]);
            } else if (command.equals("pwd")) {
                System.out.println(currentDir);
            } else if (command.equals("cd")) {
                currentDir = handleCd(currentDir, parts);
            } else {
                String executable = findExecutable(command);
                if (executable != null) {
                    runExternal(parts, currentDir);
                } else {
                    System.out.println(command + ": command not found");
                }
            }
        }
    }

    private static String joinArgs(String[] parts, int startIndex) {
        if (startIndex >= parts.length) {
            return "";
        }
        return Arrays.stream(parts, startIndex, parts.length)
                .collect(Collectors.joining(" "));
    }

    private static void handleType(String command) {
        if (BUILTINS.contains(command)) {
            System.out.println(command + " is a shell builtin");
            return;
        }

        String executable = findExecutable(command);
        if (executable != null) {
            System.out.println(command + " is " + executable);
        } else {
            System.out.println(command + ": not found");
        }
    }

    private static Path handleCd(Path currentDir, String[] parts) {
        if (parts.length < 2) {
            return homeDirectory();
        }

        String targetArg = parts[1];
        Path target = resolveCdTarget(currentDir, targetArg);

        if (!Files.isDirectory(target)) {
            System.out.println("cd: " + targetArg + ": No such file or directory");
            return currentDir;
        }

        return target.toAbsolutePath().normalize();
    }

    private static Path resolveCdTarget(Path currentDir, String targetArg) {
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

    private static Path homeDirectory() {
        String home = System.getenv("HOME");
        if (home == null || home.isBlank()) {
            home = System.getProperty("user.home");
        }
        return Paths.get(home).toAbsolutePath().normalize();
    }

    private static void runExternal(String[] parts, Path currentDir)
            throws IOException, InterruptedException {
        new ProcessBuilder(parts)
                .directory(currentDir.toFile())
                .inheritIO()
                .start()
                .waitFor();
    }

    private static String findExecutable(String command) {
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
}