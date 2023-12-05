package com.helenaramyan.emv.tlv;

import com.helenaramyan.emv.util.Hex;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * One TLV node. Primitive nodes carry a value, constructed ones carry children
 * (the raw value is kept as well, it is handy for debugging and MAC input).
 */
public final class Tlv {

    private final Tag tag;
    private final byte[] value;
    private final List<Tlv> children;

    Tlv(Tag tag, byte[] value, List<Tlv> children) {
        this.tag = tag;
        this.value = value;
        this.children = List.copyOf(children);
    }

    public static Tlv primitive(String tagHex, String valueHex) {
        return primitive(Tag.of(tagHex), Hex.decode(valueHex));
    }

    public static Tlv primitive(Tag tag, byte[] value) {
        if (tag.isConstructed()) {
            throw new IllegalArgumentException("tag " + tag + " is constructed");
        }
        return new Tlv(tag, value.clone(), List.of());
    }

    public static Tlv constructed(String tagHex, Tlv... children) {
        return constructed(Tag.of(tagHex), List.of(children));
    }

    public static Tlv constructed(Tag tag, List<Tlv> children) {
        if (!tag.isConstructed()) {
            throw new IllegalArgumentException("tag " + tag + " is primitive");
        }
        return new Tlv(tag, TlvEncoder.encode(children), children);
    }

    public Tag tag() {
        return tag;
    }

    public byte[] value() {
        return value.clone();
    }

    public String valueHex() {
        return Hex.encode(value);
    }

    public int length() {
        return value.length;
    }

    public boolean isConstructed() {
        return tag.isConstructed();
    }

    public List<Tlv> children() {
        return children;
    }

    /** Depth-first search for the first node with the given tag, including this one. */
    public Optional<Tlv> find(String tagHex) {
        return find(Tag.of(tagHex));
    }

    public Optional<Tlv> find(Tag t) {
        if (tag.equals(t)) {
            return Optional.of(this);
        }
        for (Tlv c : children) {
            Optional<Tlv> hit = c.find(t);
            if (hit.isPresent()) {
                return hit;
            }
        }
        return Optional.empty();
    }

    public List<Tlv> findAll(Tag t) {
        List<Tlv> out = new ArrayList<>();
        collect(t, out);
        return out;
    }

    private void collect(Tag t, List<Tlv> out) {
        if (tag.equals(t)) {
            out.add(this);
        }
        for (Tlv c : children) {
            c.collect(t, out);
        }
    }

    /** Searches a list of top-level nodes. */
    public static Optional<Tlv> find(List<Tlv> nodes, String tagHex) {
        Tag t = Tag.of(tagHex);
        for (Tlv n : nodes) {
            Optional<Tlv> hit = n.find(t);
            if (hit.isPresent()) {
                return hit;
            }
        }
        return Optional.empty();
    }

    @Override
    public String toString() {
        return tag + "[" + value.length + "]" + (isConstructed() ? children : valueHex());
    }
}
