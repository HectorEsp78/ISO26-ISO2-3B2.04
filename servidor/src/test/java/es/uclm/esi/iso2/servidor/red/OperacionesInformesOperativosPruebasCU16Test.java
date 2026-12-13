package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.informesoperativos.IInformeOperativoService;
import es.uclm.esi.iso2.servidor.informesoperativos.InformeOperativoException;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OperacionesInformesOperativosPruebasCU16Test {

    private ManejadorPeticiones manejador;
    private ServicioFalso servicio;

    @BeforeEach
    void preparar() {
        manejador = new ManejadorPeticiones();
        servicio = new ServicioFalso();
        OperacionesInformesOperativos.registrar(manejador, servicio);
    }

    @Test
    @DisplayName("CP-CU16-122: fecha imposible 2026-02-31 -> CAMPO_NO_VALIDO en desde")
    void fechaImposible() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;desde",
                manejador.atender("INFORME_OCUPACION;2026-02-31;2026-03-01;"));
    }

    @Test
    @DisplayName("CP-CU16-123: filtro en blanco -> null y OK;0")
    void filtroEnBlanco() {
        assertEquals("OK;0", manejador.atender("INFORME_OCUPACION;2026-12-01;2026-12-31; "));
        assertNull(servicio.idRecurso);
    }

    @Test
    @DisplayName("CP-CU16-124: filtro 0 -> CAMPO_NO_VALIDO en idRecurso")
    void filtroCero() {
        servicio.error = new InformeOperativoException(CodigoError.CAMPO_NO_VALIDO, "idRecurso");
        assertEquals("ERROR;CAMPO_NO_VALIDO;idRecurso",
                manejador.atender("INFORME_OCUPACION;2026-12-01;2026-12-31;0"));
    }

    @Test
    @DisplayName("CP-CU16-125: ErrorPersistencia -> ERROR_INTERNO")
    void errorNoControlado() {
        servicio.error = new ErrorPersistencia("caída", null);
        assertEquals("ERROR;ERROR_INTERNO", manejador.atender("INFORME_ESPERAS;2026-12-01;2026-12-31;"));
    }

    @ParameterizedTest(name = "CP-CU16-126: {0} -> PETICION_NO_VALIDA")
    @ValueSource(strings = {
            "INFORME_OCUPACION;2026-12-01;2026-12-31",
            "INFORME_OCUPACION;2026-12-01;2026-12-31;1;extra"})
    void argumentosIncorrectos(String peticion) {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender(peticion));
    }

    private static final class ServicioFalso implements IInformeOperativoService {

        private Integer idRecurso;
        private RuntimeException error;

        @Override
        public List<LineaOcupacion> ocupacion(LocalDate desde, LocalDate hasta, Integer idRecurso) {
            this.idRecurso = idRecurso;
            return devolver();
        }

        @Override
        public List<LineaEsperas> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            return devolver();
        }

        @Override
        public List<LineaCancelaciones> cancelaciones(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            return devolver();
        }

        private <T> List<T> devolver() {
            if (error != null) {
                throw error;
            }
            return List.of();
        }
    }
}
