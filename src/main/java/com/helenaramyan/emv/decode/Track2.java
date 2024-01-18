package com.helenaramyan.emv.decode;

import com.helenaramyan.emv.util.Hex;

/**
 * Track 2 Equivalent Data (tag 57). Nibbles: PAN, separator 'D', expiry YYMM,
 * service code, discretionary data, padded with 'F' to a whole byte.
 */
public record Track2(String pan, String expiry, String serviceCode, String discretionary) {

    public static Track2 parse(byte[] v) {
        String s = Hex.encode(v);
        // odd number of nibbles -> one trailing 'F' pad, it is not part of the data
        if (s.endsWith("F")) {
            s = s.substring(0, s.length() - 1);
        }
        int sep = s.indexOf('D');
        if (sep < 0) {
            throw new IllegalArgumentException("no field separator in track 2 data");
        }
        if (s.length() < sep + 1 + 7) {
            throw new IllegalArgumentException("track 2 too short after separator");
        }
        String pan = s.substring(0, sep);
        String exp = s.substring(sep + 1, sep + 5);
        String svc = s.substring(sep + 5, sep + 8);
        String disc = s.substring(sep + 8);
        return new Track2(pan, exp, svc, disc);
    }

    public String maskedPan() {
        if (pan.length() < 10) {
            return pan;
        }
        return pan.substring(0, 6) + "*".repeat(pan.length() - 10) + pan.substring(pan.length() - 4);
    }

    /** Service code digit 1: 2 or 6 means the chip should be used. */
    public boolean chipCard() {
        char c = serviceCode.charAt(0);
        return c == '2' || c == '6';
    }
}
