package com.helenaramyan.emv.transcript;

import com.helenaramyan.emv.util.Hex;
import org.junit.jupiter.api.Test;

import static com.helenaramyan.emv.transcript.TranscriptLoaderTest.resource;
import static org.assertj.core.api.Assertions.assertThat;

class TranscriptDumperTest {

    @Test
    void dumpsOnlineFlow() throws Exception {
        String out = TranscriptDumper.dump(TranscriptLoader.load(resource("online-arqc.json")));

        assertThat(out)
                .contains("[1] SELECT PPSE")
                .contains("-> candidate A0000000031010 priority 01")
                .contains("9F66 Terminal Transaction Qualifiers (TTQ) = 36000000")
                .contains("-> AIP 1980 [cardholder verification, terminal risk management, CDA, EMV mode]")
                .contains("-> AFL SFI 2, record 1 (1 for ODA)")
                .contains("-> track 2: PAN 476173******0010, exp 2512, service code 201 (chip), discretionary 0000012345678\n")
                .contains("terminal asks for ARQC (go online)")
                .contains("9A Transaction Date = 231128")
                .contains("95 Terminal Verification Results (TVR) = 0000000000 (no bits set)")
                .contains("-> CID ARQC (go online)")
                .contains("-> AC  387242FB57E15B83");
    }

    @Test
    void replayCollectsKernelData() throws Exception {
        KernelData d = TranscriptDumper.replay(TranscriptLoader.load(resource("online-arqc.txt")));

        assertThat(d.get("5A").map(Hex::encode)).contains("4761739001010010");
        assertThat(d.get("5F34").map(Hex::encode)).contains("01");
        assertThat(d.get("82").map(Hex::encode)).contains("1980");
        assertThat(d.get("9F36").map(Hex::encode)).contains("001C");
        assertThat(d.cdol1()).isPresent();
        assertThat(d.cdol1Data().map(Hex::encode)).contains("000000001500000000000000084000000000000840231128009BADBCAB");
    }

    @Test
    void errorStatusWordsAreExplained() throws Exception {
        String out = TranscriptDumper.dump(TranscriptLoader.load(resource("aid-fallback.txt")));
        assertThat(out)
                .contains("R-APDU SW 6A82 File or application not found")
                .contains("R-APDU SW 6985 Conditions of use not satisfied")
                .contains("-> candidate A0000000041010 priority 01")
                .contains("-> candidate A0000000031010 priority 02");
    }

    @Test
    void gpoFormat1() {
        Transcript t = TranscriptLoader.fromText("""
                > 80A8000002830000
                < 800E19800801010010010201180102009000
                """);
        String out = TranscriptDumper.dump(t);
        assertThat(out).contains("-> AIP 1980").contains("-> AFL SFI 3, records 1-2");
    }
}
