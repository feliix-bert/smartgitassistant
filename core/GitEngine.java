package com.mycompany.smartgitassistant.core;

import java.io.*;
import java.util.*;
import java.util.logging.*;

/**
 * Core Git Engine - Executes real git commands and parses output
 */
public class GitEngine {

    private static final Logger logger = Logger.getLogger(GitEngine.class.getName());
    private String repoPath;

    public GitEngine(String repoPath) {
        this.repoPath = repoPath;
    }

    public void setRepoPath(String path) {
        this.repoPath = path;
    }

    public String getRepoPath() {
        return repoPath;
    }

    /**
     * Execute a git command and return output
     */
    public CommandResult execute(String... gitArgs) {
        List<String> cmd = new ArrayList<>();
        cmd.add("git");
        cmd.addAll(Arrays.asList(gitArgs));
        return runCommand(cmd.toArray(new String[0]));
    }

    private CommandResult runCommand(String... command) {
        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            if (repoPath != null && !repoPath.isEmpty()) {
                pb.directory(new File(repoPath));
            }
            pb.redirectErrorStream(false);
            Process process = pb.start();

            StringBuilder stdout = new StringBuilder();
            StringBuilder stderr = new StringBuilder();

            Thread outThread = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        stdout.append(line).append("\n");
                    }
                } catch (IOException e) {
                    logger.log(Level.WARNING, "Error reading stdout", e);
                }
            });

            Thread errThread = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getErrorStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        stderr.append(line).append("\n");
                    }
                } catch (IOException e) {
                    logger.log(Level.WARNING, "Error reading stderr", e);
                }
            });

            outThread.start();
            errThread.start();
            int exitCode = process.waitFor();
            outThread.join();
            errThread.join();

            return new CommandResult(exitCode, stdout.toString().trim(), stderr.toString().trim());
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            return new CommandResult(-1, "", e.getMessage());
        }
    }

    // ─── Repository Info ────────────────────────────────────────────────────

    public boolean isValidRepo() {
        CommandResult result = execute("rev-parse", "--is-inside-work-tree");
        return result.exitCode == 0;
    }

    public String getCurrentBranch() {
        CommandResult result = execute("branch", "--show-current");
        return result.exitCode == 0 ? result.stdout : "unknown";
    }

    public List<String> getAllBranches() {
        CommandResult result = execute("branch", "-a", "--format=%(refname:short)");
        List<String> branches = new ArrayList<>();
        if (result.exitCode == 0 && !result.stdout.isEmpty()) {
            for (String line : result.stdout.split("\n")) {
                if (!line.trim().isEmpty()) branches.add(line.trim());
            }
        }
        return branches;
    }

    public List<CommitInfo> getLog(int count) {
        CommandResult result = execute("log", "--oneline", "--graph",
                "--format=%H|%an|%s|%ar|%d", "-n", String.valueOf(count));
        List<CommitInfo> commits = new ArrayList<>();
        if (result.exitCode == 0 && !result.stdout.isEmpty()) {
            for (String line : result.stdout.split("\n")) {
                String[] parts = line.split("\\|", 5);
                if (parts.length >= 4) {
                    CommitInfo ci = new CommitInfo();
                    ci.hash = parts[0].replaceAll("[^a-fA-F0-9]", "").substring(0, Math.min(7,
                            parts[0].replaceAll("[^a-fA-F0-9]", "").length()));
                    ci.author = parts[1];
                    ci.message = parts[2];
                    ci.time = parts[3];
                    ci.refs = parts.length > 4 ? parts[4] : "";
                    commits.add(ci);
                }
            }
        }
        return commits;
    }

    public List<FileStatus> getStatus() {
        CommandResult result = execute("status", "--porcelain");
        List<FileStatus> files = new ArrayList<>();
        if (result.exitCode == 0 && !result.stdout.isEmpty()) {
            for (String line : result.stdout.split("\n")) {
                if (line.length() >= 3) {
                    FileStatus fs = new FileStatus();
                    fs.staged = line.charAt(0) != ' ' && line.charAt(0) != '?';
                    fs.statusCode = line.substring(0, 2).trim();
                    fs.filePath = line.substring(3).trim();
                    fs.hasConflict = line.startsWith("UU") || line.startsWith("AA")
                            || line.startsWith("DD");
                    files.add(fs);
                }
            }
        }
        return files;
    }

    public List<String> getConflictedFiles() {
        CommandResult result = execute("diff", "--name-only", "--diff-filter=U");
        List<String> files = new ArrayList<>();
        if (result.exitCode == 0 && !result.stdout.isEmpty()) {
            for (String line : result.stdout.split("\n")) {
                if (!line.trim().isEmpty()) files.add(line.trim());
            }
        }
        return files;
    }

    public String getConflictContent(String filePath) {
        try {
            File f = new File(repoPath, filePath);
            StringBuilder sb = new StringBuilder();
            BufferedReader br = new BufferedReader(new FileReader(f));
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
            br.close();
            return sb.toString();
        } catch (IOException e) {
            return "Error reading file: " + e.getMessage();
        }
    }

    // ─── Common Operations ───────────────────────────────────────────────────

    public CommandResult stageFile(String filePath) {
        return execute("add", filePath);
    }

    public CommandResult stageAll() {
        return execute("add", ".");
    }

    public CommandResult unstageFile(String filePath) {
        return execute("restore", "--staged", filePath);
    }

    public CommandResult commit(String message) {
        return execute("commit", "-m", message);
    }

    public CommandResult createBranch(String branchName) {
        return execute("checkout", "-b", branchName);
    }

    public CommandResult switchBranch(String branchName) {
        return execute("checkout", branchName);
    }

    public CommandResult mergeBranch(String branchName) {
        return execute("merge", branchName);
    }

    public CommandResult pull() {
        return execute("pull");
    }

    public CommandResult push() {
        return execute("push");
    }

    public CommandResult init(String directory) {
        CommandResult result = runCommand("git", "init", directory);
        if (result.exitCode == 0) repoPath = directory;
        return result;
    }

    public CommandResult cloneRepo(String url, String directory) {
        return runCommand("git", "clone", url, directory);
    }

    public CommandResult stash() {
        return execute("stash");
    }

    public CommandResult stashPop() {
        return execute("stash", "pop");
    }

    public CommandResult abortMerge() {
        return execute("merge", "--abort");
    }

    public CommandResult resolveConflict(String filePath, String resolution) {
        // Write resolved content to file then stage it
        try {
            File f = new File(repoPath, filePath);
            try (FileWriter fw = new FileWriter(f)) {
                fw.write(resolution);
            }
            return stageFile(filePath);
        } catch (IOException e) {
            return new CommandResult(-1, "", "Error writing resolved file: " + e.getMessage());
        }
    }

    // ─── Data Classes ────────────────────────────────────────────────────────

    public static class CommandResult {
        public final int exitCode;
        public final String stdout;
        public final String stderr;
        public final boolean success;

        public CommandResult(int exitCode, String stdout, String stderr) {
            this.exitCode = exitCode;
            this.stdout = stdout;
            this.stderr = stderr;
            this.success = exitCode == 0;
        }

        public String getMessage() {
            return success ? stdout : stderr;
        }
    }

    public static class CommitInfo {
        public String hash;
        public String author;
        public String message;
        public String time;
        public String refs;
    }

    public static class FileStatus {
        public String filePath;
        public String statusCode;
        public boolean staged;
        public boolean hasConflict;

        public String getStatusLabel() {
            return switch (statusCode) {
                case "M" -> "Modified";
                case "A" -> "Added";
                case "D" -> "Deleted";
                case "R" -> "Renamed";
                case "??" -> "Untracked";
                case "UU" -> "Conflict";
                default -> statusCode;
            };
        }
    }
}
