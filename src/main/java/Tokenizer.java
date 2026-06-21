import java.util.ArrayList;
import java.util.List;

public class Tokenizer {
    private enum State {
        NORMAL,
        IN_SINGLE,
        IN_DOUBLE
    }

    public List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        State state = State.NORMAL;
        boolean escaped = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (escaped) {
                current.append(c);
                escaped = false;
                continue;
            }

            switch (state) {
                case NORMAL -> {
                    if (Character.isWhitespace(c)) {
                        addToken(tokens, current);
                    } else if (c == '>') {
                        addToken(tokens, current);
                        if (i + 1 < input.length() && input.charAt(i + 1) == '>') {
                            i++;
                            addRedirectionToken(tokens, ">>");
                        } else {
                            addRedirectionToken(tokens, ">");
                        }
                    } else if (c == '\'') {
                        state = State.IN_SINGLE;
                    } else if (c == '"') {
                        state = State.IN_DOUBLE;
                    } else if (c == '\\') {
                        escaped = true;
                    } else {
                        current.append(c);
                    }
                }
                case IN_SINGLE -> {
                    if (c == '\'') {
                        state = State.NORMAL;
                    } else {
                        current.append(c);
                    }
                }
                case IN_DOUBLE -> {
                    if (c == '"') {
                        state = State.NORMAL;
                    } else if (c == '\\') {
                        escaped = true;
                    } else {
                        current.append(c);
                    }
                }
            }
        }

        if (escaped) {
            current.append('\\');
        }

        addToken(tokens, current);
        return tokens;
    }

    private void addToken(List<String> tokens, StringBuilder current) {
        if (!current.isEmpty()) {
            tokens.add(current.toString());
            current.setLength(0);
        }
    }

    private void addRedirectionToken(List<String> tokens, String operator) {
        if (!tokens.isEmpty()) {
            String last = tokens.get(tokens.size() - 1);
            if (last.equals("1")) {
                tokens.set(tokens.size() - 1, "1" + operator);
                return;
            }
            if (last.equals("2")) {
                tokens.set(tokens.size() - 1, "2" + operator);
                return;
            }
        }
        tokens.add(operator);
    }
}