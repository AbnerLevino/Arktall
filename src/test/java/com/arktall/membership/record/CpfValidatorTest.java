package com.arktall.membership.record;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CpfValidatorTest {

    @Test
    void validatesCheckDigitsAndRejectsRepeatedSequences() {
        assertThat(CpfValidator.isValid("529.982.247-25")).isTrue();
        assertThat(CpfValidator.isValid("52998224725")).isTrue();
        assertThat(CpfValidator.isValid("52998224724")).isFalse();
        assertThat(CpfValidator.isValid("11111111111")).isFalse();
        assertThat(CpfValidator.isValid("123")).isFalse();
        assertThat(CpfValidator.isValid(null)).isFalse();
    }

    @Test
    void masksForScreens() {
        assertThat(CpfValidator.mask("52998224725")).isEqualTo("***.982.247-**");
        assertThat(CpfValidator.normalize("529.982.247-25")).isEqualTo("52998224725");
    }
}
