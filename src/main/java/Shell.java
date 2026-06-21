import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
public class Shell {
    private Path currentDir = Paths.get("").toAbsolutePath().normalize();
    private final InputReader inputReader = new InputReader(() -> currentDir);
    private final Tokenizer tokenizer = new Tokenizer();
    private final PathResolver pathResolver = new PathResolver();
    private final BuiltinCommands builtins = new BuiltinCommands(pathResolver);

    public void run() throws Exception {
        try {
            runRepl();
        } catch (ExitSignal _) {
            // Normal shell exit.
        } finally {
            inputReader.close();
        }
    }

    private void runRepl() throws Exception {
        while (true) {
            String line = inputReader.readLine();
            if (line.isBlank()) {
                continue;
            }

            inputReader.pauseRawMode();
            try {
                executeLine(line);
            } finally {
                inputReader.resumeRawMode();
            }
        }
    }

    private void executeLine(String line) throws Exception {
        List<String> tokens = tokenizer.tokenize(line);
        ParsedCommand command = ParsedCommand.from(tokens);
        if (command == null) {
            return;
        }

        if (handleBuiltin(command)) {
            if (command.name().equals("exit")) {
                throw new ExitSignal();
            }
            return;
        }

        runExternal(command);
    }

    private static class ExitSignal extends RuntimeException {}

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
            case "jobs" -> {
                builtins.jobs();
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

        RedirectHelper.applyToProcess(processBuilder, currentDir, command.redirection());

        processBuilder.start().waitFor();
    }
}