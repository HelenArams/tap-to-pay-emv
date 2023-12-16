package com.helenaramyan.emv.decode;

import com.helenaramyan.emv.apdu.CryptogramType;

/** Cryptogram Information Data (9F27). */
public record Cid(int value) {

    public CryptogramType type() {
        return CryptogramType.fromBits(value);
    }

    public boolean adviceRequired() {
        return (value & 0x08) != 0;
    }

    public String reason() {
        return switch (value & 0x07) {
            case 0 -> "no information given";
            case 1 -> "service not allowed";
            case 2 -> "PIN try limit exceeded";
            case 3 -> "issuer authentication failed";
            default -> "RFU";
        };
    }

    @Override
    public String toString() {
        String s = type() + " (" + type().meaning() + ")";
        if (adviceRequired()) {
            s += ", advice required";
        }
        if ((value & 0x07) != 0) {
            s += ", " + reason();
        }
        return s;
    }
}
