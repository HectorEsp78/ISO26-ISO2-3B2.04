package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.ServicioGestionSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DetalleSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU08 (DEC-052, DEC-109 y DEC-124) sobre el controlador del cliente. */
class GestorGestionSolicitudesClientePruebasCU08Test {

    private static final String MEDICO = "medico1";
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 11, 9, 0);

    private ServicioFalso servicio;
    private GestorGestionSolicitudesCliente gestor;

    @BeforeEach
    void setUp() {
        servicio = new ServicioFalso();
        gestor = new GestorGestionSolicitudesCliente(servicio, MEDICO);
    }

    private static Solicitud solicitud(long id, EstadoSolicitud estado, Long idCita) {
        return new Solicitud(id, "12345678Z", MEDICO, 1, "Dolor torácico", "Descartar neumonía",
                Prioridad.URGENTE, FECHA, estado, idCita);
    }

    private static Cita cita(long id, int recurso) {
        return new Cita(id, "12345678Z", 1, recurso, FECHA.plusDays(2), 30, EstadoCita.PROGRAMADA, "");
    }

    @Test
    @DisplayName("CP-CU08-41: Cargar los tipos de prueba devuelve el catálogo sin mensaje (CEV-15)")
    void cp41CargarTipos() {
        servicio.tipos = List.of(new TipoPrueba(1, "Radiografía de tórax", 15));

        ResultadoSolicitudes<List<TipoPrueba>> resultado = gestor.cargarTiposPrueba();

        assertTrue(resultado.exito());
        assertEquals(servicio.tipos, resultado.valor());
        assertEquals("", resultado.mensaje());
    }

    @Test
    @DisplayName("CP-CU08-42: Buscar sin filtros usa el médico y un filtro vacío (CEV-16)")
    void cp42BuscarSinFiltros() {
        servicio.lista = List.of(solicitud(1, EstadoSolicitud.CITADA, 2L));

        ResultadoSolicitudes<List<Solicitud>> resultado = gestor.buscar(null, null, null, null);

        assertTrue(resultado.exito());
        assertEquals(servicio.lista, resultado.valor());
        assertEquals("", resultado.mensaje());
        assertEquals(MEDICO, servicio.ultimoMedico);
        assertEquals("", servicio.ultimoFiltro.dniPaciente());
        assertNull(servicio.ultimoFiltro.estado());
        assertNull(servicio.ultimoFiltro.desde());
        assertNull(servicio.ultimoFiltro.hasta());
    }

    @Test
    @DisplayName("CP-CU08-43: Buscar con filtros válidos normaliza DNI y fechas (CEV-17)")
    void cp43BuscarConFiltros() {
        servicio.lista = List.of();

        ResultadoSolicitudes<List<Solicitud>> resultado = gestor.buscar(" 12345678z ", EstadoSolicitud.CITADA,
                "01/12/2026", "31/12/2026");

        assertTrue(resultado.exito());
        assertEquals("No hay solicitudes que mostrar.", resultado.mensaje());
        assertEquals("12345678Z", servicio.ultimoFiltro.dniPaciente());
        assertEquals(EstadoSolicitud.CITADA, servicio.ultimoFiltro.estado());
        assertEquals(LocalDate.of(2026, 12, 1), servicio.ultimoFiltro.desde());
        assertEquals(LocalDate.of(2026, 12, 31), servicio.ultimoFiltro.hasta());
    }

    @Test
    @DisplayName("CP-CU08-44: Obtener el detalle devuelve la solicitud y su cita (CEV-18)")
    void cp44ObtenerDetalle() {
        solicitud(7, EstadoSolicitud.CITADA, 2L);
        servicio.detalle = new DetalleSolicitud(solicitud(7, EstadoSolicitud.CITADA, 2L),
                "Radiografía de tórax", cita(2, 1), "Sala de rayos X 1");

        ResultadoSolicitudes<DetalleSolicitud> resultado = gestor.obtenerDetalle(7);

        assertTrue(resultado.exito());
        assertEquals(servicio.detalle, resultado.valor());
        assertEquals("", resultado.mensaje());
        assertEquals(7L, servicio.ultimaSolicitud);
    }

    @Test
    @DisplayName("CP-CU08-45: Cancelar una solicitud devuelve el mensaje de confirmación (CEV-19)")
    void cp45Cancelar() {
        servicio.cancelada = solicitud(8, EstadoSolicitud.CANCELADA, null);

        ResultadoSolicitudes<Solicitud> resultado = gestor.cancelar(8);

        assertTrue(resultado.exito());
        assertEquals(servicio.cancelada, resultado.valor());
        assertEquals("Solicitud 8 cancelada.", resultado.mensaje());
    }

    @Test
    @DisplayName("CP-CU08-46: Solo son cancelables las solicitudes pendientes o citadas (CEV-20, RN-03)")
    void cp46EsCancelable() {
        assertTrue(gestor.esCancelable(solicitud(1, EstadoSolicitud.PENDIENTE_DE_CITAR, null)));
        assertTrue(gestor.esCancelable(solicitud(2, EstadoSolicitud.CITADA, 3L)));
        assertFalse(gestor.esCancelable(solicitud(3, EstadoSolicitud.REALIZADA, 4L)));
        assertFalse(gestor.esCancelable(solicitud(4, EstadoSolicitud.CANCELADA, null)));
        assertFalse(gestor.esCancelable(null));
    }

    @Test
    @DisplayName("CP-CU08-47: La confirmación sin cita solo pregunta por la solicitud (CEV-21)")
    void cp47ConfirmacionSinCita() {
        DetalleSolicitud detalle = DetalleSolicitud.sinCita(solicitud(1, EstadoSolicitud.PENDIENTE_DE_CITAR, null),
                "Radiografía de tórax");

        assertEquals("¿Seguro que quieres cancelar la solicitud 1?", gestor.confirmacionCancelar(detalle));
    }

    @Test
    @DisplayName("CP-CU08-48: La confirmación con cita añade fecha y motivo (CEV-22, RN-04)")
    void cp48ConfirmacionConCita() {
        DetalleSolicitud detalle = new DetalleSolicitud(solicitud(2, EstadoSolicitud.CITADA, 3L),
                "Radiografía de tórax", cita(3, 1), "Sala de rayos X 1");

        String texto = gestor.confirmacionCancelar(detalle);

        assertTrue(texto.contains("También se cancelará su cita del 13/12/2026 09:00"));
        assertTrue(texto.contains("«" + ProtocoloGestionSolicitudes.MOTIVO_CANCELACION + "»"));
    }

    @Test
    @DisplayName("CP-CU08-49: El texto de la cita sin cita es un guion (CEV-23)")
    void cp49TextoSinCita() {
        assertEquals("—", gestor.textoCita(
                DetalleSolicitud.sinCita(solicitud(1, EstadoSolicitud.PENDIENTE_DE_CITAR, null), "Tipo")));
    }

    @Test
    @DisplayName("CP-CU08-50: El texto de la cita incluye fecha, hora y recurso (CEV-24)")
    void cp50TextoConRecurso() {
        DetalleSolicitud detalle = new DetalleSolicitud(solicitud(2, EstadoSolicitud.CITADA, 3L), "Tipo",
                cita(3, 1), "Sala de rayos X 1");

        assertEquals("13/12/2026 09:00 · Sala de rayos X 1", gestor.textoCita(detalle));
    }

    @Test
    @DisplayName("CP-CU08-51: Si falta el nombre del recurso se muestra su identificador (CEV-25)")
    void cp51TextoConRecursoSinNombre() {
        DetalleSolicitud detalle = new DetalleSolicitud(solicitud(2, EstadoSolicitud.CITADA, 3L), "Tipo",
                cita(3, 2), "");

        assertEquals("13/12/2026 09:00 · recurso 2", gestor.textoCita(detalle));
    }

    @Test
    @DisplayName("CP-CU08-52: El gestor conserva el identificador del médico (CEV-26)")
    void cp52IdMedico() {
        assertEquals(MEDICO, gestor.idMedico());
    }

    @Test
    @DisplayName("CP-CU08-53: Un DNI no válido se marca sin llamar al servicio (CEI-26)")
    void cp53DniNoValido() {
        ResultadoSolicitudes<?> resultado = gestor.buscar("12345678A", null, "", "");

        assertFalse(resultado.exito());
        assertEquals(ProtocoloSolicitudes.CAMPO_DNI, resultado.campoConError());
        assertEquals(MensajesSolicitudes.mensajeDeCampo(CodigoError.CAMPO_NO_VALIDO,
                ProtocoloSolicitudes.CAMPO_DNI), resultado.mensaje());
        assertNull(servicio.ultimoFiltro);
    }

    @Test
    @DisplayName("CP-CU08-54: Una fecha «Desde» no válida se marca sin llamar al servicio (CEI-27)")
    void cp54DesdeNoValido() {
        ResultadoSolicitudes<?> resultado = gestor.buscar("", null, "31/02/2026", "");

        assertFalse(resultado.exito());
        assertEquals(ProtocoloSolicitudes.CAMPO_DESDE, resultado.campoConError());
        assertNull(servicio.ultimoFiltro);
    }

    @Test
    @DisplayName("CP-CU08-55: Una fecha «Hasta» no válida se marca sin llamar al servicio (CEI-28)")
    void cp55HastaNoValido() {
        ResultadoSolicitudes<?> resultado = gestor.buscar("", null, "", "2026-12-31");

        assertFalse(resultado.exito());
        assertEquals(ProtocoloSolicitudes.CAMPO_HASTA, resultado.campoConError());
        assertNull(servicio.ultimoFiltro);
    }

    @Test
    @DisplayName("CP-CU08-56: «Hasta» anterior a «Desde» se marca sin llamar al servicio (CEI-29)")
    void cp56HastaAnteriorADesde() {
        ResultadoSolicitudes<?> resultado = gestor.buscar("", null, "10/12/2026", "09/12/2026");

        assertFalse(resultado.exito());
        assertEquals(ProtocoloSolicitudes.CAMPO_HASTA, resultado.campoConError());
        assertNull(servicio.ultimoFiltro);
    }

    @Test
    @DisplayName("CP-CU08-57: Un error de campo del servidor marca el campo indicado (CEI-30)")
    void cp57ErrorDeCampo() {
        servicio.error = new ExcepcionServicioSolicitudes(CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloSolicitudes.CAMPO_ID, null);

        ResultadoSolicitudes<?> resultado = gestor.obtenerDetalle(9);

        assertFalse(resultado.exito());
        assertEquals(ProtocoloSolicitudes.CAMPO_ID, resultado.campoConError());
        assertEquals("Falta el campo obligatorio «Solicitud».", resultado.mensaje());
    }

    @Test
    @DisplayName("CP-CU08-58: Un error de negocio usa el mensaje de CU08 (CEI-31, FA-06)")
    void cp58ErrorDeNegocio() {
        servicio.error = new ExcepcionServicioSolicitudes(CodigoError.SOLICITUD_NO_MODIFICABLE);

        ResultadoSolicitudes<?> resultado = gestor.cancelar(10);

        assertFalse(resultado.exito());
        assertEquals("La solicitud no se puede cancelar: ya está realizada o cancelada.", resultado.mensaje());
        assertNull(resultado.campoConError());
    }

    @Test
    @DisplayName("CP-CU08-59: Sin conexión se devuelve un resultado sinConexion (CEI-32, FA-08)")
    void cp59SinConexion() {
        servicio.error = new ExcepcionServicioSolicitudes(CodigoError.SIN_CONEXION);

        ResultadoSolicitudes<?> resultado = gestor.cargarTiposPrueba();

        assertFalse(resultado.exito());
        assertTrue(resultado.sinConexion());
        assertEquals(MensajesGestionSolicitudes.mensaje(CodigoError.SIN_CONEXION), resultado.mensaje());
    }

    @Test
    @DisplayName("CP-CU08-60: Un error de catálogo se traduce a su mensaje (CEI-33)")
    void cp60ErrorDeCatalogo() {
        servicio.error = new ExcepcionServicioSolicitudes(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO);

        ResultadoSolicitudes<?> resultado = gestor.cargarTiposPrueba();

        assertFalse(resultado.exito());
        assertEquals("No existe ese tipo de prueba.", resultado.mensaje());
    }

    @Test
    @DisplayName("CP-CU08-61: Un campo obligatorio sin detalle usa el mensaje general (CEI-34)")
    void cp61ErrorDeCampoSinDetalle() {
        servicio.error = new ExcepcionServicioSolicitudes(CodigoError.CAMPO_OBLIGATORIO);

        ResultadoSolicitudes<?> resultado = gestor.obtenerDetalle(9);

        assertFalse(resultado.exito());
        assertNull(resultado.campoConError());
        assertEquals("Falta un campo obligatorio.", resultado.mensaje());
    }

    private static final class ServicioFalso implements ServicioGestionSolicitudes {

        private final List<String> llamadas = new ArrayList<>();
        private List<TipoPrueba> tipos = List.of();
        private List<Solicitud> lista = List.of();
        private DetalleSolicitud detalle;
        private Solicitud cancelada;
        private RuntimeException error;
        private String ultimoMedico;
        private FiltroSolicitudes ultimoFiltro;
        private long ultimaSolicitud;

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            throwSiHayError();
            llamadas.add("tipos");
            return tipos;
        }

        @Override
        public List<Solicitud> buscar(String idMedico, FiltroSolicitudes filtro) {
            throwSiHayError();
            ultimoMedico = idMedico;
            ultimoFiltro = filtro;
            llamadas.add("buscar");
            return lista;
        }

        @Override
        public DetalleSolicitud obtenerDetalle(String idMedico, long idSolicitud) {
            throwSiHayError();
            ultimaSolicitud = idSolicitud;
            llamadas.add("detalle|" + idSolicitud);
            return detalle;
        }

        @Override
        public Solicitud cancelar(String idMedico, long idSolicitud) {
            throwSiHayError();
            ultimaSolicitud = idSolicitud;
            llamadas.add("cancelar|" + idSolicitud);
            return cancelada;
        }

        private void throwSiHayError() {
            if (error != null) {
                throw error;
            }
        }
    }
}
