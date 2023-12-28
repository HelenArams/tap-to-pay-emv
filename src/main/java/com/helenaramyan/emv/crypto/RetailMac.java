package com.helenaramyan.emv.crypto;

/**
 * ISO/IEC 9797-1 MAC algorithm 3 ("retail MAC"): single DES CBC with the left key half,
 * then decrypt with the right half and encrypt with the left half on the last block.
 */
public final class RetailMac {

    public enum Padding {
        /** append zeros up to a multiple of 8 (nothing if already aligned) */
        METHOD_1,
        /** append 0x80 then zeros - what EMV uses for the AC */
        METHOD_2
    }

    private RetailMac() {
    }

    public static byte[] mac(byte[] key16, byte[] data, Padding padding) {
        byte[] kl = new byte[8];
        byte[] kr = new byte[8];
        System.arraycopy(key16, 0, kl, 0, 8);
        System.arraycopy(key16, 8, kr, 0, 8);

        byte[] padded = pad(data, padding);
        byte[] h = new byte[8];
        byte[] block = new byte[8];
        for (int i = 0; i < padded.length; i += 8) {
            System.arraycopy(padded, i, block, 0, 8);
            h = Des.encrypt1(kl, Des.xor(h, block));
        }
        return Des.encrypt1(kl, Des.decrypt1(kr, h));
    }

    static byte[] pad(byte[] data, Padding padding) {
        int len = data.length;
        if (padding == Padding.METHOD_2) {
            len++;
        }
        int total = len % 8 == 0 ? len : len + (8 - len % 8);
        if (total == 0) {
            total = 8;
        }
        byte[] out = new byte[total];
        System.arraycopy(data, 0, out, 0, data.length);
        if (padding == Padding.METHOD_2) {
            out[data.length] = (byte) 0x80;
        }
        return out;
    }
}
