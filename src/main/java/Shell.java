import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Shell {
    private final Scanner scanner = new Scanner(System.in);
    private final Tokenizer tokenizer = new Tokenizer();
    private final PathResolver pathResolver = new PathResolver();
    private final BuiltinCommands builtins = new BuiltinCommands(pathResolver);
    private Path currentDir = Paths.get("").toAbsolutePath().normalize();

    public void run() throws Exception {
        while (true) {
            System.out.print("$ ");
            String line = scanner.nextLine();
            if (line.isBlank()) {
                continue;
            }

            List<String> tokens = tokenizer.tokenize(line);
            ParsedCommand command = ParsedCommand.from(tokens);
            if (command == null) {
                continue;
            }

            if (handleBuiltin(command)) {
                if (command.name().equals("exit")) {
                    return;
                }
                continue;
            }

            runExternal(command);
        }
    }

    private boolean handleBuiltin(ParsedCommand command) throws IOException {
        return switch (command.name()) {
            case "exit" -> true;
            case "echo" -> {
                builtins.echo(command.args(), command.redirection(), currentDir);
                yield true;
            }
            case "type" -> {
                if (!command.args().isEmpty()) {
                    builtins.type(command.args().get(0));
                }
                yield true;
            }
            case "pwd" -> {
                builtins.pwd(currentDir);
                yield true;
            }
            case "cd" -> {
                currentDir = builtins.cd(currentDir, command.args());
                yield true;
            }
            default -> false;
        };
    }

    private void runExternal(ParsedCommand command) throws IOException, InterruptedException {
        String executable = pathResolver.findExecutable(command.name());
        if (executable == null) {
            System.out.println(command.name() + ": command not found");
            return;
        }

        List<String> processCommand = new ArrayList<>();
        processCommand.add(command.name());
        processCommand.addAll(command.args());

        ProcessBuilder processBuilder = new ProcessBuilder(processCommand)
                .directory(currentDir.toFile());

        applyRedirection(processBuilder, command.redirection());

        processBuilder.start().waitFor();
    }

    private void applyRedirection(ProcessBuilder processBuilder, Redirection redirection) {
        if (redirection.hasStdoutRedirect()) {
            File file = currentDir.resolve(redirection.stdoutFile).toFile();
            if (redirection.appendStdout) {
                processBuilder.redirectOutput(ProcessBuilder.Redirect.appendTo(file));
            } else {
                processBuilder.redirectOutput(ProcessBuilder.Redirect.to(file));
            }
        } else {
            processBuilder.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        }

        if (redirection.hasStderrRedirect()) {
            File file = currentDir.resolve(redirection.stderrFile).toFile();
            if (redirection.appendStderr) {
                processBuilder.redirectError(ProcessBuilder.Redirect.appendTo(file));
            } else {
                processBuilder.redirectError(ProcessBuilder.Redirect.to(file));
            }
        } else {
            processBuilder.redirectError(ProcessBuilder.Redirect.INHERIT);
        }
    }
}