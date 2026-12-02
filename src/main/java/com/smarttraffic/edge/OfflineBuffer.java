package com.smarttraffic.edge;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;

/**
 * Store-and-forward: when the server is unreachable, an edge node keeps working and
 * appends each result to a local file (edge_buffer/EN-xx.jsonl). When the link comes back,
 * the buffered results are re-sent in order. (File Handling - Module III)
 */
public class OfflineBuffer {
    private final Path file;

    public OfflineBuffer(String nodeId) {
        this.file = Paths.get("edge_buffer", nodeId + ".jsonl");
    }

    public synchronized void append(String json) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, json + System.lineSeparator(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    public synchronized boolean hasData() { return Files.exists(file); }

    /** Read everything buffered and remove the file. */
    public synchronized List<String> drain() throws IOException {
        if (!Files.exists(file)) return List.of();
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        Files.delete(file);
        return lines;
    }
}
