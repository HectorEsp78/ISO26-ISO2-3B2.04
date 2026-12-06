package es.uclm.esi.iso2.servidor.informes;

import es.uclm.esi.iso2.comun.dominio.ErrorInforme;
import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.EstadoPrueba;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.ValidadorInforme;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.pruebas.DatosPrueba;
import es.uclm.esi.iso2.servidor.pruebas.IConsultaPruebas;
import es.uclm.esi.iso2.servidor.pruebas.PruebaException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Reglas de negocio de CU09 (DEC-069, DEC-070 y DEC-072). Depende de interfaces para la consulta
 * de pruebas (CU10), el aviso al paciente (CU02) y el almacén de imágenes, de modo que se puede
 * probar sin que esos casos de uso estén integrados.
 */
public class InformeService implements IInformeService {

    private static final System.Logger LOG = System.getLogger(InformeService.class.getName());
    private static final String CAMPO_MEDICO = "medico";
    private static final String CAMPO_PRUEBA = "idPrueba";
    private static final String CAMPO_INFORME = "idInforme";
    private static final String CAMPO_IMAGEN = "idImagen";
    private static final int MAX_MEDICO = 20;

    private final InformeDAO dao;
    private final IConsultaPruebas pruebas;
    private final INotificador notificador;
    private final IAlmacenImagenes almacen;
    private final Clock reloj;
    private final ValidadorInforme validador = new ValidadorInforme();
    private final ValidadorPaciente validadorPaciente;

    public InformeService(InformeDAO dao, IConsultaPruebas pruebas, INotificador notificador,
            IAlmacenImagenes almacen) {
        this(dao, pruebas, notificador, almacen, Clock.systemDefaultZone());
    }

    public InformeService(InformeDAO dao, IConsultaPruebas pruebas, INotificador notificador,
            IAlmacenImagenes almacen, Clock reloj) {
        this.dao = dao;
        this.pruebas = pruebas;
        this.notificador = notificador;
        this.almacen = almacen;
        this.reloj = reloj;
        this.validadorPaciente = new ValidadorPaciente(reloj);
    }

    @Override
    public Informe crearInforme(String idMedico, Long idPrueba, String hallazgos, String conclusion) {
        String medico = medico(idMedico);
        long prueba = obligatorio(idPrueba, CAMPO_PRUEBA);
        String textoHallazgos = validador.normalizar(hallazgos);
        String textoConclusion = validador.normalizar(conclusion);
        validador.validarTextos(textoHallazgos, textoConclusion).ifPresent(InformeService::lanzar);

        DatosPrueba datos = pruebaDelMedico(prueba, medico);
        if (datos.estado() != EstadoPrueba.REALIZADA) {
            throw new InformeException(CodigoError.PRUEBA_NO_REALIZADA);
        }
        Optional<Informe> existente = dao.buscarPorPrueba(prueba);
        if (existente.isPresent()) {
            throw new InformeException(CodigoError.INFORME_YA_EXISTE, String.valueOf(existente.get().id()));
        }
        return dao.insertar(prueba, datos.dniPaciente(), medico, textoHallazgos, textoConclusion, ahora());
    }

    @Override
    public Informe editarInforme(String idMedico, Long idInforme, String hallazgos, String conclusion) {
        String medico = medico(idMedico);
        long id = obligatorio(idInforme, CAMPO_INFORME);
        String textoHallazgos = validador.normalizar(hallazgos);
        String textoConclusion = validador.normalizar(conclusion);
        validador.validarTextos(textoHallazgos, textoConclusion).ifPresent(InformeService::lanzar);

        Informe informe = informeDelMedico(id, medico);
        if (!informe.esBorrador() || !dao.actualizarTextosSiBorrador(id, textoHallazgos, textoConclusion)) {
            throw new InformeException(CodigoError.INFORME_NO_EDITABLE);
        }
        return informe.conTextos(textoHallazgos, textoConclusion);
    }

