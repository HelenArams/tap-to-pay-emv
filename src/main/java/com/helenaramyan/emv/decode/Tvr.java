package com.helenaramyan.emv.decode;

import java.util.ArrayList;
import java.util.List;

/** Terminal Verification Results (tag 95), EMV Book 3 Annex C5. Lists set bits only. */
public final class Tvr {

    // [byte][bit 8..1]
    private static final String[][] BITS = {
            {"Offline data authentication was not performed", "SDA failed", "ICC data missing",
                    "Card appears on terminal exception file", "DDA failed", "CDA failed", "SDA selected", null},
            {"ICC and terminal have different application versions", "Expired application",
                    "Application not yet effective", "Requested service not allowed for card product",
                    "New card", null, null, null},
            {"Cardholder verification was not successful", "Unrecognised CVM", "PIN Try Limit exceeded",
                    "PIN entry required and PIN pad not present or not working",
                    "PIN entry required, PIN pad present, but PIN was not entered", "Online PIN entered", null, null},
            {"Transaction exceeds floor limit", "Lower consecutive offline limit exceeded",
                    "Upper consecutive offline limit exceeded", "Transaction selected randomly for online processing",
                    "Merchant forced transaction online", null, null, null},
            {"Default TDOL used", "Issuer authentication failed",
                    "Script processing failed before final GENERATE AC", "Script processing failed after final GENERATE AC",
                    null, null, null, null},
    };

    private Tvr() {
    }

    public static List<String> decode(byte[] v) {
        if (v.length != 5) {
            throw new IllegalArgumentException("TVR is 5 bytes, got " + v.length);
        }
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            for (int bit = 0; bit < 8; bit++) {
                if ((v[i] & (0x80 >>> bit)) != 0) {
                    String name = BITS[i][bit];
                    out.add(name != null ? name : "RFU byte " + (i + 1) + " bit " + (8 - bit));
                }
            }
        }
        return out;
    }
}
