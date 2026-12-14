package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas del servicio de CU21 por sockets contra un servidor simulado (DEC-135). */
class ServicioEstadisticasGlobalesSocketTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    @Test
    @DisplayName("CP-CU21-37: envía la petición de cada una de las cuatro estadísticas y lee las líneas")
    void lasCuatroEstadisticas() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;1;1;TAC;1;2;3;4")) {
            List<LineaSolicitudesMedico> lineas = servidor.servicioGlobal().solicitudes(DESDE, HASTA, 1);

            assertEquals(List.of(new LineaSolicitudesMedico(1, "TAC", 1, 2, 3, 4)), lineas);
            assertEquals("ESTADISTICAS_GLOBALES_SOLICITUDES;2026-12-01;2026-12-31;1", servidor.peticion());
        }
        try (ServidorSimuladoEstadisticas servidor =
                     new ServidorSimuladoEstadisticas("OK;1;1;TAC;URGENTE;1;3;3;0;0;0;0;0;0")) {
            List<LineaEsperasMedico> lineas = servidor.servicioGlobal().esperas(DESDE, HASTA, null);

            assertEquals(new DatosEspera(1, 3, 3), lineas.get(0).hastaCita());
            assertEquals(Prioridad.URGENTE, lineas.get(0).prioridad());
            assertEquals("ESTADISTICAS_GLOBALES_ESPERAS;2026-12-01;2026-12-31;", servidor.peticion());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;1;1;TAC 1;2;60")) {
            assertEquals(List.of(new LineaUsoRecurso(1, "TAC 1", 2, 60)),
                    servidor.servicioGlobal().recursos(DESDE, HASTA, null));
            assertEquals("ESTADISTICAS_GLOBALES_RECURSOS;2026-12-01;2026-12-31;", servidor.peticion());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;1;medico1;1;2;3;4")) {
            assertEquals(List.of(new LineaUsoMedico("medico1", 1, 2, 3, 4)),
                    servidor.servicioGlobal().medicos(DESDE, HASTA, null));
            assertEquals("ESTADISTICAS_GLOBALES_MEDICOS;2026-12-01;2026-12-31;", servidor.peticion());
        }
    }

    @Test
    @DisplayName("CP-CU21-38: tipos de prueba del filtro con LISTAR_TIPOS_PRUEBA de CU13")
    void tiposDePrueba() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;1;1;TAC;30")) {
            List<TipoPrueba> tipos = servidor.servicioGlobal().listarTiposPrueba();

            assertEquals(1, tipos.size());
            assertEquals("LISTAR_TIPOS_PRUEBA", servidor.peticion());
        }
    }

    @Test
    @DisplayName("CP-CU21-39: error del servidor → excepción con el código y el campo")
    void errorDelServidor() throws IOException {
        try (ServidorSimuladoEstadisticas servidor =
                     new ServidorSimuladoEstadisticas("ERROR;CAMPO_NO_VALIDO;idTipoPrueba")) {
            ExcepcionServicioEstadisticas e = assertThrows(ExcepcionServicioEstadisticas.class,
                    () -> servidor.servicioGlobal().medicos(DESDE, HASTA, 99));

            assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
            assertEquals("idTipoPrueba", e.detalle());
        }
    }

    @Test
    @DisplayName("CP-CU21-40: servidor apagado / sin respuesta / respuesta mal formada → SIN_CONEXION / RESPUESTA_NO_VALIDA")
    void fallosDeConexion() throws IOException {
        ExcepcionServicioEstadisticas apagado = assertThrows(ExcepcionServicioEstadisticas.class,
                () -> ServidorSimuladoEstadisticas.servicioGlobalSinServidor().solicitudes(DESDE, HASTA, null));
        assertEquals(CodigoError.SIN_CONEXION, apagado.codigo());

        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas(null)) {
            ExcepcionServicioEstadisticas e = assertThrows(ExcepcionServicioEstadisticas.class,
                    () -> servidor.servicioGlobal().medicos(DESDE, HASTA, null));
            assertEquals(CodigoError.SIN_CONEXION, e.codigo());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;2;medico1;1;2;3;4")) {
            ExcepcionServicioEstadisticas e = assertThrows(ExcepcionServicioEstadisticas.class,
                    () -> servidor.servicioGlobal().medicos(DESDE, HASTA, null));
            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("RARO")) {
            ExcepcionServicioEstadisticas e = assertThrows(ExcepcionServicioEstadisticas.class,
                    () -> servidor.servicioGlobal().solicitudes(DESDE, HASTA, null));
            assertEquals(CodigoError.RESPUESTA_NO_VALIDA, e.codigo());
        }
        ServicioEstadisticasGlobalesSocket servicio = new ServicioEstadisticasGlobalesSocket("servidor", 6000);
        assertEquals("servidor", servicio.host());
        assertEquals(6000, servicio.puerto());
    }
}
