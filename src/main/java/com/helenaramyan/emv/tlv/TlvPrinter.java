package com.helenaramyan.emv.tlv;

import com.helenaramyan.emv.tlv.TagDictionary.Format;
import com.helenaramyan.emv.tlv.TagDictionary.TagInfo;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Prints a TLV list as an indented tree:
 * <pre>
 * 6F File Control Information (FCI) Template
 *    84 Dedicated File (DF) Name [14] 325041592E5359532E4444463031 "2PAY.SYS.DDF01"
 * </pre>
 */
public final class TlvPrinter {

    private static final String INDENT = "   ";

    private TlvPrinter() {
    }

    public static String print(List<Tlv> list) {
        StringBuilder sb = new StringBuilder();
        for (Tlv t : list) {
            print(t, 0, sb);
        }
        return sb.toString();
    }

    public static String print(Tlv tlv) {
        return print(List.of(tlv));
    }

    private static void print(Tlv t, int depth, StringBuilder sb) {
        TagInfo info = TagDictionary.lookup(t.tag()).orElse(null);
        String name = info == null ? "Unknown" : info.name();
        sb.append(INDENT.repeat(depth)).append(t.tag().hex()).append(' ').append(name);
        if (t.isConstructed()) {
            sb.append('\n');
            for (Tlv c : t.children()) {
                print(c, depth + 1, sb);
            }
            return;
        }
        sb.append(" [").append(t.length()).append("] ").append(t.valueHex());
        String extra = info == null ? null : render(t.value(), info.format());
        if (extra != null) {
            sb.append("  ").append(extra);
        }
        sb.append('\n');
    }

    private static String render(byte[] v, Format f) {
        switch (f) {
            case TEXT:
                return '"' + new String(v, StandardCharsets.US_ASCII) + '"';
            case BINARY:
                // DF names / AIDs are often ASCII (2PAY.SYS.DDF01), show it when it is
                return isPrintable(v) && v.length > 4 ? '"' + new String(v, StandardCharsets.US_ASCII) + '"' : null;
            default:
                return null;
        }
    }

    private static boolean isPrintable(byte[] v) {
        for (byte b : v) {
            if (b < 0x20 || b > 0x7E) {
                return false;
            }
        }
        return true;
    }
}
