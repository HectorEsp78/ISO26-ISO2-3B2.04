package es.uclm.esi.iso2.servidor.estadisticasglobales;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.estadisticas.DatoSolicitudMedico;
import es.uclm.esi.iso2.servidor.estadisticas.EstadisticasException;
import es.uclm.esi.iso2.servidor.estadisticas.EstadisticasService;
import es.uclm.esi.iso2.servidor.estadisticas.IEstadisticasDAO;

import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.*;

/**
 * Pruebas del servicio de CU21 con dobles hechos a mano: un DAO en memoria que guarda las solicitudes de cada
 * médico y un servicio de citas con dos tipos de prueba y dos recursos (DEC-134).
 */
class EstadisticasGlobalesServiceTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);
    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA);

    private static final TipoPrueba TAC = new TipoPrueba(1, "TAC de abdomen", 30, "", false, false, true);
    private static final TipoPrueba ECO = new TipoPrueba(2, "Ecografía abdominal", 15, "", false, false, true);

    /** DAO en memoria: solicitudes por médico; cuenta las consultas. */
    private static final class DaoEnMemoria implements IEstadisticasDAO, IUsoMedicosDAO {
        final Map<String, List<DatoSolicitudMedico>> porMedico = new TreeMap<>();
        int consultas;

        void añadir(String medico, DatoSolicitudMedico dato) {
            porMedico.computeIfAbsent(medico, m -> new ArrayList<>()).add(dato);
        }

        @Override
        public List<DatoSolicitudMedico> solicitudes(String idMedico, LocalDate desde, LocalDate hasta,
                                                     Integer idTipoPrueba) {
            consultas++;
            return porMedico.entrySet().stream().filter(e -> idMedico == null || e.getKey().equals(idMedico))
                    .flatMap(e -> e.getValue().stream())
                    .filter(d -> idTipoPrueba == null || d.idTipoPrueba() == idTipoPrueba).toList();
        }

        @Override
        public List<LineaUsoMedico> usoMedicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            consultas++;
            List<LineaUsoMedico> lineas = new ArrayList<>();
            porMedico.forEach((medico, datos) -> {
                List<DatoSolicitudMedico> filtrados = datos.stream()
                        .filter(d -> idTipoPrueba == null || d.idTipoPrueba() == idTipoPrueba).toList();
                if (!filtrados.isEmpty()) {
                    lineas.add(new LineaUsoMedico(medico, contar(filtrados, EstadoSolicitud.PENDIENTE_DE_CITAR),
                            contar(filtrados, EstadoSolicitud.CITADA), contar(filtrados, EstadoSolicitud.REALIZADA),
                            contar(filtrados, EstadoSolicitud.CANCELADA)));
                }
            });
            return lineas;
        }

        private static int contar(List<DatoSolicitudMedico> datos, EstadoSolicitud estado) {
            return (int) datos.stream().filter(d -> d.estado() == estado).count();
        }
    }

    private DaoEnMemoria dao;
    private EstadisticasGlobalesService servicio;

    /** Servicio de citas con dos tipos y dos recursos; no se usa ningún otro método. */
    private static ICitaService citas() {
        return (ICitaService) Proxy.newProxyInstance(ICitaService.class.getClassLoader(),
                new Class<?>[]{ICitaService.class}, (proxy, metodo, args) -> switch (metodo.getName()) {
                    case "listarTiposPrueba" -> List.of(TAC, ECO);
                    case "listarRecursos" -> List.of(new Recurso(1, "TAC 1"), new Recurso(2, "Ecógrafo 1"));
                    default -> throw new UnsupportedOperationException(metodo.getName());
                });
    }

    private static DatoSolicitudMedico pendiente(int tipo, Prioridad prioridad, String fecha) {
        return new DatoSolicitudMedico(tipo, prioridad, EstadoSolicitud.PENDIENTE_DE_CITAR,
                LocalDate.parse(fecha), null, null, 0, null);
    }

    private static DatoSolicitudMedico citada(int tipo, String fecha, String cita, int recurso, int minutos) {
        return new DatoSolicitudMedico(tipo, Prioridad.PREFERENTE, EstadoSolicitud.CITADA, LocalDate.parse(fecha),
                LocalDate.parse(cita), recurso, minutos, null);
    }

    private static DatoSolicitudMedico realizada(int tipo, String fecha, String cita, String realizacion,
                                                 int recurso, int minutos) {
        return new DatoSolicitudMedico(tipo, Prioridad.PREFERENTE, EstadoSolicitud.REALIZADA, LocalDate.parse(fecha),
                LocalDate.parse(cita), recurso, minutos, LocalDate.parse(realizacion));
    }

    private static DatoSolicitudMedico cancelada(int tipo, String fecha) {
        return new DatoSolicitudMedico(tipo, Prioridad.PREFERENTE, EstadoSolicitud.CANCELADA, LocalDate.parse(fecha),
                null, null, 0, null);
    }

    @BeforeEach
    void setUp() {
        dao = new DaoEnMemoria();
        servicio = new EstadisticasGlobalesService(dao, dao, citas(), RELOJ);
    }

    @Test
    @DisplayName("CP-CU21-11: «hasta» anterior a «desde» → CAMPO_NO_VALIDO en hasta, sin consultar los datos")
    void periodoInvertido() {
        EstadisticasException e = assertThrows(EstadisticasException.class,
                () -> servicio.solicitudes(HASTA, DESDE, null));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals(ProtocoloEstadisticas.CAMPO_HASTA, e.detalle());
        assertEquals(0, dao.consultas);
    }

    @Test
    @DisplayName("CP-CU21-12: falta «desde» → CAMPO_OBLIGATORIO en desde, sin consultar los datos")
    void faltaDesde() {
        EstadisticasException e = assertThrows(EstadisticasException.class,
                () -> servicio.medicos(null, HASTA, null));

        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals(ProtocoloEstadisticas.CAMPO_DESDE, e.detalle());
        assertEquals(0, dao.consultas);
    }

    @Test
    @DisplayName("CP-CU21-13: tipo de prueba inexistente → CAMPO_NO_VALIDO en idTipoPrueba, sin consultar los datos")
    void tipoInexistente() {
        EstadisticasException e = assertThrows(EstadisticasException.class,
                () -> servicio.esperas(DESDE, HASTA, 99));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals(ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA, e.detalle());
        assertEquals(0, dao.consultas);
    }

    @Test
    @DisplayName("CP-CU21-14: solicitudes de dos médicos del mismo tipo → una sola línea con la suma (CA-01)")
    void sumaDeDosMedicos() {
        dao.añadir("medico1", pendiente(1, Prioridad.URGENTE, "2026-12-02"));
        dao.añadir("medico1", realizada(1, "2026-12-02", "2026-12-03", "2026-12-03", 1, 30));
        dao.añadir("medico2", realizada(1, "2026-12-04", "2026-12-05", "2026-12-05", 1, 30));
        dao.añadir("medico2", cancelada(1, "2026-12-04"));

        List<LineaSolicitudesMedico> lineas = servicio.solicitudes(DESDE, HASTA, null);

        assertEquals(List.of(new LineaSolicitudesMedico(1, "TAC de abdomen", 1, 0, 2, 1)), lineas);
        assertEquals(2 * 100.0 / 3, lineas.get(0).adherencia().getAsDouble(), 0.0001);
    }

    @Test
    @DisplayName("CP-CU21-15: la espera de las solicitudes sin cita llega hasta hoy (reloj del servidor)")
    void esperaHastaHoy() {
        dao.añadir("medico1", pendiente(1, Prioridad.URGENTE, "2026-12-10"));
        dao.añadir("medico2", pendiente(1, Prioridad.URGENTE, "2026-12-12"));

        List<LineaEsperasMedico> lineas = servicio.esperas(DESDE, HASTA, null);

        assertEquals(1, lineas.size());
        assertEquals(Prioridad.URGENTE, lineas.get(0).prioridad());
        assertEquals(new DatosEspera(2, 6, 4), lineas.get(0).sinCitar());
    }

    @Test
    @DisplayName("CP-CU21-16: citas de los dos médicos en el mismo recurso → una línea con la suma de citas y minutos")
    void recursoCompartido() {
        dao.añadir("medico1", citada(1, "2026-12-02", "2026-12-20", 1, 30));
        dao.añadir("medico2", citada(1, "2026-12-03", "2026-12-21", 1, 30));
        dao.añadir("medico2", citada(2, "2026-12-03", "2026-12-21", 2, 15));

        assertEquals(List.of(new LineaUsoRecurso(1, "TAC 1", 2, 60), new LineaUsoRecurso(2, "Ecógrafo 1", 1, 15)),
                servicio.recursos(DESDE, HASTA, null));
    }

    @Test
    @DisplayName("CP-CU21-17: uso por médico → una línea por médico, ordenada por identificador, con su adherencia")
    void usoPorMedico() {
        dao.añadir("medico2", realizada(1, "2026-12-04", "2026-12-05", "2026-12-05", 1, 30));
        dao.añadir("medico1", realizada(1, "2026-12-02", "2026-12-03", "2026-12-03", 1, 30));
        dao.añadir("medico1", cancelada(2, "2026-12-02"));

        List<LineaUsoMedico> lineas = servicio.medicos(DESDE, HASTA, null);

        assertEquals(List.of(new LineaUsoMedico("medico1", 0, 0, 1, 1), new LineaUsoMedico("medico2", 0, 0, 1, 0)),
                lineas);
        assertEquals(50.0, lineas.get(0).adherencia().getAsDouble(), 0.0001);
        assertEquals(100.0, lineas.get(1).adherencia().getAsDouble(), 0.0001);
    }

    @Test
    @DisplayName("CP-CU21-18: filtro por tipo de prueba en las cuatro estadísticas → solo ese tipo")
    void filtroPorTipo() {
        dao.añadir("medico1", citada(1, "2026-12-02", "2026-12-20", 1, 30));
        dao.añadir("medico1", citada(2, "2026-12-02", "2026-12-20", 2, 15));

        assertEquals(1, servicio.solicitudes(DESDE, HASTA, 2).size());
        assertEquals(2, servicio.solicitudes(DESDE, HASTA, 2).get(0).idTipoPrueba());
        assertEquals(2, servicio.esperas(DESDE, HASTA, 2).get(0).idTipoPrueba());
        assertEquals(List.of(new LineaUsoRecurso(2, "Ecógrafo 1", 1, 15)), servicio.recursos(DESDE, HASTA, 2));
        assertEquals(List.of(new LineaUsoMedico("medico1", 0, 1, 0, 0)), servicio.medicos(DESDE, HASTA, 2));
    }

    @Test
    @DisplayName("CP-CU21-19: sin solicitudes en el periodo → las cuatro listas vacías")
    void sinSolicitudes() {
        assertTrue(servicio.solicitudes(DESDE, HASTA, null).isEmpty());
        assertTrue(servicio.esperas(DESDE, HASTA, null).isEmpty());
        assertTrue(servicio.recursos(DESDE, HASTA, null).isEmpty());
        assertTrue(servicio.medicos(DESDE, HASTA, null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU21-20: el total global coincide con la suma de lo que EstadisticasService (CU11) da a cada médico (CA-07)")
    void coincideConCu11() {
        dao.añadir("medico1", pendiente(1, Prioridad.URGENTE, "2026-12-02"));
        dao.añadir("medico1", realizada(1, "2026-12-02", "2026-12-03", "2026-12-03", 1, 30));
        dao.añadir("medico2", cancelada(1, "2026-12-04"));
        dao.añadir("medico2", citada(2, "2026-12-04", "2026-12-20", 2, 15));
        dao.añadir("medico3", realizada(2, "2026-12-05", "2026-12-06", "2026-12-07", 2, 15));
        EstadisticasService cu11 = new EstadisticasService(dao, citas(), RELOJ);

        List<LineaSolicitudesMedico> suma = new ArrayList<>();
        for (String medico : dao.porMedico.keySet()) {
            suma.addAll(cu11.solicitudes(medico, DESDE, HASTA, null));
        }

        assertEquals(LineaSolicitudesMedico.total(suma),
                LineaSolicitudesMedico.total(servicio.solicitudes(DESDE, HASTA, null)));
        assertEquals(LineaUsoMedico.total(servicio.medicos(DESDE, HASTA, null)).total(),
                LineaSolicitudesMedico.total(servicio.solicitudes(DESDE, HASTA, null)).total());
    }
}
