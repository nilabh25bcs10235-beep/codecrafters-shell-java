import java.util.ArrayList;
import java.util.List;

public record ParsedCommand(String name, List<String> args, Redirection redirection) {
    public static ParsedCommand from(List<String> tokens) {
        if (tokens.isEmpty()) {
            return null;
        }

        Redirection redirection = new Redirection();
        List<String> args = new ArrayList<>();

        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);

            switch (token) {
                case ">", "1>" -> {
                    redirection.stdoutFile = tokens.get(++i);
                    redirection.appendStdout = false;
                }
                case "2>" -> {
                    redirection.stderrFile = tokens.get(++i);
                    redirection.appendStderr = false;
                }
                case ">>", "1>>" -> {
                    redirection.stdoutFile = tokens.get(++i);
                    redirection.appendStdout = true;
                }
                case "2>>" -> {
                    redirection.stderrFile = tokens.get(++i);
                    redirection.appendStderr = true;
                }
                default -> args.add(token);
            }
        }

        if (args.isEmpty()) {
            return null;
        }

        return new ParsedCommand(args.get(0), args.subList(1, args.size()), redirection);
    }
}