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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas cruzadas (DEC-052) de {@link EstadisticasGlobalesService} para CU21.
 * Complementa {@code EstadisticasGlobalesServiceTest} (CP-CU21-11..20) con valores límite,
 * tipo de prueba inactivo, validación exhaustiva en las 4 operaciones y equivalencia con CU11.
 */
class EstadisticasGlobalesServicePruebasCU21Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 20);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(10, 0).atZone(ZONA).toInstant(), ZONA);
    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    private static final TipoPrueba TAC = new TipoPrueba(1, "TAC de abdomen", 30, "", false, false, true);
    private static final TipoPrueba ECO = new TipoPrueba(2, "Ecografía abdominal", 15, "", false, false, true);
    private static final TipoPrueba INACTIVO = new TipoPrueba(3, "RMN retirada", 45, "", false, false, false);

    private static final class DaoStub implements IEstadisticasDAO, IUsoMedicosDAO {
        final Map<String, List<DatoSolicitudMedico>> porMedico = new TreeMap<>();
        int consultas;

        void agregar(String medico, DatoSolicitudMedico dato) {
            porMedico.computeIfAbsent(medico, m -> new ArrayList<>()).add(dato);
        }

        @Override
        public List<DatoSolicitudMedico> solicitudes(String idMedico, LocalDate desde, LocalDate hasta,
                Integer idTipoPrueba) {
            consultas++;
            return porMedico.entrySet().stream()
                    .filter(e -> idMedico == null || e.getKey().equals(idMedico))
                    .flatMap(e -> e.getValue().stream())
                    .filter(d -> !d.fechaSolicitud().isBefore(desde) && !d.fechaSolicitud().isAfter(hasta))
                    .filter(d -> idTipoPrueba == null || d.idTipoPrueba() == idTipoPrueba)
                    .toList();
        }

        @Override
        public List<LineaUsoMedico> usoMedicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            consultas++;
            List<LineaUsoMedico> lineas = new ArrayList<>();
            porMedico.forEach((medico, datos) -> {
                List<DatoSolicitudMedico> filtrados = datos.stream()
                        .filter(d -> !d.fechaSolicitud().isBefore(desde) && !d.fechaSolicitud().isAfter(hasta))
                        .filter(d -> idTipoPrueba == null || d.idTipoPrueba() == idTipoPrueba)
                        .toList();
                if (!filtrados.isEmpty()) {
                    lineas.add(new LineaUsoMedico(medico,
                            contar(filtrados, EstadoSolicitud.PENDIENTE_DE_CITAR),
                            contar(filtrados, EstadoSolicitud.CITADA),
                            contar(filtrados, EstadoSolicitud.REALIZADA),
                            contar(filtrados, EstadoSolicitud.CANCELADA)));
                }
            });
            return lineas;
        }

        private static int contar(List<DatoSolicitudMedico> datos, EstadoSolicitud estado) {
            return (int) datos.stream().filter(d -> d.estado() == estado).count();
        }
    }

    private DaoStub dao;
    private EstadisticasGlobalesService servicio;

    private static ICitaService citasStub() {
        return (ICitaService) Proxy.newProxyInstance(ICitaService.class.getClassLoader(),
                new Class<?>[]{ICitaService.class}, (proxy, metodo, args) -> switch (metodo.getName()) {
                    case "listarTiposPrueba" -> List.of(TAC, ECO, INACTIVO);
                    case "listarRecursos" -> List.of(new Recurso(1, "TAC 1"), new Recurso(2, "Ecógrafo 1"));
                    default -> throw new UnsupportedOperationException(metodo.getName());
                });
    }

    @BeforeEach
    void setUp() {
        dao = new DaoStub();
        servicio = new EstadisticasGlobalesService(dao, dao, citasStub(), RELOJ);
    }

    @Test
    @DisplayName("CP-CU21-61: periodo de 1 día (desde == hasta) y fecha hasta futura son válidos")
    void periodoUnDiaYFechaFutura() {
        LocalDate dia = LocalDate.of(2026, 12, 10);
        dao.agregar("medico1", new DatoSolicitudMedico(1, Prioridad.URGENTE, EstadoSolicitud.CITADA,
                dia, LocalDate.of(2026, 12, 12), 1, 30, null));
        dao.agregar("medico2", new DatoSolicitudMedico(1, Prioridad.ORDINARIO, EstadoSolicitud.PENDIENTE_DE_CITAR,
                LocalDate.of(2026, 12, 11), null, null, 0, null));

        List<LineaSolicitudesMedico> unDia = servicio.solicitudes(dia, dia, null);
        assertEquals(List.of(new LineaSolicitudesMedico(1, "TAC de abdomen", 0, 1, 0, 0)), unDia);

        List<LineaUsoMedico> conFutura = servicio.medicos(DESDE, LocalDate.of(2027, 2, 1), null);
        assertEquals(2, conFutura.size());
    }

    @Test
    @DisplayName("CP-CU21-62: filtro por tipo de prueba inactivo permitido en las 4 estadísticas (apartado 8)")
    void filtroTipoPruebaInactivo() {
        dao.agregar("medico1", new DatoSolicitudMedico(3, Prioridad.PREFERENTE, EstadoSolicitud.REALIZADA,
                LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 7), 1, 45, LocalDate.of(2026, 12, 8)));
        dao.agregar("medico2", new DatoSolicitudMedico(1, Prioridad.URGENTE, EstadoSolicitud.PENDIENTE_DE_CITAR,
                LocalDate.of(2026, 12, 5), null, null, 0, null));

        assertEquals(List.of(new LineaSolicitudesMedico(3, "RMN retirada", 0, 0, 1, 0)),
                servicio.solicitudes(DESDE, HASTA, 3));
        assertEquals(1, servicio.esperas(DESDE, HASTA, 3).size());
        assertEquals(List.of(new LineaUsoRecurso(1, "TAC 1", 1, 45)), servicio.recursos(DESDE, HASTA, 3));
        assertEquals(List.of(new LineaUsoMedico("medico1", 0, 0, 1, 0)), servicio.medicos(DESDE, HASTA, 3));
    }

    @Test
    @DisplayName("CP-CU21-63: esperas nunca negativas (0 si cita/prueba anterior a solicitud) y separadas por grupo (RN-03)")
    void esperasNoNegativasYSeparadas() {
        // Solicitud con fecha posterior a hoy -> espera sin cita debe ser 0 (nunca negativa)
        dao.agregar("medico1", new DatoSolicitudMedico(1, Prioridad.URGENTE, EstadoSolicitud.PENDIENTE_DE_CITAR,
                LocalDate.of(2026, 12, 25), null, null, 0, null));
        // Solicitud realizada el mismo día -> espera hasta cita 0 y hasta prueba 0
        dao.agregar("medico2", new DatoSolicitudMedico(1, Prioridad.URGENTE, EstadoSolicitud.REALIZADA,
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 10), 1, 30, LocalDate.of(2026, 12, 10)));

        List<LineaEsperasMedico> esperas = servicio.esperas(DESDE, HASTA, 1);

        assertEquals(1, esperas.size());
        LineaEsperasMedico linea = esperas.get(0);
        assertEquals(new DatosEspera(1, 0, 0), linea.hastaCita());
        assertEquals(new DatosEspera(1, 0, 0), linea.hastaRealizacion());
        assertEquals(new DatosEspera(1, 0, 0), linea.sinCitar());
    }

    @Test
    @DisplayName("CP-CU21-64: recursos con solicitudes sin cita devuelve lista vacía (FA-05, RN-04)")
    void recursosSinCitasActivas() {
        dao.agregar("medico1", new DatoSolicitudMedico(1, Prioridad.URGENTE, EstadoSolicitud.PENDIENTE_DE_CITAR,
                LocalDate.of(2026, 12, 5), null, null, 0, null));
        dao.agregar("medico2", new DatoSolicitudMedico(2, Prioridad.ORDINARIO, EstadoSolicitud.CANCELADA,
                LocalDate.of(2026, 12, 6), null, null, 0, null));

        assertTrue(servicio.recursos(DESDE, HASTA, null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU21-65: hasta nulo en las 4 operaciones lanza CAMPO_OBLIGATORIO en hasta sin consultar DAOs (FA-01)")
    void hastaNuloEnLasCuatroOperaciones() {
        assertErrorCampo(() -> servicio.solicitudes(DESDE, null, null), CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloEstadisticas.CAMPO_HASTA);
        assertErrorCampo(() -> servicio.esperas(DESDE, null, null), CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloEstadisticas.CAMPO_HASTA);
        assertErrorCampo(() -> servicio.recursos(DESDE, null, null), CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloEstadisticas.CAMPO_HASTA);
        assertErrorCampo(() -> servicio.medicos(DESDE, null, null), CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloEstadisticas.CAMPO_HASTA);
        assertEquals(0, dao.consultas);
    }

    @Test
    @DisplayName("CP-CU21-66: desde nulo y periodo invertido por 1 día rechazados en las 4 operaciones sin consultar DAOs")
    void desdeNuloYPeriodoInvertidoUnDia() {
        LocalDate d = LocalDate.of(2026, 12, 10);
        LocalDate hAnterior = LocalDate.of(2026, 12, 9);

        assertErrorCampo(() -> servicio.solicitudes(null, HASTA, null), CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloEstadisticas.CAMPO_DESDE);
        assertErrorCampo(() -> servicio.esperas(null, HASTA, null), CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloEstadisticas.CAMPO_DESDE);
        assertErrorCampo(() -> servicio.recursos(null, HASTA, null), CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloEstadisticas.CAMPO_DESDE);

        assertErrorCampo(() -> servicio.esperas(d, hAnterior, null), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloEstadisticas.CAMPO_HASTA);
        assertErrorCampo(() -> servicio.recursos(d, hAnterior, null), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloEstadisticas.CAMPO_HASTA);
        assertErrorCampo(() -> servicio.medicos(d, hAnterior, null), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloEstadisticas.CAMPO_HASTA);
        assertEquals(0, dao.consultas);
    }

    @ParameterizedTest(name = "CP-CU21-67: idTipoPrueba={0} inexistente o límite inválido")
    @ValueSource(ints = {-1, 0, 999})
    @DisplayName("CP-CU21-67: idTipoPrueba límite inválido (0, -1, 999) rechazado en las 4 operaciones (FA-03)")
    void idTipoPruebaInvalidoEnCuatroOperaciones(int idInvalido) {
        assertErrorCampo(() -> servicio.solicitudes(DESDE, HASTA, idInvalido), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA);
        assertErrorCampo(() -> servicio.esperas(DESDE, HASTA, idInvalido), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA);
        assertErrorCampo(() -> servicio.recursos(DESDE, HASTA, idInvalido), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA);
        assertErrorCampo(() -> servicio.medicos(DESDE, HASTA, idInvalido), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA);
        assertEquals(0, dao.consultas);
    }

    @Test
    @DisplayName("CP-CU21-68: equivalencia de recursos y solicitudes con la suma de CU11 aplicando filtro por tipo (RN-08, CA-07)")
    void equivalenciaRecursosConCu11ConFiltro() {
        dao.agregar("medico1", new DatoSolicitudMedico(1, Prioridad.URGENTE, EstadoSolicitud.CITADA,
                LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 4), 1, 30, null));
        dao.agregar("medico2", new DatoSolicitudMedico(1, Prioridad.PREFERENTE, EstadoSolicitud.REALIZADA,
                LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 5), 1, 45, LocalDate.of(2026, 12, 5)));
        dao.agregar("medico3", new DatoSolicitudMedico(2, Prioridad.ORDINARIO, EstadoSolicitud.CITADA,
                LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 6), 2, 15, null));

        EstadisticasService cu11 = new EstadisticasService(dao, citasStub(), RELOJ);
        int citasCu11 = 0;
        int minutosCu11 = 0;
        for (String m : dao.porMedico.keySet()) {
            for (LineaUsoRecurso r : cu11.recursos(m, DESDE, HASTA, 1)) {
                citasCu11 += r.citas();
                minutosCu11 += r.minutos();
            }
        }

        List<LineaUsoRecurso> globales = servicio.recursos(DESDE, HASTA, 1);
        assertEquals(1, globales.size());
        assertEquals(citasCu11, globales.get(0).citas());
        assertEquals(minutosCu11, globales.get(0).minutos());
    }

    private static void assertErrorCampo(Runnable accion, CodigoError codigo, String campo) {
        EstadisticasException e = assertThrows(EstadisticasException.class, accion::run);
        assertEquals(codigo, e.codigo());
        assertEquals(campo, e.detalle());
    }
}
