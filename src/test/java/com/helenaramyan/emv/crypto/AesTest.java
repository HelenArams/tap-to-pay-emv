package com.helenaramyan.emv.crypto;

import com.helenaramyan.emv.util.Hex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class AesTest {

    static final String RFC_KEY = "2b7e151628aed2a6abf7158809cf4f3c";
    static final String RFC_MSG = "6bc1bee22e409f96e93d7e117393172aae2d8a571e03ac9c9eb76fac45af8e51"
            + "30c81c46a35ce411e5fbc1191a0a52eff69f2445df4f9b17ad2b417be66c3710";

    // RFC 4493 section 4 examples
    @ParameterizedTest
    @CsvSource({
            "0, bb1d6929e95937287fa37d129b756746",
            "16, 070a16b46b4d4144f79bdd9dd04a287c",
            "40, dfa66747de9ae63030ca32611497c827",
            "64, 51f0bebf7e3b9d92fc49741779363cfe",
    })
    void rfc4493(int len, String expected) {
        byte[] msg = Hex.decode(RFC_MSG.substring(0, len * 2));
        assertThat(Hex.encode(AesCmac.mac(Hex.decode(RFC_KEY), msg))).isEqualToIgnoringCase(expected);
    }

    @Test
    void sessionKey() {
        byte[] mk = Hex.decode("00112233445566778899AABBCCDDEEFF");
        assertThat(Hex.encode(KeyDerivation.sessionKeyAes(mk, 0x1C))).isEqualTo("C401815D57AB565ED2FC9E873DBD53CF");
    }

    @Test
    void arqc() {
        byte[] sk = Hex.decode("C401815D57AB565ED2FC9E873DBD53CF");
        byte[] input = Hex.decode("000000001500000000000000084000000000000840231128009BADBCAB1980001C");
        assertThat(Hex.encode(Cryptograms.applicationCryptogramAes(sk, input))).isEqualTo("5673ED18BFFA843F");
    }
}
