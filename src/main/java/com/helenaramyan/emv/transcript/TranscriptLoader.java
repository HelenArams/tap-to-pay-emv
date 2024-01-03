package com.helenaramyan.emv.transcript;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.helenaramyan.emv.apdu.CommandApdu;
import com.helenaramyan.emv.apdu.ResponseApdu;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads a transcript from either
 * <ul>
 *   <li>JSON: {@code {"description": "...", "steps": [{"label": "...", "command": "hex", "response": "hex"}]}}</li>
 *   <li>text: {@code > command hex} / {@code < response hex} lines, {@code ## label} before a pair,
 *       {@code #} for comments. This is roughly what you get when you copy a reader log.</li>
 * </ul>
 */
public final class TranscriptLoader {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TranscriptLoader() {
    }

    public static Transcript load(Path file) {
        try {
            String content = Files.readString(file);
            return file.getFileName().toString().endsWith(".json") ? fromJson(content) : fromText(content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static Transcript fromJson(String json) {
        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (IOException e) {
            throw new IllegalArgumentException("bad transcript json: " + e.getMessage(), e);
        }
        List<Step> steps = new ArrayList<>();
        JsonNode arr = root.path("steps");
        if (!arr.isArray()) {
            throw new IllegalArgumentException("transcript json has no \"steps\" array");
        }
        int i = 0;
        for (JsonNode s : arr) {
            i++;
            String label = s.path("label").asText("step " + i);
            String c = s.path("command").asText(null);
            String r = s.path("response").asText(null);
            if (c == null || r == null) {
                throw new IllegalArgumentException("step " + i + " needs both command and response");
            }
            steps.add(new Step(label, CommandApdu.parse(c), ResponseApdu.parse(r)));
        }
        return new Transcript(root.path("description").asText(""), steps);
    }

    public static Transcript fromText(String text) {
        List<Step> steps = new ArrayList<>();
        StringBuilder description = new StringBuilder();
        String label = null;
        CommandApdu pending = null;
        int lineNo = 0;
        for (String raw : text.split("\\R")) {
            lineNo++;
            String line = raw.strip();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("##")) {
                label = line.substring(2).strip();
            } else if (line.startsWith("#")) {
                // leading comments before the first step become the description
                if (steps.isEmpty() && pending == null && label == null) {
                    if (description.length() > 0) {
                        description.append(' ');
                    }
                    description.append(line.substring(1).strip());
                }
            } else if (line.startsWith(">")) {
                if (pending != null) {
                    throw new IllegalArgumentException("line " + lineNo + ": command without a response before it");
                }
                pending = CommandApdu.parse(line.substring(1));
            } else if (line.startsWith("<")) {
                if (pending == null) {
                    throw new IllegalArgumentException("line " + lineNo + ": response without a command");
                }
                String l = label != null ? label : pending.name();
                steps.add(new Step(l, pending, ResponseApdu.parse(line.substring(1))));
                pending = null;
                label = null;
            } else {
                throw new IllegalArgumentException("line " + lineNo + ": expected '>', '<' or '#'");
            }
        }
        if (pending != null) {
            throw new IllegalArgumentException("last command has no response");
        }
        return new Transcript(description.toString(), steps);
    }
}
