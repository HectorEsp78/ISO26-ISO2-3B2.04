package es.uclm.esi.iso2.servidor.notificaciones;

import static es.uclm.esi.iso2.servidor.notificaciones.BaseDatosNotificaciones.AHORA;
import static es.uclm.esi.iso2.servidor.notificaciones.BaseDatosNotificaciones.DE_BAJA;
import static es.uclm.esi.iso2.servidor.notificaciones.BaseDatosNotificaciones.NO_EXISTE;
import static es.uclm.esi.iso2.servidor.notificaciones.BaseDatosNotificaciones.OTRO_PACIENTE;
import static es.uclm.esi.iso2.servidor.notificaciones.BaseDatosNotificaciones.PACIENTE;
import static es.uclm.esi.iso2.servidor.notificaciones.BaseDatosNotificaciones.PREPARACION_RESONANCIA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloNotificaciones;
import es.uclm.esi.iso2.servidor.citas.CitaDAO;
import es.uclm.esi.iso2.servidor.citas.CitaService;
import es.uclm.esi.iso2.servidor.notificaciones.BaseDatosNotificaciones.CanalDePrueba;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.red.ManejadorPeticiones;
import es.uclm.esi.iso2.servidor.red.OperacionesNotificaciones;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebasDAO;
import es.uclm.esi.iso2.servidor.solicitudes.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas cruzadas del CU02 en el servidor (DEC-052, DEC-096), diseñadas con la skill
 * {@code pruebas-cu}: clases de equivalencia, valores límite y combinación Each Use con aislamiento
 * de inválidas. Casos {@code CP-CU02-01..08}, {@code CP-CU02-11..27} y {@code CP-CU02-29} (red).
 */
class NotificacionServicePruebasCU02Test {

    private FabricaConexiones conexiones;
    private NotificacionDAO dao;
    private CanalDePrueba canal;
    private NotificacionService servicio;

    @BeforeEach
    void setUp() {
        conexiones = BaseDatosNotificaciones.nueva();
        dao = new NotificacionDAO(conexiones);
        canal = new CanalDePrueba();
        servicio = crearServicio(BaseDatosNotificaciones.RELOJ,
                new CatalogoPruebas(new CatalogoPruebasDAO(conexiones)));
    }

    private NotificacionService crearServicio(Clock reloj, ICatalogoPruebas catalogo) {
        return new NotificacionService(dao,
                new CitaService(new CitaDAO(conexiones), BaseDatosNotificaciones.PACIENTES, reloj),
                catalogo, BaseDatosNotificaciones.PACIENTES, canal, reloj);
    }

    private Notificacion buscarUnica(TipoNotificacion tipo, long idOrigen) {
        return dao.buscarPorOrigen(tipo, idOrigen).orElseThrow();
    }

    // ============================================================ Flujo 6.1: avisarInformeDisponible

    @Test
    @DisplayName("CP-CU02-01: Aviso de informe a paciente activo normaliza DNI, envía y guarda ENVIADA sin datos clínicos (RN-08, CA-01)")
    void cp01AvisarInformeDisponibleNominal() {
        servicio.avisarInformeDisponible(" " + PACIENTE.toLowerCase() + " ", 7);

        Notificacion n = buscarUnica(TipoNotificacion.INFORME_DISPONIBLE, 7);
        assertEquals(PACIENTE, n.dniPaciente());
        assertEquals(EstadoNotificacion.ENVIADA, n.estado());
        assertEquals(1, n.intentos());
        assertEquals(AHORA, n.fechaEnvio());
        assertNull(n.fechaLectura());
        assertFalse(n.mensaje().toLowerCase().contains("hallazgos"));
        assertEquals(1, canal.enviadas.size());
    }

