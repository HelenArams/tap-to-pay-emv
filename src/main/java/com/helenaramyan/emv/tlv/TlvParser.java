package com.helenaramyan.emv.tlv;

import com.helenaramyan.emv.util.Hex;

import java.util.ArrayList;
import java.util.List;

/**
 * BER-TLV decoder as used by EMV (ISO/IEC 8825-1 subset).
 *
 * <ul>
 *   <li>tag: if the low 5 bits of the first byte are all 1, more tag bytes follow
 *       while bit 8 of the subsequent byte is set</li>
 *   <li>length: short form (0..127) or long form 0x81 / 0x82 / 0x83 followed by 1-3 bytes</li>
 *   <li>0x00 bytes between objects are padding and get skipped (EMV Book 3, Annex B)</li>
 * </ul>
 */
public final class TlvParser {

    private TlvParser() {
    }

    public static List<Tlv> parse(String hex) {
        return parse(Hex.decode(hex));
    }

    public static List<Tlv> parse(byte[] data) {
        return parse(data, 0, data.length);
    }

    public static Tlv parseOne(String hex) {
        List<Tlv> list = parse(hex);
        if (list.size() != 1) {
            throw new TlvException("expected exactly one TLV, got " + list.size());
        }
        return list.get(0);
    }

    static List<Tlv> parse(byte[] data, int from, int to) {
        List<Tlv> out = new ArrayList<>();
        int pos = from;
        while (pos < to) {
            if (data[pos] == 0x00) {
                pos++; // padding
                continue;
            }

            // tag
            int tagStart = pos;
            int first = data[pos++] & 0xFF;
            int tagValue = first;
            if ((first & 0x1F) == 0x1F) {
                int b;
                do {
                    if (pos >= to) {
                        throw new TlvException("truncated tag at offset " + tagStart);
                    }
                    b = data[pos++] & 0xFF;
                    tagValue = (tagValue << 8) | b;
                } while ((b & 0x80) != 0);
            }
            int tagSize = pos - tagStart;
            if (tagSize > 3) {
                throw new TlvException("tag longer than 3 bytes at offset " + tagStart);
            }
            Tag tag = new Tag(tagValue, tagSize);

            // length
            if (pos >= to) {
                throw new TlvException("missing length for tag " + tag + " at offset " + tagStart);
            }
            int len = data[pos++] & 0xFF;
            if (len > 0x7F) {
                int n = len & 0x7F;
                if (n == 0 || n > 3) {
                    throw new TlvException("unsupported length form 0x" + Integer.toHexString(len) + " for tag " + tag);
                }
                if (pos + n > to) {
                    throw new TlvException("truncated length for tag " + tag);
                }
                len = 0;
                for (int i = 0; i < n; i++) {
                    len = (len << 8) | (data[pos++] & 0xFF);
                }
            }

            // value
            if (pos + len > to) {
                throw new TlvException("tag " + tag + " says length " + len + " but only " + (to - pos) + " bytes left");
            }
            byte[] value = new byte[len];
            System.arraycopy(data, pos, value, 0, len);
            List<Tlv> children = tag.isConstructed() ? parse(data, pos, pos + len) : List.of();
            out.add(new Tlv(tag, value, children));
            pos += len;
        }
        return out;
    }
}
