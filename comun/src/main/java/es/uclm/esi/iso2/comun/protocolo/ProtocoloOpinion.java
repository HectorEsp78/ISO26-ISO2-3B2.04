package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones del protocolo de CU04 «Registrar incidencias y encuestas» (DEC-140). Usa el mismo
 * formato y escape que {@link Protocolo} (DEC-057). Todas las peticiones llevan como primer campo
 * el DNI/NIE del paciente, que lo identifica de forma provisional hasta CU23 (DEC-099).
 *
 * <ul>
 *   <li>{@code LISTAR_PRUEBAS_VALORABLES;dni} → {@code OK;n;<prueba>…}.</li>
 *   <li>{@code REGISTRAR_INCIDENCIA;dni;categoria;idPrueba;descripcion} → {@code OK;<incidencia>}.
 *       {@code idPrueba} vacío significa que no se refiere a ninguna prueba.</li>
 *   <li>{@code REGISTRAR_ENCUESTA;dni;idPrueba;trato;espera;instalaciones;comentario} →
 *       {@code OK;<encuesta>}.</li>
 *   <li>{@code <prueba>}: 4 campos {@code idPrueba;tipoPrueba;fechaHoraRealizacion;valorada}
 *       ({@code true}/{@code false}).</li>
 *   <li>{@code <incidencia>}: 5 campos {@code id;categoria;idPrueba;descripcion;fechaHora}.</li>
 *   <li>{@code <encuesta>}: 7 campos {@code id;idPrueba;trato;espera;instalaciones;comentario;fechaHora}.</li>
 *   <li>Errores: {@code CAMPO_OBLIGATORIO}/{@code CAMPO_NO_VALIDO} con el nombre del campo,
 *       {@code PACIENTE_NO_ENCONTRADO}, {@code PACIENTE_DE_BAJA}, {@code PRUEBA_NO_ENCONTRADA} y
 *       {@code ENCUESTA_YA_EXISTE}.</li>
 * </ul>
 */
public final class ProtocoloOpinion {

    public static final String LISTAR_PRUEBAS_VALORABLES = "LISTAR_PRUEBAS_VALORABLES";
    public static final String REGISTRAR_INCIDENCIA = "REGISTRAR_INCIDENCIA";
    public static final String REGISTRAR_ENCUESTA = "REGISTRAR_ENCUESTA";

    public static final int CAMPOS_PRUEBA = 4;
    public static final int CAMPOS_INCIDENCIA = 5;
    public static final int CAMPOS_ENCUESTA = 7;

