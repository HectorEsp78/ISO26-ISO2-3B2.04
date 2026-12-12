package es.uclm.esi.iso2.servidor.informesoperativos;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.GrupoMotivo;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.*;

/**
 * Pruebas de las reglas de cálculo de CU16 (DEC-125), sin base de datos. La agenda de ejemplo es la
 * del TAC 1 el 14/12/2026, con una franja DISPONIBLE de 08:00 a 10:00 (120 minutos).
 */
class CalculadoraInformesTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 14);

    private Recurso tac;
    private TipoPrueba tipo;
    private DatoFranja disponible;

    @BeforeEach
    void setUp() {
        tac = new Recurso(1, "TAC 1");
        tipo = new TipoPrueba(1, "TAC de abdomen", 30);
        disponible = new DatoFranja(1, 1, hora(8, 0), hora(10, 0), true);
    }

    private static LocalDateTime hora(int hora, int minuto) {
        return LocalDateTime.of(2026, 12, 14, hora, minuto);
    }

    private LineaOcupacion ocupacionTac(List<DatoFranja> franjas, List<DatoCita> citas) {
        return CalculadoraInformes.ocupacion(List.of(tac), franjas, citas).get(0);
    }

    // ---- Ocupación ----

    @Test
    @DisplayName("CP-CU16-07: una cita de 30 minutos en una franja de 120 ocupa el 25 %")
    void ocupacionDeUnaCita() {
        // Preparar
        DatoCita cita = new DatoCita(1, hora(8, 30), hora(9, 0));

        // Ejecutar
        LineaOcupacion linea = ocupacionTac(List.of(disponible), List.of(cita));

        // Comprobar
        assertEquals(new LineaOcupacion(1, "TAC 1", 1, 120, 30, 0), linea);
        assertEquals(25.0, linea.porcentaje().getAsDouble());
    }

    @Test
    @DisplayName("CP-CU16-08: una franja BLOQUEADA no suma tiempo disponible")
    void franjaBloqueada() {
        // Preparar
        DatoFranja bloqueada = new DatoFranja(1, 1, hora(10, 0), hora(11, 0), false);

        // Ejecutar
        LineaOcupacion linea = ocupacionTac(List.of(disponible, bloqueada), List.of());

        // Comprobar
        assertEquals(120, linea.minutosDisponibles());
        assertEquals(1, linea.agendas(), "Las dos franjas son de la misma agenda");
    }

    @Test
    @DisplayName("CP-CU16-09: una cita que ocupa la franja entera da el 100 %")
    void citaDeLaFranjaEntera() {
        // Preparar
        DatoCita cita = new DatoCita(1, hora(8, 0), hora(10, 0));

        // Ejecutar
        LineaOcupacion linea = ocupacionTac(List.of(disponible), List.of(cita));

        // Comprobar
        assertEquals(120, linea.minutosOcupados());
        assertEquals(100.0, linea.porcentaje().getAsDouble());
        assertEquals(0, linea.citasFueraDeAgenda());
    }

    @Test
    @DisplayName("CP-CU16-10: una cita que termina un minuto después de la franja está fuera de agenda")
    void citaQueTerminaFueraDeLaFranja() {
        // Preparar
        DatoCita cita = new DatoCita(1, hora(9, 31), hora(10, 1));

        // Ejecutar
        LineaOcupacion linea = ocupacionTac(List.of(disponible), List.of(cita));

        // Comprobar
        assertEquals(0, linea.minutosOcupados());
        assertEquals(1, linea.citasFueraDeAgenda());
    }

    @Test
    @DisplayName("CP-CU16-11: un recurso sin agenda sale sin porcentaje y con su cita fuera de agenda")
    void recursoSinAgenda() {
        // Preparar
        DatoCita cita = new DatoCita(1, hora(8, 30), hora(9, 0));

        // Ejecutar
        LineaOcupacion linea = ocupacionTac(List.of(), List.of(cita));

        // Comprobar
        assertEquals(new LineaOcupacion(1, "TAC 1", 0, 0, 0, 1), linea);
        assertTrue(linea.porcentaje().isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-12: una agenda con todas las franjas BLOQUEADAS cuenta, pero no tiene porcentaje")
    void agendaSinFranjasDisponibles() {
        // Preparar
        DatoFranja bloqueada = new DatoFranja(1, 1, hora(8, 0), hora(10, 0), false);

        // Ejecutar
        LineaOcupacion linea = ocupacionTac(List.of(bloqueada), List.of());

        // Comprobar
        assertEquals(new LineaOcupacion(1, "TAC 1", 1, 0, 0, 0), linea);
        assertTrue(linea.porcentaje().isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-13: cada cita cuenta solo en su recurso, aunque sean a la misma hora")
    void dosRecursosALaMismaHora() {
        // Preparar
        Recurso ecografo = new Recurso(2, "Ecógrafo 1");
        DatoFranja franjaEcografo = new DatoFranja(2, 2, hora(8, 0), hora(10, 0), true);
        DatoCita citaTac = new DatoCita(1, hora(8, 0), hora(8, 30));
        DatoCita citaEcografo = new DatoCita(2, hora(8, 0), hora(9, 0));

        // Ejecutar
        List<LineaOcupacion> lineas = CalculadoraInformes.ocupacion(List.of(tac, ecografo),
                List.of(disponible, franjaEcografo), List.of(citaTac, citaEcografo));

        // Comprobar
        assertEquals(List.of(new LineaOcupacion(1, "TAC 1", 1, 120, 30, 0),
                new LineaOcupacion(2, "Ecógrafo 1", 1, 120, 60, 0)), lineas);
    }

    // ---- Tiempos de espera ----

    @Test
    @DisplayName("CP-CU16-14: dos entradas asignadas, de 2 y 5 días → media 3,5 y máxima 5")
    void mediaYMaximaDeLasAsignadas() {
        // Preparar
        DatoEspera dosDias = new DatoEspera(1, Prioridad.URGENTE, HOY.minusDays(10), HOY.minusDays(8));
        DatoEspera cincoDias = new DatoEspera(1, Prioridad.URGENTE, HOY.minusDays(10), HOY.minusDays(5));

        // Ejecutar
        List<LineaEsperas> lineas = CalculadoraInformes.esperas(List.of(tipo), List.of(dosDias, cincoDias), HOY);

        // Comprobar
        assertEquals(1, lineas.size());
        DatosEspera asignadas = lineas.get(0).asignadas();
        assertEquals(2, asignadas.numero());
        assertEquals(3.5, asignadas.media().getAsDouble());
        assertEquals(5, asignadas.maximoDias());
    }

    @Test
    @DisplayName("CP-CU16-15: una entrada asignada el mismo día espera 0 días y cuenta")
    void asignadaElMismoDia() {
        // Preparar
        DatoEspera entrada = new DatoEspera(1, Prioridad.URGENTE, HOY, HOY);

        // Ejecutar
        List<LineaEsperas> lineas = CalculadoraInformes.esperas(List.of(tipo), List.of(entrada), HOY);

        // Comprobar
        DatosEspera asignadas = lineas.get(0).asignadas();
        assertEquals(1, asignadas.numero());
        assertEquals(0.0, asignadas.media().getAsDouble());
    }

    @Test
    @DisplayName("CP-CU16-17: las entradas en espera y las asignadas se cuentan por separado")
    void enEsperaYAsignadasPorSeparado() {
        // Preparar
        DatoEspera enEspera = new DatoEspera(1, Prioridad.URGENTE, HOY.minusDays(9), null);
        DatoEspera asignada = new DatoEspera(1, Prioridad.URGENTE, HOY.minusDays(9), HOY.minusDays(8));

        // Ejecutar
        List<LineaEsperas> lineas = CalculadoraInformes.esperas(List.of(tipo), List.of(enEspera, asignada), HOY);

        // Comprobar
        assertEquals(List.of(new LineaEsperas(1, "TAC de abdomen", Prioridad.URGENTE,
                new DatosEspera(1, 1, 1), new DatosEspera(1, 9, 9))), lineas);
    }

    // ---- Cancelaciones ----

    @Test
    @DisplayName("CP-CU16-18: cada motivo de cancelación cuenta en su grupo")
    void unMotivoDeCadaGrupo() {
        // Preparar
        List<DatoCancelacion> citas = List.of(
                new DatoCancelacion(1, true, "Cancelada por el paciente"),
                new DatoCancelacion(1, true, "Solicitud cancelada por el médico"),
                new DatoCancelacion(1, true, "Baja del paciente"),
                new DatoCancelacion(1, true, "Avería del equipo"),
                new DatoCancelacion(1, false, null));

        // Ejecutar
        List<LineaCancelaciones> lineas = CalculadoraInformes.cancelaciones(List.of(tipo), citas);

        // Comprobar
        assertEquals(1, lineas.size());
        LineaCancelaciones linea = lineas.get(0);
        assertEquals(5, linea.totalCitas());
        assertEquals(1, linea.porMotivo().get(GrupoMotivo.PACIENTE));
        assertEquals(1, linea.porMotivo().get(GrupoMotivo.MEDICO));
        assertEquals(1, linea.porMotivo().get(GrupoMotivo.BAJA_PACIENTE));
        assertEquals(1, linea.porMotivo().get(GrupoMotivo.OTROS));
    }

    @Test
    @DisplayName("CP-CU16-19: un motivo vacío o null es OTROS")
    void motivoVacio() {
        assertEquals(GrupoMotivo.OTROS, CalculadoraInformes.grupo(""));
        assertEquals(GrupoMotivo.OTROS, CalculadoraInformes.grupo(null));
    }
}
