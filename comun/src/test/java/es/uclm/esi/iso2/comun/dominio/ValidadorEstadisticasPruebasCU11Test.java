package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU11 (DEC-052 y DEC-096) sobre {@link ValidadorEstadisticas}: fronteras del
 * médico y del periodo, cada una aislada con el resto de valores correctos. Complementan a
 * {@code ValidadorEstadisticasTest} (CP-CU11-01 a 08), que no se modifica.
 */
class ValidadorEstadisticasPruebasCU11Test {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    private static Optional<ErrorCampo> error(String campo, CodigoError codigo) {
        return Optional.of(new ErrorCampo(campo, codigo));
    }

    @Test
    @DisplayName("CP-CU11-75: médico de 1 carácter y periodo normal → sin error")
    void cp75MedicoDeUnCaracter() {
        assertEquals(Optional.empty(), ValidadorEstadisticas.validar("a", DESDE, HASTA));
    }

    @Test
    @DisplayName("CP-CU11-76: médico de 20 caracteres y periodos que cruzan el 29/02 de un año bisiesto → sin error")
    void cp76MedicoDeVeinteCaracteresYBisiesto() {
        String medico = "m".repeat(20);

        assertEquals(Optional.empty(),
                ValidadorEstadisticas.validar(medico, LocalDate.of(2028, 2, 28), LocalDate.of(2028, 3, 1)));
        assertEquals(Optional.empty(),
                ValidadorEstadisticas.validar(medico, LocalDate.of(2028, 2, 29), LocalDate.of(2028, 2, 29)));
    }

    @Test
    @DisplayName("CP-CU11-77: médico de 20 caracteres con espacios alrededor y «hasta» futura → sin error")
    void cp77MedicoConEspaciosYHastaFutura() {
        String medico = "  " + "m".repeat(20) + "  ";

        assertEquals(Optional.empty(), ValidadorEstadisticas.validar(medico, DESDE, LocalDate.of(2099, 12, 31)));
    }

    @Test
    @DisplayName("CP-CU11-78: médico solo con espacios o tabuladores → CAMPO_OBLIGATORIO en idMedico")
    void cp78MedicoSoloEspacios() {
        for (String medico : new String[] {"   ", "\t", " \t "}) {
            assertEquals(error(ProtocoloEstadisticas.CAMPO_MEDICO, CodigoError.CAMPO_OBLIGATORIO),
                    ValidadorEstadisticas.validar(medico, DESDE, HASTA), "médico = [" + medico + "]");
        }
    }

    @Test
    @DisplayName("CP-CU11-79: faltan «desde» y «hasta» a la vez → CAMPO_OBLIGATORIO en desde (el primero)")
    void cp79FaltanLasDosFechas() {
        assertEquals(error(ProtocoloEstadisticas.CAMPO_DESDE, CodigoError.CAMPO_OBLIGATORIO),
                ValidadorEstadisticas.validar("medico1", null, null));
    }

    @Test
    @DisplayName("CP-CU11-80: «hasta» un día antes de «desde» al cruzar mes o año → CAMPO_NO_VALIDO en hasta")
    void cp80HastaUnDiaAntesAlCruzarMesOAnio() {
        assertEquals(error(ProtocoloEstadisticas.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO),
                ValidadorEstadisticas.validar("medico1", LocalDate.of(2027, 1, 1), LocalDate.of(2026, 12, 31)));
        assertEquals(error(ProtocoloEstadisticas.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO),
                ValidadorEstadisticas.validar("medico1", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 2, 28)));
    }
}
