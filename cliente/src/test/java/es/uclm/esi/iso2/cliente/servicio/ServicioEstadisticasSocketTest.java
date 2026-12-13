package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas del servicio de CU11 por sockets contra un servidor simulado (DEC-131). */
class ServicioEstadisticasSocketTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    @Test
    @DisplayName("CP-CU11-50: solicitudes → envía la petición con el médico y lee las líneas")
    void solicitudes() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;1;1;TAC;1;2;3;4")) {
            List<LineaSolicitudesMedico> lineas = servidor.servicio().solicitudes("medico1", DESDE, HASTA, 1);

            assertEquals(List.of(new LineaSolicitudesMedico(1, "TAC", 1, 2, 3, 4)), lineas);
            assertEquals("ESTADISTICAS_SOLICITUDES;medico1;2026-12-01;2026-12-31;1", servidor.peticion());
        }
    }

    @Test
    @DisplayName("CP-CU11-51: esperas y recursos sin filtro → último campo vacío y líneas leídas")
    void esperasYRecursos() throws IOException {
        try (ServidorSimuladoEstadisticas servidor =
                     new ServidorSimuladoEstadisticas("OK;1;1;TAC;URGENTE;1;3;3;0;0;0;0;0;0")) {
            List<LineaEsperasMedico> lineas = servidor.servicio().esperas("medico1", DESDE, HASTA, null);

            assertEquals(new DatosEspera(1, 3, 3), lineas.get(0).hastaCita());
            assertEquals(Prioridad.URGENTE, lineas.get(0).prioridad());
            assertEquals("ESTADISTICAS_ESPERAS;medico1;2026-12-01;2026-12-31;", servidor.peticion());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;1;1;TAC 1;2;60")) {
            assertEquals(List.of(new LineaUsoRecurso(1, "TAC 1", 2, 60)),
                    servidor.servicio().recursos("medico1", DESDE, HASTA, null));
        }
    }

    @Test
    @DisplayName("CP-CU11-52: tipos de prueba del filtro con LISTAR_TIPOS_PRUEBA de CU13")
    void tiposDePrueba() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;1;1;TAC;30")) {
            List<TipoPrueba> tipos = servidor.servicio().listarTiposPrueba();

            assertEquals(1, tipos.size());
            assertEquals("LISTAR_TIPOS_PRUEBA", servidor.peticion());
        }
    }

    @Test
    @DisplayName("CP-CU11-53: error del servidor → excepción con el código y el campo")
    void errorDelServidor() throws IOException {
        try (ServidorSimuladoEstadisticas servidor =
                     new ServidorSimuladoEstadisticas("ERROR;CAMPO_NO_VALIDO;idTipoPrueba")) {
            ExcepcionServicioEstadisticas e = assertThrows(ExcepcionServicioEstadisticas.class,
                    () -> servidor.servicio().recursos("medico1", DESDE, HASTA, 99));

            assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
            assertEquals("idTipoPrueba", e.detalle());
        }
    }

    @Test
    @DisplayName("CP-CU11-54: servidor apagado / sin respuesta / respuesta mal formada → SIN_CONEXION / RESPUESTA_NO_VALIDA")
    void fallosDeConexion() throws IOException {
        ExcepcionServicioEstadisticas apagado = assertThrows(ExcepcionServicioEstadisticas.class,
                () -> ServidorSimuladoEstadisticas.servicioSinServidor().solicitudes("medico1", DESDE, HASTA, null));
        assertEquals(CodigoError.SIN_CONEXION, apagado.codigo());

        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas(null)) {
            ExcepcionServicioEstadisticas e = assertThrows(ExcepcionServicioEstadisticas.class,
                    () -> servidor.servicio().solicitudes("medico1", DESDE, HASTA, null));
            assertEquals(CodigoError.SIN_CONEXION, e.codigo());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;2;1;TAC")) {
            ExcepcionServicioEstadisticas e = assertThrows(ExcepcionServicioEstadisticas.class,
                    () -> servidor.servicio().solicitudes("medico1", DESDE, HASTA, null));
            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("RARO")) {
            ExcepcionServicioEstadisticas e = assertThrows(ExcepcionServicioEstadisticas.class,
                    () -> servidor.servicio().solicitudes("medico1", DESDE, HASTA, null));
            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
        }
    }

    @Test
    @DisplayName("CP-CU11-55: el servicio recuerda el host y el puerto")
    void hostYPuerto() {
        ServicioEstadisticasSocket servicio = new ServicioEstadisticasSocket("servidor", 6000);

        assertEquals("servidor", servicio.host());
        assertEquals(6000, servicio.puerto());
    }
}
