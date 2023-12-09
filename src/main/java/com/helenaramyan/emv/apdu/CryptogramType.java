package com.helenaramyan.emv.apdu;

/** Reference control parameter of GENERATE AC (P1 bits 8-7) and CID bits 8-7. */
public enum CryptogramType {
    AAC(0x00, "decline"),
    TC(0x40, "approve offline"),
    ARQC(0x80, "go online"),
    RFU(0xC0, "reserved");

    private final int bits;
    private final String meaning;

    CryptogramType(int bits, String meaning) {
        this.bits = bits;
        this.meaning = meaning;
    }

    public int p1Bits() {
        return bits;
    }

    public String meaning() {
        return meaning;
    }

    public static CryptogramType fromBits(int b) {
        int masked = b & 0xC0;
        for (CryptogramType t : values()) {
            if (t.bits == masked) {
                return t;
            }
        }
        throw new IllegalStateException("unreachable");
    }
}
