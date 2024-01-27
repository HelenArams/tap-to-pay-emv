package com.helenaramyan.emv.transcript;

import com.helenaramyan.emv.util.Hex;
import org.junit.jupiter.api.Test;

import static com.helenaramyan.emv.transcript.TranscriptLoaderTest.resource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ArqcCheckTest {

    static final byte[] IMK = Hex.decode("0123456789ABCDEFFEDCBA9876543210");
    static final byte[] APPROVED = Hex.decode("3030");

    @Test
    void verifiesSampleTranscript() throws Exception {
        KernelData d = TranscriptDumper.replay(TranscriptLoader.load(resource("online-arqc.json")));
        ArqcCheck.Result r = ArqcCheck.verify(d, IMK, false, APPROVED);

        assertThat(r.pan()).isEqualTo("4761739001010010");
        assertThat(r.psn()).isEqualTo("01");
        assertThat(r.atc()).isEqualTo(0x1C);
        assertThat(Hex.encode(r.masterKey())).isEqualTo("2F02C8B0E9CBC7B05B5167F7A1CDE6E5");
        assertThat(Hex.encode(r.sessionKey())).isEqualTo("0FF7B849D05954D7F561EC09B88A2E01");
        assertThat(r.matches()).isTrue();
        assertThat(Hex.encode(r.arpc())).isEqualTo("671D4F0BDE3261EC");
    }

    @Test
    void includingIadChangesTheMac() throws Exception {
        KernelData d = TranscriptDumper.replay(TranscriptLoader.load(resource("online-arqc.json")));
        ArqcCheck.Result r = ArqcCheck.verify(d, IMK, true, APPROVED);
        assertThat(r.matches()).isFalse();
        assertThat(Hex.encode(r.computed())).isEqualTo("E6A695DB1B1F6B20");
    }

    @Test
    void aesComputesOverTheSameInput() throws Exception {
        // the sample card uses 3DES, so this must not match - but the MAC input is identical
        KernelData d = TranscriptDumper.replay(TranscriptLoader.load(resource("online-arqc.json")));
        ArqcCheck.Result r = ArqcCheck.verifyAes(d, Hex.decode("00112233445566778899AABBCCDDEEFF"), false);
        assertThat(Hex.encode(r.computed())).isEqualTo("5673ED18BFFA843F");
        assertThat(r.matches()).isFalse();
        assertThat(r.arpc()).isNull();
    }

    @Test
    void transcriptWithoutGenerateAc() throws Exception {
        KernelData d = TranscriptDumper.replay(TranscriptLoader.load(resource("aid-fallback.txt")));
        assertThatThrownBy(() -> ArqcCheck.verify(d, IMK, false, APPROVED))
                .isInstanceOf(IllegalStateException.class);
    }
}
