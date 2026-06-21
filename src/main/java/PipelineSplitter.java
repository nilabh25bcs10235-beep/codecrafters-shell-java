import java.util.ArrayList;
import java.util.List;

public final class PipelineSplitter {
    private enum State {
        NORMAL,
        IN_SINGLE,
        IN_DOUBLE
    }

    private PipelineSplitter() {}

    public static List<String> split(String input) {
        List<String> stages = new ArrayList<>();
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
                    if (c == '|') {
                        stages.add(current.toString());
                        current.setLength(0);
                    } else if (c == '\'') {
                        current.append(c);
                        state = State.IN_SINGLE;
                    } else if (c == '"') {
                        current.append(c);
                        state = State.IN_DOUBLE;
                    } else if (c == '\\') {
                        current.append(c);
                        escaped = true;
                    } else {
                        current.append(c);
                    }
                }
                case IN_SINGLE -> {
                    current.append(c);
                    if (c == '\'') {
                        state = State.NORMAL;
                    }
                }
                case IN_DOUBLE -> {
                    current.append(c);
                    if (c == '"') {
                        state = State.NORMAL;
                    } else if (c == '\\') {
                        escaped = true;
                    }
                }
            }
        }

        if (escaped) {
            current.append('\\');
        }

        stages.add(current.toString());
        return stages;
    }
}