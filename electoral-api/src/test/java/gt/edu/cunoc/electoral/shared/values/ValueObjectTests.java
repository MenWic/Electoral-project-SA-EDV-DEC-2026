package gt.edu.cunoc.electoral.shared.values;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.electoral.shared.errors.InvalidInputException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

// Un valor con mal formato no llega a existir: el dominio no tiene que volver a comprobarlo
class ValueObjectTests {
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"123456789012", "12345678901234", "1234 56789012", "12345678901a1"})
    void rejectsACuiWithoutThirteenDigits(String value) {
        assertThatThrownBy(() -> new Cui(value)).isInstanceOf(InvalidInputException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"101", "01011", "01-1"})
    void rejectsAMunicipalityWithoutFourDigits(String value) {
        assertThatThrownBy(() -> new MunicipalityCode(value)).isInstanceOf(InvalidInputException.class);
    }

    @Test
    void aCuiIsNotShownAsText() {
        assertThat(new Cui("1234567890101")).hasToString("Cui[protegido]");
    }
}
