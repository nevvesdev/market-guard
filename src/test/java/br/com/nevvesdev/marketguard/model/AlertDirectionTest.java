package br.com.nevvesdev.marketguard.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class AlertDirectionTest {

    @ParameterizedTest
    @CsvSource({
            "DROP,-3.0,3,true",
            "DROP,-2.9,3,false",
            "DROP,5,3,false",
            "RISE,3,3,true",
            "RISE,-5,3,false",
            "ANY,-3.5,3,true",
            "ANY,2.9,3,false"
    })
    void deveAvaliarSeAVariacaoAtingeOLimite(AlertDirection direction, BigDecimal change, BigDecimal threshold, boolean expected) {
        assertThat(direction.matches(change, threshold)).isEqualTo(expected);
    }
}