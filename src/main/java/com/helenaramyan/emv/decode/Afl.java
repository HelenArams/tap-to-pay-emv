package com.helenaramyan.emv.decode;

import java.util.ArrayList;
import java.util.List;

/**
 * Application File Locator (tag 94): which records the terminal should READ RECORD.
 * Groups of 4 bytes: SFI (top 5 bits), first record, last record, how many of those
 * records take part in offline data authentication.
 */
public final class Afl {

    public record Entry(int sfi, int firstRecord, int lastRecord, int odaRecords) {

        @Override
        public String toString() {
            String recs = firstRecord == lastRecord ? "record " + firstRecord : "records " + firstRecord + "-" + lastRecord;
            return "SFI " + sfi + ", " + recs + (odaRecords > 0 ? " (" + odaRecords + " for ODA)" : "");
        }
    }

    private Afl() {
    }

    public static List<Entry> parse(byte[] v) {
        if (v.length % 4 != 0) {
            throw new IllegalArgumentException("AFL length must be a multiple of 4, got " + v.length);
        }
        List<Entry> out = new ArrayList<>();
        for (int i = 0; i < v.length; i += 4) {
            int sfi = (v[i] & 0xFF) >>> 3;
            int first = v[i + 1] & 0xFF;
            int last = v[i + 2] & 0xFF;
            int oda = v[i + 3] & 0xFF;
            if (sfi == 0 || sfi > 30 || first == 0 || last < first) {
                throw new IllegalArgumentException("invalid AFL entry at offset " + i);
            }
            out.add(new Entry(sfi, first, last, oda));
        }
        return out;
    }
}
