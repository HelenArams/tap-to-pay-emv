package com.helenaramyan.emv.cli;

import com.helenaramyan.emv.tlv.TlvParser;
import com.helenaramyan.emv.tlv.TlvPrinter;
import com.helenaramyan.emv.transcript.TranscriptDumper;
import com.helenaramyan.emv.transcript.TranscriptLoader;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Arrays;

public final class Main {

    private static final String USAGE = """
            usage:
              emv dump <transcript.json|.txt>    decode every step of a card/terminal transcript
              emv tlv <hex>                      pretty print BER-TLV
            """;

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length < 2) {
            err.print(USAGE);
            return 2;
        }
        try {
            switch (args[0]) {
                case "dump" -> out.print(TranscriptDumper.dump(TranscriptLoader.load(Path.of(args[1]))));
                case "tlv" -> out.print(TlvPrinter.print(TlvParser.parse(String.join("", Arrays.copyOfRange(args, 1, args.length)))));
                default -> {
                    err.print(USAGE);
                    return 2;
                }
            }
            return 0;
        } catch (RuntimeException e) {
            err.println("error: " + e.getMessage());
            return 1;
        }
    }
}
