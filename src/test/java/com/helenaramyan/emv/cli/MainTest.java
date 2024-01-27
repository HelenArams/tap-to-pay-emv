package com.helenaramyan.emv.cli;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class MainTest {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int run(String... args) {
        return Main.run(args, new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    @Test
    void dumpExample() {
        assertThat(run("dump", "examples/online-arqc.json")).isZero();
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("[6] GENERATE AC (ARQC)");
    }

    @Test
    void tlv() {
        assertThat(run("tlv", "9F36", "02", "001C")).isZero();
        assertThat(out.toString(StandardCharsets.UTF_8)).isEqualTo("9F36 Application Transaction Counter (ATC) [2] 001C\n");
    }

    @Test
    void usage() {
        assertThat(run()).isEqualTo(2);
        assertThat(err.toString(StandardCharsets.UTF_8)).contains("usage");
    }

    @Test
    void missingFileIsAnError() {
        assertThat(run("dump", "nope.json")).isEqualTo(1);
        assertThat(err.toString(StandardCharsets.UTF_8)).startsWith("error:");
    }

    @Test
    void arqcOk() {
        assertThat(run("arqc", "examples/online-arqc.json", "--imk", "0123456789ABCDEFFEDCBA9876543210")).isZero();
        assertThat(out.toString(StandardCharsets.UTF_8))
                .contains("ARQC OK")
                .contains("ARPC (ARC 3030) 671D4F0BDE3261EC");
    }

    @Test
    void arqcAes() {
        assertThat(run("arqc", "examples/online-arqc-aes.json", "--aes-mk", "00112233445566778899AABBCCDDEEFF")).isZero();
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("ARQC OK").doesNotContain("ARPC");
    }

    @Test
    void arqcWrongKey() {
        assertThat(run("arqc", "examples/online-arqc.json", "--imk", "00112233445566778899AABBCCDDEEFF")).isEqualTo(3);
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("ARQC MISMATCH");
    }

    @Test
    void arqcNeedsImk() {
        assertThat(run("arqc", "examples/online-arqc.json")).isEqualTo(1);
        assertThat(err.toString(StandardCharsets.UTF_8)).contains("--imk is required");
    }
}
