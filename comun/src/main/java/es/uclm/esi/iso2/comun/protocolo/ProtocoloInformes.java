package es.uclm.esi.iso2.comun.protocolo;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Operaciones del protocolo de CU09 (DEC-070): construyen las peticiones y las respuestas y leen
 * sus campos. Usa el mismo formato, escape y puerto que {@link Protocolo}.
 *
 * <p>El primer campo de toda petición es el identificador provisional del médico (DEC-072).</p>
 */
public final class ProtocoloInformes {

    public static final String CREAR_INFORME = "CREAR_INFORME";
    public static final String EDITAR_INFORME = "EDITAR_INFORME";
    public static final String FINALIZAR_INFORME = "FINALIZAR_INFORME";
    public static final String BUSCAR_INFORMES = "BUSCAR_INFORMES";
    public static final String OBTENER_INFORME = "OBTENER_INFORME";
    public static final String SUBIR_IMAGEN = "SUBIR_IMAGEN";
    public static final String LISTAR_IMAGENES = "LISTAR_IMAGENES";
    public static final String OBTENER_IMAGEN = "OBTENER_IMAGEN";

    /** Campos de un informe en el protocolo. */
    public static final int CAMPOS_INFORME = 9;
    /** Campos de una imagen en el protocolo. */
    public static final int CAMPOS_IMAGEN = 6;

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private ProtocoloInformes() {
    }

    // ---------------------------------------------------------------- peticiones

    public static String peticionCrear(String idMedico, long idPrueba, String hallazgos, String conclusion) {
        return Protocolo.componer(CREAR_INFORME, idMedico, String.valueOf(idPrueba), hallazgos, conclusion);
    }

    public static String peticionEditar(String idMedico, long idInforme, String hallazgos, String conclusion) {
        return Protocolo.componer(EDITAR_INFORME, idMedico, String.valueOf(idInforme), hallazgos, conclusion);
    }

    public static String peticionFinalizar(String idMedico, long idInforme) {
        return Protocolo.componer(FINALIZAR_INFORME, idMedico, String.valueOf(idInforme));
    }

    /** Cualquier filtro {@code null} (o DNI vacío) se envía vacío, que significa «sin filtro». */
    public static String peticionBuscar(String idMedico, String dni, Long idPrueba, LocalDate desde,
            LocalDate hasta, EstadoInforme estado) {
        return Protocolo.componer(BUSCAR_INFORMES, idMedico, dni == null ? "" : dni,
                idPrueba == null ? "" : idPrueba.toString(), desde == null ? "" : desde.toString(),
                hasta == null ? "" : hasta.toString(), estado == null ? "" : estado.name());
    }

    public static String peticionObtener(String idMedico, long idInforme) {
        return Protocolo.componer(OBTENER_INFORME, idMedico, String.valueOf(idInforme));
    }

    public static String peticionSubirImagen(String idMedico, long idPrueba, String nombre, FormatoImagen formato,
            byte[] contenido) {
        return Protocolo.componer(SUBIR_IMAGEN, idMedico, String.valueOf(idPrueba), nombre, formato.name(),
                Base64.getEncoder().encodeToString(contenido));
    }

    public static String peticionListarImagenes(String idMedico, long idPrueba) {
        return Protocolo.componer(LISTAR_IMAGENES, idMedico, String.valueOf(idPrueba));
    }

    public static String peticionObtenerImagen(String idMedico, long idImagen) {
        return Protocolo.componer(OBTENER_IMAGEN, idMedico, String.valueOf(idImagen));
    }

    // ---------------------------------------------------------------- respuestas

