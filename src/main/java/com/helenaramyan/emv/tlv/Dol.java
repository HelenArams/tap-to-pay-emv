package com.helenaramyan.emv.tlv;

import com.helenaramyan.emv.util.Hex;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Data Object List (PDOL, CDOL1, CDOL2, DDOL). The card sends a list of tag + length
 * pairs and the terminal answers with just the concatenated values, no tags - so you
 * need the DOL to make any sense of e.g. the GENERATE AC command data.
 */
public final class Dol {

    public record Entry(Tag tag, int length) {
    }

    private final List<Entry> entries;

    private Dol(List<Entry> entries) {
        this.entries = List.copyOf(entries);
    }

    public static Dol parse(String hex) {
        return parse(Hex.decode(hex));
    }

    public static Dol parse(byte[] b) {
        List<Entry> out = new ArrayList<>();
        int pos = 0;
        while (pos < b.length) {
            int start = pos;
            int v = b[pos++] & 0xFF;
            if ((v & 0x1F) == 0x1F) {
                int x;
                do {
                    if (pos >= b.length) {
                        throw new TlvException("truncated tag in DOL at offset " + start);
                    }
                    x = b[pos++] & 0xFF;
                    v = (v << 8) | x;
                } while ((x & 0x80) != 0);
            }
            if (pos >= b.length) {
                throw new TlvException("missing length in DOL at offset " + start);
            }
            out.add(new Entry(new Tag(v, pos - start), b[pos++] & 0xFF));
        }
        return new Dol(out);
    }

    public List<Entry> entries() {
        return entries;
    }

    public int dataLength() {
        return entries.stream().mapToInt(Entry::length).sum();
    }

    /** Cuts DOL related data back into primitive TLVs, in DOL order. */
    public List<Tlv> split(byte[] data) {
        if (data.length != dataLength()) {
            throw new TlvException("DOL expects " + dataLength() + " bytes, got " + data.length);
        }
        List<Tlv> out = new ArrayList<>();
        int pos = 0;
        for (Entry e : entries) {
            byte[] v = new byte[e.length()];
            System.arraycopy(data, pos, v, 0, v.length);
            pos += v.length;
            out.add(new Tlv(e.tag(), v, List.of()));
        }
        return out;
    }

    /**
     * Builds DOL related data from known values (EMV Book 3, 5.4). Unknown tags are
     * zero filled; values of the wrong size are padded/truncated - numeric ones on the left,
     * everything else on the right.
     */
    public byte[] build(Map<Tag, byte[]> values) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (Entry e : entries) {
            byte[] v = values.get(e.tag());
            out.writeBytes(v == null ? new byte[e.length()] : fit(e, v));
        }
        return out.toByteArray();
    }

    private static byte[] fit(Entry e, byte[] v) {
        int n = e.length();
        if (v.length == n) {
            return v;
        }
        boolean numeric = TagDictionary.lookup(e.tag())
                .map(i -> i.format() == TagDictionary.Format.NUMERIC)
                .orElse(false);
        byte[] out = new byte[n];
        if (numeric) {
            // right justified
            int copy = Math.min(n, v.length);
            System.arraycopy(v, v.length - copy, out, n - copy, copy);
        } else {
            System.arraycopy(v, 0, out, 0, Math.min(n, v.length));
        }
        return out;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (Entry e : entries) {
            sb.append(e.tag().hex()).append(Hex.encode(e.length(), 1));
        }
        return sb.toString();
    }
}
