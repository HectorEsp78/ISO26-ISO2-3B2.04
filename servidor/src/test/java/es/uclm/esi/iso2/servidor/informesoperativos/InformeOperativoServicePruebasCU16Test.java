package es.uclm.esi.iso2.servidor.informesoperativos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformesOperativos;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;

import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class InformeOperativoServicePruebasCU16Test {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 13);
    private static final Clock RELOJ = Clock.fixed(
            LocalDateTime.of(2026, 12, 13, 10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private BaseDatosInformesOperativos bd;
    private DaoFalso dao;
    private InformeOperativoService servicio;

    @BeforeEach
    void preparar() throws Exception {
        bd = new BaseDatosInformesOperativos();
        dao = new DaoFalso();
        servicio = new InformeOperativoService(dao, bd.citas(), RELOJ);
    }

    static Stream<Arguments> fechasObligatorias() {
        return Stream.of(
                Arguments.of("ocupacion", null, DIA, "desde"),
                Arguments.of("esperas", DIA, null, "hasta"),
                Arguments.of("cancelaciones", null, null, "desde"));
    }

    @ParameterizedTest(name = "CP-CU16-109: {0} ({1}, {2}) -> CAMPO_OBLIGATORIO en {3}")
    @MethodSource("fechasObligatorias")
    void fechasObligatorias(String informe, LocalDate desde, LocalDate hasta, String campo) {
        InformeOperativoException e = assertThrows(InformeOperativoException.class,
                () -> invocar(informe, desde, hasta, null));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals(campo, e.detalle());
        assertFalse(dao.llamado);
    }

    static Stream<Arguments> filtrosInexistentes() {
        return Stream.of(
                Arguments.of("ocupacion", 0, ProtocoloInformesOperativos.CAMPO_RECURSO),
                Arguments.of("ocupacion", -1, ProtocoloInformesOperativos.CAMPO_RECURSO),
                Arguments.of("esperas", 0, ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA),
                Arguments.of("esperas", -1, ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA),
                Arguments.of("cancelaciones", 0, ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA),
                Arguments.of("cancelaciones", -1, ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA));
    }

    @ParameterizedTest(name = "CP-CU16-110: {0} con filtro {1} -> CAMPO_NO_VALIDO en {2}")
    @MethodSource("filtrosInexistentes")
    void filtroInexistente(String informe, Integer filtro, String campo) {
        InformeOperativoException e = assertThrows(InformeOperativoException.class,
                () -> invocar(informe, DIA, DIA, filtro));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals(campo, e.detalle());
        assertFalse(dao.llamado);
    }

    @Test
    @DisplayName("CP-CU16-111: ErrorPersistencia del DAO se propaga")
    void errorDelDao() {
        dao.error = new ErrorPersistencia("caída", null);
        assertThrows(ErrorPersistencia.class, () -> servicio.ocupacion(DIA, DIA, null));
        assertThrows(ErrorPersistencia.class, () -> servicio.esperas(DIA, DIA, null));
        assertThrows(ErrorPersistencia.class, () -> servicio.cancelaciones(DIA, DIA, null));
    }

    @Test
    @DisplayName("CP-CU16-112: filtro existente sin datos -> ocupación con ceros y listas vacías")
    void filtroExistenteSinDatos() {
        List<LineaOcupacion> ocupacion = servicio.ocupacion(DIA, DIA, 1);
        assertEquals(1, ocupacion.size());
        assertEquals(0, ocupacion.get(0).minutosDisponibles());
        assertEquals(0, ocupacion.get(0).minutosOcupados());
        assertTrue(servicio.esperas(DIA, DIA, 1).isEmpty());
        assertTrue(servicio.cancelaciones(DIA, DIA, 1).isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-113 (supuesto): catálogo vacío -> listas vacías")
    void catalogoVacio() {
        ICitaService sinCatalogos = (ICitaService) Proxy.newProxyInstance(
                ICitaService.class.getClassLoader(), new Class<?>[] {ICitaService.class},
                (proxy, metodo, args) -> switch (metodo.getName()) {
                    case "listarRecursos", "listarTiposPrueba" -> List.of();
                    default -> throw new UnsupportedOperationException(metodo.getName());
                });
        InformeOperativoService vacio = new InformeOperativoService(dao, sinCatalogos, RELOJ);
        assertTrue(vacio.ocupacion(DIA, DIA, null).isEmpty());
        assertTrue(vacio.esperas(DIA, DIA, null).isEmpty());
        assertTrue(vacio.cancelaciones(DIA, DIA, null).isEmpty());
    }

    private void invocar(String informe, LocalDate desde, LocalDate hasta, Integer filtro) {
        switch (informe) {
            case "ocupacion" -> servicio.ocupacion(desde, hasta, filtro);
            case "esperas" -> servicio.esperas(desde, hasta, filtro);
            case "cancelaciones" -> servicio.cancelaciones(desde, hasta, filtro);
            default -> throw new IllegalArgumentException(informe);
        }
    }

    private static final class DaoFalso implements IInformeOperativoDAO {

        private boolean llamado;
        private RuntimeException error;

        @Override
        public List<DatoFranja> franjas(LocalDate desde, LocalDate hasta, Integer idRecurso) {
            return registrar(List.of());
        }

        @Override
        public List<DatoCita> citasNoCanceladas(LocalDate desde, LocalDate hasta, Integer idRecurso) {
            return registrar(List.of());
        }

        @Override
        public List<DatoEspera> entradasEspera(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            return registrar(List.of());
        }

        @Override
        public List<DatoCancelacion> motivosCitas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            return registrar(List.of());
        }

        private <T> List<T> registrar(List<T> valor) {
            llamado = true;
            if (error != null) {
                throw error;
            }
            return valor;
        }
    }
}