    public static String respuestaOk(Informe informe) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposInforme(informe));
        return Protocolo.componer(campos);
    }

    public static String respuestaOkInformes(List<Informe> informes) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(informes.size()));
        for (Informe informe : informes) {
            campos.addAll(camposInforme(informe));
        }
        return Protocolo.componer(campos);
    }

    public static String respuestaOk(ImagenDiagnostica imagen) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposImagen(imagen));
        return Protocolo.componer(campos);
    }

    public static String respuestaOkImagenes(List<ImagenDiagnostica> imagenes) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.add(String.valueOf(imagenes.size()));
        for (ImagenDiagnostica imagen : imagenes) {
            campos.addAll(camposImagen(imagen));
        }
        return Protocolo.componer(campos);
    }

    public static String respuestaOk(ImagenDiagnostica imagen, byte[] contenido) {
        List<String> campos = new ArrayList<>();
        campos.add(Protocolo.OK);
        campos.addAll(camposImagen(imagen));
        campos.add(Base64.getEncoder().encodeToString(contenido));
        return Protocolo.componer(campos);
    }

    // ------------------------------------------------- lectura de los datos de una respuesta

    /**
     * Lee un informe a partir del campo {@code desde} de los datos de una respuesta.
     *
     * @throws IllegalArgumentException si faltan campos o alguno no es válido
     */
    public static Informe informeDesdeCampos(List<String> campos, int desde) {
        comprobarLongitud(campos, desde, CAMPOS_INFORME);
        try {
            String fin = campos.get(desde + 8);
            return new Informe(Long.parseLong(campos.get(desde)), Long.parseLong(campos.get(desde + 1)),
                    campos.get(desde + 2), campos.get(desde + 3), campos.get(desde + 4), campos.get(desde + 5),
                    EstadoInforme.valueOf(campos.get(desde + 6)), LocalDateTime.parse(campos.get(desde + 7), FECHA_HORA),
                    fin.isEmpty() ? null : LocalDateTime.parse(fin, FECHA_HORA));
        } catch (NumberFormatException | DateTimeParseException e) {
            throw new IllegalArgumentException("Informe no válido en la respuesta", e);
        }
    }

    /** Lee {@code OK;<n>;<informe1>;…}: los datos empiezan por el número de informes. */
    public static List<Informe> informesDesdeCampos(List<String> datos) {
        int n = cantidad(datos, CAMPOS_INFORME);
        List<Informe> informes = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            informes.add(informeDesdeCampos(datos, 1 + i * CAMPOS_INFORME));
        }
        return informes;
    }

    public static ImagenDiagnostica imagenDesdeCampos(List<String> campos, int desde) {
        comprobarLongitud(campos, desde, CAMPOS_IMAGEN);
        try {
            return new ImagenDiagnostica(Long.parseLong(campos.get(desde)), Long.parseLong(campos.get(desde + 1)),
                    campos.get(desde + 2), FormatoImagen.valueOf(campos.get(desde + 3)),
                    Integer.parseInt(campos.get(desde + 4)), LocalDateTime.parse(campos.get(desde + 5), FECHA_HORA));
        } catch (NumberFormatException | DateTimeParseException e) {
            throw new IllegalArgumentException("Imagen no válida en la respuesta", e);
        }
    }

    /** Lee {@code OK;<n>;<imagen1>;…}: los datos empiezan por el número de imágenes. */
    public static List<ImagenDiagnostica> imagenesDesdeCampos(List<String> datos) {
        int n = cantidad(datos, CAMPOS_IMAGEN);
        List<ImagenDiagnostica> imagenes = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            imagenes.add(imagenDesdeCampos(datos, 1 + i * CAMPOS_IMAGEN));
        }
        return imagenes;
    }

    /** Lee el contenido en base64 de {@code OK;<imagen>;<contenido>}: es el último campo de los datos. */
    public static byte[] contenidoDesdeCampos(List<String> datos) {
        comprobarLongitud(datos, CAMPOS_IMAGEN, 1);
        return Base64.getDecoder().decode(datos.get(CAMPOS_IMAGEN));
    }

    /** Fecha y hora en el formato del protocolo ({@code aaaa-mm-ddThh:mm}); vacío si es {@code null}. */
    public static String formatoFechaHora(LocalDateTime fecha) {
        return fecha == null ? "" : fecha.format(FECHA_HORA);
    }

    // ------------------------------------------------------------------ privado

    private static List<String> camposInforme(Informe i) {
        return List.of(String.valueOf(i.id()), String.valueOf(i.idPrueba()), i.dni(), i.idMedico(),
                i.hallazgos(), i.conclusion(), i.estado().name(), formatoFechaHora(i.fechaCreacion()),
                formatoFechaHora(i.fechaFinalizacion()));
    }

    private static List<String> camposImagen(ImagenDiagnostica i) {
        return List.of(String.valueOf(i.id()), String.valueOf(i.idPrueba()), i.nombre(), i.formato().name(),
                String.valueOf(i.tamano()), formatoFechaHora(i.fechaAlta()));
    }

    private static int cantidad(List<String> datos, int camposPorElemento) {
        if (datos.isEmpty()) {
            throw new IllegalArgumentException("Falta el número de elementos");
        }
        int n;
        try {
            n = Integer.parseInt(datos.get(0));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Número de elementos no válido", e);
        }
        if (n < 0 || datos.size() != 1 + n * camposPorElemento) {
            throw new IllegalArgumentException("El número de campos no coincide con el de elementos");
        }
        return n;
    }

    private static void comprobarLongitud(List<String> campos, int desde, int necesarios) {
        if (desde < 0 || campos.size() < desde + necesarios) {
            throw new IllegalArgumentException("Faltan campos en la respuesta");
        }
    }
}
