package com.helenaramyan.emv.cli;

import com.helenaramyan.emv.tlv.TlvParser;
import com.helenaramyan.emv.tlv.TlvPrinter;
import com.helenaramyan.emv.transcript.ArqcCheck;
import com.helenaramyan.emv.transcript.KernelData;
import com.helenaramyan.emv.transcript.TranscriptDumper;
import com.helenaramyan.emv.transcript.TranscriptLoader;
import com.helenaramyan.emv.util.Hex;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Arrays;

public final class Main {

    private static final String USAGE = """
            usage:
              emv dump <transcript.json|.txt>    decode every step of a card/terminal transcript
              emv arqc <transcript> --imk <hex> [--iad] [--arc 3030]
                                                 verify the ARQC and compute the ARPC (method 1)
              emv arqc <transcript> --aes-mk <hex> [--iad]
                                                 same with an AES ICC master key (CMAC)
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
                case "arqc" -> {
                    return arqc(args, out);
                }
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

    private static int arqc(String[] args, PrintStream out) {
        byte[] imk = null;
        byte[] aesMk = null;
        byte[] arc = Hex.decode("3030");
        boolean iad = false;
        for (int i = 2; i < args.length; i++) {
            switch (args[i]) {
                case "--imk" -> imk = Hex.decode(value(args, ++i));
                case "--aes-mk" -> aesMk = Hex.decode(value(args, ++i));
                case "--arc" -> arc = Hex.decode(value(args, ++i));
                case "--iad" -> iad = true;
                default -> throw new IllegalArgumentException("unknown option " + args[i]);
            }
        }
        if (imk == null && aesMk == null) {
            throw new IllegalArgumentException("--imk is required");
        }
        KernelData data = TranscriptDumper.replay(TranscriptLoader.load(Path.of(args[1])));
        ArqcCheck.Result r = aesMk != null
                ? ArqcCheck.verifyAes(data, aesMk, iad)
                : ArqcCheck.verify(data, imk, iad, arc);
        out.print(r.report());
        return r.matches() ? 0 : 3;
    }

    private static String value(String[] args, int i) {
        if (i >= args.length) {
            throw new IllegalArgumentException(args[i - 1] + " needs a value");
        }
        return args[i];
    }
}
