package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.uclm.esi.iso2.comun.dominio.DatosEventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaService;
import es.uclm.esi.iso2.servidor.auditoria.ResolutorPacienteAuditoria;
import es.uclm.esi.iso2.servidor.roles.RolesPermisosException;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ManejadorPeticionesAuditoriaTest {

    private static final String DNI = "12345678Z";
    private static final String PACIENTE = DNI + ";CMCM000000000001;Ana;P��rez;1990-01-01;MUJER;"
            + "600111222;;;";

    private ServicioFalso auditoria;
    private ManejadorPeticiones manejador;
    private String respuesta;
    private String respuestaLogin;

    @BeforeEach
    void preparar() {
        auditoria = new ServicioFalso();
        manejador = new ManejadorPeticiones();
        respuesta = "OK;1";
        respuestaLogin = "OK;token;admin1;ADMINISTRADOR";
        manejador.registrar("ALTA_PACIENTE", argumentos -> respuesta);
        manejador.registrar(ProtocoloAcceso.INICIAR_SESION, argumentos -> respuestaLogin);
        manejador.exigirSesion(token -> new Sesion(token, "admin1", Rol.ADMINISTRADOR),
                Set.of(Protocolo.PING, ProtocoloAcceso.INICIAR_SESION));
        manejador.configurarAuditoria(auditoria, null);
    }

    private String conSesion(String peticion) {
        return manejador.atender("SESION;token;" + peticion);
    }

    @Test
    void unaOperacionCorrectaSeAuditaDespuesDeEjecutarse() {
        assertEquals("OK;1", conSesion("ALTA_PACIENTE;" + PACIENTE));
        DatosEventoAuditoria datos = auditoria.datos.get(0);
        assertEquals("admin1", datos.idUsuario());
        assertEquals(Rol.ADMINISTRADOR, datos.rol());
        assertEquals("ALTA_PACIENTE", datos.operacion());
        assertEquals("CU12", datos.modulo());
        assertEquals("PACIENTE", datos.entidad());
        assertEquals("", datos.idEntidad());
        assertEquals(DNI, datos.paciente());
        assertEquals(ResultadoEvento.EXITO, datos.resultado());
        assertEquals("", datos.motivo());
        assertEquals("", datos.detalle());
        assertEquals(false, datos.accesoClinico());
    }

    @Test
    void unaOperacionDenegadaPorPermisosSeAuditaComoDenegado() {
        manejador.exigirPermisos((sesion, operacion) -> {
            if (operacion.equals("ALTA_PACIENTE")) {
                throw new RolesPermisosException(CodigoError.ACCESO_DENEGADO, "GESTIONAR_PACIENTES");
            }
        });
        assertEquals("ERROR;ACCESO_DENEGADO;GESTIONAR_PACIENTES",
                conSesion("ALTA_PACIENTE;" + PACIENTE));
        DatosEventoAuditoria datos = auditoria.datos.get(0);
        assertEquals("admin1", datos.idUsuario());
        assertEquals(Rol.ADMINISTRADOR, datos.rol());
        assertEquals("ALTA_PACIENTE", datos.operacion());
        assertEquals("CU12", datos.modulo());
        assertEquals(ResultadoEvento.DENEGADO, datos.resultado());
        assertEquals("ACCESO_DENEGADO", datos.motivo());
        assertEquals("GESTIONAR_PACIENTES", datos.detalle());
    }

    @Test
    void unaOperacionFallidaGuardaElCodigoYElCampo() {
        respuesta = "ERROR;PACIENTE_NO_ENCONTRADO;dni";
        assertEquals(respuesta, conSesion("ALTA_PACIENTE;" + PACIENTE));
        DatosEventoAuditoria datos = auditoria.datos.get(0);
        assertEquals(ResultadoEvento.FALLO, datos.resultado());
        assertEquals("PACIENTE_NO_ENCONTRADO", datos.motivo());
        assertEquals("dni", datos.detalle());
    }

    @Test
    void elIdentificadorDeEntidadSoloSeTomaSiEsNumerico() {
        manejador.registrar("CANCELAR_CITA", argumentos -> "OK");
        conSesion("CANCELAR_CITA;42;");
        assertEquals("42", auditoria.datos.get(0).idEntidad());

        manejador.registrar("REPROGRAMAR_CITA", argumentos -> "OK");
        conSesion("REPROGRAMAR_CITA;abc;");
        assertEquals("", auditoria.datos.get(1).idEntidad());
    }

    @Test
    void elPacientePuedeSalirDeSuIndiceODeLaResolucion() {
        manejador.registrar("CONFIRMAR_CITA", argumentos -> "OK");
        conSesion("CONFIRMAR_CITA;9;" + DNI);
        assertEquals(DNI, auditoria.datos.get(0).paciente());

        manejador.registrar("REGISTRAR_PRUEBA", argumentos -> "OK");
        manejador.configurarAuditoria(auditoria, new ResolutorPacienteAuditoria(null, null, null) {
            @Override
            public String resolver(String entidad, String idEntidad) {
                return "87654321X";
            }
        });
        conSesion("REGISTRAR_PRUEBA;;");
        assertEquals("87654321X", auditoria.datos.get(1).paciente());
    }

    @Test
    void unFalloDeAuditoriaNoCambiaLaRespuesta() {
        auditoria.error = new RuntimeException("sin base de datos");
        assertEquals("OK;1", conSesion("ALTA_PACIENTE;" + PACIENTE));
    }

    @Test
    void unInicioDeSesionCorrectoNoSeAudita() {
        assertEquals(respuestaLogin, manejador.atender("INICIAR_SESION;admin1;clave"));
        assertEquals(List.of(), auditoria.datos);
    }

    @Test
    void unInicioDeSesionFallidoSeAuditaSinGuardarLaContrasena() {
        respuestaLogin = "ERROR;CREDENCIALES_INCORRECTAS";
        assertEquals(respuestaLogin, manejador.atender("INICIAR_SESION;nadie;secreto"));
        DatosEventoAuditoria datos = auditoria.datos.get(0);
        assertEquals("nadie", datos.idUsuario());
        assertEquals(Rol.DESCONOCIDO, datos.rol());
        assertEquals("INICIAR_SESION", datos.operacion());
        assertEquals("CU23", datos.modulo());
        assertEquals(ResultadoEvento.FALLO, datos.resultado());
        assertEquals("CREDENCIALES_INCORRECTAS", datos.motivo());
        assertEquals("", datos.detalle());
    }

    @Test
    void unaOperacionNoAuditadaNoLlamaAlServicio() {
        manejador.registrar("PING_EXTRA", argumentos -> "OK");
        conSesion("PING_EXTRA");
        assertEquals(List.of(), auditoria.datos);
    }

    @Test
    void unaRespuestaNulaNoRompeLaAuditoria() {
        respuesta = null;
        assertNull(conSesion("ALTA_PACIENTE;" + PACIENTE));
        assertEquals(ResultadoEvento.FALLO, auditoria.datos.get(0).resultado());
        assertEquals("RESPUESTA_NO_VALIDA", auditoria.datos.get(0).motivo());
    }

    private static final class ServicioFalso implements IAuditoriaService {

        private final List<DatosEventoAuditoria> datos = new ArrayList<>();
        private RuntimeException error;

        @Override
        public long registrar(DatosEventoAuditoria datos) {
            if (error != null) {
                throw error;
            }
            this.datos.add(datos);
            return this.datos.size();
        }

        @Override
        public PaginaEventos consultar(Sesion sesion, FiltroAuditoria filtro, int pagina, int tamano) {
            throw new UnsupportedOperationException();
        }

        @Override
        public EventoAuditoria obtener(Sesion sesion, long idEvento) {
            throw new UnsupportedOperationException();
        }
    }
}