    @ParameterizedTest(name = "CP-CU02-11: avisarInformeDisponible con DNI vacío/nulo [{0}] -> CAMPO_OBLIGATORIO (dni)")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("CP-CU02-11: Aviso de informe con DNI nulo o vacío lanza CAMPO_OBLIGATORIO (CEI-1)")
    void cp11AvisarInformeDniObligatorio(String dni) {
        NotificacionException ex = assertThrows(NotificacionException.class,
                () -> servicio.avisarInformeDisponible(dni, 7));

        assertEquals(CodigoError.CAMPO_OBLIGATORIO, ex.codigo());
        assertEquals(ProtocoloNotificaciones.CAMPO_DNI, ex.detalle());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.INFORME_DISPONIBLE, 7).isEmpty());
        assertEquals(0, canal.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-12: Aviso de informe a paciente inexistente lanza PACIENTE_NO_ENCONTRADO (CEI-2, FA-01)")
    void cp12AvisarInformePacienteInexistente() {
        NotificacionException ex = assertThrows(NotificacionException.class,
                () -> servicio.avisarInformeDisponible(NO_EXISTE, 7));

        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, ex.codigo());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.INFORME_DISPONIBLE, 7).isEmpty());
        assertEquals(0, canal.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-13: Aviso de informe a paciente de baja lanza PACIENTE_DE_BAJA (CEI-3, RN-01, FA-01)")
    void cp13AvisarInformePacienteDeBaja() {
        NotificacionException ex = assertThrows(NotificacionException.class,
                () -> servicio.avisarInformeDisponible(DE_BAJA, 7));

        assertEquals(CodigoError.PACIENTE_DE_BAJA, ex.codigo());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.INFORME_DISPONIBLE, 7).isEmpty());
        assertEquals(0, canal.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-14: Aviso de informe duplicado para el mismo informe no crea ni reenvía (CEI-4, RN-03, FA-02)")
    void cp14AvisarInformeDuplicado() {
        servicio.avisarInformeDisponible(PACIENTE, 7);
        servicio.avisarInformeDisponible(PACIENTE, 7);

        assertEquals(1, dao.buscarDelPaciente(PACIENTE).size());
        assertEquals(1, canal.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-15: Fallo del canal al avisar informe deja PENDIENTE con 1 intento y no lanza excepción (CEI-5, RN-06, FA-03)")
    void cp15AvisarInformeFalloCanal() {
        canal.fallarSiempre();

        servicio.avisarInformeDisponible(PACIENTE, 7);

        Notificacion n = buscarUnica(TipoNotificacion.INFORME_DISPONIBLE, 7);
        assertEquals(EstadoNotificacion.PENDIENTE, n.estado());
        assertEquals(1, n.intentos());
        assertNull(n.fechaEnvio());
    }

    // ============================================================ Flujos 6.2 y 6.3: revisarAvisos

    @Test
    @DisplayName("CP-CU02-02: Cita en ahora + 1 min con preparación genera recordatorio y preparación (AVL-V1)")
    void cp02RevisarCitaUnMinuto() {
        long idCita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusMinutes(1));

        int enviadas = servicio.revisarAvisos();

        assertEquals(2, enviadas);
        assertEquals(EstadoNotificacion.ENVIADA, buscarUnica(TipoNotificacion.RECORDATORIO_CITA, idCita).estado());
        Notificacion prep = buscarUnica(TipoNotificacion.PREPARACION_PRUEBA, idCita);
        assertEquals(EstadoNotificacion.ENVIADA, prep.estado());
        assertTrue(prep.mensaje().contains(PREPARACION_RESONANCIA));
    }

    @Test
    @DisplayName("CP-CU02-03: Cita en límite exacto ahora + 24 h genera recordatorio y preparación (AVL-V2, RN-04)")
    void cp03RevisarCitaLimite24Horas() {
        long idCita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(24));

        int enviadas = servicio.revisarAvisos();

        assertEquals(2, enviadas);
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.RECORDATORIO_CITA, idCita).isPresent());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, idCita).isPresent());
    }

    @Test
    @DisplayName("CP-CU02-04: Cita en ahora + 24 h + 1 min solo genera preparación (AVL-V3, RN-05)")
    void cp04RevisarCita24HorasYUnMinuto() {
        long idCita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(24).plusMinutes(1));

        int enviadas = servicio.revisarAvisos();

        assertEquals(1, enviadas);
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.RECORDATORIO_CITA, idCita).isEmpty());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, idCita).isPresent());
    }

    @Test
    @DisplayName("CP-CU02-05: Cita en límite exacto ahora + 48 h con preparación > 500 car. recorta mensaje a 500 (AVL-V4, AVL-V5)")
    void cp05RevisarCitaLimite48HorasYRecorte500() {
        String prepLarga = "P".repeat(600);
        ICatalogoPruebas catalogoLargo = new ICatalogoPruebas() {
            @Override
            public List<TipoPrueba> listarTiposPruebaActivos() {
                return List.of();
            }

            @Override
            public TipoPrueba obtenerTipoPrueba(int id) {
                return new TipoPrueba(id, "Resonancia", 45, prepLarga, false, false, true);
            }
        };
        NotificacionService srv = crearServicio(BaseDatosNotificaciones.RELOJ, catalogoLargo);
        long idCita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(48));

        int enviadas = srv.revisarAvisos();

        assertEquals(1, enviadas);
        Notificacion prep = buscarUnica(TipoNotificacion.PREPARACION_PRUEBA, idCita);
        assertEquals(Notificacion.MAX_MENSAJE, prep.mensaje().length());
    }

    @Test
    @DisplayName("CP-CU02-06: Reintento en intento 2 (3.er intento) con canal recuperado pasa a ENVIADA (CEV-8, AVL-V6)")
    void cp06ReintentoTercerIntentoExitoso() {
        canal.fallosPendientes = 2;
        long idCita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 1, AHORA.plusHours(10));

        assertEquals(0, servicio.revisarAvisos());
        assertEquals(0, servicio.revisarAvisos());
        assertEquals(EstadoNotificacion.PENDIENTE, buscarUnica(TipoNotificacion.RECORDATORIO_CITA, idCita).estado());
        assertEquals(2, buscarUnica(TipoNotificacion.RECORDATORIO_CITA, idCita).intentos());

        assertEquals(1, servicio.revisarAvisos());
        Notificacion n = buscarUnica(TipoNotificacion.RECORDATORIO_CITA, idCita);
        assertEquals(EstadoNotificacion.ENVIADA, n.estado());
        assertEquals(3, n.intentos());
    }

    @Test
    @DisplayName("CP-CU02-16: Cita que empieza justo ahora (inicio == ahora) no genera avisos (AVL-I1)")
    void cp16RevisarCitaAhoraMismo() {
        BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA);

        assertEquals(0, servicio.revisarAvisos());
        assertTrue(dao.buscarDelPaciente(PACIENTE).isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-17: Cita en ahora + 48 h + 1 min no genera avisos (AVL-I2)")
    void cp17RevisarCitaFueraDe48Horas() {
        BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(48).plusMinutes(1));

        assertEquals(0, servicio.revisarAvisos());
        assertTrue(dao.buscarDelPaciente(PACIENTE).isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-18: Citas CANCELADA o REALIZADA no generan avisos (CEI-6, CA-05)")
    void cp18RevisarCitasCanceladasORealizadas() {
        BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(5), "CANCELADA");
        BaseDatosNotificaciones.insertarCita(conexiones, OTRO_PACIENTE, 2, AHORA.plusHours(5), "REALIZADA");

        assertEquals(0, servicio.revisarAvisos());
        assertEquals(0, canal.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-19: Tipos sin preparación o con 'No requiere preparación' solo generan recordatorio (CEI-7, FA-06)")
    void cp19RevisarTiposSinPreparacion() {
        long c1 = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 1, AHORA.plusHours(6)); // No requiere preparación
        long c2 = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 3, AHORA.plusHours(7)); // ""
        long c3 = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 4, AHORA.plusHours(8)); // NULL

        int enviadas = servicio.revisarAvisos();

        assertEquals(3, enviadas);
        for (long c : List.of(c1, c2, c3)) {
            assertTrue(dao.buscarPorOrigen(TipoNotificacion.RECORDATORIO_CITA, c).isPresent());
            assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, c).isEmpty());
        }
    }

    @Test
    @DisplayName("CP-CU02-20: Tipo de prueba no encontrado en catálogo genera recordatorio con texto genérico (CEI-8)")
    void cp20RevisarTipoNoEncontradoEnCatalogo() {
        ICatalogoPruebas catalogoVacio = new ICatalogoPruebas() {
            @Override
            public List<TipoPrueba> listarTiposPruebaActivos() {
                return List.of();
            }

            @Override
            public TipoPrueba obtenerTipoPrueba(int id) {
                throw new SolicitudException(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO);
            }
        };
        NotificacionService srv = crearServicio(BaseDatosNotificaciones.RELOJ, catalogoVacio);
        long idCita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 1, AHORA.plusHours(6));

        int enviadas = srv.revisarAvisos();

        assertEquals(1, enviadas);
        Notificacion rec = buscarUnica(TipoNotificacion.RECORDATORIO_CITA, idCita);
        assertTrue(rec.mensaje().contains("su prueba"));
    }

    @Test
    @DisplayName("CP-CU02-21: Citas de paciente de baja o inexistente se omiten sin bloquear otras citas (CEI-9, RN-01)")
    void cp21RevisarPacienteDeBajaOInexistente() {
        BaseDatosNotificaciones.insertarCita(conexiones, DE_BAJA, 2, AHORA.plusHours(6));
        BaseDatosNotificaciones.insertarCita(conexiones, NO_EXISTE, 2, AHORA.plusHours(7));
        BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 1, AHORA.plusHours(8));

        int enviadas = servicio.revisarAvisos();

        assertEquals(1, enviadas);
        assertTrue(dao.buscarDelPaciente(DE_BAJA).isEmpty());
        assertTrue(dao.buscarDelPaciente(NO_EXISTE).isEmpty());
        assertEquals(1, dao.buscarDelPaciente(PACIENTE).size());
    }

    @Test
    @DisplayName("CP-CU02-22: Tras 3 intentos fallidos (MAX_INTENTOS) no se vuelve a reintentar (AVL-I3, RN-06, CA-09)")
    void cp22MaximoTresIntentosAgotados() {
        canal.fallarSiempre();
        long idCita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 1, AHORA.plusHours(10));

        servicio.revisarAvisos();
        servicio.revisarAvisos();
        servicio.revisarAvisos();
        assertEquals(3, canal.llamadas);

        canal.fallosPendientes = 0;
        assertEquals(0, servicio.revisarAvisos());
        assertEquals(3, canal.llamadas);
        assertEquals(EstadoNotificacion.PENDIENTE, buscarUnica(TipoNotificacion.RECORDATORIO_CITA, idCita).estado());
    }

    @Test
    @DisplayName("CP-CU02-23: Notificación PENDIENTE de cita cancelada posteriormente no se reenvía (CEI-10, FA-05)")
    void cp23PendienteDeCitaCanceladaNoSeReenvia() {
        canal.fallosPendientes = 1;
        long idCita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 1, AHORA.plusHours(10));
        assertEquals(0, servicio.revisarAvisos());

        BaseDatosNotificaciones.cambiarEstadoCita(conexiones, idCita, "CANCELADA");
        assertEquals(0, servicio.revisarAvisos());
        assertEquals(1, canal.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-24: Segunda revisión sobre cita ya notificada no duplica ni reenvía (CEI-11, RN-03)")
    void cp24SegundaRevisionNoDuplica() {
        BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(10));

        assertEquals(2, servicio.revisarAvisos());
        assertEquals(0, servicio.revisarAvisos());
        assertEquals(2, dao.buscarDelPaciente(PACIENTE).size());
        assertEquals(2, canal.llamadas);
    }

    // ============================================================ Flujo 6.4: listar y abrir

    @Test
    @DisplayName("CP-CU02-07: Listar ordena de más reciente a más antigua y abrir pasa a LEIDA con fecha (CEV-9, CEV-10, CEV-12)")
    void cp07ListarYAbrirNotificacion() {
        servicio.avisarInformeDisponible(PACIENTE, 10);
        Clock unaHoraDespues = Clock.fixed(AHORA.plusHours(1).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        NotificacionService srv2 = crearServicio(unaHoraDespues, new CatalogoPruebas(new CatalogoPruebasDAO(conexiones)));
        srv2.avisarInformeDisponible(PACIENTE, 11);

        List<Notificacion> lista = srv2.listarNotificaciones(" " + PACIENTE.toLowerCase() + " ");
        assertEquals(2, lista.size());
        assertEquals(11L, lista.get(0).idOrigen());
        assertEquals(10L, lista.get(1).idOrigen());

        Notificacion abierta = srv2.abrirNotificacion(PACIENTE, lista.get(0).id());
        assertEquals(EstadoNotificacion.LEIDA, abierta.estado());
        assertEquals(AHORA.plusHours(1), abierta.fechaLectura());
    }

    @Test
    @DisplayName("CP-CU02-08: Abrir una notificación ya LEIDA conserva su fecha de primera lectura (CEV-11)")
    void cp08AbrirYaLeidaConservaFecha() {
        servicio.avisarInformeDisponible(PACIENTE, 10);
        Notificacion inicial = buscarUnica(TipoNotificacion.INFORME_DISPONIBLE, 10);
        servicio.abrirNotificacion(PACIENTE, inicial.id());

        Clock masTarde = Clock.fixed(AHORA.plusHours(3).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        NotificacionService srvTarde = crearServicio(masTarde, new CatalogoPruebas(new CatalogoPruebasDAO(conexiones)));
        Notificacion releida = srvTarde.abrirNotificacion(PACIENTE, inicial.id());

        assertEquals(EstadoNotificacion.LEIDA, releida.estado());
        assertEquals(AHORA, releida.fechaLectura());
    }

    @ParameterizedTest(name = "CP-CU02-25: listar/abrir con DNI nulo o vacío [{0}] -> CAMPO_OBLIGATORIO (dni)")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("CP-CU02-25: Listar o abrir con DNI nulo o vacío lanza CAMPO_OBLIGATORIO (CEI-12)")
    void cp25ListarOAbrirSinDni(String dni) {
        NotificacionException ex1 = assertThrows(NotificacionException.class,
                () -> servicio.listarNotificaciones(dni));
        NotificacionException ex2 = assertThrows(NotificacionException.class,
                () -> servicio.abrirNotificacion(dni, 1L));

        assertEquals(CodigoError.CAMPO_OBLIGATORIO, ex1.codigo());
        assertEquals(ProtocoloNotificaciones.CAMPO_DNI, ex1.detalle());
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, ex2.codigo());
        assertEquals(ProtocoloNotificaciones.CAMPO_DNI, ex2.detalle());
    }

    @Test
    @DisplayName("CP-CU02-26: Abrir una notificación inexistente lanza NOTIFICACION_NO_ENCONTRADA (CEI-13, FA-08)")
    void cp26AbrirInexistente() {
        NotificacionException ex = assertThrows(NotificacionException.class,
                () -> servicio.abrirNotificacion(PACIENTE, 999L));
        assertEquals(CodigoError.NOTIFICACION_NO_ENCONTRADA, ex.codigo());
    }

    @Test
    @DisplayName("CP-CU02-27: Abrir una notificación de otro paciente lanza NOTIFICACION_NO_ENCONTRADA sin revelar datos (CEI-14, RN-07)")
    void cp27AbrirDeOtroPaciente() {
        servicio.avisarInformeDisponible(OTRO_PACIENTE, 20);
        long idAjena = buscarUnica(TipoNotificacion.INFORME_DISPONIBLE, 20).id();

        NotificacionException ex = assertThrows(NotificacionException.class,
                () -> servicio.abrirNotificacion(PACIENTE, idAjena));
        assertEquals(CodigoError.NOTIFICACION_NO_ENCONTRADA, ex.codigo());
        assertEquals(EstadoNotificacion.ENVIADA, dao.buscarPorId(idAjena).orElseThrow().estado());
    }

    // ============================================================ Protocolo servidor (DEC-106)

    @Test
    @DisplayName("CP-CU02-29: OperacionesNotificaciones con número de argumentos incorrecto responde PETICION_NO_VALIDA (CEI-16)")
    void cp29OperacionesProtocoloArgumentosIncorrectos() {
        ManejadorPeticiones manejador = new ManejadorPeticiones();
        OperacionesNotificaciones.registrar(manejador, servicio);

        assertEquals(Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null),
                manejador.atender("LISTAR_NOTIFICACIONES"));
        assertEquals(Protocolo.respuestaError(CodigoError.PETICION_NO_VALIDA, null),
                manejador.atender("ABRIR_NOTIFICACION;12345678Z"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;id", manejador.atender("ABRIR_NOTIFICACION;12345678Z;abc"));
        assertNotNull(manejador.atender("LISTAR_NOTIFICACIONES;12345678Z"));
    }
}
