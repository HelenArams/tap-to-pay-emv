package com.helenaramyan.emv.tlv;

import com.helenaramyan.emv.util.Hex;

/**
 * A BER-TLV tag. EMV tags are 1-3 bytes long, so an int is plenty.
 * {@code value} holds the raw tag bytes big-endian, e.g. 0x9F26.
 */
public record Tag(int value, int size) {

    public Tag {
        if (size < 1 || size > 3) {
            throw new IllegalArgumentException("tag size must be 1..3, got " + size);
        }
    }

    public static Tag of(String hex) {
        byte[] b = Hex.decode(hex);
        int v = 0;
        for (byte x : b) {
            v = (v << 8) | (x & 0xFF);
        }
        return new Tag(v, b.length);
    }

    private int firstByte() {
        return (value >>> (8 * (size - 1))) & 0xFF;
    }

    /** Bit 6 of the first byte: constructed (contains other TLVs) vs primitive. */
    public boolean isConstructed() {
        return (firstByte() & 0x20) != 0;
    }

    public byte[] bytes() {
        byte[] out = new byte[size];
        int v = value;
        for (int i = size - 1; i >= 0; i--) {
            out[i] = (byte) v;
            v >>>= 8;
        }
        return out;
    }

    public String hex() {
        return Hex.encode(bytes());
    }

    @Override
    public String toString() {
        return hex();
    }
}
