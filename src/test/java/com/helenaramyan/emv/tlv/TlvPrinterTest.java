package com.helenaramyan.emv.tlv;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TlvPrinterTest {

    @Test
    void printsTree() {
        Tlv fci = TlvParser.parseOne("6F20840E325041592E5359532E4444463031A50EBF0C0B61094F07A0000000031010");

        assertThat(TlvPrinter.print(fci)).isEqualTo("""
                6F File Control Information (FCI) Template
                   84 Dedicated File (DF) Name [14] 325041592E5359532E4444463031  "2PAY.SYS.DDF01"
                   A5 FCI Proprietary Template
                      BF0C FCI Issuer Discretionary Data
                         61 Application Template
                            4F Application Identifier (AID) [7] A0000000031010
                """);
    }

    @Test
    void textTagsAreShownAsAscii() {
        String out = TlvPrinter.print(TlvParser.parse("500B5649534120435245444954"));
        assertThat(out).contains("Application Label").contains("\"VISA CREDIT\"");
    }

    @Test
    void unknownTagsStillPrint() {
        assertThat(TlvPrinter.print(TlvParser.parse("DF810102CAFE")))
                .isEqualTo("DF8101 Unknown [2] CAFE\n");
    }

    @Test
    void dictionaryKnowsTheUsualSuspects() {
        for (String t : new String[]{"9F02", "9F26", "82", "94", "57", "5A", "9F10", "9F36", "9F37", "95", "9A", "9C", "5F2A"}) {
            assertThat(TagDictionary.lookup(Tag.of(t))).as(t).isPresent();
        }
    }
}
