package com.realestate.Controllers;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;

@RestController
@RequestMapping("/api/logs")
@PreAuthorize("hasRole('ADMIN')")
public class LogController {

    private static final String LOG_DIR = "/logs";

    @GetMapping
    public ResponseEntity<List<String>> listLogs() {
        File dir = new File(LOG_DIR);
        if (!dir.exists() || !dir.isDirectory()) {
            return ResponseEntity.ok(List.of());
        }

        File[] files = dir.listFiles((d, name) -> name.endsWith(".log") || name.endsWith(".gz"));
        if (files == null || files.length == 0) {
            return ResponseEntity.ok(List.of());
        }

        List<String> names = Arrays.stream(files)
                .map(File::getName)
                .sorted(Comparator.reverseOrder())
                .collect(Collectors.toList());

        return ResponseEntity.ok(names);
    }

    @GetMapping("/view")
    public ResponseEntity<String> viewLog(@RequestParam("f") String filename) throws IOException {
        if (!filename.matches("[a-zA-Z0-9._-]+\\.(log|gz)")) {
            return ResponseEntity.badRequest().body("Invalid filename");
        }

        Path logFile = Paths.get(LOG_DIR).resolve(filename).normalize();
        if (!logFile.startsWith(LOG_DIR) || !Files.isRegularFile(logFile)) {
            return ResponseEntity.notFound().build();
        }

        String content;
        if (filename.endsWith(".gz")) {
            try (GZIPInputStream gz = new GZIPInputStream(Files.newInputStream(logFile));
                 BufferedReader reader = new BufferedReader(new InputStreamReader(gz))) {
                content = reader.lines().collect(Collectors.joining("\n"));
            }
        } else {
            content = Files.readString(logFile);
        }

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_PLAIN)
                .body(content);
    }
}
