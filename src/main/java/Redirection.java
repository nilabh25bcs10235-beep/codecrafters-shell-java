public class Redirection {
    public String stdoutFile;
    public String stderrFile;
    public boolean appendStdout;
    public boolean appendStderr;

    public boolean hasStdoutRedirect() {
        return stdoutFile != null;
    }

    public boolean hasStderrRedirect() {
        return stderrFile != null;
    }
}