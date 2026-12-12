package es.uclm.esi.iso2.servidor.operaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de los ejecutores de CU22 con CU12 y CU13 simulados: comprueban que se llama a la interfaz
 * del otro caso de uso con los datos guardados y que sus errores se devuelven con el mismo código.
 */
class EjecutoresTest {

    private final List<String> llamadas = new ArrayList<>();
    private PacienteException errorPaciente;
    private final Map<Long, Cita> citas = new LinkedHashMap<>();
    /** Id de la cita cuya reprogramación falla. */
    private long idQueFalla = -1;
    private DatosCita ultimaCita;

    private IPacienteService pacientes;
    private ICitaService servicioCitas;

    @BeforeEach
    void preparar() {
        pacientes = simular(IPacienteService.class, (p, m, a) -> {
            if (m.getName().equals("alta")) {
                Paciente recibido = (Paciente) a[0];
                llamadas.add("alta " + recibido.dni() + "|" + recibido.nombre() + "|" + recibido.telefono());
                if (errorPaciente != null) {
                    throw errorPaciente;
                }
                return recibido.normalizado();
            }
            throw new UnsupportedOperationException(m.getName());
        });
        servicioCitas = simular(ICitaService.class, (p, m, a) -> switch (m.getName()) {
            case "asignarCita" -> {
                ultimaCita = (DatosCita) a[0];
                llamadas.add("asignar");
                if (ultimaCita.idRecurso() != null && ultimaCita.idRecurso() == 99) {
                    throw new CitaException(CodigoError.SOLAPE_RECURSO, "7");
                }
                yield new Cita(15, ultimaCita.dniPaciente(), ultimaCita.idTipoPrueba(), ultimaCita.idRecurso(),
                        ultimaCita.inicio(), 30, EstadoCita.PROGRAMADA, "");
            }
            case "obtenerCita" -> {
                Cita c = citas.get((Long) a[0]);
                if (c == null) {
                    throw new CitaException(CodigoError.CITA_NO_ENCONTRADA);
                }
                yield c;
            }
            case "reprogramarCita" -> {
                long id = (Long) a[0];
                llamadas.add("reprogramar " + id + " " + a[1] + " " + a[2] + " " + a[3]);
                if (id == idQueFalla) {
                    throw new CitaException(CodigoError.SOLAPE_RECURSO, "3");
                }
                yield citas.get(id);
            }
            default -> throw new UnsupportedOperationException(m.getName());
        });
    }

    private interface Manejo {
        Object invocar(Object proxy, java.lang.reflect.Method metodo, Object[] args) throws Throwable;
    }

