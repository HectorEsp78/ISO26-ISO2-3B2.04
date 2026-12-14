package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones y mensajes de CU24 «Crear copia de seguridad» (DEC-167), con el formato de DEC-057:
 * campos separados por «;» y escapados con {@link Protocolo}.
 *
 * <p>Una copia viaja como {@code nombre;fechaHora;tamano} (tres campos; la fecha como
 * {@code uuuu-MM-ddTHH:mm:ss} y el tamaño en bytes). Ninguna de las dos peticiones lleva argumentos.</p>
 */
public final class ProtocoloCopiasSeguridad {

    public static final String CREAR_COPIA_SEGURIDAD = "CREAR_COPIA_SEGURIDAD";
    public static final String LISTAR_COPIAS_SEGURIDAD = "LISTAR_COPIAS_SEGURIDAD";

    public static final int CAMPOS_COPIA = 3;

    private static final DateTimeFormatter FECHA_HORA =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);

    private ProtocoloCopiasSeguridad() {
    }

    // ---- Peticiones (las usa el cliente) ----

    public static String peticionCrear() {
        return Protocolo.componer(CREAR_COPIA_SEGURIDAD);
    }

    public static String peticionListar() {
        return Protocolo.componer(LISTAR_COPIAS_SEGURIDAD);
    }

    // ---- Respuestas (las usa el servidor) ----

    /** {@code OK;nombre;fechaHora;tamano}. */
    public static String respuestaCopia(CopiaSeguridad copia) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposCopia(copia));
        return Protocolo.componer(campos);
    }

    /** {@code OK;n;(nombre;fechaHora;tamano)*n}. */
    public static String respuestaLista(List<CopiaSeguridad> copias) {
        List<String> campos = new ArrayList<>(List.of(Protocolo.OK, String.valueOf(copias.size())));
        copias.forEach(c -> campos.addAll(camposCopia(c)));
        return Protocolo.componer(campos);
    }

    /** {@code ERROR;COPIA_FALLIDA;motivo}. */
    public static String respuestaFallo(MotivoFalloCopia motivo) {
        return Protocolo.respuestaErrorConDetalle(CodigoError.COPIA_FALLIDA, motivo.name());
    }

    public static List<String> camposCopia(CopiaSeguridad c) {
        return List.of(c.nombre(), FECHA_HORA.format(c.fechaHora()), String.valueOf(c.tamano()));
    }

    // ---- Lectura (la usa el cliente) ----

    /**
     * Lee una copia ({@value #CAMPOS_COPIA} campos).
     *
     * @throws IllegalArgumentException si no tiene tres campos o alguno no es válido
     */
    public static CopiaSeguridad copiaDesdeCampos(List<String> c) {
        if (c.size() != CAMPOS_COPIA) {
            throw new IllegalArgumentException("Se esperaban " + CAMPOS_COPIA + " campos y hay " + c.size());
        }
        try {
            return new CopiaSeguridad(c.get(0), LocalDateTime.parse(c.get(1), FECHA_HORA), Long.parseLong(c.get(2)));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Copia de seguridad no válida", e);
        }
    }

    /**
     * Lee {@code n;(copia)*n}.
     *
     * @throws IllegalArgumentException si el número no es válido o no cuadra con los campos
     */
    public static List<CopiaSeguridad> listaDesdeCampos(List<String> campos) {
        if (campos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de copias");
        }
        int n;
        try {
            n = Integer.parseInt(campos.get(0));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de copias no válido", e);
        }
        if (n < 0 || campos.size() != 1L + (long) n * CAMPOS_COPIA) {
            throw new IllegalArgumentException("El número de campos no cuadra con " + n + " copias");
        }
        List<CopiaSeguridad> lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            lista.add(copiaDesdeCampos(campos.subList(1 + i * CAMPOS_COPIA, 1 + (i + 1) * CAMPOS_COPIA)));
        }
        return lista;
    }

    /**
     * Lee el motivo de un {@code COPIA_FALLIDA}.
     *
     * @return el motivo, o {@code null} si no viene o no es ninguno de {@link MotivoFalloCopia}
     */
    public static MotivoFalloCopia motivoDesdeTexto(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return MotivoFalloCopia.valueOf(texto);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
