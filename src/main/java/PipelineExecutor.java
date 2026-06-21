import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class PipelineExecutor {
    private final PathResolver pathResolver;
    private final BuiltinCommands builtins;
    private final JobManager jobManager;

    public PipelineExecutor(PathResolver pathResolver, BuiltinCommands builtins, JobManager jobManager) {
        this.pathResolver = pathResolver;
        this.builtins = builtins;
        this.jobManager = jobManager;
    }

    public void execute(
            List<ParsedCommand> stages,
            boolean background,
            String originalLine,
            Path currentDir) throws Exception {
        if (stages.stream().allMatch(stage -> !BuiltinCommands.NAMES.contains(stage.name()))) {
            executeExternalPipeline(stages, background, originalLine, currentDir);
            return;
        }

        if (stages.size() == 2) {
            executeTwoStageMixed(stages.get(0), stages.get(1), currentDir);
            return;
        }

        throw new IOException("Unsupported pipeline");
    }

    private void executeExternalPipeline(
            List<ParsedCommand> stages,
            boolean background,
            String originalLine,
            Path currentDir) throws Exception {
        List<ProcessBuilder> builders = new ArrayList<>();

        for (int i = 0; i < stages.size(); i++) {
            ProcessBuilder builder = createExternalBuilder(stages.get(i), currentDir);
            if (builder == null) {
                return;
            }

            if (i > 0) {
                builder.redirectInput(ProcessBuilder.Redirect.PIPE);
            }
            if (i < stages.size() - 1) {
                builder.redirectOutput(ProcessBuilder.Redirect.PIPE);
            }

            builders.add(builder);
        }

        List<Process> processes = ProcessBuilder.startPipeline(builders);
        Process lastProcess = processes.get(processes.size() - 1);
        if (background) {
            int jobNumber = jobManager.addJob(lastProcess, originalLine);
            jobManager.printJobStarted(jobNumber, lastProcess.pid());
            return;
        }

        lastProcess.waitFor();
    }

    private void executeTwoStageMixed(
            ParsedCommand first,
            ParsedCommand second,
            Path currentDir) throws Exception {
        boolean firstBuiltin = BuiltinCommands.NAMES.contains(first.name());
        boolean secondBuiltin = BuiltinCommands.NAMES.contains(second.name());

        if (firstBuiltin && first.name().equals("echo") && !secondBuiltin) {
            Process process = startExternal(second, currentDir, true, false);
            builtins.echo(first.args(), first.redirection(), currentDir, process.getOutputStream());
            process.getOutputStream().close();
            process.waitFor();
            return;
        }

        if (!firstBuiltin && secondBuiltin && second.name().equals("type")) {
            Process process = startExternal(first, currentDir, false, true);
            process.getInputStream().transferTo(OutputStream.nullOutputStream());
            process.waitFor();
            if (!second.args().isEmpty()) {
                builtins.type(second.args().get(0));
            }
            return;
        }

        throw new IOException("Unsupported pipeline");
    }

    private ProcessBuilder createExternalBuilder(ParsedCommand stage, Path currentDir) {
        String executable = pathResolver.findExecutable(stage.name());
        if (executable == null) {
            System.out.println(stage.name() + ": command not found");
            return null;
        }

        List<String> command = new ArrayList<>();
        command.add(stage.name());
        command.addAll(stage.args());

        ProcessBuilder builder = new ProcessBuilder(command).directory(currentDir.toFile());
        RedirectHelper.applyToProcess(builder, currentDir, stage.redirection());
        return builder;
    }

    private Process startExternal(
            ParsedCommand stage,
            Path currentDir,
            boolean pipeInput,
            boolean pipeOutput) throws IOException {
        ProcessBuilder builder = createExternalBuilder(stage, currentDir);
        if (builder == null) {
            throw new IOException(stage.name() + ": command not found");
        }

        if (pipeInput) {
            builder.redirectInput(ProcessBuilder.Redirect.PIPE);
        }
        if (pipeOutput) {
            builder.redirectOutput(ProcessBuilder.Redirect.PIPE);
        }

        return builder.start();
    }
}