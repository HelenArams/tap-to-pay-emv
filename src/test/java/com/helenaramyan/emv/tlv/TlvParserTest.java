package com.helenaramyan.emv.tlv;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TlvParserTest {

    @Test
    void parsesPrimitiveSingleByteTag() {
        Tlv t = TlvParser.parseOne("82021980");
        assertThat(t.tag().hex()).isEqualTo("82");
        assertThat(t.isConstructed()).isFalse();
        assertThat(t.valueHex()).isEqualTo("1980");
    }

    @Test
    void parsesTwoByteTag() {
        Tlv t = TlvParser.parseOne("9F3602001C");
        assertThat(t.tag()).isEqualTo(Tag.of("9F36"));
        assertThat(t.valueHex()).isEqualTo("001C");
    }

    @Test
    void parsesThreeByteTag() {
        // DF8101 - proprietary 3-byte tag, second byte has bit 8 set
        Tlv t = TlvParser.parseOne("DF810101AA");
        assertThat(t.tag().size()).isEqualTo(3);
        assertThat(t.tag().hex()).isEqualTo("DF8101");
    }

    @Test
    void parsesConstructedTemplate() {
        // FCI of a PPSE select, trimmed
        String hex = "6F20840E325041592E5359532E4444463031A50EBF0C0B61094F07A0000000031010";
        Tlv fci = TlvParser.parseOne(hex);
        assertThat(fci.isConstructed()).isTrue();
        assertThat(fci.children()).hasSize(2);
        assertThat(fci.find("84").orElseThrow().valueHex()).isEqualTo("325041592E5359532E4444463031");
        assertThat(fci.find("4F").orElseThrow().valueHex()).isEqualTo("A0000000031010");
        assertThat(fci.find("BF0C").orElseThrow().isConstructed()).isTrue();
    }

    @Test
    void parsesLongFormLength() {
        StringBuilder sb = new StringBuilder("708181");
        sb.append("5A08").append("4761739001010010");
        for (int i = 0; i < 0x81 - 10; i++) {
            sb.append("00");
        }
        Tlv t = TlvParser.parseOne(sb.toString());
        assertThat(t.length()).isEqualTo(0x81);
        assertThat(t.children()).hasSize(1);
        assertThat(t.find("5A").orElseThrow().valueHex()).isEqualTo("4761739001010010");
    }

    @Test
    void parsesTwoByteLongFormLength() {
        String value = "AB".repeat(300);
        Tlv t = TlvParser.parseOne("9F4B82012C" + value);
        assertThat(t.length()).isEqualTo(300);
    }

    @Test
    void skipsPaddingBetweenObjects() {
        List<Tlv> list = TlvParser.parse("9F36020001000082021980");
        assertThat(list).extracting(x -> x.tag().hex()).containsExactly("9F36", "82");
    }

    @Test
    void zeroLengthValueIsFine() {
        Tlv t = TlvParser.parseOne("9F4D00");
        assertThat(t.length()).isZero();
    }

    @Test
    void failsOnTruncatedValue() {
        assertThatThrownBy(() -> TlvParser.parse("9F2608AABBCC"))
                .isInstanceOf(TlvException.class)
                .hasMessageContaining("9F26");
    }

    @Test
    void failsOnTruncatedTag() {
        assertThatThrownBy(() -> TlvParser.parse("9F")).isInstanceOf(TlvException.class);
    }
}
