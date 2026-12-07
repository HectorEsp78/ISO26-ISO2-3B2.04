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
import es.uclm.esi.iso2.servidor.citas.CitaDAO;
import es.uclm.esi.iso2.servidor.citas.CitaService;
import es.uclm.esi.iso2.servidor.notificaciones.BaseDatosNotificaciones.CanalDePrueba;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebasDAO;
import es.uclm.esi.iso2.servidor.solicitudes.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias del autor de CU02 sobre {@link NotificacionService} con H2 (DEC-093), citas
 * reales de CU13, un reloj fijo ({@link BaseDatosNotificaciones#AHORA}) y un canal que puede fallar.
 * Cada prueba lleva el identificador del caso de diseño (CP-CU02-nn). Las pruebas cruzadas del caso
 * de uso las hace otra persona (DEC-096).
 */
class NotificacionServiceTest {

    private FabricaConexiones conexiones;
    private NotificacionDAO dao;
    private CanalDePrueba canal;
    private NotificacionService servicio;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosNotificaciones.nueva();
        dao = new NotificacionDAO(conexiones);
        canal = new CanalDePrueba();
        servicio = new NotificacionService(dao,
                new CitaService(new CitaDAO(conexiones), BaseDatosNotificaciones.PACIENTES,
                        BaseDatosNotificaciones.RELOJ),
                new CatalogoPruebas(new CatalogoPruebasDAO(conexiones)),
                BaseDatosNotificaciones.PACIENTES, canal, BaseDatosNotificaciones.RELOJ);
    }

    private List<Notificacion> delPaciente(String dni) {
        return dao.buscarDelPaciente(dni);
    }

    private Notificacion de(TipoNotificacion tipo, long origen) {
        return dao.buscarPorOrigen(tipo, origen).orElseThrow();
    }

    // ---- Flujo 6.1: aviso de informe (CU09) ----

    @Test
    @DisplayName("CP-CU02-01: aviso de informe a un paciente activo → se crea, se envía y queda ENVIADA")
    void avisoDeInforme() {
        servicio.avisarInformeDisponible(PACIENTE, 7);

        Notificacion n = de(TipoNotificacion.INFORME_DISPONIBLE, 7);
        assertEquals(PACIENTE, n.dniPaciente());
        assertEquals(EstadoNotificacion.ENVIADA, n.estado());
        assertEquals(1, n.intentos());
        assertEquals(AHORA, n.fechaEnvio());
        assertNull(n.fechaLectura());
        assertEquals(1, canal.enviadas.size());
    }

    @Test
    @DisplayName("CP-CU02-01b: el DNI se normaliza (minúsculas y espacios)")
    void avisoNormalizaElDni() {
        servicio.avisarInformeDisponible(" " + PACIENTE.toLowerCase() + " ", 8);

        assertEquals(PACIENTE, de(TipoNotificacion.INFORME_DISPONIBLE, 8).dniPaciente());
    }

    @Test
    @DisplayName("CP-CU02-04: aviso a un DNI inexistente → NotificacionException y no se guarda nada")
    void avisoAPacienteInexistente() {
        NotificacionException e = assertThrows(NotificacionException.class,
                () -> servicio.avisarInformeDisponible(NO_EXISTE, 7));

        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, e.codigo());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.INFORME_DISPONIBLE, 7).isEmpty());
        assertEquals(0, canal.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-05: aviso a un paciente de baja → NotificacionException y no se guarda nada")
    void avisoAPacienteDeBaja() {
        NotificacionException e = assertThrows(NotificacionException.class,
                () -> servicio.avisarInformeDisponible(DE_BAJA, 7));

        assertEquals(CodigoError.PACIENTE_DE_BAJA, e.codigo());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.INFORME_DISPONIBLE, 7).isEmpty());
        assertEquals(0, canal.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-52: Aviso con DNI vacío o nulo → CAMPO_OBLIGATORIO dni")
    void avisoSinDni() {
        for (String dni : new String[] {null, "", "   "}) {
            NotificacionException e = assertThrows(NotificacionException.class,
                    () -> servicio.avisarInformeDisponible(dni, 7));
            assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
            assertEquals("dni", e.detalle());
        }
    }

    @Test
    @DisplayName("CP-CU02-06: el mismo aviso de informe dos veces → una sola notificación, sin error")
    void avisoDeInformeDuplicado() {
        servicio.avisarInformeDisponible(PACIENTE, 7);
        servicio.avisarInformeDisponible(PACIENTE, 7);

        assertEquals(1, delPaciente(PACIENTE).size());
        assertEquals(1, canal.enviadas.size());
    }

    @Test
    @DisplayName("CP-CU02-07: el canal falla al enviar el aviso de informe → PENDIENTE con 1 intento, sin excepción")
    void falloDelCanalEnAvisoDeInforme() {
        canal.fallosPendientes = 1;

        servicio.avisarInformeDisponible(PACIENTE, 7);

        Notificacion n = de(TipoNotificacion.INFORME_DISPONIBLE, 7);
        assertEquals(EstadoNotificacion.PENDIENTE, n.estado());
        assertEquals(1, n.intentos());
        assertNull(n.fechaEnvio());
    }

    @Test
    @DisplayName("CP-CU02-08: el canal lanza una excepción inesperada → se captura y la notificación queda PENDIENTE")
    void excepcionInesperadaDelCanal() {
        canal.fallosPendientes = 1;
        canal.fallosInesperados = true;

        servicio.avisarInformeDisponible(PACIENTE, 7);

        assertEquals(EstadoNotificacion.PENDIENTE, de(TipoNotificacion.INFORME_DISPONIBLE, 7).estado());
    }

    // ---- Flujos 6.2 y 6.3: revisión periódica ----

    @Test
    @DisplayName("CP-CU02-09: revisión sin citas → no se crea ni envía nada y devuelve 0")
    void revisionSinCitas() {
        assertEquals(0, servicio.revisarAvisos());

        assertTrue(delPaciente(PACIENTE).isEmpty());
        assertEquals(0, canal.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-10: cita que empieza justo dentro de 24 h → se crea el recordatorio")
    void recordatorioEnElLimiteDe24Horas() {
        long cita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 3, AHORA.plusHours(24));

        assertEquals(1, servicio.revisarAvisos());

        assertEquals(EstadoNotificacion.ENVIADA, de(TipoNotificacion.RECORDATORIO_CITA, cita).estado());
    }

    @Test
    @DisplayName("CP-CU02-11: cita a 24 h y 1 min → no hay recordatorio (solo la preparación, si procede)")
    void sinRecordatorioPasadoElLimiteDe24Horas() {
        long sinPreparacion = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 3,
                AHORA.plusHours(24).plusMinutes(1));
        long conPreparacion = BaseDatosNotificaciones.insertarCita(conexiones, OTRO_PACIENTE, 2,
                AHORA.plusHours(24).plusMinutes(1));

        assertEquals(1, servicio.revisarAvisos());

        assertTrue(dao.buscarPorOrigen(TipoNotificacion.RECORDATORIO_CITA, sinPreparacion).isEmpty());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.RECORDATORIO_CITA, conPreparacion).isEmpty());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, sinPreparacion).isEmpty());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, conPreparacion).isPresent());
    }

    @Test
    @DisplayName("CP-CU02-12: cita PROGRAMADA dentro de 24 h → recordatorio con fecha, hora y tipo de prueba")
    void textoDelRecordatorio() {
        long cita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 1, AHORA.plusHours(5));

        servicio.revisarAvisos();

        Notificacion n = de(TipoNotificacion.RECORDATORIO_CITA, cita);
        assertEquals(PACIENTE, n.dniPaciente());
        assertTrue(n.mensaje().contains("Radiografía de tórax"));
        assertTrue(n.mensaje().contains("10/12/2026"));
        assertTrue(n.mensaje().contains("15:00"));
    }

    @Test
    @DisplayName("CP-CU02-13: citas CANCELADA o REALIZADA → no se genera ningún aviso")
    void citasQueNoSeAvisan() {
        BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(5), "CANCELADA");
        BaseDatosNotificaciones.insertarCita(conexiones, OTRO_PACIENTE, 2, AHORA.plusHours(6), "REALIZADA");

        assertEquals(0, servicio.revisarAvisos());

        assertTrue(delPaciente(PACIENTE).isEmpty());
        assertTrue(delPaciente(OTRO_PACIENTE).isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-53: Citas ya empezadas o pasadas → no se genera ningún aviso")
    void citasPasadas() {
        BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA);
        BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.minusHours(3));

        assertEquals(0, servicio.revisarAvisos());
    }

    @Test
    @DisplayName("CP-CU02-54: Cita cuyo tipo de prueba ya no está en el catálogo → el recordatorio se envía con un texto genérico")
    void tipoDePruebaInexistente() {
        ICatalogoPruebas sinTipos = new ICatalogoPruebas() {
            @Override
            public List<TipoPrueba> listarTiposPruebaActivos() {
                return List.of();
            }

            @Override
            public TipoPrueba obtenerTipoPrueba(int id) {
                throw new SolicitudException(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO);
            }
        };
        NotificacionService sinCatalogo = new NotificacionService(dao,
                new CitaService(new CitaDAO(conexiones), BaseDatosNotificaciones.PACIENTES,
                        BaseDatosNotificaciones.RELOJ),
                sinTipos, BaseDatosNotificaciones.PACIENTES, canal, BaseDatosNotificaciones.RELOJ);
        long cita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(5));

        assertEquals(1, sinCatalogo.revisarAvisos());

        assertTrue(de(TipoNotificacion.RECORDATORIO_CITA, cita).mensaje().contains("su prueba"));
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, cita).isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-14: cita a 30 h con tipo con preparación → PREPARACION_PRUEBA con ese texto y sin recordatorio")
    void preparacionAntesDelRecordatorio() {
        long cita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(30));

        assertEquals(1, servicio.revisarAvisos());

        Notificacion n = de(TipoNotificacion.PREPARACION_PRUEBA, cita);
        assertTrue(n.mensaje().contains(PREPARACION_RESONANCIA));
        assertTrue(n.mensaje().contains("Resonancia magnética"));
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.RECORDATORIO_CITA, cita).isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-55: Cita a 20 h con preparación → recordatorio y preparación")
    void recordatorioYPreparacionJuntos() {
        long cita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(20));

        assertEquals(2, servicio.revisarAvisos());

        assertTrue(dao.buscarPorOrigen(TipoNotificacion.RECORDATORIO_CITA, cita).isPresent());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, cita).isPresent());
    }

    @Test
    @DisplayName("CP-CU02-15: preparación a 48 h sí y a 48 h y 1 min no")
    void limiteDe48Horas() {
        long justo = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(48));
        long pasado = BaseDatosNotificaciones.insertarCita(conexiones, OTRO_PACIENTE, 2,
                AHORA.plusHours(48).plusMinutes(1));

        assertEquals(1, servicio.revisarAvisos());

        assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, justo).isPresent());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, pasado).isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-16: tipo con preparación vacía o NULL → no hay aviso de preparación")
    void sinPreparacionVaciaONula() {
        long vacia = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 3, AHORA.plusHours(30));
        long nula = BaseDatosNotificaciones.insertarCita(conexiones, OTRO_PACIENTE, 4, AHORA.plusHours(30));

        assertEquals(0, servicio.revisarAvisos());

        assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, vacia).isEmpty());
        assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, nula).isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-17: tipo con «No requiere preparación» (el del catálogo de ejemplo) → no hay aviso de preparación")
    void sinPreparacionDelCatalogo() {
        long cita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 1, AHORA.plusHours(30));

        assertEquals(0, servicio.revisarAvisos());

        assertTrue(dao.buscarPorOrigen(TipoNotificacion.PREPARACION_PRUEBA, cita).isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-56: Cita de un paciente de baja o inexistente → no se genera ningún aviso y la revisión no falla")
    void citasDePacientesNoActivos() {
        BaseDatosNotificaciones.insertarCita(conexiones, DE_BAJA, 2, AHORA.plusHours(5));
        BaseDatosNotificaciones.insertarCita(conexiones, NO_EXISTE, 2, AHORA.plusHours(5));
        long valida = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 3, AHORA.plusHours(5));

        assertEquals(1, servicio.revisarAvisos());

        assertTrue(dao.buscarPorOrigen(TipoNotificacion.RECORDATORIO_CITA, valida).isPresent());
        assertTrue(delPaciente(DE_BAJA).isEmpty());
        assertTrue(delPaciente(NO_EXISTE).isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-18: dos revisiones seguidas sobre la misma cita → no se duplican los avisos")
    void revisionesSinDuplicados() {
        BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 2, AHORA.plusHours(20));

        assertEquals(2, servicio.revisarAvisos());
        assertEquals(0, servicio.revisarAvisos());

        assertEquals(2, delPaciente(PACIENTE).size());
        assertEquals(2, canal.enviadas.size());
    }

    @Test
    @DisplayName("CP-CU02-19: reintentos de un envío que falla → el 3.º lo deja con 3 intentos y el 4.º no se intenta")
    void maximoDeTresIntentos() {
        long cita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 3, AHORA.plusHours(5));
        canal.fallarSiempre();

        assertEquals(0, servicio.revisarAvisos());
        assertEquals(1, de(TipoNotificacion.RECORDATORIO_CITA, cita).intentos());
        assertEquals(0, servicio.revisarAvisos());
        assertEquals(2, de(TipoNotificacion.RECORDATORIO_CITA, cita).intentos());
        assertEquals(0, servicio.revisarAvisos());
        Notificacion tercera = de(TipoNotificacion.RECORDATORIO_CITA, cita);
        assertEquals(3, tercera.intentos());
        assertEquals(EstadoNotificacion.PENDIENTE, tercera.estado());

        assertEquals(0, servicio.revisarAvisos());
        assertEquals(3, canal.llamadas);
        assertEquals(3, de(TipoNotificacion.RECORDATORIO_CITA, cita).intentos());
    }

    @Test
    @DisplayName("CP-CU02-20: una pendiente que al reintentar se envía bien → pasa a ENVIADA con fecha")
    void reintentoQueSeEnvia() {
        long cita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 3, AHORA.plusHours(5));
        canal.fallosPendientes = 1;

        assertEquals(0, servicio.revisarAvisos());
        assertEquals(1, servicio.revisarAvisos());

        Notificacion n = de(TipoNotificacion.RECORDATORIO_CITA, cita);
        assertEquals(EstadoNotificacion.ENVIADA, n.estado());
        assertEquals(2, n.intentos());
        assertEquals(AHORA, n.fechaEnvio());
    }

    @Test
    @DisplayName("CP-CU02-57: Una pendiente de informe se reintenta aunque no haya citas")
    void reintentoDeInforme() {
        canal.fallosPendientes = 1;
        servicio.avisarInformeDisponible(PACIENTE, 7);

        assertEquals(1, servicio.revisarAvisos());

        assertEquals(EstadoNotificacion.ENVIADA, de(TipoNotificacion.INFORME_DISPONIBLE, 7).estado());
    }

    @Test
    @DisplayName("CP-CU02-58: FA-05: si la cita se cancela antes de enviar el aviso pendiente, no se envía")
    void citaCanceladaConAvisoPendiente() {
        long cita = BaseDatosNotificaciones.insertarCita(conexiones, PACIENTE, 3, AHORA.plusHours(5));
        canal.fallosPendientes = 1;
        servicio.revisarAvisos();
        BaseDatosNotificaciones.cambiarEstadoCita(conexiones, cita, "CANCELADA");

        assertEquals(0, servicio.revisarAvisos());

        assertEquals(0, canal.enviadas.size());
        assertEquals(EstadoNotificacion.PENDIENTE, de(TipoNotificacion.RECORDATORIO_CITA, cita).estado());
        assertEquals(1, canal.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-59: Un fallo de la base de datos al revisar no se propaga (la revisión no lanza)")
    void revisionQueNoLanza() {
        NotificacionService roto = new NotificacionService(new NotificacionDAO(() -> {
            throw new java.sql.SQLException("sin base de datos");
        }), new CitaService(new CitaDAO(() -> {
            throw new java.sql.SQLException("sin base de datos");
        }), BaseDatosNotificaciones.PACIENTES, BaseDatosNotificaciones.RELOJ),
                new CatalogoPruebas(new CatalogoPruebasDAO(() -> {
                    throw new java.sql.SQLException("sin base de datos");
                })), BaseDatosNotificaciones.PACIENTES, canal, BaseDatosNotificaciones.RELOJ);

        assertEquals(0, roto.revisarAvisos());
    }

    // ---- Flujo 6.4: consulta del paciente ----

    @Test
    @DisplayName("CP-CU02-21: listar las de un paciente → solo las suyas, de más reciente a más antigua")
    void listarSoloLasPropias() {
        dao.obtenerOCrear(Notificacion.nueva(PACIENTE, TipoNotificacion.INFORME_DISPONIBLE, 1, "A", "a",
                AHORA.minusDays(3)));
        dao.obtenerOCrear(Notificacion.nueva(PACIENTE, TipoNotificacion.INFORME_DISPONIBLE, 2, "B", "b",
                AHORA.minusDays(1)));
        dao.obtenerOCrear(Notificacion.nueva(OTRO_PACIENTE, TipoNotificacion.INFORME_DISPONIBLE, 3, "C", "c",
                AHORA.minusDays(2)));
        dao.obtenerOCrear(Notificacion.nueva(PACIENTE, TipoNotificacion.INFORME_DISPONIBLE, 4, "D", "d",
                AHORA.minusDays(2)));

        List<Notificacion> lista = servicio.listarNotificaciones(PACIENTE);

        assertEquals(3, lista.size());
        assertEquals("B", lista.get(0).asunto());
        assertEquals("D", lista.get(1).asunto());
        assertEquals("A", lista.get(2).asunto());
        assertTrue(lista.stream().allMatch(n -> n.dniPaciente().equals(PACIENTE)));
    }

    @Test
    @DisplayName("CP-CU02-60: Listar: un paciente sin notificaciones → lista vacía; sin DNI → CAMPO_OBLIGATORIO")
    void listarVaciaYSinDni() {
        assertTrue(servicio.listarNotificaciones(PACIENTE).isEmpty());
        assertTrue(servicio.listarNotificaciones(NO_EXISTE).isEmpty());

        NotificacionException e = assertThrows(NotificacionException.class,
                () -> servicio.listarNotificaciones(""));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals("dni", e.detalle());
    }

    @Test
    @DisplayName("CP-CU02-22: abrir una notificación propia no leída → LEIDA con fecha, y se guarda")
    void abrirPropia() {
        servicio.avisarInformeDisponible(PACIENTE, 7);
        long id = de(TipoNotificacion.INFORME_DISPONIBLE, 7).id();

        Notificacion abierta = servicio.abrirNotificacion(PACIENTE, id);

        assertEquals(EstadoNotificacion.LEIDA, abierta.estado());
        assertEquals(AHORA, abierta.fechaLectura());
        Notificacion guardada = dao.buscarPorId(id).orElseThrow();
        assertEquals(EstadoNotificacion.LEIDA, guardada.estado());
        assertEquals(AHORA, guardada.fechaLectura());
    }

    @Test
    @DisplayName("CP-CU02-61: Abrir dos veces la misma → la segunda devuelve la misma sin cambiarla")
    void abrirDosVeces() {
        servicio.avisarInformeDisponible(PACIENTE, 7);
        long id = de(TipoNotificacion.INFORME_DISPONIBLE, 7).id();
        Notificacion primera = servicio.abrirNotificacion(PACIENTE, id);

        Notificacion segunda = servicio.abrirNotificacion(PACIENTE.toLowerCase(), id);

        assertEquals(primera, segunda);
    }

    @Test
    @DisplayName("CP-CU02-62: Abrir una pendiente (nunca enviada) → pasa a LEIDA y ya no se reintenta")
    void abrirPendiente() {
        canal.fallosPendientes = 1;
        servicio.avisarInformeDisponible(PACIENTE, 7);
        long id = de(TipoNotificacion.INFORME_DISPONIBLE, 7).id();

        servicio.abrirNotificacion(PACIENTE, id);

        assertEquals(0, servicio.revisarAvisos());
        assertEquals(EstadoNotificacion.LEIDA, dao.buscarPorId(id).orElseThrow().estado());
    }

    @Test
    @DisplayName("CP-CU02-23: abrir una ajena o inexistente → NOTIFICACION_NO_ENCONTRADA y no cambia nada")
    void abrirAjenaOInexistente() {
        servicio.avisarInformeDisponible(PACIENTE, 7);
        long id = de(TipoNotificacion.INFORME_DISPONIBLE, 7).id();

        NotificacionException ajena = assertThrows(NotificacionException.class,
                () -> servicio.abrirNotificacion(OTRO_PACIENTE, id));
        NotificacionException inexistente = assertThrows(NotificacionException.class,
                () -> servicio.abrirNotificacion(PACIENTE, 9999));

        assertEquals(CodigoError.NOTIFICACION_NO_ENCONTRADA, ajena.codigo());
        assertEquals(CodigoError.NOTIFICACION_NO_ENCONTRADA, inexistente.codigo());
        assertNull(ajena.detalle());
        Notificacion intacta = dao.buscarPorId(id).orElseThrow();
        assertEquals(EstadoNotificacion.ENVIADA, intacta.estado());
        assertNull(intacta.fechaLectura());
    }

    @Test
    @DisplayName("CP-CU02-63: Abrir sin DNI → CAMPO_OBLIGATORIO dni")
    void abrirSinDni() {
        NotificacionException e = assertThrows(NotificacionException.class,
                () -> servicio.abrirNotificacion(null, 1));

        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertNotNull(e.getMessage());
        assertFalse(e.getMessage().isEmpty());
    }
}
