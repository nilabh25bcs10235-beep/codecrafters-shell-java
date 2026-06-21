import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class BuiltinCommands {
    public static final Set<String> NAMES = Set.of("echo", "exit", "type", "pwd", "cd", "jobs");

    private final PathResolver pathResolver;

    public BuiltinCommands(PathResolver pathResolver) {
        this.pathResolver = pathResolver;
    }

    public void echo(List<String> args, Redirection redirection, Path currentDir) throws IOException {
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
        } else {
            System.out.println(output);
        }

        RedirectHelper.applyBuiltinStderr(redirection, currentDir);
    }

    public void type(String command) {
        if (NAMES.contains(command)) {
            System.out.println(command + " is a shell builtin");
            return;
        }

        String executable = pathResolver.findExecutable(command);
        if (executable != null) {
            System.out.println(command + " is " + executable);
        } else {
            System.out.println(command + ": not found");
        }
    }

    public void pwd(Path currentDir) {
        System.out.println(currentDir);
    }

    public void jobs() {
        // Background job listing is implemented in later stages.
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