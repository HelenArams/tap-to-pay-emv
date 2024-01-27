package com.helenaramyan.emv.crypto;

import java.io.ByteArrayOutputStream;

/**
 * Application cryptogram (ARQC/TC/AAC) and ARPC, 3DES flavour.
 *
 * <p>The AC is a MAC over the transaction data. EMV Book 2 8.1.1 recommends at minimum:
 * amount, other amount, terminal country, TVR, currency, date, type, UN (all from CDOL1)
 * plus AIP and ATC from the card. Which extra bytes go in (whole IAD, only the CVR, ...)
 * depends on the scheme's cryptogram version, so that part is left to the caller.
 */
public final class Cryptograms {

    private Cryptograms() {
    }

    /** cdol1Data || AIP || ATC || extra */
    public static byte[] acInput(byte[] cdol1Data, byte[] aip, int atc, byte[] extra) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(cdol1Data);
        out.writeBytes(aip);
        out.write(atc >>> 8);
        out.write(atc);
        if (extra != null) {
            out.writeBytes(extra);
        }
        return out.toByteArray();
    }

    public static byte[] applicationCryptogram(byte[] sessionKey, byte[] input) {
        return RetailMac.mac(sessionKey, input, RetailMac.Padding.METHOD_2);
    }

    /** AES flavour: CMAC (no extra padding, CMAC does its own), leftmost 8 bytes. */
    public static byte[] applicationCryptogramAes(byte[] sessionKey, byte[] input) {
        byte[] full = AesCmac.mac(sessionKey, input);
        byte[] ac = new byte[8];
        System.arraycopy(full, 0, ac, 0, 8);
        return ac;
    }

    /**
     * ARPC method 1 (Book 2 8.2.1): ARPC = 3DES(SK)[ARQC xor (ARC || 00*6)].
     * The issuer sends it back in tag 91 so the card can check the response really came
     * from its issuer.
     */
    public static byte[] arpcMethod1(byte[] sessionKey, byte[] arqc, byte[] arc) {
        if (arqc.length != 8 || arc.length != 2) {
            throw new IllegalArgumentException("ARQC must be 8 bytes and ARC 2 bytes");
        }
        byte[] x = new byte[8];
        x[0] = arc[0];
        x[1] = arc[1];
        return Des.encrypt3(sessionKey, Des.xor(arqc, x));
    }
}
