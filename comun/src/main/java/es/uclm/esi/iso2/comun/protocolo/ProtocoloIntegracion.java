package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones y mensajes de CU20 «Integrar sistemas hospitalarios» (DEC-156), con el formato de
 * DEC-057: campos separados por «;» y escapados con {@link Protocolo}.
 *
 * <p>Un sistema externo viaja como {@code id;nombre;tipo;direccion;activo;estadoConexion;ultimaPrueba}
 * (siete campos; la fecha como {@code yyyy-MM-ddTHH:mm}, vacía si no se ha probado).</p>
 */
public final class ProtocoloIntegracion {

    public static final String LISTAR_SISTEMAS_EXTERNOS = "LISTAR_SISTEMAS_EXTERNOS";
    public static final String CREAR_SISTEMA_EXTERNO = "CREAR_SISTEMA_EXTERNO";
    public static final String MODIFICAR_SISTEMA_EXTERNO = "MODIFICAR_SISTEMA_EXTERNO";
    public static final String CAMBIAR_ESTADO_SISTEMA_EXTERNO = "CAMBIAR_ESTADO_SISTEMA_EXTERNO";
    public static final String PROBAR_CONEXION_SISTEMA_EXTERNO = "PROBAR_CONEXION_SISTEMA_EXTERNO";

    public static final int CAMPOS_SISTEMA = 7;

    public static final String CAMPO_ID = "idSistema";
    public static final String CAMPO_NOMBRE = "nombre";
    public static final String CAMPO_TIPO = "tipo";
    public static final String CAMPO_DIRECCION = "direccion";
    public static final String CAMPO_ACTIVO = "activo";

    private static final DateTimeFormatter FECHA_HORA =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private ProtocoloIntegracion() {
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionListar() {
        return Protocolo.componer(LISTAR_SISTEMAS_EXTERNOS);
    }

    public static String peticionCrear(String nombre, TipoSistemaExterno tipo, String direccion) {
        return Protocolo.componer(CREAR_SISTEMA_EXTERNO, texto(nombre), tipo(tipo), texto(direccion));
    }

    public static String peticionModificar(int id, String nombre, TipoSistemaExterno tipo, String direccion) {
        return Protocolo.componer(MODIFICAR_SISTEMA_EXTERNO, String.valueOf(id), texto(nombre), tipo(tipo),
                texto(direccion));
    }

    public static String peticionCambiarEstado(int id, boolean activo) {
        return Protocolo.componer(CAMBIAR_ESTADO_SISTEMA_EXTERNO, String.valueOf(id), String.valueOf(activo));
    }

    public static String peticionProbarConexion(int id) {
        return Protocolo.componer(PROBAR_CONEXION_SISTEMA_EXTERNO, String.valueOf(id));
    }

    // ---- Respuestas (las usa el servidor) ----

    public static String respuestaSistemas(List<SistemaExterno> sistemas) {
        List<String> campos = new ArrayList<>(List.of(Protocolo.OK, String.valueOf(sistemas.size())));
        sistemas.forEach(s -> campos.addAll(camposSistema(s)));
        return Protocolo.componer(campos);
    }

    public static String respuestaSistema(SistemaExterno sistema) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposSistema(sistema));
        return Protocolo.componer(campos);
    }

    /** {@code OK;sistema;mensaje}. */
    public static String respuestaPrueba(PruebaConexion prueba) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposSistema(prueba.sistema()));
        campos.add(texto(prueba.mensaje()));
        return Protocolo.componer(campos);
    }

    // ---- Elementos ----

    public static List<String> camposSistema(SistemaExterno s) {
        return List.of(String.valueOf(s.id()), s.nombre(), s.tipo().name(), s.direccion(), String.valueOf(s.activo()),
                s.estadoConexion().name(), fechaHora(s.ultimaPrueba()));
    }

    // ---- Lectura (la usa el cliente) ----

    /** Lee {@code n;(sistema)*n}. */
    public static List<SistemaExterno> sistemasDesdeCampos(List<String> campos) {
        if (campos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de sistemas");
        }
        int n;
        try {
            n = Integer.parseInt(campos.get(0));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de sistemas no válido", e);
        }
        if (n < 0 || campos.size() != 1L + (long) n * CAMPOS_SISTEMA) {
            throw new IllegalArgumentException("El número de campos no cuadra con " + n + " sistemas");
        }
        List<SistemaExterno> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            lista.add(sistemaDesdeCampos(campos.subList(1 + i * CAMPOS_SISTEMA, 1 + (i + 1) * CAMPOS_SISTEMA)));
        }
        return lista;
    }

    /** Lee un sistema ({@value #CAMPOS_SISTEMA} campos). */
    public static SistemaExterno sistemaDesdeCampos(List<String> c) {
        if (c.size() != CAMPOS_SISTEMA) {
            throw new IllegalArgumentException("Se esperaban " + CAMPOS_SISTEMA + " campos y hay " + c.size());
        }
        try {
            return new SistemaExterno(Integer.parseInt(c.get(0)), c.get(1), TipoSistemaExterno.valueOf(c.get(2)),
                    c.get(3), booleano(c.get(4)), EstadoConexion.valueOf(c.get(5)),
                    c.get(6).isEmpty() ? null : LocalDateTime.parse(c.get(6), FECHA_HORA));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Sistema externo no válido", e);
        }
    }

    /** Lee {@code sistema;mensaje} ({@value #CAMPOS_SISTEMA} + 1 campos). */
    public static PruebaConexion pruebaDesdeCampos(List<String> c) {
        if (c.size() != CAMPOS_SISTEMA + 1) {
            throw new IllegalArgumentException("Se esperaban " + (CAMPOS_SISTEMA + 1) + " campos y hay " + c.size());
        }
        return new PruebaConexion(sistemaDesdeCampos(c.subList(0, CAMPOS_SISTEMA)), c.get(CAMPOS_SISTEMA));
    }

    /**
     * Lee un tipo escrito con su nombre del protocolo ({@code HCE}, {@code ADMISION} o {@code RIS_PACS}).
     *
     * @throws IllegalArgumentException si no es ninguno de ellos
     */
    public static TipoSistemaExterno tipoDesdeTexto(String texto) {
        return TipoSistemaExterno.valueOf(texto);
    }

    /** Escribe una fecha y hora como {@code yyyy-MM-ddTHH:mm}; {@code null} es una cadena vacía. */
    public static String fechaHora(LocalDateTime fecha) {
        return fecha == null ? "" : fecha.format(FECHA_HORA);
    }

    // ---- Auxiliares ----

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private static String tipo(TipoSistemaExterno tipo) {
        return tipo == null ? "" : tipo.name();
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
