package com.helenaramyan.emv.tlv;

import com.helenaramyan.emv.util.Hex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class TlvEncoderTest {

    @ParameterizedTest
    @CsvSource({
            "0, 00",
            "127, 7F",
            "128, 8180",
            "255, 81FF",
            "256, 820100",
            "65535, 82FFFF",
            "65536, 83010000",
    })
    void lengthForms(int len, String expected) {
        assertThat(Hex.encode(TlvEncoder.encodeLength(len))).isEqualTo(expected);
    }

    @Test
    void buildsNestedTemplate() {
        Tlv fci = Tlv.constructed("6F",
                Tlv.primitive("84", "325041592E5359532E4444463031"),
                Tlv.constructed("A5",
                        Tlv.constructed("BF0C",
                                Tlv.constructed("61",
                                        Tlv.primitive("4F", "A0000000031010")))));

        assertThat(TlvEncoder.encodeHex(fci))
                .isEqualTo("6F20840E325041592E5359532E4444463031A50EBF0C0B61094F07A0000000031010");
    }

    static Stream<String> samples() {
        String record = "9F4B8180" + "11".repeat(128) + "5A0847617390010100105F24032512319F0702FF00";
        return Stream.of(
                "770F9F2701809F360200019F2603112233",
                "708199" + record,
                "DF81010100");
    }

    @ParameterizedTest
    @MethodSource("samples")
    void roundTrip(String hex) {
        Tlv parsed = TlvParser.parseOne(hex);
        assertThat(TlvEncoder.encodeHex(parsed)).isEqualTo(hex);
    }
}
