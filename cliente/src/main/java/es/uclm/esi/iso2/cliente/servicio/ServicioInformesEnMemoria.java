package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.dominio.ErrorInforme;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.ValidadorInforme;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Servicio de informes sin red ni base de datos (DEC-073).
 *
 * <p>Aplica las mismas reglas y devuelve los mismos errores que el servidor (DEC-070), de modo
 * que sirve para las pruebas y para usar la interfaz sin servidor. Las pruebas de CU10 se
 * simulan con {@link PruebaSimulada}. Los datos se pierden al cerrar el cliente.</p>
 */
public class ServicioInformesEnMemoria implements ServicioInformes {

    /**
     * Prueba que el servicio da por existente, en lugar de consultar a CU10.
     *
     * @param idPrueba            identificador de la prueba
     * @param dni                 DNI/NIE del paciente
     * @param idMedicoSolicitante médico que solicitó la prueba (RN-02)
     * @param realizada           {@code true} si está {@code REALIZADA} (RN-01)
     */
    public record PruebaSimulada(long idPrueba, String dni, String idMedicoSolicitante, boolean realizada) {
    }

    private final String idMedico;
    private final Map<Long, PruebaSimulada> pruebas = new LinkedHashMap<>();
    private final Map<Long, Informe> informes = new LinkedHashMap<>();
    private final Map<Long, ImagenConContenido> imagenes = new LinkedHashMap<>();
    private final ValidadorInforme validador = new ValidadorInforme();
    private final ValidadorPaciente validadorPaciente;
    private final Clock reloj;
    private long siguienteInforme = 1;
    private long siguienteImagen = 1;

    public ServicioInformesEnMemoria(String idMedico, List<PruebaSimulada> pruebas) {
        this(idMedico, pruebas, Clock.systemDefaultZone());
    }

    public ServicioInformesEnMemoria(String idMedico, List<PruebaSimulada> pruebas, Clock reloj) {
        this.idMedico = idMedico;
        this.reloj = reloj;
        this.validadorPaciente = new ValidadorPaciente(reloj);
        pruebas.forEach(p -> this.pruebas.put(p.idPrueba(), p));
    }

    /** Servicio con unas pruebas de ejemplo, para probar la interfaz sin servidor. */
    public static ServicioInformesEnMemoria conDatosDeEjemplo(String idMedico) {
        return new ServicioInformesEnMemoria(idMedico, List.of(
                new PruebaSimulada(1, "12345678Z", idMedico, true),
                new PruebaSimulada(2, "X1234567L", idMedico, true),
                new PruebaSimulada(3, "87654321X", idMedico, false),
                new PruebaSimulada(4, "12345678Z", "OTRO_MEDICO", true)));
    }

    @Override
    public synchronized Informe crear(long idPrueba, String hallazgos, String conclusion) {
        String h = validador.normalizar(hallazgos);
        String c = validador.normalizar(conclusion);
        lanzarSiHayError(validador.validarTextos(h, c));
        PruebaSimulada prueba = pruebaDelMedico(idPrueba);
        if (!prueba.realizada()) {
            throw new ExcepcionInformes(CodigoError.PRUEBA_NO_REALIZADA);
        }
        Optional<Informe> existente = informes.values().stream().filter(i -> i.idPrueba() == idPrueba).findFirst();
        if (existente.isPresent()) {
            throw new ExcepcionInformes(CodigoError.INFORME_YA_EXISTE, String.valueOf(existente.get().id()));
        }
        Informe informe = new Informe(siguienteInforme++, idPrueba, prueba.dni(), idMedico, h, c,
                EstadoInforme.BORRADOR, ahora(), null);
        informes.put(informe.id(), informe);
        return informe;
    }

    @Override
    public synchronized Informe editar(long idInforme, String hallazgos, String conclusion) {
        Informe actual = existente(idInforme);
        if (!actual.esBorrador()) {
            throw new ExcepcionInformes(CodigoError.INFORME_NO_EDITABLE);
        }
        String h = validador.normalizar(hallazgos);
        String c = validador.normalizar(conclusion);
        lanzarSiHayError(validador.validarTextos(h, c));
        Informe editado = actual.conTextos(h, c);
        informes.put(editado.id(), editado);
        return editado;
    }

    @Override
    public synchronized Informe finalizar(long idInforme) {
        Informe actual = existente(idInforme);
        if (!actual.esBorrador()) {
            throw new ExcepcionInformes(CodigoError.INFORME_NO_EDITABLE);
        }
        Informe finalizado = actual.finalizado(ahora());
        informes.put(finalizado.id(), finalizado);
        return finalizado;
    }

