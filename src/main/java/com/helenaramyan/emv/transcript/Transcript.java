package com.helenaramyan.emv.transcript;

import java.util.List;

public record Transcript(String description, List<Step> steps) {

    public Transcript {
        steps = List.copyOf(steps);
    }
}
