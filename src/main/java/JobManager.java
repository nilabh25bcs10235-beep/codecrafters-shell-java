import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class JobManager {
    private final Map<Integer, Job> jobs = new TreeMap<>();

    public int addJob(Process process, String command) {
        int number = nextJobNumber();
        jobs.put(number, new Job(number, process, command));
        return number;
    }

    public void printJobStarted(int jobNumber, long pid) {
        System.out.println("[" + jobNumber + "] " + pid);
    }

    public void reapCompletedJobs(boolean printDone) {
        List<Job> completed = new ArrayList<>();

        for (Job job : jobs.values()) {
            if (!job.process().isAlive()) {
                try {
                    job.process().waitFor();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                completed.add(job);
            }
        }

        if (!completed.isEmpty()) {
            int latestJobNumber = jobs.keySet().stream().max(Integer::compareTo).orElse(0);
            for (Job job : completed) {
                if (printDone) {
                    char marker = job.number() == latestJobNumber ? '+' : '-';
                    printJobLine(job, "Done", false, marker);
                }
                jobs.remove(job.number());
            }
        }
    }

    public void printRunningJobs() {
        if (jobs.isEmpty()) {
            return;
        }

        List<Job> running = new ArrayList<>(jobs.values());
        running.sort(Comparator.comparingInt(Job::number));
        int latestJobNumber = running.get(running.size() - 1).number();

        for (Job job : running) {
            char marker = job.number() == latestJobNumber ? '+' : '-';
            printJobLine(job, "Running", true, marker);
        }
    }

    private int nextJobNumber() {
        if (jobs.isEmpty()) {
            return 1;
        }
        return jobs.keySet().stream().max(Integer::compareTo).orElse(0) + 1;
    }

    private void printJobLine(Job job, String status, boolean includeAmpersand, char marker) {
        String command = job.command();
        if (includeAmpersand && !command.trim().endsWith("&")) {
            command = command + " &";
        }
        System.out.printf("[%d]%c  %-24s%s%n", job.number(), marker, status, command);
    }
}