package com.helenaramyan.emv.crypto;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;

/** Thin ECB wrappers over the JCE. Keys are double-length (16 byte) 3DES keys unless noted. */
final class Des {

    private Des() {
    }

    static byte[] encrypt3(byte[] key16, byte[] data) {
        return run("DESede", Cipher.ENCRYPT_MODE, expand(key16), data);
    }

    static byte[] decrypt3(byte[] key16, byte[] data) {
        return run("DESede", Cipher.DECRYPT_MODE, expand(key16), data);
    }

    static byte[] encrypt1(byte[] key8, byte[] data) {
        return run("DES", Cipher.ENCRYPT_MODE, key8, data);
    }

    static byte[] decrypt1(byte[] key8, byte[] data) {
        return run("DES", Cipher.DECRYPT_MODE, key8, data);
    }

    /** K1|K2 -> K1|K2|K1, which is what the JCE wants for 2-key 3DES. */
    private static byte[] expand(byte[] k) {
        if (k.length == 24) {
            return k;
        }
        if (k.length != 16) {
            throw new IllegalArgumentException("3DES key must be 16 or 24 bytes, got " + k.length);
        }
        byte[] out = new byte[24];
        System.arraycopy(k, 0, out, 0, 16);
        System.arraycopy(k, 0, out, 16, 8);
        return out;
    }

    private static byte[] run(String alg, int mode, byte[] key, byte[] data) {
        try {
            Cipher c = Cipher.getInstance(alg + "/ECB/NoPadding");
            c.init(mode, new SecretKeySpec(key, alg));
            return c.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(alg + " failed", e);
        }
    }

    static byte[] xor(byte[] a, byte[] b) {
        byte[] out = new byte[a.length];
        for (int i = 0; i < a.length; i++) {
            out[i] = (byte) (a[i] ^ b[i]);
        }
        return out;
    }

    /** Sets odd parity on every byte (bit 1 is the parity bit). */
    static byte[] oddParity(byte[] k) {
        byte[] out = new byte[k.length];
        for (int i = 0; i < k.length; i++) {
            int b = k[i] & 0xFE;
            out[i] = (byte) (Integer.bitCount(b) % 2 == 0 ? b | 1 : b);
        }
        return out;
    }
}
