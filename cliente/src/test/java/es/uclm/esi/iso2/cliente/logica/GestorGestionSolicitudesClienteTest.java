package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ServicioGestionSolicitudesEnMemoria;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.*;

/**
 * Pruebas de la clase de control de CU08 en el cliente con el servicio en memoria, que tiene las
 * solicitudes de ejemplo de medico1: 1 pendiente, 2 citada, 3 realizada, y la 4, de otro médico.
 */
class GestorGestionSolicitudesClienteTest {

    private static final String MEDICO = "medico1";

    private ServicioGestionSolicitudesEnMemoria servicio;
    private GestorGestionSolicitudesCliente gestor;

    @BeforeEach
    void setUp() {
        servicio = ServicioGestionSolicitudesEnMemoria.conDatosDeEjemplo(MEDICO);
        gestor = new GestorGestionSolicitudesCliente(servicio, MEDICO);
    }

    @AfterEach
    void tearDown() {
        gestor = null;
        servicio = null;
    }

    @Test
    @DisplayName("GC-01 Sin filtros el médico ve solo sus solicitudes (RN-01, CA-02)")
    void buscarSinFiltros() {
        // Ejecutar
        ResultadoSolicitudes<List<Solicitud>> resultado = gestor.buscar("", null, "", "");
        // Comprobar
        assertAll(
                () -> assertTrue(resultado.exito()),
                () -> assertEquals(3, resultado.valor().size()),
                () -> assertTrue(resultado.valor().stream().allMatch(s -> s.idMedico().equals(MEDICO))));
    }

    @Test
    @DisplayName("GC-02 Si «Hasta» es anterior a «Desde» no se busca (FA-03)")
    void hastaAnteriorADesde() {
        // Ejecutar: valor límite, un día antes
        ResultadoSolicitudes<List<Solicitud>> resultado = gestor.buscar("", null, "10/12/2026", "09/12/2026");
        // Comprobar
        assertAll(
                () -> assertFalse(resultado.exito()),
                () -> assertEquals("hasta", resultado.campoConError()));
    }

    @Test
    @DisplayName("GC-03 «Desde» y «Hasta» pueden ser el mismo día")
    void hastaIgualADesde() {
        // Ejecutar: valor límite, el mismo día
        ResultadoSolicitudes<List<Solicitud>> resultado = gestor.buscar("", null, "10/12/2026", "10/12/2026");
        // Comprobar
        assertTrue(resultado.exito());
    }

    @Test
    @DisplayName("GC-04 Una fecha que no existe no es válida")
    void fechaQueNoExiste() {
        // Ejecutar: conjetura de errores, 31 de febrero
        ResultadoSolicitudes<List<Solicitud>> resultado = gestor.buscar("", null, "31/02/2026", "");
        // Comprobar
        assertAll(
                () -> assertFalse(resultado.exito()),
                () -> assertEquals("desde", resultado.campoConError()));
    }

    @Test
    @DisplayName("GC-05 Cancelar una solicitud pendiente la deja cancelada")
    void cancelarPendiente() {
        // Ejecutar
        ResultadoSolicitudes<Solicitud> resultado = gestor.cancelar(1);
        // Comprobar
        assertAll(
                () -> assertTrue(resultado.exito()),
                () -> assertEquals("Solicitud 1 cancelada.", resultado.mensaje()),
                () -> assertEquals(EstadoSolicitud.CANCELADA, resultado.valor().estado()));
    }

    @Test
    @DisplayName("GC-06 Cancelar una solicitud citada cancela también su cita (RN-04, CA-06)")
    void cancelarCitada() {
        // Ejecutar
        ResultadoSolicitudes<Solicitud> resultado = gestor.cancelar(2);
        // Comprobar
        Cita cita = servicio.cita(1).orElseThrow();
        assertAll(
                () -> assertTrue(resultado.exito()),
                () -> assertEquals(EstadoCita.CANCELADA, cita.estado()),
                () -> assertEquals(ProtocoloGestionSolicitudes.MOTIVO_CANCELACION, cita.motivoCancelacion()));
    }

    @Test
    @DisplayName("GC-07 Una solicitud realizada no se puede cancelar (RN-03, FA-06)")
    void cancelarRealizada() {
        // Ejecutar
        ResultadoSolicitudes<Solicitud> resultado = gestor.cancelar(3);
        // Comprobar
        assertAll(
                () -> assertFalse(resultado.exito()),
                () -> assertEquals("La solicitud no se puede cancelar: ya está realizada o cancelada.",
                        resultado.mensaje()));
    }

    @Test
    @DisplayName("GC-08 Si la cita ya ha empezado la solicitud no se cancela (FA-07)")
    void cancelarConCitaEmpezada() {
        // Preparar: solicitud citada con una cita que empezó hace una hora
        servicio.anadirCita(new Cita(10, "12345678Z", 1, 1, LocalDateTime.now().minusHours(1), 30,
                EstadoCita.PROGRAMADA, ""));
        servicio.anadirSolicitud(new Solicitud(10, "12345678Z", MEDICO, 1, "Dolor torácico", "Descartar neumonía",
                Prioridad.URGENTE, LocalDateTime.now().minusDays(2), EstadoSolicitud.CITADA, 10L));
        // Ejecutar
        ResultadoSolicitudes<Solicitud> resultado = gestor.cancelar(10);
        // Comprobar
        assertAll(
                () -> assertFalse(resultado.exito()),
                () -> assertEquals("No se ha podido cancelar la cita de la solicitud (ya ha empezado o no está "
                        + "programada), así que la solicitud no se ha cancelado.", resultado.mensaje()),
                () -> assertEquals(EstadoSolicitud.CITADA,
                        gestor.obtenerDetalle(10).valor().solicitud().estado()));
    }

    @Test
    @DisplayName("GC-09 La solicitud de otro médico no existe para este médico (FA-04)")
    void detalleDeOtroMedico() {
        // Ejecutar
        ResultadoSolicitudes<?> resultado = gestor.obtenerDetalle(4);
        // Comprobar
        assertAll(
                () -> assertFalse(resultado.exito()),
                () -> assertEquals("La solicitud no existe.", resultado.mensaje()));
    }
}
