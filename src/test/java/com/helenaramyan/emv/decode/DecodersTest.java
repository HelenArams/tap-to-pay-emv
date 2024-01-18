package com.helenaramyan.emv.decode;

import com.helenaramyan.emv.apdu.CryptogramType;
import com.helenaramyan.emv.util.Hex;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DecodersTest {

    @Test
    void aip() {
        Aip aip = Aip.of(Hex.decode("1980"));
        assertThat(aip.cardholderVerification()).isTrue();
        assertThat(aip.terminalRiskManagement()).isTrue();
        assertThat(aip.cda()).isTrue();
        assertThat(aip.dda()).isFalse();
        assertThat(aip.flags()).containsExactly("cardholder verification", "terminal risk management", "CDA", "EMV mode");
    }

    @Test
    void afl() {
        List<Afl.Entry> afl = Afl.parse(Hex.decode("08010100" + "10010201" + "18010200"));
        assertThat(afl).containsExactly(
                new Afl.Entry(1, 1, 1, 0),
                new Afl.Entry(2, 1, 2, 1),
                new Afl.Entry(3, 1, 2, 0));
        assertThat(afl.get(1).toString()).isEqualTo("SFI 2, records 1-2 (1 for ODA)");
    }

    @Test
    void aflRejectsGarbage() {
        assertThatThrownBy(() -> Afl.parse(Hex.decode("080101"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Afl.parse(Hex.decode("08020100"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void track2() {
        Track2 t2 = Track2.parse(Hex.decode("4761739001010010D2512201000001234567"));
        assertThat(t2.pan()).isEqualTo("4761739001010010");
        assertThat(t2.expiry()).isEqualTo("2512");
        assertThat(t2.serviceCode()).isEqualTo("201");
        assertThat(t2.discretionary()).isEqualTo("000001234567");
        assertThat(t2.chipCard()).isTrue();
        assertThat(t2.maskedPan()).isEqualTo("476173******0010");
    }

    @Test
    void track2StripsPadNibble() {
        Track2 t2 = Track2.parse(Hex.decode("4761739001010010D25122010000012345678F"));
        assertThat(t2.discretionary()).isEqualTo("0000012345678");
    }

    @Test
    void cid() {
        Cid arqc = new Cid(0x80);
        assertThat(arqc.type()).isEqualTo(CryptogramType.ARQC);
        assertThat(arqc.toString()).isEqualTo("ARQC (go online)");
        assertThat(new Cid(0x0A).toString()).isEqualTo("AAC (decline), advice required, PIN try limit exceeded");
    }

    @Test
    void tvr() {
        assertThat(Tvr.decode(Hex.decode("0000000000"))).isEmpty();
        assertThat(Tvr.decode(Hex.decode("8000048000")))
                .containsExactly("Offline data authentication was not performed",
                        "Online PIN entered",
                        "Transaction exceeds floor limit");
    }
}
