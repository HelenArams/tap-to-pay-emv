package com.helenaramyan.emv.apdu;

import java.util.Map;

/** ISO 7816-4 / EMV status words. Only the ones I've seen in real transcripts. */
public final class StatusWords {

    private static final Map<Integer, String> EXACT = Map.ofEntries(
            Map.entry(0x9000, "OK"),
            Map.entry(0x6283, "Selected file invalidated (application blocked)"),
            Map.entry(0x6700, "Wrong length"),
            Map.entry(0x6981, "Command incompatible with file structure"),
            Map.entry(0x6982, "Security status not satisfied"),
            Map.entry(0x6983, "Authentication method blocked"),
            Map.entry(0x6984, "Referenced data invalidated"),
            Map.entry(0x6985, "Conditions of use not satisfied"),
            Map.entry(0x6986, "Command not allowed (no current EF)"),
            Map.entry(0x6A81, "Function not supported (card blocked)"),
            Map.entry(0x6A82, "File or application not found"),
            Map.entry(0x6A83, "Record not found"),
            Map.entry(0x6A86, "Incorrect P1 P2"),
            Map.entry(0x6A88, "Referenced data not found"),
            Map.entry(0x6B00, "Wrong parameters P1 P2"),
            Map.entry(0x6D00, "Instruction not supported"),
            Map.entry(0x6E00, "Class not supported"),
            Map.entry(0x6F00, "No precise diagnosis"));

    private StatusWords() {
    }

    public static String describe(int sw) {
        String exact = EXACT.get(sw);
        if (exact != null) {
            return exact;
        }
        int sw1 = sw >>> 8, sw2 = sw & 0xFF;
        return switch (sw1) {
            case 0x61 -> sw2 + " more bytes available (GET RESPONSE)";
            case 0x6C -> "Wrong Le, resend with Le=" + sw2;
            case 0x63 -> (sw2 & 0xF0) == 0xC0
                    ? "Verification failed, " + (sw2 & 0x0F) + " tries left"
                    : "Warning, non-volatile memory changed";
            case 0x62 -> "Warning, non-volatile memory unchanged";
            case 0x64, 0x65 -> "Execution error";
            default -> "Unknown status";
        };
    }
}
