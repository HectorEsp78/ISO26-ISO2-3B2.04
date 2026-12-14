package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ServicioInformesOperativosSocketPruebasCU16Test {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 13);

    @ParameterizedTest(name = "CP-CU16-127: respuesta «{0}» -> RESPUESTA_NO_VALIDA")
    @ValueSource(strings = {"OK", "OK;1;1;TAC;1;120;30"})
    void respuestaNoValida(String respuesta) throws Exception {
        try (ServidorSimuladoInformes servidor = new ServidorSimuladoInformes(respuesta)) {
            ExcepcionServicioInformesOperativos e = assertThrows(ExcepcionServicioInformesOperativos.class,
                    () -> servidor.servicio().ocupacion(DIA, DIA, null));
            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
        }
    }

    @Test
    @DisplayName("CP-CU16-128: ERROR del servidor -> excepción con código y detalle")
    void errorDelServidor() throws Exception {
        try (ServidorSimuladoInformes servidor =
                new ServidorSimuladoInformes("ERROR;CAMPO_NO_VALIDO;desde")) {
            ExcepcionServicioInformesOperativos e = assertThrows(ExcepcionServicioInformesOperativos.class,
                    () -> servidor.servicio().ocupacion(DIA, DIA, null));
            assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
            assertEquals("desde", e.detalle());
        }
    }

    @Test
    @DisplayName("CP-CU16-129: LISTAR_RECURSOS con OK;0 -> lista vacía")
    void listaDeRecursosVacia() throws Exception {
        try (ServidorSimuladoInformes servidor = new ServidorSimuladoInformes("OK;0")) {
            List<Recurso> recursos = servidor.servicio().listarRecursos();
            assertTrue(recursos.isEmpty());
        }
    }
}
