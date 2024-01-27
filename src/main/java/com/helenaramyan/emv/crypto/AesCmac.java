package com.helenaramyan.emv.crypto;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;

/** AES-CMAC (RFC 4493 / NIST SP 800-38B). The JDK does not ship one. */
public final class AesCmac {

    private static final int RB = 0x87;

    private AesCmac() {
    }

    public static byte[] mac(byte[] key, byte[] msg) {
        byte[] l = aes(key, new byte[16]);
        byte[] k1 = shiftLeft(l);
        byte[] k2 = shiftLeft(k1);

        int blocks = Math.max(1, (msg.length + 15) / 16);
        boolean complete = msg.length > 0 && msg.length % 16 == 0;

        byte[] last = new byte[16];
        int lastStart = (blocks - 1) * 16;
        if (complete) {
            System.arraycopy(msg, lastStart, last, 0, 16);
            last = Des.xor(last, k1);
        } else {
            int rem = msg.length - lastStart;
            System.arraycopy(msg, lastStart, last, 0, rem);
            last[rem] = (byte) 0x80;
            last = Des.xor(last, k2);
        }

        byte[] x = new byte[16];
        byte[] block = new byte[16];
        for (int i = 0; i < blocks - 1; i++) {
            System.arraycopy(msg, i * 16, block, 0, 16);
            x = aes(key, Des.xor(x, block));
        }
        return aes(key, Des.xor(x, last));
    }

    private static byte[] shiftLeft(byte[] in) {
        byte[] out = new byte[16];
        int carry = 0;
        for (int i = 15; i >= 0; i--) {
            int b = in[i] & 0xFF;
            out[i] = (byte) ((b << 1) | carry);
            carry = b >>> 7;
        }
        if ((in[0] & 0x80) != 0) {
            out[15] ^= (byte) RB;
        }
        return out;
    }

    static byte[] aes(byte[] key, byte[] block) {
        try {
            Cipher c = Cipher.getInstance("AES/ECB/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"));
            return c.doFinal(block);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("AES failed", e);
        }
    }
}
