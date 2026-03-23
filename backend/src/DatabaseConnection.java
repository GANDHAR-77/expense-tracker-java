import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Lightweight wrapper that uses the MySQL CLI instead of the JDBC driver.
 * This meets the constraint of avoiding mysql-connector-j while still talking to MySQL.
 * Requires the `mysql` client to be installed and available on PATH.
 */
public class DatabaseConnection {
    private final String host;
    private final String database;
    private final String user;
    private final String password;

    public DatabaseConnection(String host, String database, String user, String password) {
        this.host = host;
        this.database = database;
        this.user = user;
        this.password = password;
    }

    /**
     * Executes a SELECT-like query and returns each row as a raw tab-separated line.
     */
    public List<String> query(String sql) throws IOException, InterruptedException {
        List<String> command = baseCommand();
        command.add(sql);
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    lines.add(line);
                }
            }
        }
        int exit = process.waitFor();
        if (exit != 0) {
            System.err.println("mysql command failed (exit " + exit + ") for query: " + sql);
        }
        return lines;
    }

    /**
     * Executes INSERT/UPDATE/DELETE.
     */
    public boolean execute(String sql) throws IOException, InterruptedException {
        List<String> command = baseCommand();
        command.add(sql);
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            while (reader.readLine() != null) {
                // drain output to avoid hanging on Windows
            }
        }
        int exit = process.waitFor();
        if (exit != 0) {
            System.err.println("mysql command failed (exit " + exit + ") for statement: " + sql);
        }
        return exit == 0;
    }

    /**
     * Small helper to escape user text to reduce injection risk.
     * Still not as safe as prepared statements; keep inputs simple.
     */
    public static String escape(String raw) {
        if (raw == null) return "";
        return raw.replace("\\", "\\\\").replace("'", "''");
    }

    private List<String> baseCommand() {
        List<String> args = new ArrayList<>(Arrays.asList(
                "mysql",
                "-h", host,
                "-u", user
        ));
        if (password != null && !password.isEmpty()) {
            args.add("-p" + password);
        }
        args.addAll(Arrays.asList(
                "--batch",
                "--raw",
                "--skip-column-names",
                "--silent",
                "-D", database,
                "-e"
        ));
        return args;
    }
}
