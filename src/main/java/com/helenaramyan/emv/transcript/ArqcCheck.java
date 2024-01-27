package com.helenaramyan.emv.transcript;

import com.helenaramyan.emv.crypto.Cryptograms;
import com.helenaramyan.emv.crypto.KeyDerivation;
import com.helenaramyan.emv.util.Hex;

import java.util.Arrays;

/**
 * Does what the issuer host does with an ARQC: derive the card key from the IMK,
 * the session key from the ATC, recompute the MAC and compare it with 9F26.
 */
public final class ArqcCheck {

    public record Result(String pan, String psn, int atc, byte[] masterKey, byte[] sessionKey,
                         byte[] input, byte[] expected, byte[] computed, byte[] arc, byte[] arpc) {

        public boolean matches() {
            return Arrays.equals(expected, computed);
        }

        public String report() {
            StringBuilder sb = new StringBuilder();
            sb.append("PAN / PSN       ").append(pan).append(" / ").append(psn).append('\n');
            sb.append("ATC             ").append(Hex.encode(atc, 2)).append('\n');
            sb.append("ICC master key  ").append(Hex.encode(masterKey)).append('\n');
            sb.append("session key     ").append(Hex.encode(sessionKey)).append('\n');
            sb.append("MAC input       ").append(Hex.encode(input)).append('\n');
            sb.append("ARQC (card)     ").append(Hex.encode(expected)).append('\n');
            sb.append("ARQC (computed) ").append(Hex.encode(computed)).append('\n');
            sb.append(matches() ? "ARQC OK\n" : "ARQC MISMATCH\n");
            if (matches() && arpc != null) {
                sb.append(String.format("%-16s", "ARPC (ARC " + Hex.encode(arc) + ")")).append(Hex.encode(arpc)).append('\n');
            }
            return sb.toString();
        }
    }

    private ArqcCheck() {
    }

    /**
     * @param includeIad append the whole 9F10 to the MAC input (some cryptogram versions do)
     * @param arc        authorisation response code for the ARPC, e.g. "3030" = approved
     */
    public static Result verify(KernelData d, byte[] imk, boolean includeIad, byte[] arc) {
        return run(d, imk, null, includeIad, arc);
    }

    /** AES variant: takes the ICC master key directly, no ARPC. */
    public static Result verifyAes(KernelData d, byte[] aesMasterKey, boolean includeIad) {
        return run(d, null, aesMasterKey, includeIad, null);
    }

    private static Result run(KernelData d, byte[] imk, byte[] aesMk, boolean includeIad, byte[] arc) {
        String pan = Hex.encode(need(d, "5A", "PAN")).replace("F", "");
        String psn = d.get("5F34").map(Hex::encode).orElse("00");
        byte[] atcBytes = need(d, "9F36", "ATC");
        int atc = ((atcBytes[0] & 0xFF) << 8) | (atcBytes[1] & 0xFF);
        byte[] aip = need(d, "82", "AIP");
        byte[] ac = need(d, "9F26", "application cryptogram");
        byte[] cdol1Data = d.cdol1Data().orElseThrow(() -> new IllegalStateException("no GENERATE AC in transcript"));
        byte[] iad = includeIad ? need(d, "9F10", "IAD") : null;

        byte[] input = Cryptograms.acInput(cdol1Data, aip, atc, iad);
        if (aesMk != null) {
            byte[] sk = KeyDerivation.sessionKeyAes(aesMk, atc);
            byte[] computed = Cryptograms.applicationCryptogramAes(sk, input);
            return new Result(pan, psn, atc, aesMk, sk, input, ac, computed, null, null);
        }
        byte[] mk = KeyDerivation.masterKeyOptionA(imk, pan, psn);
        byte[] sk = KeyDerivation.sessionKey(mk, atc);
        byte[] computed = Cryptograms.applicationCryptogram(sk, input);
        byte[] arpc = Cryptograms.arpcMethod1(sk, computed, arc);
        return new Result(pan, psn, atc, mk, sk, input, ac, computed, arc, arpc);
    }

    private static byte[] need(KernelData d, String tag, String what) {
        return d.get(tag).orElseThrow(() -> new IllegalStateException(what + " (" + tag + ") not found in transcript"));
    }
}
