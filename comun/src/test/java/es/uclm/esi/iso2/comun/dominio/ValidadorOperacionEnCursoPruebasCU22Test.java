package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU22 «Guardar estado de operaciones en curso» (DEC-052) sobre
 * {@link ValidadorOperacionEnCurso}. Hechas por Álvaro sobre el código de Alberto, con la skill
 * pruebas-cu. Los casos CP-CU22-101 en adelante son de estas pruebas cruzadas.
 */
class ValidadorOperacionEnCursoPruebasCU22Test {

    @Test
    @DisplayName("CP-CU22-134: 21 datos → CAMPO_NO_VALIDO en «datos» (límite de 20 datos, AVL-I5)")
    void veintiunDatos() {
        Map<String, String> datos = new LinkedHashMap<>();
        for (int i = 1; i <= 21; i++) {
            datos.put("dato" + i, "x");
        }
        assertEquals(Optional.of(new ErrorCampo(ProtocoloOperaciones.CAMPO_DATOS, CodigoError.CAMPO_NO_VALIDO)),
                ValidadorOperacionEnCurso.validarDatos(TipoOperacion.ALTA_PACIENTE, datos));
    }
}
