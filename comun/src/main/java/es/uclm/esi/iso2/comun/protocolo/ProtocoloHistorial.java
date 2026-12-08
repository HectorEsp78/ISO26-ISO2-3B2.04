package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones del protocolo de CU03 «Consultar historial de pruebas» (DEC-101). Usa el mismo
 * formato y escape que {@link Protocolo} (DEC-057). Todas las peticiones llevan como primer campo
 * el DNI/NIE del paciente que consulta, que lo identifica de forma provisional hasta CU23 (DEC-099).
 *
 * <ul>
 *   <li>{@code CONSULTAR_HISTORIAL;dni;desde;hasta} → {@code OK;n;<prueba>…}. Las fechas son
 *       {@code aaaa-mm-dd} y opcionales (vacío = sin límite).</li>
 *   <li>{@code OBTENER_PRUEBA_HISTORIAL;dni;idPrueba} → {@code OK;<detalle>}.</li>
 *   <li>{@code <prueba>}: 5 campos {@code idPrueba;tipoPrueba;fechaHoraRealizacion;idMedico;informeDisponible}
 *       ({@code true}/{@code false}).</li>
 *   <li>{@code <detalle>}: los 5 campos de {@code <prueba>} y {@code observaciones;hallazgos;conclusion;fechaInforme}.</li>
 *   <li>Errores: {@code CAMPO_OBLIGATORIO}/{@code CAMPO_NO_VALIDO} con el nombre del campo,
 *       {@code PACIENTE_NO_ENCONTRADO}, {@code PACIENTE_DE_BAJA} y {@code PRUEBA_NO_ENCONTRADA}.</li>
 * </ul>
 */
public final class ProtocoloHistorial {

    public static final String CONSULTAR_HISTORIAL = "CONSULTAR_HISTORIAL";
    public static final String OBTENER_PRUEBA_HISTORIAL = "OBTENER_PRUEBA_HISTORIAL";

    public static final int CAMPOS_PRUEBA = 5;
    public static final int CAMPOS_DETALLE = 9;

    /** Nombres de los campos que se indican en los errores de campo. */
    public static final String CAMPO_DNI = "dni";
    public static final String CAMPO_DESDE = "desde";
    public static final String CAMPO_HASTA = "hasta";
    public static final String CAMPO_ID_PRUEBA = "idPrueba";

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter FECHA_HORA_SEGUNDOS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private ProtocoloHistorial() {
    }

    // ---- Elementos ----

    public static List<String> camposPrueba(PruebaHistorial p) {
        return List.of(String.valueOf(p.idPrueba()), p.tipoPrueba(), texto(p.fechaHoraRealizacion()), p.idMedico(),
                String.valueOf(p.informeDisponible()));
    }

    public static PruebaHistorial pruebaDesdeCampos(List<String> c, int desde) {
        try {
            return new PruebaHistorial(Long.parseLong(c.get(desde)), c.get(desde + 1),
                    LocalDateTime.parse(c.get(desde + 2)), c.get(desde + 3), booleano(c.get(desde + 4)));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Prueba del historial no válida", e);
        }
    }

    public static List<String> camposDetalle(DetallePruebaHistorial d) {
        List<String> campos = new ArrayList<>(camposPrueba(d.prueba()));
        campos.add(d.observaciones());
        campos.add(d.hallazgos());
        campos.add(d.conclusion());
        campos.add(d.fechaInforme() == null ? "" : d.fechaInforme().format(FECHA_HORA_SEGUNDOS));
        return campos;
    }

    /**
     * Detalle a partir de los campos que siguen a {@code OK}.
     *
     * @throws IllegalArgumentException si el número de campos no cuadra o algún valor no es válido
     */
    public static DetallePruebaHistorial detalleDesdeCampos(List<String> c) {
        if (c.size() != CAMPOS_DETALLE) {
            throw new IllegalArgumentException("Se esperaban " + CAMPOS_DETALLE + " campos y hay " + c.size());
        }
        PruebaHistorial prueba = pruebaDesdeCampos(c, 0);
        try {
            String fecha = c.get(8);
            return new DetallePruebaHistorial(prueba, c.get(5), c.get(6), c.get(7),
                    fecha.isEmpty() ? null : LocalDateTime.parse(fecha));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Detalle de la prueba no válido", e);
        }
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionConsultar(String dni, LocalDate desde, LocalDate hasta) {
        return Protocolo.componer(CONSULTAR_HISTORIAL, dni == null ? "" : dni, texto(desde), texto(hasta));
    }

    public static String peticionObtener(String dni, long idPrueba) {
        return Protocolo.componer(OBTENER_PRUEBA_HISTORIAL, dni == null ? "" : dni, String.valueOf(idPrueba));
    }

    // ---- Respuestas (las usa el servidor) ----

    /** {@code OK;<n>;<prueba>…}. */
    public static String respuestaHistorial(List<PruebaHistorial> pruebas) {
        List<String> campos = new ArrayList<>(List.of(Protocolo.OK, String.valueOf(pruebas.size())));
        pruebas.forEach(p -> campos.addAll(camposPrueba(p)));
        return Protocolo.componer(campos);
    }

    /** {@code OK;<detalle>}. */
    public static String respuestaDetalle(DetallePruebaHistorial detalle) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposDetalle(detalle));
        return Protocolo.componer(campos);
    }

    // ---- Lectura de listas (las usa el cliente) ----

    /** Pruebas de una respuesta {@code OK;<n>;…} (los campos que siguen a {@code OK}). */
    public static List<PruebaHistorial> historialDesdeCampos(List<String> campos) {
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
        List<PruebaHistorial> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            lista.add(pruebaDesdeCampos(campos, 1 + i * CAMPOS_PRUEBA));
        }
        return lista;
    }

    // ---- Auxiliares ----

    private static String texto(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FECHA_HORA);
    }

    private static String texto(LocalDate fecha) {
        return fecha == null ? "" : fecha.toString();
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