    @Override
    public Informe finalizarInforme(String idMedico, Long idInforme) {
        String medico = medico(idMedico);
        long id = obligatorio(idInforme, CAMPO_INFORME);
        Informe informe = informeDelMedico(id, medico);
        LocalDateTime fecha = ahora();
        if (!informe.esBorrador() || !dao.finalizarSiBorrador(id, fecha)) {
            throw new InformeException(CodigoError.INFORME_NO_EDITABLE);
        }
        // El aviso se pide después de confirmar el cambio: si falla, el informe sigue FINALIZADO (FA-11).
        try {
            notificador.avisarInformeDisponible(informe.dni(), id);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "No se pudo avisar al paciente del informe " + id, e);
        }
        return informe.finalizado(fecha);
    }

    @Override
    public List<Informe> buscarInformes(String idMedico, String dni, Long idPrueba, LocalDate desde,
            LocalDate hasta, EstadoInforme estado) {
        String medico = medico(idMedico);
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new InformeException(CodigoError.CAMPO_NO_VALIDO, "hasta");
        }
        String dniLimpio = validador.normalizar(dni);
        if (!dniLimpio.isEmpty()) {
            validadorPaciente.validarDni(dniLimpio).ifPresent(e -> {
                throw new InformeException(CodigoError.CAMPO_NO_VALIDO, "dni");
            });
            dniLimpio = Paciente.normalizarDni(dniLimpio);
        }
        return dao.buscar(medico, dniLimpio.isEmpty() ? null : dniLimpio, idPrueba, desde, hasta, estado);
    }

    @Override
    public Informe obtenerInforme(String idMedico, Long idInforme) {
        String medico = medico(idMedico);
        return informeDelMedico(obligatorio(idInforme, CAMPO_INFORME), medico);
    }

    @Override
    public ImagenDiagnostica adjuntarImagen(String idMedico, Long idPrueba, String nombre, FormatoImagen formato,
            byte[] contenido) {
        String medico = medico(idMedico);
        long prueba = obligatorio(idPrueba, CAMPO_PRUEBA);
        String nombreLimpio = validador.normalizar(nombre);
        int tamano = contenido == null ? 0 : contenido.length;
        validador.validarImagen(nombreLimpio, formato, tamano).ifPresent(InformeService::lanzar);

        DatosPrueba datos = pruebaDelMedico(prueba, medico);
        if (datos.estado() != EstadoPrueba.REALIZADA) {
            throw new InformeException(CodigoError.PRUEBA_NO_REALIZADA);
        }
        ImagenDiagnostica imagen = dao.insertarImagen(prueba, nombreLimpio, formato, tamano, ahora());
        // Primero la fila (para tener el id) y después el fichero; si este falla, se deshace la fila (DEC-071).
        try {
            almacen.guardar(imagen.id(), formato, contenido);
        } catch (RuntimeException e) {
            dao.borrarImagen(imagen.id());
            throw e;
        }
        return imagen;
    }

    @Override
    public List<ImagenDiagnostica> listarImagenes(String idMedico, Long idPrueba) {
        String medico = medico(idMedico);
        long prueba = obligatorio(idPrueba, CAMPO_PRUEBA);
        pruebaDelMedico(prueba, medico);
        return dao.listarImagenes(prueba);
    }

    @Override
    public ImagenConContenido obtenerImagen(String idMedico, Long idImagen) {
        String medico = medico(idMedico);
        long id = obligatorio(idImagen, CAMPO_IMAGEN);
        ImagenDiagnostica imagen = dao.buscarImagen(id)
                .orElseThrow(() -> new InformeException(CodigoError.IMAGEN_NO_DISPONIBLE));
        pruebaDelMedico(imagen.idPrueba(), medico);
        return new ImagenConContenido(imagen, almacen.leer(id, imagen.formato()));
    }

    // ---- Auxiliares ----

    /** La prueba debe existir (CA-03) y ser de un paciente del médico (RN-02, CA-04). */
    private DatosPrueba pruebaDelMedico(long idPrueba, String idMedico) {
        DatosPrueba prueba;
        try {
            prueba = pruebas.obtenerPrueba(idPrueba);
        } catch (PruebaException e) {
            // CU10 informa con su propia excepción; aquí se traduce al error del protocolo de CU09
            throw new InformeException(e.codigo(), e.detalle());
        }
        if (!idMedico.equals(prueba.idMedico())) {
            throw new InformeException(CodigoError.PRUEBA_NO_PERMITIDA);
        }
        return prueba;
    }

    /** Un informe de otro médico se trata como si no existiera, para no revelar su existencia. */
    private Informe informeDelMedico(long id, String idMedico) {
        return dao.buscarPorId(id)
                .filter(i -> i.idMedico().equals(idMedico))
                .orElseThrow(() -> new InformeException(CodigoError.INFORME_NO_ENCONTRADO));
    }

    private String medico(String idMedico) {
        String limpio = validador.normalizar(idMedico);
        if (limpio.isEmpty()) {
            throw new InformeException(CodigoError.CAMPO_OBLIGATORIO, CAMPO_MEDICO);
        }
        if (limpio.length() > MAX_MEDICO) {
            throw new InformeException(CodigoError.CAMPO_NO_VALIDO, CAMPO_MEDICO);
        }
        return limpio;
    }

    private static long obligatorio(Long valor, String campo) {
        if (valor == null) {
            throw new InformeException(CodigoError.CAMPO_OBLIGATORIO, campo);
        }
        return valor;
    }

    private static void lanzar(ErrorInforme error) {
        throw new InformeException(error.codigo(), error.campo());
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj).withNano(0);
    }
}
