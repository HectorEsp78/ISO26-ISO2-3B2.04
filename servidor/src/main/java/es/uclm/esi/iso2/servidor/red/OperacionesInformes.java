package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformes;
import es.uclm.esi.iso2.servidor.informes.IInformeService;
import es.uclm.esi.iso2.servidor.informes.ImagenConContenido;
import es.uclm.esi.iso2.servidor.informes.InformeException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU09 (DEC-070): convierten los campos recibidos en llamadas a
 * {@link IInformeService} y su resultado en la línea de respuesta. Aquí solo se comprueba el
 * formato de los campos; el servicio decide si son obligatorios y si son válidos.
 */
public final class OperacionesInformes {

    private static final String CAMPO_ID_PRUEBA = "idPrueba";
    private static final String CAMPO_ID_INFORME = "idInforme";
    private static final String CAMPO_ID_IMAGEN = "idImagen";
    private static final String CAMPO_DESDE = "desde";
    private static final String CAMPO_HASTA = "hasta";
    private static final String CAMPO_ESTADO = "estado";
    private static final String CAMPO_FORMATO = "formato";
    private static final String CAMPO_CONTENIDO = "contenido";

    private OperacionesInformes() {
    }

    /** Registra en el manejador las operaciones de informes e imágenes. */
    public static void registrar(ManejadorPeticiones manejador, IInformeService servicio) {
        manejador.registrar(ProtocoloInformes.CREAR_INFORME, a -> responder(4, a,
                () -> ProtocoloInformes.respuestaOk(servicio.crearInforme(
                        a.get(0), numero(a.get(1), CAMPO_ID_PRUEBA), a.get(2), a.get(3)))));

        manejador.registrar(ProtocoloInformes.EDITAR_INFORME, a -> responder(4, a,
                () -> ProtocoloInformes.respuestaOk(servicio.editarInforme(
                        a.get(0), numero(a.get(1), CAMPO_ID_INFORME), a.get(2), a.get(3)))));

        manejador.registrar(ProtocoloInformes.FINALIZAR_INFORME, a -> responder(2, a,
                () -> ProtocoloInformes.respuestaOk(servicio.finalizarInforme(
                        a.get(0), numero(a.get(1), CAMPO_ID_INFORME)))));

        manejador.registrar(ProtocoloInformes.BUSCAR_INFORMES, a -> responder(6, a,
                () -> ProtocoloInformes.respuestaOkInformes(servicio.buscarInformes(
                        a.get(0),
                        a.get(1),
                        numero(a.get(2), CAMPO_ID_PRUEBA),
                        fecha(a.get(3), CAMPO_DESDE),
                        fecha(a.get(4), CAMPO_HASTA),
                        estado(a.get(5))))));

        manejador.registrar(ProtocoloInformes.OBTENER_INFORME, a -> responder(2, a,
                () -> ProtocoloInformes.respuestaOk(servicio.obtenerInforme(
                        a.get(0), numero(a.get(1), CAMPO_ID_INFORME)))));

        manejador.registrar(ProtocoloInformes.SUBIR_IMAGEN, a -> responder(5, a,
                () -> ProtocoloInformes.respuestaOk(servicio.adjuntarImagen(
                        a.get(0),
                        numero(a.get(1), CAMPO_ID_PRUEBA),
                        a.get(2),
                        formato(a.get(3)),
                        contenido(a.get(4))))));

        manejador.registrar(ProtocoloInformes.LISTAR_IMAGENES, a -> responder(2, a,
                () -> ProtocoloInformes.respuestaOkImagenes(servicio.listarImagenes(
                        a.get(0), numero(a.get(1), CAMPO_ID_PRUEBA)))));

        manejador.registrar(ProtocoloInformes.OBTENER_IMAGEN, a -> responder(2, a, () -> {
            ImagenConContenido resultado = servicio.obtenerImagen(a.get(0), numero(a.get(1), CAMPO_ID_IMAGEN));
            return ProtocoloInformes.respuestaOk(resultado.imagen(), resultado.contenido());
        }));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link InformeException} en {@code ERROR;<código>[;<detalle>]}.
     *
     * @throws IllegalArgumentException si el número de argumentos no es el esperado (el manejador
     *                                  responde {@code PETICION_NO_VALIDA})
     */
    private static String responder(int argumentos, List<String> a, Supplier<String> operacion) {
        if (a.size() != argumentos) {
            throw new IllegalArgumentException("Se esperaban " + argumentos + " argumentos y hay " + a.size());
        }
        try {
            return operacion.get();
        } catch (InformeException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    // ---- Conversión de campos: vacío → null; mal formado → CAMPO_NO_VALIDO con el nombre del campo ----

    private static Long numero(String texto, String campo) {
        return convertir(texto, campo, Long::valueOf);
    }

    private static LocalDate fecha(String texto, String campo) {
        return convertir(texto, campo, LocalDate::parse);
    }

    private static EstadoInforme estado(String texto) {
        return convertir(texto, CAMPO_ESTADO, EstadoInforme::valueOf);
    }

    /** El formato lo escribe el cliente; uno desconocido es {@code IMAGEN_FORMATO_NO_VALIDO} (CA-08). */
    private static FormatoImagen formato(String texto) {
        try {
            return FormatoImagen.valueOf(texto.strip().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new InformeException(CodigoError.IMAGEN_FORMATO_NO_VALIDO);
        }
    }

    /** Contenido en base64; vacío → arreglo vacío (el servicio responde que falta el contenido). */
    private static byte[] contenido(String texto) {
        try {
            return Base64.getDecoder().decode(texto.strip());
        } catch (IllegalArgumentException e) {
            throw new InformeException(CodigoError.CAMPO_NO_VALIDO, CAMPO_CONTENIDO);
        }
    }

    private static <T> T convertir(String texto, String campo, Function<String, T> conversion) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return conversion.apply(limpio);
        } catch (IllegalArgumentException | DateTimeParseException e) {
            throw new InformeException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }
}
