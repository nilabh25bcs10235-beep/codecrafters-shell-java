import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

public class Main {
    private static final Set<String> BUILTINS = Set.of("echo", "exit", "type");

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine();
            if (input.equals("exit")) {
                break;
            } else if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
            } else if (input.startsWith("type ")) {
                String command = input.substring(5);
                if (BUILTINS.contains(command)) {
                    System.out.println(command + " is a shell builtin");
                } else {
                    String executable = findExecutable(command);
                    if (executable != null) {
                        System.out.println(command + " is " + executable);
                    } else {
                        System.out.println(command + ": not found");
                    }
                }
            } else {
                String[] parts = input.trim().split("\\s+");
                String command = parts[0];
                String executable = findExecutable(command);
                if (executable != null) {
                    runExternal(executable, command, parts);
                } else {
                    System.out.println(command + ": command not found");
                }
            }
        }
    }

    private static void runExternal(String executable, String command, String[] parts)
            throws IOException, InterruptedException {
        List<String> processCommand = new ArrayList<>();
        processCommand.add(executable);
        processCommand.add(command);
        for (int i = 1; i < parts.length; i++) {
            processCommand.add(parts[i]);
        }

        new ProcessBuilder(processCommand)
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