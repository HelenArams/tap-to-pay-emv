package com.helenaramyan.emv.tlv;

import com.helenaramyan.emv.util.Hex;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DolTest {

    // the CDOL1 the sample card in src/test/resources asks for
    static final String CDOL1 = "9F02069F03069F1A0295055F2A029A039C019F3704";

    @Test
    void parsesCdol1() {
        Dol dol = Dol.parse(CDOL1);
        assertThat(dol.entries()).extracting(e -> e.tag().hex())
                .containsExactly("9F02", "9F03", "9F1A", "95", "5F2A", "9A", "9C", "9F37");
        assertThat(dol.dataLength()).isEqualTo(29);
        assertThat(dol.toString()).isEqualTo(CDOL1);
    }

    @Test
    void splitsCommandData() {
        Dol dol = Dol.parse(CDOL1);
        List<Tlv> values = dol.split(Hex.decode("000000001500000000000000084000000000000840231128009BADBCAB"));
        assertThat(values.get(0).valueHex()).isEqualTo("000000001500");
        assertThat(values.get(5).tag().hex()).isEqualTo("9A");
        assertThat(values.get(5).valueHex()).isEqualTo("231128");
        assertThat(values.get(7).valueHex()).isEqualTo("9BADBCAB");
    }

    @Test
    void splitRejectsWrongLength() {
        assertThatThrownBy(() -> Dol.parse(CDOL1).split(new byte[3])).isInstanceOf(TlvException.class);
    }

    @Test
    void buildZeroFillsMissingValues() {
        Dol pdol = Dol.parse("9F66049F02069F3704");
        byte[] data = pdol.build(Map.of(
                Tag.of("9F66"), Hex.decode("36000000"),
                Tag.of("9F37"), Hex.decode("CAFEBABE")));
        assertThat(Hex.encode(data)).isEqualTo("36000000" + "000000000000" + "CAFEBABE");
    }

    @Test
    void buildPadsNumericOnTheLeftAndBinaryOnTheRight() {
        Dol dol = Dol.parse("9F0206" + "9F3704");
        byte[] data = dol.build(Map.of(
                Tag.of("9F02"), Hex.decode("1500"),
                Tag.of("9F37"), Hex.decode("AABB")));
        assertThat(Hex.encode(data)).isEqualTo("000000001500" + "AABB0000");
    }

    @Test
    void emptyDol() {
        assertThat(Dol.parse("").dataLength()).isZero();
    }
}
