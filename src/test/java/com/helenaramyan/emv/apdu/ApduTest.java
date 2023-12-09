package com.helenaramyan.emv.apdu;

import com.helenaramyan.emv.util.Hex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApduTest {

    @Test
    void selectPpse() {
        assertThat(CommandApdu.selectPpse().toHex()).isEqualTo("00A404000E325041592E5359532E444446303100");
    }

    @Test
    void selectAid() {
        CommandApdu c = CommandApdu.select("A0000000031010");
        assertThat(c.toHex()).isEqualTo("00A4040007A000000003101000");
        assertThat(c.name()).isEqualTo("SELECT");
    }

    @Test
    void gpoWrapsPdolDataInTag83() {
        CommandApdu c = CommandApdu.getProcessingOptions(Hex.decode("36000000"));
        assertThat(c.toHex()).isEqualTo("80A8000006830436000000" + "00");
    }

    @Test
    void gpoWithEmptyPdol() {
        assertThat(CommandApdu.getProcessingOptions(new byte[0]).toHex()).isEqualTo("80A80000028300" + "00");
    }

    @Test
    void readRecordPutsSfiInP2() {
        CommandApdu c = CommandApdu.readRecord(2, 1);
        assertThat(c.toHex()).isEqualTo("00B2011400");
        assertThat(c.sfi()).isEqualTo(2);
    }

    @Test
    void generateAcArqc() {
        CommandApdu c = CommandApdu.generateAc(CryptogramType.ARQC, false, Hex.decode("0102"));
        assertThat(c.toHex()).isEqualTo("80AE800002010200");
        assertThat(CommandApdu.generateAc(CryptogramType.TC, true, new byte[0]).p1()).isEqualTo(0x50);
    }

    @ParameterizedTest
    @CsvSource({
            "00A404000E325041592E5359532E444446303100",
            "00B2011400",
            "80CA9F1700",
            "0084000008",
            "00A4040C",
            "80AE8000020102",
    })
    void parseIsInverseOfToBytes(String hex) {
        assertThat(CommandApdu.parse(hex).toHex()).isEqualTo(hex);
    }

    @Test
    void parseRejectsBadLc() {
        assertThatThrownBy(() -> CommandApdu.parse("00A4040005AABB")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void responseSplitsSw() {
        ResponseApdu r = ResponseApdu.parse("8204198094089000");
        assertThat(r.sw()).isEqualTo(0x9000);
        assertThat(r.isSuccess()).isTrue();
        assertThat(Hex.encode(r.data())).isEqualTo("820419809408");
        assertThat(ResponseApdu.parse("6A82").data()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "9000, OK",
            "6A82, File or application not found",
            "6985, Conditions of use not satisfied",
            "6110, 16 more bytes available (GET RESPONSE)",
            "6C1A, 'Wrong Le, resend with Le=26'",
            "63C2, 'Verification failed, 2 tries left'",
    })
    void statusWords(String sw, String expected) {
        assertThat(StatusWords.describe(Integer.parseInt(sw, 16))).isEqualTo(expected);
    }

    @Test
    void cidBits() {
        assertThat(CryptogramType.fromBits(0x80)).isEqualTo(CryptogramType.ARQC);
        assertThat(CryptogramType.fromBits(0x40)).isEqualTo(CryptogramType.TC);
        assertThat(CryptogramType.fromBits(0x00)).isEqualTo(CryptogramType.AAC);
    }
}
