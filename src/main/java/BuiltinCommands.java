import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class BuiltinCommands {
    public static final Set<String> NAMES = Set.of("echo", "exit", "type", "pwd", "cd", "jobs");

    private final PathResolver pathResolver;
    private final JobManager jobManager;

    public BuiltinCommands(PathResolver pathResolver, JobManager jobManager) {
        this.pathResolver = pathResolver;
        this.jobManager = jobManager;
    }

    public void echo(List<String> args, Redirection redirection, Path currentDir) throws IOException {
        echo(args, redirection, currentDir, null);
    }

    public void echo(List<String> args, Redirection redirection, Path currentDir, OutputStream pipelineOut)
            throws IOException {
        String output = args.stream().collect(Collectors.joining(" "));

        if (redirection.hasStdoutRedirect()) {
            Path file = RedirectHelper.resolvePath(currentDir, redirection.stdoutFile);
            if (redirection.appendStdout) {
                Files.writeString(
                        file,
                        output + System.lineSeparator(),
                        StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND);
            } else {
                Files.writeString(file, output + System.lineSeparator());
            }
        } else if (pipelineOut != null) {
            pipelineOut.write((output + System.lineSeparator()).getBytes(StandardCharsets.UTF_8));
            pipelineOut.flush();
        } else {
            System.out.println(output);
        }

        RedirectHelper.applyBuiltinStderr(redirection, currentDir);
    }

    public void type(String command) {
        type(command, System.out);
    }

    public void type(String command, PrintStream out) {
        if (NAMES.contains(command)) {
            out.println(command + " is a shell builtin");
            return;
        }

        String executable = pathResolver.findExecutable(command);
        if (executable != null) {
            out.println(command + " is " + executable);
        } else {
            out.println(command + ": not found");
        }
    }

    public void pwd(Path currentDir) {
        System.out.println(currentDir);
    }

    public void jobs() {
        jobManager.reapCompletedJobs(true);
        jobManager.printRunningJobs();
    }

    public Path cd(Path currentDir, List<String> args) {
        if (args.isEmpty()) {
            return pathResolver.homeDirectory();
        }

        String targetArg = args.get(0);
        Path target = pathResolver.resolveCdTarget(currentDir, targetArg);

        if (!Files.isDirectory(target)) {
            System.out.println("cd: " + targetArg + ": No such file or directory");
            return currentDir;
        }

        return target.toAbsolutePath().normalize();
    }
}