    /** Nombres de los campos que se indican en los errores de campo. */
    public static final String CAMPO_DNI = "dni";
    public static final String CAMPO_CATEGORIA = "categoria";
    public static final String CAMPO_ID_PRUEBA = "idPrueba";
    public static final String CAMPO_DESCRIPCION = "descripcion";
    public static final String CAMPO_TRATO = "trato";
    public static final String CAMPO_ESPERA = "espera";
    public static final String CAMPO_INSTALACIONES = "instalaciones";
    public static final String CAMPO_COMENTARIO = "comentario";

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter FECHA_HORA_SEGUNDOS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private ProtocoloOpinion() {
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionListar(String dni) {
        return Protocolo.componer(LISTAR_PRUEBAS_VALORABLES, texto(dni));
    }

    /**
     * @param idPrueba prueba a la que se refiere, o {@code null}
     */
    public static String peticionIncidencia(String dni, CategoriaIncidencia categoria, Long idPrueba,
            String descripcion) {
        return Protocolo.componer(REGISTRAR_INCIDENCIA, texto(dni), categoria == null ? "" : categoria.name(),
                idPrueba == null ? "" : String.valueOf(idPrueba), texto(descripcion));
    }

    public static String peticionEncuesta(String dni, long idPrueba, int trato, int espera, int instalaciones,
            String comentario) {
        return Protocolo.componer(REGISTRAR_ENCUESTA, texto(dni), String.valueOf(idPrueba), String.valueOf(trato),
                String.valueOf(espera), String.valueOf(instalaciones), texto(comentario));
    }

    // ---- Respuestas (las usa el servidor) ----

    /** {@code OK;<n>;<prueba>…}. */
    public static String respuestaPruebas(List<PruebaValorable> pruebas) {
        List<String> campos = new ArrayList<>(List.of(Protocolo.OK, String.valueOf(pruebas.size())));
        pruebas.forEach(p -> campos.addAll(camposPrueba(p)));
        return Protocolo.componer(campos);
    }

    /** {@code OK;<incidencia>}. */
    public static String respuestaIncidencia(IncidenciaPaciente incidencia) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposIncidencia(incidencia));
        return Protocolo.componer(campos);
    }

    /** {@code OK;<encuesta>}. */
    public static String respuestaEncuesta(EncuestaSatisfaccion encuesta) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposEncuesta(encuesta));
        return Protocolo.componer(campos);
    }

    // ---- Elementos ----

    public static List<String> camposPrueba(PruebaValorable p) {
        return List.of(String.valueOf(p.idPrueba()), p.tipoPrueba(), texto(p.fechaHoraRealizacion()),
                String.valueOf(p.valorada()));
    }

    public static List<String> camposIncidencia(IncidenciaPaciente i) {
        return List.of(String.valueOf(i.id()), i.categoria().name(),
                i.idPrueba() == null ? "" : String.valueOf(i.idPrueba()), i.descripcion(), segundos(i.fechaHora()));
    }

    public static List<String> camposEncuesta(EncuestaSatisfaccion e) {
        return List.of(String.valueOf(e.id()), String.valueOf(e.idPrueba()), String.valueOf(e.trato()),
                String.valueOf(e.espera()), String.valueOf(e.instalaciones()), e.comentario(), segundos(e.fechaHora()));
    }

    // ---- Lectura (la usa el cliente) ----

    /**
     * Pruebas de una respuesta {@code OK;<n>;…} (los campos que siguen a {@code OK}).
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static List<PruebaValorable> pruebasDesdeCampos(List<String> campos) {
        if (campos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de pruebas");
        }
        int n;
        try {
            n = Integer.parseInt(campos.get(0));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de pruebas no válido", e);
        }
        if (n < 0 || campos.size() != 1 + n * CAMPOS_PRUEBA) {
            throw new IllegalArgumentException("El número de campos no cuadra con " + n + " pruebas");
        }
        List<PruebaValorable> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int d = 1 + i * CAMPOS_PRUEBA;
            try {
                lista.add(new PruebaValorable(Long.parseLong(campos.get(d)), campos.get(d + 1),
                        LocalDateTime.parse(campos.get(d + 2)), booleano(campos.get(d + 3))));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Prueba no válida", e);
            }
        }
        return lista;
    }

    /**
     * Incidencia a partir de los campos que siguen a {@code OK}.
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static IncidenciaPaciente incidenciaDesdeCampos(List<String> c) {
        if (c.size() != CAMPOS_INCIDENCIA) {
            throw new IllegalArgumentException("Se esperaban " + CAMPOS_INCIDENCIA + " campos y hay " + c.size());
        }
        try {
            return new IncidenciaPaciente(Long.parseLong(c.get(0)), CategoriaIncidencia.valueOf(c.get(1)),
                    c.get(2).isEmpty() ? null : Long.valueOf(c.get(2)), c.get(3), LocalDateTime.parse(c.get(4)));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Incidencia no válida", e);
        }
    }

    /**
     * Encuesta a partir de los campos que siguen a {@code OK}.
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static EncuestaSatisfaccion encuestaDesdeCampos(List<String> c) {
        if (c.size() != CAMPOS_ENCUESTA) {
            throw new IllegalArgumentException("Se esperaban " + CAMPOS_ENCUESTA + " campos y hay " + c.size());
        }
        try {
            return new EncuestaSatisfaccion(Long.parseLong(c.get(0)), Long.parseLong(c.get(1)),
                    Integer.parseInt(c.get(2)), Integer.parseInt(c.get(3)), Integer.parseInt(c.get(4)), c.get(5),
                    LocalDateTime.parse(c.get(6)));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Encuesta no válida", e);
        }
    }

    // ---- Auxiliares ----

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private static String texto(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FECHA_HORA);
    }

    private static String segundos(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FECHA_HORA_SEGUNDOS);
    }

    /** Solo acepta {@code true} o {@code false}, para detectar respuestas mal formadas. */
    private static boolean booleano(String texto) {
        if ("true".equals(texto)) {
            return true;
        }
        if ("false".equals(texto)) {
            return false;
        }
        throw new IllegalArgumentException("Valor booleano no válido: " + texto);
    }
}