    @Override
    public synchronized List<Informe> buscar(FiltroInformes filtro) {
        String dni = filtro.dni() == null ? "" : filtro.dni().strip();
        if (!dni.isEmpty()) {
            validadorPaciente.validarDni(dni).ifPresent(e -> {
                throw new ExcepcionInformes(CodigoError.CAMPO_NO_VALIDO, "dni");
            });
            dni = Paciente.normalizarDni(dni);
        }
        if (filtro.desde() != null && filtro.hasta() != null && filtro.desde().isAfter(filtro.hasta())) {
            throw new ExcepcionInformes(CodigoError.CAMPO_NO_VALIDO, "hasta");
        }
        List<Informe> resultado = new ArrayList<>();
        for (Informe i : informes.values()) {
            if (cumple(i, filtro, dni)) {
                resultado.add(i);
            }
        }
        resultado.sort(Comparator.comparing(Informe::fechaCreacion).thenComparing(Informe::id).reversed());
        return List.copyOf(resultado);
    }

    @Override
    public synchronized Informe obtener(long idInforme) {
        return existente(idInforme);
    }

    @Override
    public synchronized ImagenDiagnostica subirImagen(long idPrueba, String nombre, FormatoImagen formato,
            byte[] contenido) {
        String n = validador.normalizar(nombre);
        lanzarSiHayError(validador.validarImagen(n, formato, contenido == null ? 0 : contenido.length));
        PruebaSimulada prueba = pruebaDelMedico(idPrueba);
        if (!prueba.realizada()) {
            throw new ExcepcionInformes(CodigoError.PRUEBA_NO_REALIZADA);
        }
        ImagenDiagnostica imagen = new ImagenDiagnostica(siguienteImagen++, idPrueba, n, formato,
                contenido.length, ahora());
        imagenes.put(imagen.id(), new ImagenConContenido(imagen, contenido.clone()));
        return imagen;
    }

    @Override
    public synchronized List<ImagenDiagnostica> listarImagenes(long idPrueba) {
        pruebaDelMedico(idPrueba);
        return imagenes.values().stream().map(ImagenConContenido::imagen)
                .filter(i -> i.idPrueba() == idPrueba).toList();
    }

    @Override
    public synchronized ImagenConContenido obtenerImagen(long idImagen) {
        ImagenConContenido imagen = imagenes.get(idImagen);
        if (imagen == null || !esDelMedico(imagen.imagen().idPrueba())) {
            throw new ExcepcionInformes(CodigoError.IMAGEN_NO_DISPONIBLE);
        }
        return new ImagenConContenido(imagen.imagen(), imagen.contenido().clone());
    }

    /** Informes guardados, en orden de creación. */
    public synchronized List<Informe> todos() {
        return List.copyOf(informes.values());
    }

    private boolean cumple(Informe i, FiltroInformes filtro, String dni) {
        if (!i.idMedico().equals(idMedico)) {
            return false;
        }
        LocalDate creacion = i.fechaCreacion().toLocalDate();
        return (dni.isEmpty() || i.dni().equals(dni))
                && (filtro.idPrueba() == null || i.idPrueba() == filtro.idPrueba())
                && (filtro.desde() == null || !creacion.isBefore(filtro.desde()))
                && (filtro.hasta() == null || !creacion.isAfter(filtro.hasta()))
                && (filtro.estado() == null || i.estado() == filtro.estado());
    }

    private Informe existente(long idInforme) {
        Informe informe = informes.get(idInforme);
        if (informe == null || !informe.idMedico().equals(idMedico)) {
            throw new ExcepcionInformes(CodigoError.INFORME_NO_ENCONTRADO);
        }
        return informe;
    }

    private PruebaSimulada pruebaDelMedico(long idPrueba) {
        PruebaSimulada prueba = pruebas.get(idPrueba);
        if (prueba == null) {
            throw new ExcepcionInformes(CodigoError.PRUEBA_NO_ENCONTRADA);
        }
        if (!prueba.idMedicoSolicitante().equals(idMedico)) {
            throw new ExcepcionInformes(CodigoError.PRUEBA_NO_PERMITIDA);
        }
        return prueba;
    }

    private boolean esDelMedico(long idPrueba) {
        PruebaSimulada prueba = pruebas.get(idPrueba);
        return prueba != null && prueba.idMedicoSolicitante().equals(idMedico);
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj).withSecond(0).withNano(0);
    }

    private static void lanzarSiHayError(Optional<ErrorInforme> error) {
        error.ifPresent(e -> {
            throw new ExcepcionInformes(e.codigo(), e.campo());
        });
    }
}
