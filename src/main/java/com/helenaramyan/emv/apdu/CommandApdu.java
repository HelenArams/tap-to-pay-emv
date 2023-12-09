package com.helenaramyan.emv.apdu;

import com.helenaramyan.emv.util.Hex;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * ISO 7816-4 command APDU, short length encoding only (that is all EMV uses).
 *
 * <pre>
 * case 1: CLA INS P1 P2
 * case 2: CLA INS P1 P2 Le
 * case 3: CLA INS P1 P2 Lc Data
 * case 4: CLA INS P1 P2 Lc Data Le
 * </pre>
 */
public record CommandApdu(int cla, int ins, int p1, int p2, byte[] data, Integer le) {

    public static final String PPSE = "2PAY.SYS.DDF01";

    public CommandApdu {
        data = data == null ? new byte[0] : data.clone();
        if (data.length > 255) {
            throw new IllegalArgumentException("extended length APDUs not supported");
        }
    }

    public static CommandApdu parse(String hex) {
        return parse(Hex.decode(hex));
    }

    public static CommandApdu parse(byte[] b) {
        if (b.length < 4) {
            throw new IllegalArgumentException("APDU shorter than 4 bytes");
        }
        int cla = b[0] & 0xFF, ins = b[1] & 0xFF, p1 = b[2] & 0xFF, p2 = b[3] & 0xFF;
        if (b.length == 4) {
            return new CommandApdu(cla, ins, p1, p2, null, null);
        }
        if (b.length == 5) {
            return new CommandApdu(cla, ins, p1, p2, null, b[4] & 0xFF);
        }
        int lc = b[4] & 0xFF;
        byte[] data = new byte[lc];
        if (b.length == 5 + lc) {
            System.arraycopy(b, 5, data, 0, lc);
            return new CommandApdu(cla, ins, p1, p2, data, null);
        }
        if (b.length == 6 + lc) {
            System.arraycopy(b, 5, data, 0, lc);
            return new CommandApdu(cla, ins, p1, p2, data, b[5 + lc] & 0xFF);
        }
        throw new IllegalArgumentException("Lc=" + lc + " does not match APDU length " + b.length);
    }

    public byte[] toBytes() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(cla);
        out.write(ins);
        out.write(p1);
        out.write(p2);
        if (data.length > 0) {
            out.write(data.length);
            out.writeBytes(data);
        }
        if (le != null) {
            out.write(le);
        }
        return out.toByteArray();
    }

    public String toHex() {
        return Hex.encode(toBytes());
    }

    @Override
    public byte[] data() {
        return data.clone();
    }

    // --- the commands a contactless kernel actually sends ---

    public static CommandApdu selectPpse() {
        return selectByName(PPSE.getBytes(StandardCharsets.US_ASCII));
    }

    public static CommandApdu select(String aidHex) {
        return selectByName(Hex.decode(aidHex));
    }

    private static CommandApdu selectByName(byte[] name) {
        return new CommandApdu(0x00, 0xA4, 0x04, 0x00, name, 0x00);
    }

    /** GPO wraps the PDOL related data in tag 83. */
    public static CommandApdu getProcessingOptions(byte[] pdolData) {
        byte[] d = new byte[pdolData.length + 2];
        d[0] = (byte) 0x83;
        d[1] = (byte) pdolData.length;
        System.arraycopy(pdolData, 0, d, 2, pdolData.length);
        return new CommandApdu(0x80, 0xA8, 0x00, 0x00, d, 0x00);
    }

    public static CommandApdu readRecord(int sfi, int record) {
        return new CommandApdu(0x00, 0xB2, record, (sfi << 3) | 0x04, null, 0x00);
    }

    public static CommandApdu generateAc(CryptogramType type, boolean cda, byte[] cdolData) {
        int p1 = type.p1Bits() | (cda ? 0x10 : 0x00);
        return new CommandApdu(0x80, 0xAE, p1, 0x00, cdolData, 0x00);
    }

    public String name() {
        return switch (ins) {
            case 0xA4 -> "SELECT";
            case 0xA8 -> "GET PROCESSING OPTIONS";
            case 0xB2 -> "READ RECORD";
            case 0xAE -> "GENERATE AC";
            case 0xCA -> "GET DATA";
            case 0x82 -> "EXTERNAL AUTHENTICATE";
            case 0x88 -> "INTERNAL AUTHENTICATE";
            case 0xC0 -> "GET RESPONSE";
            default -> "INS " + Hex.encode(ins, 1);
        };
    }

    /** READ RECORD only: SFI is in the top 5 bits of P2. */
    public int sfi() {
        return p2 >>> 3;
    }

    @Override
    public String toString() {
        return name() + " " + toHex();
    }
}
