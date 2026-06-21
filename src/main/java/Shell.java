import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class Shell {
    private Path currentDir = Paths.get("").toAbsolutePath().normalize();
    private final JobManager jobManager = new JobManager();
    private final InputReader inputReader =
            new InputReader(() -> currentDir, () -> jobManager.reapCompletedJobs(true));
    private final Tokenizer tokenizer = new Tokenizer();
    private final PathResolver pathResolver = new PathResolver();
    private final BuiltinCommands builtins = new BuiltinCommands(pathResolver, jobManager);
    private final PipelineExecutor pipelineExecutor =
            new PipelineExecutor(pathResolver, builtins, jobManager);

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
        List<String> stageLines = PipelineSplitter.split(line);
        boolean background = false;
        List<ParsedCommand> commands = new ArrayList<>();

        for (int i = 0; i < stageLines.size(); i++) {
            String stageLine = stageLines.get(i).trim();
            if (stageLine.isEmpty()) {
                continue;
            }

            List<String> tokens = new ArrayList<>(tokenizer.tokenize(stageLine));
            if (i == stageLines.size() - 1 && !tokens.isEmpty() && tokens.get(tokens.size() - 1).equals("&")) {
                background = true;
                tokens.remove(tokens.size() - 1);
            }

            ParsedCommand command = ParsedCommand.from(tokens);
            if (command != null) {
                commands.add(command);
            }
        }

        if (commands.isEmpty()) {
            return;
        }

        if (commands.size() == 1) {
            executeSingleCommand(commands.get(0), background, line);
            return;
        }

        pipelineExecutor.execute(commands, background, line, currentDir);
    }

    private void executeSingleCommand(ParsedCommand command, boolean background, String originalLine)
            throws Exception {
        if (handleBuiltin(command)) {
            if (command.name().equals("exit")) {
                throw new ExitSignal();
            }
            return;
        }

        runExternal(command, background, originalLine);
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

    private void runExternal(ParsedCommand command, boolean background, String originalLine)
            throws IOException, InterruptedException {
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

        Process process = processBuilder.start();
        if (background) {
            int jobNumber = jobManager.addJob(process, originalLine);
            jobManager.printJobStarted(jobNumber, process.pid());
            return;
        }

        process.waitFor();
    }
}