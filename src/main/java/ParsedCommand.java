import java.util.List;

public record ParsedCommand(String name, List<String> args) {
    public static ParsedCommand from(List<String> tokens) {
        if (tokens.isEmpty()) {
            return null;
        }
        return new ParsedCommand(tokens.get(0), tokens.subList(1, tokens.size()));
    }
}