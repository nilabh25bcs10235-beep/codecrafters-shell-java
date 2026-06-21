import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;

public class InputReader implements AutoCloseable {
    private static final int BACKSPACE = 127;
    private static final int TAB = '\t';

    private final BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
    private final CompletionService completionService = new CompletionService();
    private final Supplier<Path> currentDirSupplier;
    private final Runnable beforePrompt;
    private boolean rawModeEnabled;
    private boolean lastTabHadMultipleMatches;
    private String lastTabPrefix;

    public InputReader(Supplier<Path> currentDirSupplier, Runnable beforePrompt) {
        this.currentDirSupplier = currentDirSupplier;
        this.beforePrompt = beforePrompt;
        enableRawMode();
        Runtime.getRuntime().addShutdownHook(new Thread(this::disableRawMode));
    }

    public String readLine() throws IOException {
        beforePrompt.run();
        StringBuilder buffer = new StringBuilder();
        renderLine(buffer);

        while (true) {
            int code = reader.read();
            if (code == -1) {
                return buffer.toString();
            }

            if (code == '\n' || code == '\r') {
                System.out.print("\r\n");
                System.out.flush();
                return buffer.toString();
            }

            if (code == TAB) {
                handleTab(buffer);
                continue;
            }

            if (code == BACKSPACE || code == '\b') {
                if (!buffer.isEmpty()) {
                    buffer.deleteCharAt(buffer.length() - 1);
                    resetTabState();
                    renderLine(buffer);
                }
                continue;
            }

            if (code >= 32) {
                buffer.append((char) code);
                resetTabState();
                System.out.print((char) code);
                System.out.flush();
            }
        }
    }

    private void handleTab(StringBuilder buffer) {
        String line = buffer.toString();
        int wordStart = getCurrentWordStart(line);
        String prefix = line.substring(wordStart);
        List<String> matches = wordStart > 0
                ? completionService.findFilenameMatches(currentDirSupplier.get(), prefix)
                : completionService.findMatches(prefix);

        if (matches.isEmpty()) {
            resetTabState();
            bell();
            return;
        }

        if (matches.size() == 1) {
            resetTabState();
            buffer.delete(wordStart, buffer.length());
            buffer.append(matches.get(0)).append(" ");
            renderLine(buffer);
            return;
        }

        String commonPrefix = completionService.longestCommonPrefix(matches);
        if (commonPrefix.length() > prefix.length()) {
            resetTabState();
            buffer.delete(wordStart, buffer.length());
            buffer.append(commonPrefix);
            renderLine(buffer);
            return;
        }

        if (lastTabHadMultipleMatches && prefix.equals(lastTabPrefix)) {
            resetTabState();
            System.out.print("\n\r" + String.join("  ", matches) + "\n\r");
            System.out.flush();
            renderLine(buffer);
            return;
        }

        bell();
        lastTabHadMultipleMatches = true;
        lastTabPrefix = prefix;
    }

    private void resetTabState() {
        lastTabHadMultipleMatches = false;
        lastTabPrefix = null;
    }

    private int getCurrentWordStart(String line) {
        if (line.isEmpty() || !line.contains(" ")) {
            return 0;
        }

        return line.lastIndexOf(' ') + 1;
    }

    private void renderLine(StringBuilder buffer) {
        System.out.print("\033[2K\r$ " + buffer);
        System.out.flush();
    }

    private void bell() {
        System.out.print('\007');
        System.out.flush();
    }

    public void pauseRawMode() {
        disableRawMode();
    }

    public void resumeRawMode() {
        enableRawMode();
    }

    private void enableRawMode() {
        if (rawModeEnabled) {
            return;
        }

        runStty("stty -echo raw </dev/tty");
        rawModeEnabled = true;
    }

    private void disableRawMode() {
        if (!rawModeEnabled) {
            return;
        }

        runStty("stty sane </dev/tty");
        rawModeEnabled = false;
    }

    private void runStty(String command) {
        try {
            new ProcessBuilder("/bin/sh", "-c", command).start().waitFor();
        } catch (Exception ignored) {
            // Local non-tty environments may not support stty.
        }
    }

    @Override
    public void close() {
        disableRawMode();
    }
}