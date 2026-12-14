package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones y mensajes de CU17 «Configurar parámetros del sistema» (DEC-150), con el formato de
 * DEC-057: campos separados por «;» y escapados con {@link Protocolo}.
 *
 * <p>Un tipo de prueba viaja como {@code id;nombre;duracionMinutos;preparacion;requiereContraste;
 * requiereConsentimiento;activo} y un tramo como {@code dia;apertura;cierre} (hora {@code HH:mm}).</p>
 */
public final class ProtocoloConfiguracion {

    public static final String LISTAR_TODOS_TIPOS_PRUEBA = "LISTAR_TODOS_TIPOS_PRUEBA";
    public static final String CREAR_TIPO_PRUEBA = "CREAR_TIPO_PRUEBA";
    public static final String MODIFICAR_TIPO_PRUEBA = "MODIFICAR_TIPO_PRUEBA";
    public static final String CAMBIAR_ESTADO_TIPO_PRUEBA = "CAMBIAR_ESTADO_TIPO_PRUEBA";
    public static final String OBTENER_HORARIO = "OBTENER_HORARIO";
    public static final String GUARDAR_HORARIO_DIA = "GUARDAR_HORARIO_DIA";

    public static final int CAMPOS_TIPO = 7;
    public static final int CAMPOS_TRAMO = 3;

    public static final String CAMPO_ID_TIPO = "idTipoPrueba";
    public static final String CAMPO_NOMBRE = "nombre";
    public static final String CAMPO_DURACION = "duracionMinutos";
    public static final String CAMPO_PREPARACION = "preparacion";
    public static final String CAMPO_CONTRASTE = "requiereContraste";
    public static final String CAMPO_CONSENTIMIENTO = "requiereConsentimiento";
    public static final String CAMPO_ACTIVO = "activo";
    public static final String CAMPO_DIA = "dia";
    public static final String CAMPO_TRAMOS = "tramos";

    private static final DateTimeFormatter HORA =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private ProtocoloConfiguracion() {
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionListarTipos() {
        return Protocolo.componer(LISTAR_TODOS_TIPOS_PRUEBA);
    }

    public static String peticionCrearTipo(String nombre, int duracionMinutos, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento) {
        return Protocolo.componer(CREAR_TIPO_PRUEBA, texto(nombre), String.valueOf(duracionMinutos),
                texto(preparacion), String.valueOf(requiereContraste), String.valueOf(requiereConsentimiento));
    }

    public static String peticionModificarTipo(int id, String nombre, int duracionMinutos, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento) {
        return Protocolo.componer(MODIFICAR_TIPO_PRUEBA, String.valueOf(id), texto(nombre),
                String.valueOf(duracionMinutos), texto(preparacion), String.valueOf(requiereContraste),
                String.valueOf(requiereConsentimiento));
    }

    public static String peticionCambiarEstadoTipo(int id, boolean activo) {
        return Protocolo.componer(CAMBIAR_ESTADO_TIPO_PRUEBA, String.valueOf(id), String.valueOf(activo));
    }

    public static String peticionObtenerHorario() {
        return Protocolo.componer(OBTENER_HORARIO);
    }

    public static String peticionGuardarHorarioDia(int dia, List<TramoHorario> tramos) {
        List<String> campos = new ArrayList<>(List.of(GUARDAR_HORARIO_DIA, String.valueOf(dia),
                String.valueOf(tramos.size())));
        for (TramoHorario t : tramos) {
            campos.add(hora(t.apertura()));
            campos.add(hora(t.cierre()));
        }
        return Protocolo.componer(campos);
    }

    // ---- Respuestas (las usa el servidor) ----

    public static String respuestaTipos(List<TipoPrueba> tipos) {
        List<String> campos = new ArrayList<>(List.of(Protocolo.OK, String.valueOf(tipos.size())));
        tipos.forEach(t -> campos.addAll(camposTipo(t)));
        return Protocolo.componer(campos);
    }

    public static String respuestaTipo(TipoPrueba tipo) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposTipo(tipo));
        return Protocolo.componer(campos);
    }

    public static String respuestaHorario(List<TramoSemanal> horario) {
        List<String> campos = new ArrayList<>(List.of(Protocolo.OK, String.valueOf(horario.size())));
        horario.forEach(t -> campos.addAll(camposTramo(t)));
        return Protocolo.componer(campos);
    }

    // ---- Elementos ----

    public static List<String> camposTipo(TipoPrueba t) {
        return List.of(String.valueOf(t.id()), t.nombre(), String.valueOf(t.duracionMinutos()), t.preparacion(),
                String.valueOf(t.requiereContraste()), String.valueOf(t.requiereConsentimiento()),
                String.valueOf(t.activo()));
    }

    public static List<String> camposTramo(TramoSemanal t) {
        return List.of(String.valueOf(t.dia()), hora(t.apertura()), hora(t.cierre()));
    }

    // ---- Lectura (la usa el cliente) ----

    /** Lee {@code n;(tipo)*n}. */
    public static List<TipoPrueba> tiposDesdeCampos(List<String> campos) {
        int n = numeroDeElementos(campos, CAMPOS_TIPO, "tipos de prueba");
        List<TipoPrueba> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            lista.add(tipoDesdeCampos(campos.subList(1 + i * CAMPOS_TIPO, 1 + (i + 1) * CAMPOS_TIPO)));
        }
        return lista;
    }

    /** Lee un tipo de prueba ({@value #CAMPOS_TIPO} campos). */
    public static TipoPrueba tipoDesdeCampos(List<String> c) {
        if (c.size() != CAMPOS_TIPO) {
            throw new IllegalArgumentException("Se esperaban " + CAMPOS_TIPO + " campos y hay " + c.size());
        }
        try {
            return new TipoPrueba(Integer.parseInt(c.get(0)), c.get(1), Integer.parseInt(c.get(2)), c.get(3),
                    booleano(c.get(4)), booleano(c.get(5)), booleano(c.get(6)));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Tipo de prueba no válido", e);
        }
    }

    /** Lee {@code n;(tramo)*n}. */
    public static List<TramoSemanal> horarioDesdeCampos(List<String> campos) {
        int n = numeroDeElementos(campos, CAMPOS_TRAMO, "tramos");
        List<TramoSemanal> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int d = 1 + i * CAMPOS_TRAMO;
            try {
                lista.add(new TramoSemanal(Integer.parseInt(campos.get(d)), LocalTime.parse(campos.get(d + 1), HORA),
                        LocalTime.parse(campos.get(d + 2), HORA)));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Tramo no válido", e);
            }
        }
        return lista;
    }

    /** Lee una hora {@code HH:mm}; lanza {@link java.time.format.DateTimeParseException} si no lo es. */
    public static LocalTime horaDesdeTexto(String texto) {
        return LocalTime.parse(texto, HORA);
    }

    /** Escribe una hora como {@code HH:mm}. */
    public static String hora(LocalTime hora) {
        return hora == null ? "" : hora.format(HORA);
    }

    // ---- Auxiliares ----

    private static int numeroDeElementos(List<String> campos, int camposPorElemento, String nombre) {
        if (campos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de " + nombre);
        }
        int n;
        try {
            n = Integer.parseInt(campos.get(0));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de " + nombre + " no válido", e);
        }
        if (n < 0 || campos.size() != 1L + (long) n * camposPorElemento) {
            throw new IllegalArgumentException("El número de campos no cuadra con " + n + " " + nombre);
        }
        return n;
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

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
