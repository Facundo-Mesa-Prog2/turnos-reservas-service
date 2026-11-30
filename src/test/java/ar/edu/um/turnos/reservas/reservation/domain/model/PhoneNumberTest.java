package ar.edu.um.turnos.reservas.reservation.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PhoneNumberTest {

    @ParameterizedTest
    @CsvSource({ "'+54 9 261 555-1234', +5492615551234", "'(0261) 555.1234', 02615551234", "2615551234, 2615551234" })
    void removesSeparatorsAndAcceptsValidNumbers(String raw, String expected) {
        assertThat(PhoneNumber.normalize(raw)).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = { "123456", "+5492615551234567", "261-ABC-1234", "++5492615551234", "" })
    void rejectsInvalidNumbers(String raw) {
        assertThat(PhoneNumber.normalize(raw)).isEmpty();
    }
}
