package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;
import es.uclm.esi.iso2.servidor.listasespera.IListaEsperaService;
import es.uclm.esi.iso2.servidor.listasespera.ListaEsperaException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU15 sobre las operaciones de red de las listas de espera
 * ({@link OperacionesListasEspera}) con un servicio doble: traducción de los campos de texto a los
 * DTO, respuestas OK y de error, y rechazo de peticiones mal formadas. Casos CP-CU15-46 y los
 * errores de campo de las demás operaciones (FA-01).
 */
class OperacionesListasEsperaPruebasCU15Test {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 9, 0);
    private static final EntradaListaEspera ENTRADA = new EntradaListaEspera(101, 45, "12345678Z", 5,
            Prioridad.URGENTE, FECHA, EstadoListaEspera.EN_ESPERA, "", "", null, null, "");

    private ServicioDoble servicio;
    private ManejadorPeticiones manejador;

    @BeforeEach
    void setUp() {
        servicio = new ServicioDoble();
        manejador = new ManejadorPeticiones();
        OperacionesListasEspera.registrar(manejador, servicio);
    }

    @Test
    @DisplayName("CP-CU15-46: LISTAR_ESPERA convierte los cuatro filtros y responde con la lista en formato de protocolo")
    void listarConFiltros() {
        servicio.entradas = List.of(ENTRADA);
        String respuesta = manejador.atender("LISTAR_ESPERA;5;URGENTE;EN_ESPERA;12345678Z");
        assertEquals(new FiltroListaEsperaDTO(5, Prioridad.URGENTE, EstadoListaEspera.EN_ESPERA, "12345678Z"),
                servicio.filtro);
        assertEquals(ProtocoloListasEspera.respuestaEntradas(List.of(ENTRADA)), respuesta);
    }

    @Test
    @DisplayName("CP-CU15-01: LISTAR_ESPERA con los cuatro campos vacíos equivale a no filtrar y una lista vacía responde OK;0 (FA-04)")
    void listarSinFiltros() {
        assertEquals("OK;0", manejador.atender("LISTAR_ESPERA;;;;"));
        assertNull(servicio.filtro.idTipoPrueba());
        assertNull(servicio.filtro.prioridad());
        assertNull(servicio.filtro.estado());
    }

    @Test
    @DisplayName("CP-CU15-08: un filtro con tipo, prioridad o estado que no se pueden interpretar responde CAMPO_NO_VALIDO con el nombre del campo")
    void listarFiltrosNoValidos() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba", manejador.atender("LISTAR_ESPERA;abc;;;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;prioridad", manejador.atender("LISTAR_ESPERA;;MAXIMA;;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;estado", manejador.atender("LISTAR_ESPERA;;;CERRADA;"));
        assertNull(servicio.filtro);
    }

    @Test
    @DisplayName("CP-CU15-08: los errores del servicio (DNI no válido) llegan como ERROR;codigo;detalle")
    void listarErrorDelServicio() {
        servicio.error = new ListaEsperaException(CodigoError.CAMPO_NO_VALIDO, "dniPaciente");
        assertEquals("ERROR;CAMPO_NO_VALIDO;dniPaciente", manejador.atender("LISTAR_ESPERA;;;;1234"));
    }

    @Test
    @DisplayName("CP-CU15-09: REGISTRAR_ESPERA entrega solicitud, prioridad y observaciones al servicio y responde con la entrada creada")
    void registrar() {
        servicio.entrada = ENTRADA;
        String respuesta = manejador.atender("REGISTRAR_ESPERA;45;URGENTE;Dolor agudo");
        assertEquals(new AltaListaEsperaRequestDTO(45L, Prioridad.URGENTE, "Dolor agudo"), servicio.alta);
        assertEquals(ProtocoloListasEspera.respuestaOk(ENTRADA), respuesta);
    }

    @Test
    @DisplayName("CP-CU15-12: REGISTRAR_ESPERA sin prioridad envía null (el servidor usa la de la solicitud)")
    void registrarSinPrioridad() {
        servicio.entrada = ENTRADA;
        manejador.atender("REGISTRAR_ESPERA;45;;");
        assertNull(servicio.alta.prioridad());
        assertEquals("", servicio.alta.observaciones());
    }

    @Test
    @DisplayName("CP-CU15-13/14: REGISTRAR_ESPERA con solicitud vacía lo resuelve el servicio (CAMPO_OBLIGATORIO) y con texto no numérico responde CAMPO_NO_VALIDO en idSolicitud")
    void registrarSolicitudNoValida() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idSolicitud", manejador.atender("REGISTRAR_ESPERA;abc;;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;prioridad", manejador.atender("REGISTRAR_ESPERA;45;MAXIMA;"));
        servicio.error = new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, "idSolicitud");
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idSolicitud", manejador.atender("REGISTRAR_ESPERA;;;"));
        assertNull(servicio.alta.idSolicitud());
    }

    @Test
    @DisplayName("CP-CU15-18: REGISTRAR_ESPERA devuelve ENTRADA_ESPERA_DUPLICADA con la solicitud como detalle (FA-03)")
    void registrarDuplicada() {
        servicio.error = new ListaEsperaException(CodigoError.ENTRADA_ESPERA_DUPLICADA, "45");
        assertEquals("ERROR;ENTRADA_ESPERA_DUPLICADA;45", manejador.atender("REGISTRAR_ESPERA;45;;"));
    }

    @Test
    @DisplayName("CP-CU15-20: CAMBIAR_PRIORIDAD_ESPERA entrega entrada, nueva prioridad y motivo (con punto y coma escapado) y responde con la entrada cambiada")
    void cambiarPrioridad() {
        servicio.entrada = ENTRADA.conPrioridad(Prioridad.PREFERENTE, "Empeora; pide más urgencia");
        String respuesta = manejador.atender(ProtocoloListasEspera.peticionCambiarPrioridad(
                new CambiarPrioridadRequestDTO(101, Prioridad.PREFERENTE, "Empeora; pide más urgencia")));
        assertEquals(new CambiarPrioridadRequestDTO(101, Prioridad.PREFERENTE, "Empeora; pide más urgencia"),
                servicio.cambio);
        assertEquals(ProtocoloListasEspera.respuestaOk(servicio.entrada), respuesta);
    }

    @Test
    @DisplayName("CP-CU15-25/26: CAMBIAR_PRIORIDAD_ESPERA con entrada vacía o no numérica, o con prioridad desconocida, responde error de campo")
    void cambiarPrioridadCamposNoValidos() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idEntrada", manejador.atender("CAMBIAR_PRIORIDAD_ESPERA;;URGENTE;Motivo"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idEntrada", manejador.atender("CAMBIAR_PRIORIDAD_ESPERA;abc;URGENTE;Motivo"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;prioridad", manejador.atender("CAMBIAR_PRIORIDAD_ESPERA;101;MAXIMA;Motivo"));
        assertNull(servicio.cambio);
    }

    @Test
    @DisplayName("CP-CU15-24: CAMBIAR_PRIORIDAD_ESPERA devuelve PRIORIDAD_SIN_CAMBIO sin detalle (FA-05)")
    void cambiarPrioridadSinCambio() {
        servicio.error = new ListaEsperaException(CodigoError.PRIORIDAD_SIN_CAMBIO);
        assertEquals("ERROR;PRIORIDAD_SIN_CAMBIO", manejador.atender("CAMBIAR_PRIORIDAD_ESPERA;101;URGENTE;Motivo"));
    }

    @Test
    @DisplayName("CP-CU15-28: CONSULTAR_HUECOS_ESPERA entrega entrada, recurso y fechas y responde con los huecos; sin huecos responde OK;0")
    void consultarHuecos() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 15, 10, 0);
        servicio.huecos = List.of(new HuecoDisponibleDTO(1, inicio, inicio.plusMinutes(45), 45));
        String respuesta = manejador.atender("CONSULTAR_HUECOS_ESPERA;101;1;2026-12-15;2026-12-20");
        assertEquals(List.of("101", "1", "2026-12-15", "2026-12-20"), servicio.argumentosHuecos);
        assertEquals(ProtocoloListasEspera.respuestaHuecos(servicio.huecos), respuesta);
        servicio.huecos = List.of();
        assertEquals("OK;0", manejador.atender("CONSULTAR_HUECOS_ESPERA;101;1;2026-12-15;2026-12-20"));
    }

    @Test
    @DisplayName("CP-CU15-31/32: CONSULTAR_HUECOS_ESPERA con recurso o fechas vacíos responde CAMPO_OBLIGATORIO y con fechas mal escritas CAMPO_NO_VALIDO")
    void consultarHuecosCamposNoValidos() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idEntrada", manejador.atender("CONSULTAR_HUECOS_ESPERA;;1;2026-12-15;2026-12-20"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idRecurso", manejador.atender("CONSULTAR_HUECOS_ESPERA;101;;2026-12-15;2026-12-20"));
        assertNull(servicio.argumentosHuecos);
        assertEquals("ERROR;CAMPO_NO_VALIDO;desde", manejador.atender("CONSULTAR_HUECOS_ESPERA;101;1;15/12/2026;2026-12-20"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;hasta", manejador.atender("CONSULTAR_HUECOS_ESPERA;101;1;2026-12-15;2026-13-40"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idRecurso", manejador.atender("CONSULTAR_HUECOS_ESPERA;101;uno;2026-12-15;2026-12-20"));
        assertNull(servicio.argumentosHuecos);
    }

    @Test
    @DisplayName("CP-CU15-32: CONSULTAR_HUECOS_ESPERA con una fecha vacía la entrega como null al servicio, que es quien responde CAMPO_OBLIGATORIO")
    void consultarHuecosFechaVaciaLaResuelveElServicio() {
        servicio.error = new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, "desde");
        assertEquals("ERROR;CAMPO_OBLIGATORIO;desde", manejador.atender("CONSULTAR_HUECOS_ESPERA;101;1;;2026-12-20"));
        assertEquals(List.of("101", "1", "null", "2026-12-20"), servicio.argumentosHuecos);
        servicio.error = new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, "hasta");
        assertEquals("ERROR;CAMPO_OBLIGATORIO;hasta", manejador.atender("CONSULTAR_HUECOS_ESPERA;101;1;2026-12-15;"));
        assertEquals(List.of("101", "1", "2026-12-15", "null"), servicio.argumentosHuecos);
    }

    @Test
    @DisplayName("CP-CU15-34: ASIGNAR_HUECO_ESPERA entrega entrada, recurso, inicio y duración y responde con la entrada asignada y la cita")
    void asignarHueco() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 15, 10, 0);
        Cita cita = new Cita(300, "12345678Z", 5, 1, inicio, 45, EstadoCita.PROGRAMADA, "");
        servicio.asignacion = new AsignacionHuecoResponseDTO(ENTRADA.asignada(300, inicio), cita);
        String respuesta = manejador.atender("ASIGNAR_HUECO_ESPERA;101;1;2026-12-15T10:00;45");
        assertEquals(new AsignarHuecoRequestDTO(101, 1, inicio, 45), servicio.asignar);
        assertEquals(ProtocoloListasEspera.respuestaAsignacion(servicio.asignacion), respuesta);
    }

    @Test
    @DisplayName("CP-CU15-35: ASIGNAR_HUECO_ESPERA sin duración envía null; con campos mal escritos responde CAMPO_NO_VALIDO")
    void asignarHuecoSinDuracionYCamposNoValidos() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 15, 10, 0);
        servicio.error = new ListaEsperaException(CodigoError.SOLAPE_RECURSO, "12");
        assertEquals("ERROR;SOLAPE_RECURSO;12", manejador.atender("ASIGNAR_HUECO_ESPERA;101;1;2026-12-15T10:00;"));
        assertEquals(new AsignarHuecoRequestDTO(101, 1, inicio, null), servicio.asignar);
        assertEquals("ERROR;CAMPO_NO_VALIDO;inicio", manejador.atender("ASIGNAR_HUECO_ESPERA;101;1;mañana;45"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;duracionMinutos", manejador.atender("ASIGNAR_HUECO_ESPERA;101;1;2026-12-15T10:00;mucho"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idRecurso", manejador.atender("ASIGNAR_HUECO_ESPERA;101;x;2026-12-15T10:00;45"));
    }

    @Test
    @DisplayName("CP-CU15-43: RETIRAR_ESPERA entrega entrada y motivo y responde con la entrada retirada")
    void retirar() {
        servicio.entrada = ENTRADA.retirada("No acude", FECHA);
        String respuesta = manejador.atender("RETIRAR_ESPERA;101;No acude");
        assertEquals(new RetirarEntradaRequestDTO(101, "No acude"), servicio.retirada);
        assertEquals(ProtocoloListasEspera.respuestaOk(servicio.entrada), respuesta);
    }

    @Test
    @DisplayName("CP-CU15-44/45: RETIRAR_ESPERA con entrada vacía o no numérica responde error de campo y los errores del servicio llegan con su código")
    void retirarErrores() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idEntrada", manejador.atender("RETIRAR_ESPERA;;Motivo"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idEntrada", manejador.atender("RETIRAR_ESPERA;x;Motivo"));
        servicio.error = new ListaEsperaException(CodigoError.CAMPO_OBLIGATORIO, "motivo");
        assertEquals("ERROR;CAMPO_OBLIGATORIO;motivo", manejador.atender("RETIRAR_ESPERA;101;"));
        servicio.error = new ListaEsperaException(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE);
        assertEquals("ERROR;ENTRADA_ESPERA_NO_MODIFICABLE", manejador.atender("RETIRAR_ESPERA;101;Motivo"));
    }

    @Test
    @DisplayName("CP-CU15-46: con un número de argumentos distinto del esperado, cada operación responde PETICION_NO_VALIDA sin llamar al servicio")
    void numeroDeArgumentosIncorrecto() {
        for (String peticion : List.of("LISTAR_ESPERA;1;2", "REGISTRAR_ESPERA;45", "CAMBIAR_PRIORIDAD_ESPERA;1;URGENTE",
                "CONSULTAR_HUECOS_ESPERA;1;1;2026-12-15", "ASIGNAR_HUECO_ESPERA;1;1;2026-12-15T10:00",
                "RETIRAR_ESPERA;1", "RETIRAR_ESPERA;1;motivo;sobra")) {
            assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender(peticion), peticion);
        }
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU15-46: un fallo inesperado del servicio responde ERROR_INTERNO sin cortar la conexión, y una operación desconocida PETICION_NO_VALIDA")
    void falloInesperadoYOperacionDesconocida() {
        servicio.excepcionInesperada = new IllegalStateException("fallo");
        assertEquals("ERROR;ERROR_INTERNO", manejador.atender("RETIRAR_ESPERA;101;Motivo"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("BORRAR_ESPERA;101"));
        assertTrue(servicio.llamadas > 0);
    }

    // ---------------------------------------------------------------- Doble

    private static final class ServicioDoble implements IListaEsperaService {
        List<EntradaListaEspera> entradas = List.of();
        List<HuecoDisponibleDTO> huecos = List.of();
        EntradaListaEspera entrada = ENTRADA;
        AsignacionHuecoResponseDTO asignacion;
        ListaEsperaException error;
        RuntimeException excepcionInesperada;
        int llamadas;

        FiltroListaEsperaDTO filtro;
        AltaListaEsperaRequestDTO alta;
        CambiarPrioridadRequestDTO cambio;
        List<String> argumentosHuecos;
        AsignarHuecoRequestDTO asignar;
        RetirarEntradaRequestDTO retirada;

        private void entrar() {
            llamadas++;
            if (excepcionInesperada != null) {
                throw excepcionInesperada;
            }
            if (error != null) {
                throw error;
            }
        }

        @Override
        public List<EntradaListaEspera> buscarEntradas(FiltroListaEsperaDTO f) {
            filtro = f;
            entrar();
            return entradas;
        }

        @Override
        public EntradaListaEspera registrarEntrada(AltaListaEsperaRequestDTO req) {
            alta = req;
            entrar();
            return entrada;
        }

        @Override
        public EntradaListaEspera cambiarPrioridad(CambiarPrioridadRequestDTO req) {
            cambio = req;
            entrar();
            return entrada;
        }

        @Override
        public List<HuecoDisponibleDTO> consultarHuecos(long idEntrada, int idRecurso, LocalDate desde,
                LocalDate hasta) {
            argumentosHuecos = new ArrayList<>(List.of(String.valueOf(idEntrada), String.valueOf(idRecurso),
                    String.valueOf(desde), String.valueOf(hasta)));
            entrar();
            return huecos;
        }

        @Override
        public AsignacionHuecoResponseDTO asignarHueco(AsignarHuecoRequestDTO req) {
            asignar = req;
            entrar();
            return asignacion;
        }

        @Override
        public EntradaListaEspera retirarEntrada(RetirarEntradaRequestDTO req) {
            retirada = req;
            entrar();
            return entrada;
        }
    }
}
