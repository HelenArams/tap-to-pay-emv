package com.helenaramyan.emv.crypto;

import com.helenaramyan.emv.util.Hex;

import java.util.Arrays;

/**
 * EMV Book 2 Annex A1.3 / A1.4.
 *
 * <pre>
 * IMK (issuer master key, lives in the HSM)
 *   --Option A, PAN + PSN--> ICC master key MK (personalised into the card)
 *     --common session key derivation, ATC--> SK_AC (one per transaction)
 * </pre>
 */
public final class KeyDerivation {

    private KeyDerivation() {
    }

    /**
     * Option A: Y = rightmost 16 digits of PAN || PSN (left padded with zeros if shorter),
     * MK = 3DES(IMK)[Y] || 3DES(IMK)[Y xor FF..FF], with odd parity.
     *
     * @param psn two digits, "00" when the card has no 5F34
     */
    public static byte[] masterKeyOptionA(byte[] imk, String pan, String psn) {
        if (!pan.matches("\\d{12,19}")) {
            throw new IllegalArgumentException("PAN must be 12-19 digits");
        }
        if (psn == null || psn.isEmpty()) {
            psn = "00";
        }
        if (!psn.matches("\\d{2}")) {
            throw new IllegalArgumentException("PSN must be 2 digits");
        }
        String digits = pan + psn;
        String y = digits.length() >= 16
                ? digits.substring(digits.length() - 16)
                : "0".repeat(16 - digits.length()) + digits;
        byte[] yBytes = Hex.decode(y);

        byte[] notY = new byte[8];
        Arrays.fill(notY, (byte) 0xFF);
        byte[] left = Des.encrypt3(imk, yBytes);
        byte[] right = Des.encrypt3(imk, Des.xor(yBytes, notY));

        byte[] mk = new byte[16];
        System.arraycopy(left, 0, mk, 0, 8);
        System.arraycopy(right, 0, mk, 8, 8);
        return Des.oddParity(mk);
    }

    /**
     * Common session key derivation (A1.3.1) for 3DES, R = ATC:
     * SK = 3DES(MK)[ATC || F0 || 00*5] || 3DES(MK)[ATC || 0F || 00*5].
     */
    public static byte[] sessionKey(byte[] mk, int atc) {
        byte[] f1 = new byte[8];
        byte[] f2 = new byte[8];
        f1[0] = f2[0] = (byte) (atc >>> 8);
        f1[1] = f2[1] = (byte) atc;
        f1[2] = (byte) 0xF0;
        f2[2] = (byte) 0x0F;
        byte[] sk = new byte[16];
        System.arraycopy(Des.encrypt3(mk, f1), 0, sk, 0, 8);
        System.arraycopy(Des.encrypt3(mk, f2), 0, sk, 8, 8);
        return sk;
    }

    /**
     * Same derivation with AES (block size 16 = key size 16), so only one block:
     * SK = AES(MK)[ATC || F0 || 00*13]. The AES master key has to be given directly,
     * I haven't done the AES variant of the IMK -> MK step.
     */
    public static byte[] sessionKeyAes(byte[] mk, int atc) {
        if (mk.length != 16) {
            throw new IllegalArgumentException("only AES-128 master keys are supported");
        }
        byte[] f1 = new byte[16];
        f1[0] = (byte) (atc >>> 8);
        f1[1] = (byte) atc;
        f1[2] = (byte) 0xF0;
        return AesCmac.aes(mk, f1);
    }
}
