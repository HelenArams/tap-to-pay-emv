package com.helenaramyan.emv.transcript;

import com.helenaramyan.emv.apdu.CommandApdu;
import com.helenaramyan.emv.apdu.CryptogramType;
import com.helenaramyan.emv.apdu.ResponseApdu;
import com.helenaramyan.emv.decode.Afl;
import com.helenaramyan.emv.decode.Aip;
import com.helenaramyan.emv.decode.Cid;
import com.helenaramyan.emv.decode.Track2;
import com.helenaramyan.emv.decode.Tvr;
import com.helenaramyan.emv.tlv.Dol;
import com.helenaramyan.emv.tlv.Tag;
import com.helenaramyan.emv.tlv.TagDictionary;
import com.helenaramyan.emv.tlv.Tlv;
import com.helenaramyan.emv.tlv.TlvException;
import com.helenaramyan.emv.tlv.TlvParser;
import com.helenaramyan.emv.tlv.TlvPrinter;
import com.helenaramyan.emv.util.Hex;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Replays a transcript step by step and explains what each side said.
 * Also fills a {@link KernelData} on the way, which the ARQC check uses afterwards.
 */
public final class TranscriptDumper {

    private final StringBuilder out = new StringBuilder();
    private final KernelData data = new KernelData();

    public static String dump(Transcript t) {
        TranscriptDumper d = new TranscriptDumper();
        d.run(t);
        return d.out.toString();
    }

    /** Replays without printing, just to collect the data. */
    public static KernelData replay(Transcript t) {
        TranscriptDumper d = new TranscriptDumper();
        d.run(t);
        return d.data;
    }

    private void run(Transcript t) {
        if (!t.description().isBlank()) {
            out.append(t.description()).append("\n\n");
        }
        int n = 0;
        for (Step s : t.steps()) {
            step(++n, s);
        }
    }

    private void step(int n, Step s) {
        CommandApdu c = s.command();
        ResponseApdu r = s.response();
        out.append("[").append(n).append("] ").append(s.label()).append('\n');
        line(1, "C-APDU " + c.toHex());
        commandDetails(c);
        line(1, "R-APDU SW " + r.swHex() + " " + r.describeSw());
        if (r.data().length == 0) {
            out.append('\n');
            return;
        }
        List<Tlv> tlvs;
        try {
            tlvs = TlvParser.parse(r.data());
        } catch (TlvException e) {
            line(2, "not TLV: " + Hex.encode(r.data()) + " (" + e.getMessage() + ")");
            out.append('\n');
            return;
        }
        for (String l : TlvPrinter.print(tlvs).split("\n")) {
            line(2, l);
        }
        tlvs.forEach(data::collect);
        if (r.isSuccess()) {
            responseDetails(c, tlvs);
        }
        out.append('\n');
    }

    private void commandDetails(CommandApdu c) {
        switch (c.name()) {
            case "SELECT" -> {
                byte[] name = c.data();
                String ascii = new String(name, StandardCharsets.US_ASCII);
                line(2, ascii.equals(CommandApdu.PPSE) ? "select PPSE (list of contactless apps)" : "select AID " + Hex.encode(name));
            }
            case "GET PROCESSING OPTIONS" -> {
                byte[] d = c.data();
                // 83 Lc <pdol data>
                byte[] pdolData = Arrays.copyOfRange(d, 2, d.length);
                data.pdolData(pdolData);
                data.pdol().ifPresentOrElse(
                        pdol -> dolValues("PDOL data:", pdol, pdolData),
                        () -> line(2, "no PDOL, empty command template"));
            }
            case "READ RECORD" -> line(2, "SFI " + c.sfi() + " record " + c.p1());
            case "GENERATE AC" -> {
                CryptogramType type = CryptogramType.fromBits(c.p1());
                line(2, "terminal asks for " + type + " (" + type.meaning() + ")" + ((c.p1() & 0x10) != 0 ? ", with CDA" : ""));
                byte[] d = c.data();
                data.cdol1Data(d);
                data.cdol1().ifPresentOrElse(
                        cdol -> dolValues("CDOL1 data:", cdol, d),
                        () -> line(2, "CDOL1 not seen yet, raw data " + Hex.encode(d)));
            }
            default -> {
            }
        }
    }

    private void dolValues(String title, Dol dol, byte[] values) {
        line(2, title);
        List<Tlv> split;
        try {
            split = dol.split(values);
        } catch (TlvException e) {
            line(3, e.getMessage());
            return;
        }
        for (Tlv v : split) {
            String extra = "";
            if (v.tag().equals(Tag.of("95"))) {
                List<String> bits = Tvr.decode(v.value());
                extra = bits.isEmpty() ? " (no bits set)" : " " + bits;
            }
            line(3, v.tag().hex() + " " + TagDictionary.name(v.tag()) + " = " + v.valueHex() + extra);
        }
    }

    private void responseDetails(CommandApdu c, List<Tlv> tlvs) {
        switch (c.name()) {
            case "SELECT" -> {
                for (Tlv t : tlvs) {
                    for (Tlv app : t.findAll(Tag.of("61"))) {
                        String aid = app.find("4F").map(Tlv::valueHex).orElse("?");
                        String prio = app.find("87").map(Tlv::valueHex).orElse("-");
                        line(2, "-> candidate " + aid + " priority " + prio);
                    }
                }
            }
            case "GET PROCESSING OPTIONS" -> gpo(tlvs);
            case "READ RECORD" -> Tlv.find(tlvs, "57").ifPresent(t2 -> {
                Track2 t = Track2.parse(t2.value());
                line(2, "-> track 2: PAN " + t.maskedPan() + ", exp " + t.expiry() + ", service code " + t.serviceCode()
                        + (t.chipCard() ? " (chip)" : "") + ", discretionary " + t.discretionary());
            });
            case "GENERATE AC" -> Tlv.find(tlvs, "9F27").ifPresent(cid -> {
                line(2, "-> CID " + new Cid(cid.value()[0] & 0xFF));
                data.get("9F36").ifPresent(atc -> line(2, "-> ATC " + Hex.encode(atc)));
                data.get("9F26").ifPresent(ac -> line(2, "-> AC  " + Hex.encode(ac)));
                data.get("9F10").ifPresent(iad -> line(2, "-> IAD " + Hex.encode(iad)));
            });
            default -> {
            }
        }
    }

    private void gpo(List<Tlv> tlvs) {
        byte[] aip;
        byte[] afl;
        Tlv first = tlvs.get(0);
        if (first.tag().equals(Tag.of("80"))) {
            // format 1: AIP || AFL with no tags
            byte[] v = first.value();
            aip = Arrays.copyOfRange(v, 0, 2);
            afl = Arrays.copyOfRange(v, 2, v.length);
            data.put(Tag.of("82"), aip);
            data.put(Tag.of("94"), afl);
        } else {
            aip = first.find("82").map(Tlv::value).orElse(null);
            afl = first.find("94").map(Tlv::value).orElse(new byte[0]);
        }
        if (aip != null) {
            line(2, "-> AIP " + Aip.of(aip));
        }
        for (Afl.Entry e : Afl.parse(afl)) {
            line(2, "-> AFL " + e);
        }
    }

    private void line(int depth, String s) {
        out.append("  ".repeat(depth)).append(s).append('\n');
    }
}
