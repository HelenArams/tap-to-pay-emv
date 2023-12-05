package com.helenaramyan.emv.tlv;

import com.helenaramyan.emv.util.Hex;

import java.io.ByteArrayOutputStream;
import java.util.List;

/** Inverse of {@link TlvParser}. Always uses the shortest length form. */
public final class TlvEncoder {

    private TlvEncoder() {
    }

    public static byte[] encode(Tlv tlv) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(tlv, out);
        return out.toByteArray();
    }

    public static byte[] encode(List<Tlv> list) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (Tlv t : list) {
            write(t, out);
        }
        return out.toByteArray();
    }

    public static String encodeHex(Tlv tlv) {
        return Hex.encode(encode(tlv));
    }

    private static void write(Tlv tlv, ByteArrayOutputStream out) {
        // for constructed nodes the stored value is already the encoded children
        byte[] value = tlv.value();
        out.writeBytes(tlv.tag().bytes());
        out.writeBytes(encodeLength(value.length));
        out.writeBytes(value);
    }

    static byte[] encodeLength(int len) {
        if (len < 0) {
            throw new IllegalArgumentException("negative length");
        }
        if (len < 0x80) {
            return new byte[]{(byte) len};
        }
        if (len <= 0xFF) {
            return new byte[]{(byte) 0x81, (byte) len};
        }
        if (len <= 0xFFFF) {
            return new byte[]{(byte) 0x82, (byte) (len >> 8), (byte) len};
        }
        if (len <= 0xFFFFFF) {
            return new byte[]{(byte) 0x83, (byte) (len >> 16), (byte) (len >> 8), (byte) len};
        }
        throw new IllegalArgumentException("length too large: " + len);
    }
}