    @SuppressWarnings("unchecked")
    private static <T> T simular(Class<T> tipo, Manejo manejo) {
        InvocationHandler h = manejo::invocar;
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[] {tipo}, h);
    }

    private static Cita cita(long id, int recurso, LocalDateTime inicio, int duracion) {
        return new Cita(id, "12345678Z", 1, recurso, inicio, duracion, EstadoCita.PROGRAMADA, "");
    }

    // ---- Alta de paciente ----

    @Test
    @DisplayName("CP-CU22-22 El alta llama a CU12 con los datos guardados")
    void altaPaciente() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("dni", "12345678z");
        datos.put("nombre", "Ana");
        datos.put("telefono", "600123456");

        String resultado = new EjecutorAltaPaciente(pacientes).ejecutar(datos);

        assertEquals(List.of("alta 12345678z|Ana|600123456"), llamadas);
        assertEquals("Paciente 12345678Z dado de alta", resultado);
    }

    @Test
    @DisplayName("CP-CU22-23 El error de CU12 se devuelve con su código y el campo")
    void altaPacienteRechazada() {
        errorPaciente = new PacienteException(CodigoError.DNI_DUPLICADO, CampoPaciente.DNI);

        OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class,
                () -> new EjecutorAltaPaciente(pacientes).ejecutar(Map.of("dni", "12345678Z")));

        assertEquals(CodigoError.DNI_DUPLICADO, e.codigo());
        assertEquals("dni", e.detalle());
    }

    @Test
    @DisplayName("CP-CU22-24 Un error de CU12 sin campo se devuelve sin detalle")
    void altaPacienteSinCampo() {
        errorPaciente = new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO);

        OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class,
                () -> new EjecutorAltaPaciente(pacientes).ejecutar(Map.of("dni", "12345678Z")));

        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, e.codigo());
        assertEquals(null, e.detalle());
    }

    // ---- Programar cita ----

    @Test
    @DisplayName("CP-CU22-25 Programar cita convierte los datos y llama a CU13")
    void programarCita() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("dni", "12345678Z");
        datos.put("idTipoPrueba", "1");
        datos.put("idRecurso", "2");
        datos.put("inicio", "2026-12-10T09:30");

        String resultado = new EjecutorProgramarCita(servicioCitas).ejecutar(datos);

        assertEquals(new DatosCita("12345678Z", 1, 2, LocalDateTime.of(2026, 12, 10, 9, 30), null), ultimaCita);
        assertEquals("Cita 15 programada", resultado);
    }

    @Test
    @DisplayName("CP-CU22-26 Con duración indicada se envía a CU13")
    void programarCitaConDuracion() {
        new EjecutorProgramarCita(servicioCitas).ejecutar(Map.of("dni", "12345678Z", "idTipoPrueba", "1",
                "idRecurso", "2", "inicio", "2026-12-10T09:30", "duracion", "20"));

        assertEquals(20, ultimaCita.duracionMinutos());
    }

    @Test
    @DisplayName("CP-CU22-27 Un número o una fecha mal escritos son CAMPO_NO_VALIDO con su campo y no llaman a CU13")
    void programarCitaFormatoIncorrecto() {
        EjecutorProgramarCita ejecutor = new EjecutorProgramarCita(servicioCitas);

        OperacionEnCursoException numero = assertThrows(OperacionEnCursoException.class,
                () -> ejecutor.ejecutar(Map.of("dni", "12345678Z", "idTipoPrueba", "uno")));
        OperacionEnCursoException fecha = assertThrows(OperacionEnCursoException.class,
                () -> ejecutor.ejecutar(Map.of("dni", "12345678Z", "inicio", "mañana")));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, numero.codigo());
        assertEquals("idTipoPrueba", numero.detalle());
        assertEquals(CodigoError.CAMPO_NO_VALIDO, fecha.codigo());
        assertEquals("inicio", fecha.detalle());
        assertTrue(llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-28 Lo que falta lo decide CU13: se le envían los datos con null y se devuelve su error")
    void programarCitaIncompleta() {
        OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class,
                () -> new EjecutorProgramarCita(servicioCitas).ejecutar(Map.of("dni", "12345678Z", "idRecurso", "99")));

        assertEquals(CodigoError.SOLAPE_RECURSO, e.codigo());
        assertEquals("7", e.detalle());
        assertEquals(null, ultimaCita.inicio());
    }

    // ---- Reprogramar varias citas ----

    @Test
    @DisplayName("CP-CU22-29 Reprogramar varias citas llama a CU13 una a una y deja sin cambiar lo vacío")
    void reprogramarLote() {
        citas.put(15L, cita(15, 1, LocalDateTime.of(2026, 12, 9, 9, 0), 30));
        citas.put(16L, cita(16, 1, LocalDateTime.of(2026, 12, 9, 10, 0), 30));

        String resultado = new EjecutorReprogramarCitas(servicioCitas).ejecutar(
                Map.of("citas", "15,2,2026-12-10T09:30,20\n\n16,,2026-12-10T10:00,"));

        assertEquals(List.of("reprogramar 15 2 2026-12-10T09:30 20", "reprogramar 16 null 2026-12-10T10:00 null"),
                llamadas);
        assertEquals("2 citas reprogramadas", resultado);
    }

    @Test
    @DisplayName("CP-CU22-30 Si una cita falla se devuelven las anteriores a como estaban y el error lleva la línea")
    void reprogramarLoteTodasONinguna() {
        citas.put(15L, cita(15, 1, LocalDateTime.of(2026, 12, 9, 9, 0), 30));
        citas.put(16L, cita(16, 1, LocalDateTime.of(2026, 12, 9, 10, 0), 30));
        idQueFalla = 16;

        OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class,
                () -> new EjecutorReprogramarCitas(servicioCitas).ejecutar(
                        Map.of("citas", "15,2,2026-12-10T09:30,20\n16,2,2026-12-10T09:40,")));

        assertEquals(CodigoError.SOLAPE_RECURSO, e.codigo());
        assertEquals("citas:2", e.detalle());
        assertEquals(List.of("reprogramar 15 2 2026-12-10T09:30 20", "reprogramar 16 2 2026-12-10T09:40 null",
                "reprogramar 15 1 2026-12-09T09:00 30"), llamadas);
    }

    @Test
    @DisplayName("CP-CU22-31 Una línea mal escrita se rechaza sin tocar ninguna cita")
    void reprogramarLoteLineaIncorrecta() {
        citas.put(15L, cita(15, 1, LocalDateTime.of(2026, 12, 9, 9, 0), 30));
        EjecutorReprogramarCitas ejecutor = new EjecutorReprogramarCitas(servicioCitas);

        String[][] casos = {
            {"15,2,2026-12-10T09:30,20\n15,2", "citas:2", "CAMPO_NO_VALIDO"},
            {"15,2,ayer,20", "citas:1", "CAMPO_NO_VALIDO"},
            {"quince,2,,", "citas:1", "CAMPO_NO_VALIDO"},
            {",2,,", "citas:1", "CAMPO_OBLIGATORIO"},
            {"15,,,", "citas:1", "CAMPO_OBLIGATORIO"},
            {"  \n ", "citas", "CAMPO_OBLIGATORIO"},
        };
        for (String[] caso : casos) {
            OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class,
                    () -> ejecutor.ejecutar(Map.of("citas", caso[0])));
            assertEquals(caso[1], e.detalle(), caso[0]);
            assertEquals(CodigoError.valueOf(caso[2]), e.codigo(), caso[0]);
        }
        assertTrue(llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-32 Una cita que no existe da su error con la línea y no cambia nada")
    void reprogramarLoteCitaInexistente() {
        citas.put(15L, cita(15, 1, LocalDateTime.of(2026, 12, 9, 9, 0), 30));

        OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class,
                () -> new EjecutorReprogramarCitas(servicioCitas).ejecutar(
                        Map.of("citas", "15,2,,\n77,2,,")));

        assertEquals(CodigoError.CITA_NO_ENCONTRADA, e.codigo());
        assertEquals("citas:2", e.detalle());
        assertEquals(List.of("reprogramar 15 2 null null", "reprogramar 15 1 2026-12-09T09:00 30"), llamadas);
    }

    @Test
    @DisplayName("CP-CU22-33 Una sola cita se resume en singular")
    void reprogramarUna() {
        citas.put(15L, cita(15, 1, LocalDateTime.of(2026, 12, 9, 9, 0), 30));

        assertEquals("1 cita reprogramada",
                new EjecutorReprogramarCitas(servicioCitas).ejecutar(Map.of("citas", "15,2,,")));
    }
}
