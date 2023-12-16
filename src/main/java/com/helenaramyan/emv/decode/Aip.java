package com.helenaramyan.emv.decode;

import com.helenaramyan.emv.util.Hex;

import java.util.ArrayList;
import java.util.List;

/** Application Interchange Profile (tag 82), EMV Book 3 Annex C1. */
public record Aip(int byte1, int byte2) {

    public static Aip of(byte[] v) {
        if (v.length != 2) {
            throw new IllegalArgumentException("AIP is 2 bytes, got " + v.length);
        }
        return new Aip(v[0] & 0xFF, v[1] & 0xFF);
    }

    public boolean sda() {
        return (byte1 & 0x40) != 0;
    }

    public boolean dda() {
        return (byte1 & 0x20) != 0;
    }

    public boolean cardholderVerification() {
        return (byte1 & 0x10) != 0;
    }

    public boolean terminalRiskManagement() {
        return (byte1 & 0x08) != 0;
    }

    public boolean issuerAuthentication() {
        return (byte1 & 0x04) != 0;
    }

    public boolean cda() {
        return (byte1 & 0x01) != 0;
    }

    /** Byte 2 bit 8 - contactless kernels use it for "EMV mode supported". */
    public boolean emvModeSupported() {
        return (byte2 & 0x80) != 0;
    }

    public List<String> flags() {
        List<String> f = new ArrayList<>();
        if (sda()) f.add("SDA");
        if (dda()) f.add("DDA");
        if (cardholderVerification()) f.add("cardholder verification");
        if (terminalRiskManagement()) f.add("terminal risk management");
        if (issuerAuthentication()) f.add("issuer authentication");
        if (cda()) f.add("CDA");
        if (emvModeSupported()) f.add("EMV mode");
        return f;
    }

    @Override
    public String toString() {
        return Hex.encode(new byte[]{(byte) byte1, (byte) byte2}) + " " + flags();
    }
}
