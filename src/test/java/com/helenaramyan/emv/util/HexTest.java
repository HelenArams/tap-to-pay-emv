package com.helenaramyan.emv.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HexTest {

    @Test
    void roundTrip() {
        byte[] b = Hex.decode("00a4 0400 0E");
        assertThat(b).containsExactly(0x00, 0xA4, 0x04, 0x00, 0x0E);
        assertThat(Hex.encode(b)).isEqualTo("00A404000E");
    }

    @Test
    void encodesIntWithFixedWidth() {
        assertThat(Hex.encode(0x1C, 2)).isEqualTo("001C");
        assertThat(Hex.encode(0x9F02, 2)).isEqualTo("9F02");
    }

    @Test
    void rejectsGarbage() {
        assertThatThrownBy(() -> Hex.decode("ABC")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Hex.decode("ZZ")).isInstanceOf(IllegalArgumentException.class);
    }
}
