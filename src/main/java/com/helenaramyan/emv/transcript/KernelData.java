package com.helenaramyan.emv.transcript;

import com.helenaramyan.emv.tlv.Dol;
import com.helenaramyan.emv.tlv.Tag;
import com.helenaramyan.emv.tlv.Tlv;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Everything learned so far while replaying a transcript: primitive card data by tag
 * (last one wins), the DOLs and the data the terminal sent for them.
 */
public final class KernelData {

    private final Map<Tag, byte[]> card = new LinkedHashMap<>();
    private byte[] pdolData;
    private byte[] cdol1Data;

    void collect(Tlv tlv) {
        if (tlv.isConstructed()) {
            tlv.children().forEach(this::collect);
        } else {
            card.put(tlv.tag(), tlv.value());
        }
    }

    void put(Tag tag, byte[] value) {
        card.put(tag, value);
    }

    public Optional<byte[]> get(String tagHex) {
        return Optional.ofNullable(card.get(Tag.of(tagHex)));
    }

    public Optional<Dol> pdol() {
        return get("9F38").map(Dol::parse);
    }

    public Optional<Dol> cdol1() {
        return get("8C").map(Dol::parse);
    }

    public Optional<byte[]> pdolData() {
        return Optional.ofNullable(pdolData);
    }

    void pdolData(byte[] d) {
        this.pdolData = d;
    }

    public Optional<byte[]> cdol1Data() {
        return Optional.ofNullable(cdol1Data);
    }

    void cdol1Data(byte[] d) {
        this.cdol1Data = d;
    }
}
