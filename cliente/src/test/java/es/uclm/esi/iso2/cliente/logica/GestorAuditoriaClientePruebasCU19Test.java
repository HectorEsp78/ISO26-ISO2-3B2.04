package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioAuditoria;
import es.uclm.esi.iso2.cliente.servicio.IServicioAuditoria;
import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU19 (DEC-052 y DEC-096): gestor, mensajes y formatos del cliente.
 * El caso desactivado falla por el defecto que indica; al corregirlo hay que quitar {@code @Disabled}.
 */
class GestorAuditoriaClientePruebasCU19Test {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 10);
    private static final EventoAuditoria EVENTO = new EventoAuditoria(7, LocalDateTime.of(2026, 12, 10, 9, 0),
            "medico1", Rol.MEDICO, "CREAR_SOLICITUD", "", "CU06", "SOLICITUD", "1", "12345678Z",
            ResultadoEvento.EXITO, "", "", true);

    private ServicioFalso servicio;
    private GestorAuditoriaCliente gestor;

    /** Devuelve una página con un evento, o lanza el error preparado. */
    private static class ServicioFalso implements IServicioAuditoria {

        private CodigoError error;
        private int llamadas;

        @Override
        public PaginaEventos consultar(FiltroAuditoria filtros, int pagina, int tamano) {
            llamadas++;
            if (error != null) {
                throw new ExcepcionServicioAuditoria(error);
            }
            return new PaginaEventos(List.of(EVENTO), 1, pagina, tamano);
        }

        @Override
        public EventoAuditoria obtener(long idEvento) {
            return EVENTO;
        }
    }

    @BeforeEach
    void preparar() {
        servicio = new ServicioFalso();
        gestor = new GestorAuditoriaCliente(servicio);
    }

    private static FiltroAuditoria filtro(LocalDate hasta, String usuario, String paciente) {
        return new FiltroAuditoria(DESDE, hasta, usuario, "", "", paciente, null, TipoAuditoria.ACTIVIDADES);
    }

    @Test
    @DisplayName("CP-CU19-107: hasta igual que desde y un usuario de 20 caracteres llegan al servicio")
    void limitesValidos() {
        // Ejecutar
        ResultadoAuditoria<PaginaEventos> resultado = gestor.consultar(filtro(DESDE, "u".repeat(20), ""), 1);
        // Comprobar
        assertTrue(resultado.exito());
        assertEquals(1, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU19-108: hasta un día antes que desde señala «Hasta» y no llama al servicio (FA-02)")
    void hastaUnDiaAntes() {
        // Ejecutar
        ResultadoAuditoria<PaginaEventos> resultado = gestor.consultar(filtro(DESDE.minusDays(1), "", ""), 1);
        // Comprobar
        assertFalse(resultado.exito());
        assertEquals(Optional.of("hasta"), resultado.campo());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU19-109: con un solo evento, el mensaje va en singular")
    void unSoloEvento() {
        // Ejecutar
        ResultadoAuditoria<PaginaEventos> resultado = gestor.consultar(filtro(DESDE, "", ""), 1);
        // Comprobar
        assertEquals("1 evento.", resultado.mensaje());
    }

    @Test
    @DisplayName("CP-CU19-110: cada error de CU19 tiene su propio mensaje")
    void mensajesDeError() {
        // Ejecutar
        String denegado = MensajesAuditoria.mensaje(CodigoError.ACCESO_DENEGADO, null);
        String evento = MensajesAuditoria.mensaje(CodigoError.EVENTO_NO_ENCONTRADO, null);
        String paciente = MensajesAuditoria.mensaje(CodigoError.PACIENTE_NO_ENCONTRADO, null);
        String sesion = MensajesAuditoria.mensaje(CodigoError.SESION_NO_VALIDA, null);
        // Comprobar: Set.of falla si hay dos iguales
        Set<String> mensajes = assertDoesNotThrow(() -> Set.of(denegado, evento, paciente, sesion));
        assertFalse(mensajes.contains(""));
    }

    @Test
    @Disabled("DEF-CU19-07: si el paciente no existe, no se marca el filtro «Paciente»")
    @DisplayName("CP-CU19-111: si el paciente no existe, se señala el filtro «Paciente» (FA-03)")
    void pacienteInexistente() {
        // Preparar
        servicio.error = CodigoError.PACIENTE_NO_ENCONTRADO;
        // Ejecutar
        ResultadoAuditoria<PaginaEventos> resultado = gestor.consultar(filtro(DESDE, "", "99999999R"), 1);
        // Comprobar
        assertEquals(Optional.of("paciente"), resultado.campo());
    }

    @Test
    @DisplayName("CP-CU19-112: 29/02/2028 es una fecha válida y 30/02/2026 no")
    void fechasDeFebrero() {
        // Ejecutar
        Optional<LocalDate> bisiesto = FormatosAuditoria.fecha("29/02/2028");
        Optional<LocalDate> inexistente = FormatosAuditoria.fecha("30/02/2026");
        // Comprobar
        assertEquals(Optional.of(LocalDate.of(2028, 2, 29)), bisiesto);
        assertEquals(Optional.empty(), inexistente);
    }
}
