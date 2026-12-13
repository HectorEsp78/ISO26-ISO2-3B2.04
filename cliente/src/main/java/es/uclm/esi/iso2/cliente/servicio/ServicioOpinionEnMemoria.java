package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.dominio.ValidadorOpinion;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.Set;

/**
 * Incidencias y encuestas simuladas en memoria, para probar el cliente sin servidor (modo
 * {@code memoria}, DEC-059). Aplica las mismas reglas que el servidor: DNI válido, paciente
 * registrado y activo, prueba realizada del propio paciente y una sola encuesta por prueba.
 */
public class ServicioOpinionEnMemoria implements ServicioOpinion {

    /** Paciente de ejemplo con tres pruebas, la 3 ya valorada. */
    public static final String PACIENTE_EJEMPLO = "12345678Z";
    /** Paciente de ejemplo sin pruebas. */
    public static final String PACIENTE_SIN_PRUEBAS = "X1234567L";
    /** Paciente de ejemplo dado de baja. */
    public static final String PACIENTE_DE_BAJA = "87654321X";

    private final Map<String, List<PruebaValorable>> pruebas = new HashMap<>();
    private final Set<String> deBaja;
    private final Set<Long> valoradas = new HashSet<>();
    private final List<IncidenciaPaciente> incidencias = new ArrayList<>();
    private final List<EncuestaSatisfaccion> encuestas = new ArrayList<>();
    private long siguienteIncidencia = 1;
    private long siguienteEncuesta = 1;

    /**
     * @param pruebas pruebas realizadas de cada paciente registrado (la clave es su DNI/NIE)
     * @param deBaja  pacientes dados de baja
     */
    public ServicioOpinionEnMemoria(Map<String, List<PruebaValorable>> pruebas, Set<String> deBaja) {
        pruebas.forEach((dni, lista) -> {
            this.pruebas.put(dni, new ArrayList<>(lista));
            lista.stream().filter(PruebaValorable::valorada).forEach(p -> valoradas.add(p.idPrueba()));
        });
        this.deBaja = Set.copyOf(deBaja);
    }

    /** Datos de ejemplo para el modo sin servidor. */
    public static ServicioOpinionEnMemoria conDatosDeEjemplo() {
        PruebaValorable rx = new PruebaValorable(1, "Radiografía de tórax", LocalDateTime.of(2026, 10, 1, 9, 0), false);
        PruebaValorable eco = new PruebaValorable(2, "Ecografía abdominal", LocalDateTime.of(2026, 11, 15, 10, 30), false);
        PruebaValorable tac = new PruebaValorable(3, "TAC craneal", LocalDateTime.of(2026, 11, 20, 8, 0), true);
        return new ServicioOpinionEnMemoria(Map.of(PACIENTE_EJEMPLO, List.of(rx, eco, tac),
                PACIENTE_SIN_PRUEBAS, List.of(), PACIENTE_DE_BAJA, List.of()), Set.of(PACIENTE_DE_BAJA));
    }

    @Override
    public List<PruebaValorable> pruebasValorables(String dni) {
        String paciente = pacienteActivo(dni);
        List<PruebaValorable> resultado = new ArrayList<>();
        for (PruebaValorable p : pruebas.get(paciente)) {
            resultado.add(new PruebaValorable(p.idPrueba(), p.tipoPrueba(), p.fechaHoraRealizacion(),
                    valoradas.contains(p.idPrueba())));
        }
        resultado.sort(Comparator.comparing(PruebaValorable::fechaHoraRealizacion).reversed()
                .thenComparing(Comparator.comparingLong(PruebaValorable::idPrueba).reversed()));
        return resultado;
    }

    @Override
    public IncidenciaPaciente registrarIncidencia(String dni, CategoriaIncidencia categoria, Long idPrueba,
            String descripcion) {
        comprobar(ValidadorOpinion.validarDni(dni));
        comprobar(ValidadorOpinion.validarIncidencia(categoria, descripcion));
        String paciente = pacienteActivo(dni);
        if (idPrueba != null) {
            exigirPrueba(paciente, idPrueba);
        }
        IncidenciaPaciente incidencia = new IncidenciaPaciente(siguienteIncidencia++, categoria, idPrueba,
                descripcion.strip(), ahora());
        incidencias.add(incidencia);
        return incidencia;
    }

    @Override
    public EncuestaSatisfaccion registrarEncuesta(String dni, long idPrueba, int trato, int espera, int instalaciones,
            String comentario) {
        comprobar(ValidadorOpinion.validarDni(dni));
        comprobar(ValidadorOpinion.validarEncuesta(trato, espera, instalaciones, comentario));
        String paciente = pacienteActivo(dni);
        exigirPrueba(paciente, idPrueba);
        if (valoradas.contains(idPrueba)) {
            throw new ExcepcionServicioOpinion(CodigoError.ENCUESTA_YA_EXISTE);
        }
        EncuestaSatisfaccion encuesta = new EncuestaSatisfaccion(siguienteEncuesta++, idPrueba, trato, espera,
                instalaciones, comentario == null ? "" : comentario.strip(), ahora());
        valoradas.add(idPrueba);
        encuestas.add(encuesta);
        return encuesta;
    }

    /** Incidencias registradas hasta ahora (para las pruebas). */
    public List<IncidenciaPaciente> incidenciasRegistradas() {
        return List.copyOf(incidencias);
    }

    /** Encuestas registradas hasta ahora (para las pruebas). */
    public List<EncuestaSatisfaccion> encuestasRegistradas() {
        return List.copyOf(encuestas);
    }

    private String pacienteActivo(String dni) {
        comprobar(ValidadorOpinion.validarDni(dni));
        String normalizado = Paciente.normalizarDni(dni);
        if (!pruebas.containsKey(normalizado)) {
            throw new ExcepcionServicioOpinion(CodigoError.PACIENTE_NO_ENCONTRADO);
        }
        if (deBaja.contains(normalizado)) {
            throw new ExcepcionServicioOpinion(CodigoError.PACIENTE_DE_BAJA);
        }
        return normalizado;
    }

    private void exigirPrueba(String paciente, long idPrueba) {
        boolean propia = pruebas.get(paciente).stream().anyMatch(p -> p.idPrueba() == idPrueba);
        if (!propia) {
            throw new ExcepcionServicioOpinion(CodigoError.PRUEBA_NO_ENCONTRADA);
        }
    }

    private static LocalDateTime ahora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    private static void comprobar(Optional<ErrorCampo> error) {
        error.ifPresent(e -> {
            throw new ExcepcionServicioOpinion(e.codigo(), e.campo(), null);
        });
    }
}
