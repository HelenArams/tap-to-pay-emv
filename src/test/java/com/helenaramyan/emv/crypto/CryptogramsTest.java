package com.helenaramyan.emv.crypto;

import com.helenaramyan.emv.util.Hex;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CryptogramsTest {

    static final byte[] SK = Hex.decode("0FF7B849D05954D7F561EC09B88A2E01");
    static final byte[] CDOL1_DATA = Hex.decode("000000001500000000000000084000000000000840231128009BADBCAB");
    static final byte[] AIP = Hex.decode("1980");
    static final byte[] IAD = Hex.decode("06010A03A0A000");

    @Test
    void padding() {
        assertThat(Hex.encode(RetailMac.pad(Hex.decode("01"), RetailMac.Padding.METHOD_2))).isEqualTo("0180000000000000");
        assertThat(Hex.encode(RetailMac.pad(Hex.decode("0102030405060708"), RetailMac.Padding.METHOD_2)))
                .isEqualTo("0102030405060708" + "8000000000000000");
        assertThat(RetailMac.pad(Hex.decode("0102030405060708"), RetailMac.Padding.METHOD_1)).hasSize(8);
    }

    @Test
    void acInputLayout() {
        byte[] in = Cryptograms.acInput(CDOL1_DATA, AIP, 0x1C, null);
        assertThat(Hex.encode(in)).isEqualTo("000000001500000000000000084000000000000840231128009BADBCAB" + "1980" + "001C");
    }

    @Test
    void arqc() {
        byte[] ac = Cryptograms.applicationCryptogram(SK, Cryptograms.acInput(CDOL1_DATA, AIP, 0x1C, null));
        assertThat(Hex.encode(ac)).isEqualTo("387242FB57E15B83");
    }

    @Test
    void arqcWithIad() {
        byte[] ac = Cryptograms.applicationCryptogram(SK, Cryptograms.acInput(CDOL1_DATA, AIP, 0x1C, IAD));
        assertThat(Hex.encode(ac)).isEqualTo("E6A695DB1B1F6B20");
    }

    @Test
    void endToEndFromImk() {
        byte[] mk = KeyDerivation.masterKeyOptionA(Hex.decode("0123456789ABCDEFFEDCBA9876543210"), "4761739001010010", "01");
        byte[] sk = KeyDerivation.sessionKey(mk, 0x1C);
        byte[] ac = Cryptograms.applicationCryptogram(sk, Cryptograms.acInput(CDOL1_DATA, AIP, 0x1C, null));
        assertThat(Hex.encode(ac)).isEqualTo("387242FB57E15B83");
    }

    @Test
    void arpcMethod1() {
        byte[] arpc = Cryptograms.arpcMethod1(SK, Hex.decode("387242FB57E15B83"), Hex.decode("3030"));
        assertThat(Hex.encode(arpc)).isEqualTo("671D4F0BDE3261EC");
    }
}
