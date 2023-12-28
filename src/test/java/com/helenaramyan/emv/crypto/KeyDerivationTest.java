package com.helenaramyan.emv.crypto;

import com.helenaramyan.emv.util.Hex;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Vectors were cross-checked by hand against openssl (des-ede, ECB, no padding).
 * The IMK is the well known all-test key, nothing real.
 */
class KeyDerivationTest {

    static final byte[] IMK = Hex.decode("0123456789ABCDEFFEDCBA9876543210");

    @Test
    void optionAMasterKey() {
        byte[] mk = KeyDerivation.masterKeyOptionA(IMK, "4761739001010010", "01");
        assertThat(Hex.encode(mk)).isEqualTo("2F02C8B0E9CBC7B05B5167F7A1CDE6E5");
    }

    @Test
    void optionAWithoutPsnUsesZeros() {
        byte[] a = KeyDerivation.masterKeyOptionA(IMK, "5413330089020011", null);
        byte[] b = KeyDerivation.masterKeyOptionA(IMK, "5413330089020011", "00");
        assertThat(a).isEqualTo(b);
        assertThat(Hex.encode(a)).isEqualTo("0708C1C2FDE685F82064518F29DFE5CE");
    }

    @Test
    void masterKeyHasOddParity() {
        byte[] mk = KeyDerivation.masterKeyOptionA(IMK, "4761739001010010", "01");
        for (byte b : mk) {
            assertThat(Integer.bitCount(b & 0xFF) % 2).isEqualTo(1);
        }
    }

    @Test
    void shortPanIsLeftPadded() {
        // 12 digit PAN + PSN = 14 digits -> "00" + 14 digits; just make sure it doesn't blow up
        // and differs from the same digits shifted
        byte[] a = KeyDerivation.masterKeyOptionA(IMK, "476173900101", "01");
        byte[] b = KeyDerivation.masterKeyOptionA(IMK, "004761739001", "01");
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void rejectsBadInput() {
        assertThatThrownBy(() -> KeyDerivation.masterKeyOptionA(IMK, "4761-7390", "01"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> KeyDerivation.masterKeyOptionA(IMK, "4761739001010010", "1"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void commonSessionKey() {
        byte[] mk = Hex.decode("2F02C8B0E9CBC7B05B5167F7A1CDE6E5");
        assertThat(Hex.encode(KeyDerivation.sessionKey(mk, 0x001C))).isEqualTo("0FF7B849D05954D7F561EC09B88A2E01");
    }

    @Test
    void sessionKeyChangesWithAtc() {
        byte[] mk = Hex.decode("2F02C8B0E9CBC7B05B5167F7A1CDE6E5");
        assertThat(KeyDerivation.sessionKey(mk, 0x001C)).isNotEqualTo(KeyDerivation.sessionKey(mk, 0x001D));
    }
}
