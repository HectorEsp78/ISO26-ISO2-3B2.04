package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioAuditoria;
import es.uclm.esi.iso2.cliente.servicio.IServicioAuditoria;
import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GestorAuditoriaClienteTest {

    private static final EventoAuditoria EVENTO = new EventoAuditoria(7,
            LocalDateTime.of(2026, 12, 15, 10, 0), "admin1", Rol.ADMINISTRADOR,
            "CONSULTAR_HISTORIAL", "Consulta de historial", "CU03", "HISTORIAL", "1",
            "12345678Z", ResultadoEvento.EXITO, "", "", true);

    private static FiltroAuditoria filtro() {
        return new FiltroAuditoria(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                "admin1", "", "", "", null, TipoAuditoria.ACTIVIDADES);
    }

    private static final class ServicioFalso implements IServicioAuditoria {

        private PaginaEventos pagina = PaginaEventos.vacia(1, 50);
        private EventoAuditoria evento = EVENTO;
        private ExcepcionServicioAuditoria fallo;
        private int consultas;
        private int obtenciones;
        private FiltroAuditoria filtro;
        private int paginaPedida;
        private int tamanoPedido;
        private long idPedido;

        @Override
        public PaginaEventos consultar(FiltroAuditoria filtros, int pagina, int tamano) {
            consultas++;
            this.filtro = filtros;
            this.paginaPedida = pagina;
            this.tamanoPedido = tamano;
            if (fallo != null) {
                throw fallo;
            }
            return this.pagina;
        }

        @Override
        public EventoAuditoria obtener(long idEvento) {
            obtenciones++;
            this.idPedido = idEvento;
            if (fallo != null) {
                throw fallo;
            }
            return evento;
        }
    }

    @Test
    @DisplayName("CP-CU19-54: los filtros no válidos no llegan al servicio")
    void validacion() {
        ServicioFalso servicio = new ServicioFalso();
        GestorAuditoriaCliente gestor = new GestorAuditoriaCliente(servicio);

        ResultadoAuditoria<PaginaEventos> sinDesde = gestor.consultar(new FiltroAuditoria(null,
                LocalDate.of(2026, 12, 31), "", "", "", "", null, TipoAuditoria.ACTIVIDADES), 1);
        assertEquals(ProtocoloAuditoria.CAMPO_DESDE, sinDesde.campoConError());
        assertEquals(CodigoError.CAMPO_OBLIGATORIO.name(), tipo(sinDesde));

        ResultadoAuditoria<PaginaEventos> sinHasta = gestor.consultar(new FiltroAuditoria(
                LocalDate.of(2026, 1, 1), null, "", "", "", "", null, TipoAuditoria.ACTIVIDADES), 1);
        assertEquals(ProtocoloAuditoria.CAMPO_HASTA, sinHasta.campoConError());

        ResultadoAuditoria<PaginaEventos> invertido = gestor.consultar(new FiltroAuditoria(
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1), "", "", "", "", null,
                TipoAuditoria.ACTIVIDADES), 1);
        assertEquals(CodigoError.CAMPO_NO_VALIDO.name(), tipo(invertido));

        ResultadoAuditoria<PaginaEventos> usuarioLargo = gestor.consultar(new FiltroAuditoria(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), "u".repeat(21), "", "", "", null,
                TipoAuditoria.ACTIVIDADES), 1);
        assertEquals(ProtocoloAuditoria.CAMPO_USUARIO, usuarioLargo.campoConError());

        ResultadoAuditoria<PaginaEventos> paginaCero = gestor.consultar(filtro(), 0);
        assertEquals(ProtocoloAuditoria.CAMPO_PAGINA, paginaCero.campoConError());
        assertEquals(0, servicio.consultas);
        assertEquals(0, servicio.obtenciones);
    }

    private static String tipo(ResultadoAuditoria<?> resultado) {
        if (resultado.mensaje().contains("obligatorio")) {
            return CodigoError.CAMPO_OBLIGATORIO.name();
        }
        return CodigoError.CAMPO_NO_VALIDO.name();
    }

    @Test
    @DisplayName("CP-CU19-55: una consulta correcta pide la página 1 con tamaño 50 y devuelve el total")
    void consultaCorrecta() {
        ServicioFalso servicio = new ServicioFalso();
        servicio.pagina = new PaginaEventos(List.of(EVENTO, EVENTO), 51, 1, 50);
        GestorAuditoriaCliente gestor = new GestorAuditoriaCliente(servicio);
        FiltroAuditoria filtro = filtro();

        ResultadoAuditoria<PaginaEventos> resultado = gestor.consultar(filtro, 1);

        assertTrue(resultado.exito());
        assertEquals(51, resultado.valor().total());
        assertEquals("51 eventos.", resultado.mensaje());
        assertEquals(1, servicio.paginaPedida);
        assertEquals(50, servicio.tamanoPedido);
        assertEquals(filtro, servicio.filtro);
    }

    @Test
    @DisplayName("CP-CU19-56: una página vacía se informa como éxito sin eventos")
    void paginaVacia() {
        ServicioFalso servicio = new ServicioFalso();
        servicio.pagina = PaginaEventos.vacia(2, 50);
        GestorAuditoriaCliente gestor = new GestorAuditoriaCliente(servicio);

        ResultadoAuditoria<PaginaEventos> resultado = gestor.consultar(filtro(), 2);

        assertTrue(resultado.exito());
        assertEquals(0, resultado.valor().eventos().size());
        assertEquals(MensajesAuditoria.SIN_EVENTOS, resultado.mensaje());
        assertEquals(2, servicio.paginaPedida);
    }

    @Test
    @DisplayName("CP-CU19-57: un fallo de conexión se marca como tal y no se pierde el filtro")
    void sinConexion() {
        ServicioFalso servicio = new ServicioFalso();
        servicio.fallo = new ExcepcionServicioAuditoria(CodigoError.SIN_CONEXION);
        GestorAuditoriaCliente gestor = new GestorAuditoriaCliente(servicio);
        FiltroAuditoria filtro = filtro();

        ResultadoAuditoria<PaginaEventos> resultado = gestor.consultar(filtro, 1);

        assertFalse(resultado.exito());
        assertTrue(resultado.sinConexion());
        assertFalse(resultado.campo().isPresent());
        assertEquals(MensajesAuditoria.mensaje(CodigoError.SIN_CONEXION, null), resultado.mensaje());
        assertEquals(filtro, servicio.filtro);
    }

    @Test
    @DisplayName("CP-CU19-58: el detalle devuelve el evento y distingue id, evento y campo no válidos")
    void detalle() {
        ServicioFalso servicio = new ServicioFalso();
        GestorAuditoriaCliente gestor = new GestorAuditoriaCliente(servicio);

        ResultadoAuditoria<EventoAuditoria> correcto = gestor.obtener(7);
        assertTrue(correcto.exito());
        assertEquals(EVENTO, correcto.valor());
        assertEquals(7, servicio.idPedido);

        ResultadoAuditoria<EventoAuditoria> idInvalido = gestor.obtener(0);
        assertEquals(ProtocoloAuditoria.CAMPO_ID_EVENTO, idInvalido.campoConError());
        assertEquals(1, servicio.obtenciones);

        servicio.fallo = new ExcepcionServicioAuditoria(CodigoError.EVENTO_NO_ENCONTRADO);
        ResultadoAuditoria<EventoAuditoria> noExiste = gestor.obtener(99);
        assertFalse(noExiste.exito());
        assertEquals(MensajesAuditoria.EVENTO_NO_ENCONTRADO, noExiste.mensaje());

        servicio.fallo = new ExcepcionServicioAuditoria(CodigoError.CAMPO_NO_VALIDO,
                ProtocoloAuditoria.CAMPO_DESDE, null);
        ResultadoAuditoria<EventoAuditoria> campo = gestor.obtener(99);
        assertEquals(ProtocoloAuditoria.CAMPO_DESDE, campo.campoConError());
    }

    @Test
    @DisplayName("Los filtros por defecto abarcan los últimos 30 días")
    void filtrosPorDefecto() {
        GestorAuditoriaCliente gestor = new GestorAuditoriaCliente(new ServicioFalso());
        FiltroAuditoria filtro = gestor.filtrosPorDefecto(LocalDate.of(2026, 12, 15));

        assertEquals(LocalDate.of(2026, 11, 15), filtro.desde());
        assertEquals(LocalDate.of(2026, 12, 15), filtro.hasta());
        assertEquals(TipoAuditoria.ACTIVIDADES, filtro.tipo());
    }
}
