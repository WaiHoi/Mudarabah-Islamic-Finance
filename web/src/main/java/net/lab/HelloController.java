package net.lab;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@RestController
public class HelloController {

    // Console capture fields
    private final Queue<LogEntry> logBuffer = new ConcurrentLinkedQueue<>();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final int MAX_BUFFER_SIZE = 10000;

    private PrintStream originalOut;
    private PrintStream originalErr;
    private boolean capturing = false;
    private long captureStartTime;

    @EventListener(ApplicationStartedEvent.class)
    public void startCapture() {
        captureStartTime = System.currentTimeMillis();

        // Store original streams
        originalOut = System.out;
        originalErr = System.err;

        // Create custom PrintStreams that capture output
        System.setOut(new PrintStream(new TeeOutputStream(originalOut, "STDOUT")));
        System.setErr(new PrintStream(new TeeOutputStream(originalErr, "STDERR")));

        capturing = true;

        // Add a startup log entry
        addLogEntry("=== Console log capture started ===", "SYSTEM");

        System.out.println("✅ Console log capture initialized - logs available at POST /logs");
    }

    // Cleanup method (called manually if needed)
    public void stopCapture() {
        if (capturing) {
            // Restore original streams
            System.setOut(originalOut);
            System.setErr(originalErr);
            capturing = false;

            originalOut.println("Console log capture stopped");
        }
    }

    @GetMapping("/hello")
    public String hello() {
        return "HELLO WORLD!";
    }

    @GetMapping("/logs")
    public ResponseEntity<Map<String, Object>> getLogs() {
        try {
            Map<String, Object> response = new HashMap<>();

            // Return ALL logs without any limit
            List<String> logs = getAllLogsFromBuffer();

            response.put("success", true);
            response.put("totalAvailable", logBuffer.size());
            response.put("returned", logs.size());
            response.put("logs", logs);
            response.put("timestamp", System.currentTimeMillis());
            response.put("captureStarted", captureStartTime);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", e.getMessage());
            errorResponse.put("logs", Collections.emptyList());

            return ResponseEntity.ok(errorResponse);
        }
    }

    @PostMapping("/logs/clear")
    public ResponseEntity<Map<String, Object>> clearLogs() {
        int clearedCount = clearLogBuffer();

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("clearedLogCount", clearedCount);
        response.put("message", "Console logs cleared");
        response.put("timestamp", System.currentTimeMillis());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/logs/status")
    public ResponseEntity<Map<String, Object>> getLogStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("capturing", capturing);
        status.put("totalLogs", logBuffer.size());
        status.put("captureStarted", captureStartTime);
        status.put("maxBufferSize", MAX_BUFFER_SIZE);
        status.put("timestamp", System.currentTimeMillis());

        return ResponseEntity.ok(status);
    }

    // Helper methods
    private List<String> getAllLogsFromBuffer() {
        lock.readLock().lock();
        try {
            return logBuffer.stream()
                    .map(entry -> String.format("[%s] %s", entry.type, entry.message))
                    .collect(ArrayList::new, (list, item) -> list.add(item), ArrayList::addAll);
        } finally {
            lock.readLock().unlock();
        }
    }

    private List<String> getLogsFromBuffer(int maxLines, String logType) {
        lock.readLock().lock();
        try {
            return logBuffer.stream()
                    .filter(entry -> "ALL".equals(logType) || logType.equals(entry.type))
                    .map(entry -> String.format("[%s] %s", entry.type, entry.message))
                    .skip(Math.max(0, logBuffer.size() - maxLines))
                    .collect(ArrayList::new, (list, item) -> list.add(item), ArrayList::addAll);
        } finally {
            lock.readLock().unlock();
        }
    }

    private int clearLogBuffer() {
        lock.writeLock().lock();
        try {
            int size = logBuffer.size();
            logBuffer.clear();
            addLogEntry("=== Logs cleared ===", "SYSTEM");
            return size;
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void addLogEntry(String message, String type) {
        lock.writeLock().lock();
        try {
            logBuffer.offer(new LogEntry(message, type, System.currentTimeMillis()));

            // Keep buffer size under control
            while (logBuffer.size() > MAX_BUFFER_SIZE) {
                logBuffer.poll();
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    // Inner classes
    private class TeeOutputStream extends OutputStream {
        private final OutputStream original;
        private final String type;
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        public TeeOutputStream(OutputStream original, String type) {
            this.original = original;
            this.type = type;
        }

        @Override
        public void write(int b) throws IOException {
            original.write(b);
            buffer.write(b);

            // If we hit a newline, capture the line
            if (b == '\n' || b == '\r') {
                String line = buffer.toString().trim();
                if (!line.isEmpty()) {
                    addLogEntry(line, type);
                }
                buffer.reset();
            }
        }

        @Override
        public void flush() throws IOException {
            original.flush();
        }

        @Override
        public void close() throws IOException {
            original.close();
        }
    }

    private static class LogEntry {
        final String message;
        final String type;
        final long timestamp;

        LogEntry(String message, String type, long timestamp) {
            this.message = message;
            this.type = type;
            this.timestamp = timestamp;
        }
    }

}