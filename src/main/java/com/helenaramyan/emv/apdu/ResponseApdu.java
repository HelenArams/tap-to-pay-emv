package com.helenaramyan.emv.apdu;

import com.helenaramyan.emv.util.Hex;

/** Response data followed by the two status bytes SW1 SW2. */
public record ResponseApdu(byte[] data, int sw) {

    public ResponseApdu {
        data = data.clone();
    }

    public static ResponseApdu parse(String hex) {
        return parse(Hex.decode(hex));
    }

    public static ResponseApdu parse(byte[] b) {
        if (b.length < 2) {
            throw new IllegalArgumentException("response shorter than 2 bytes");
        }
        byte[] data = new byte[b.length - 2];
        System.arraycopy(b, 0, data, 0, data.length);
        int sw = ((b[b.length - 2] & 0xFF) << 8) | (b[b.length - 1] & 0xFF);
        return new ResponseApdu(data, sw);
    }

    @Override
    public byte[] data() {
        return data.clone();
    }

    public int sw1() {
        return sw >>> 8;
    }

    public int sw2() {
        return sw & 0xFF;
    }

    public boolean isSuccess() {
        return sw == 0x9000;
    }

    public String swHex() {
        return Hex.encode(sw, 2);
    }

    public String describeSw() {
        return StatusWords.describe(sw);
    }

    @Override
    public String toString() {
        return Hex.encode(data) + " " + swHex();
    }
}
