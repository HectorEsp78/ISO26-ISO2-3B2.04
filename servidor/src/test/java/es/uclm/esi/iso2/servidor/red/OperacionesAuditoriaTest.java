package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.dominio.DatosEventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaException;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OperacionesAuditoriaTest {

    private static final EventoAuditoria EVENTO = new EventoAuditoria(7,
            LocalDateTime.of(2026, 12, 15, 10, 0), "admin1", Rol.ADMINISTRADOR,
            "CONSULTAR_HISTORIAL", "Consulta de historial", "CU03", "PACIENTE", "1",
            "12345678Z", ResultadoEvento.EXITO, "", "", true);

    private ServicioFalso servicio;
    private ManejadorPeticiones manejador;
    private Sesion sesion;

    @BeforeEach
    void preparar() {
        servicio = new ServicioFalso();
        sesion = new Sesion("token", "admin1", Rol.ADMINISTRADOR);
        manejador = new ManejadorPeticiones();
        OperacionesAuditoria.registrar(manejador, servicio);
        manejador.exigirSesion(token -> token.equals(sesion.token()) ? sesion : null, Set.of(Protocolo.PING));
    }

    private String atender(String peticion) {
        return manejador.atender("SESION;" + sesion.token() + ";" + peticion);
    }

    @Test
    void consultarActividadesPasaFiltrosPaginaYTipo() {
        String respuesta = atender("CONSULTAR_ACTIVIDADES;2026-01-01;2026-12-31;admin1;"
                + "CONSULTAR_HISTORIAL;12345678Z;EXITO;2;10");
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals("OK", campos.get(0));
        PaginaEventos pagina = ProtocoloAuditoria.paginaDesdeCampos(campos.subList(1, campos.size()));
        assertEquals(1, pagina.total());
        assertEquals(2, pagina.pagina());
        assertEquals(EVENTO, pagina.eventos().get(0));
        assertEquals(TipoAuditoria.ACTIVIDADES, servicio.filtro.tipo());
        assertEquals("CONSULTAR_HISTORIAL", servicio.filtro.operacion());
        assertEquals("12345678Z", servicio.filtro.paciente());
        assertEquals(ResultadoEvento.EXITO, servicio.filtro.resultado());
        assertEquals(sesion, servicio.sesion);
    }

    @Test
    void consultarAccesosClinicosCambiaElTipo() {
        assertEquals("OK", Protocolo.descomponer(atender("CONSULTAR_ACCESOS_CLINICOS;2026-01-01;"
                + "2026-12-31;;CU03;;;1;10")).get(0));
        assertEquals(TipoAuditoria.ACCESOS_CLINICOS, servicio.filtro.tipo());
        assertEquals("CU03", servicio.filtro.modulo());
    }

    @Test
    void unUsuarioSinPermisoRecibeAccesoDenegado() {
        sesion = new Sesion("token", "medico1", Rol.MEDICO);
        assertEquals("ERROR;ACCESO_DENEGADO",
                atender("CONSULTAR_ACTIVIDADES;2026-01-01;2026-12-31;;;;;1;10"));
        assertEquals("ERROR;ACCESO_DENEGADO", atender("OBTENER_EVENTO;7"));
    }

    @Test
    void obtenerDevuelveElEventoConSusCatorceCampos() {
        String respuesta = atender("OBTENER_EVENTO;7");
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(15, campos.size());
        assertEquals(EVENTO, ProtocoloAuditoria.eventoDesdeCampos(campos, 1));
    }

    @Test
    void obtenerValidaElIdentificador() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idEvento", atender("OBTENER_EVENTO; "));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idEvento", atender("OBTENER_EVENTO;abc"));
        assertEquals("ERROR;EVENTO_NO_ENCONTRADO", atender("OBTENER_EVENTO;99"));
        assertEquals("ERROR;PETICION_NO_VALIDA", atender("OBTENER_EVENTO"));
        assertEquals("ERROR;PETICION_NO_VALIDA", atender("OBTENER_EVENTO;1;2"));
    }

    @Test
    void unaConsultaMalFormadaSeRespondeComoPeticionNoValida() {
        assertEquals("ERROR;PETICION_NO_VALIDA", atender("CONSULTAR_ACTIVIDADES;2026-01-01"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;desde",
                atender("CONSULTAR_ACTIVIDADES;2026-13-01;2026-12-31;;;;;1;10"));
    }

    @Test
    void sinSesionNoSeLlegaAlServicio() {
        assertEquals("ERROR;SESION_NO_VALIDA", manejador.atender("CONSULTAR_ACTIVIDADES;"
                + "2026-01-01;2026-12-31;;;;;1;10"));
    }

    private static final class ServicioFalso implements IAuditoriaService {

        private Sesion sesion;
        private FiltroAuditoria filtro;

        @Override
        public long registrar(DatosEventoAuditoria datos) {
            return 1;
        }

        @Override
        public PaginaEventos consultar(Sesion sesion, FiltroAuditoria filtro, int pagina, int tamano) {
            if (sesion == null || sesion.rol() != Rol.ADMINISTRADOR) {
                throw new AuditoriaException(CodigoError.ACCESO_DENEGADO);
            }
            this.sesion = sesion;
            this.filtro = filtro;
            return new PaginaEventos(List.of(EVENTO), 1, pagina, tamano);
        }

        @Override
        public EventoAuditoria obtener(Sesion sesion, long idEvento) {
            if (sesion == null || sesion.rol() != Rol.ADMINISTRADOR) {
                throw new AuditoriaException(CodigoError.ACCESO_DENEGADO);
            }
            if (idEvento == 99) {
                throw new AuditoriaException(CodigoError.EVENTO_NO_ENCONTRADO);
            }
            return EVENTO;
        }
    }
}
