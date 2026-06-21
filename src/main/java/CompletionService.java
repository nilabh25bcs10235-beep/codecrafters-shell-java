import java.util.ArrayList;
import java.util.List;

public class CompletionService {
    private static final List<String> COMPLETABLE_BUILTINS = List.of("echo", "exit");

    public String completeFirstWord(String prefix) {
        List<String> matches = new ArrayList<>();
        for (String builtin : COMPLETABLE_BUILTINS) {
            if (builtin.startsWith(prefix)) {
                matches.add(builtin);
            }
        }

        if (matches.size() == 1) {
            return matches.get(0) + " ";
        }

        return null;
    }
}