package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.dominio.ValidadorHorario;
import es.uclm.esi.iso2.comun.dominio.ValidadorTipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Configuración simulada en memoria, para probar el cliente sin servidor (modo {@code memoria},
 * DEC-059). Aplica las mismas reglas que el servidor: validación de los datos, nombre de tipo único
 * sin distinguir mayúsculas, tipos que solo se desactivan y tramos de un día sin solapes.
 */
public class ServicioConfiguracionEnMemoria implements ServicioConfiguracion {

    private final List<TipoPrueba> tipos = new ArrayList<>();
    private final List<TramoSemanal> horario = new ArrayList<>();
    private int siguienteId;

    /**
     * @param tipos   tipos de prueba iniciales
     * @param horario tramos iniciales del horario del centro
     */
    public ServicioConfiguracionEnMemoria(List<TipoPrueba> tipos, List<TramoSemanal> horario) {
        this.tipos.addAll(tipos);
        this.horario.addAll(horario);
        this.siguienteId = tipos.stream().mapToInt(TipoPrueba::id).max().orElse(0) + 1;
    }

    /** Datos de ejemplo para el modo sin servidor: los mismos tipos de {@code 02_datos.sql} y de lunes a viernes de 08:00 a 20:00. */
    public static ServicioConfiguracionEnMemoria conDatosDeEjemplo() {
        List<TramoSemanal> horario = new ArrayList<>();
        for (int dia = 1; dia <= 5; dia++) {
            horario.add(new TramoSemanal(dia, LocalTime.of(8, 0), LocalTime.of(20, 0)));
        }
        return new ServicioConfiguracionEnMemoria(List.of(
                new TipoPrueba(1, "Radiografía de tórax", 15, "No requiere preparación", false, false, true),
                new TipoPrueba(2, "Ecografía abdominal", 30, "Ayuno de 6 horas", false, false, true),
                new TipoPrueba(3, "Mamografía", 20, "No usar desodorante ni cremas", false, false, true),
                new TipoPrueba(4, "TAC craneal", 30, "Retirar objetos metálicos", true, true, true),
                new TipoPrueba(5, "Resonancia magnética de rodilla", 45, "Retirar objetos metálicos", false, true, true),
                new TipoPrueba(6, "Gammagrafía", 45, "", false, true, false)), horario);
    }

    @Override
    public List<TipoPrueba> tiposPrueba() {
        return tipos.stream().sorted(Comparator.comparing(TipoPrueba::nombre).thenComparing(TipoPrueba::id)).toList();
    }

    @Override
    public TipoPrueba crearTipo(String nombre, int duracionMinutos, String preparacion, boolean requiereContraste,
            boolean requiereConsentimiento) {
        comprobar(ValidadorTipoPrueba.validarDatos(nombre, duracionMinutos, preparacion));
        String limpio = nombre.strip();
        exigirNombreLibre(limpio, 0);
        TipoPrueba tipo = new TipoPrueba(siguienteId++, limpio, duracionMinutos, texto(preparacion),
                requiereContraste, requiereConsentimiento, true);
        tipos.add(tipo);
        return tipo;
    }

    @Override
    public TipoPrueba modificarTipo(int id, String nombre, int duracionMinutos, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento) {
        comprobar(ValidadorTipoPrueba.validarDatos(nombre, duracionMinutos, preparacion));
        TipoPrueba actual = buscar(id);
        String limpio = nombre.strip();
        exigirNombreLibre(limpio, id);
        TipoPrueba nuevo = new TipoPrueba(id, limpio, duracionMinutos, texto(preparacion), requiereContraste,
                requiereConsentimiento, actual.activo());
        tipos.set(tipos.indexOf(actual), nuevo);
        return nuevo;
    }

    @Override
    public TipoPrueba cambiarEstadoTipo(int id, boolean activo) {
        TipoPrueba actual = buscar(id);
        TipoPrueba nuevo = new TipoPrueba(id, actual.nombre(), actual.duracionMinutos(), actual.preparacion(),
                actual.requiereContraste(), actual.requiereConsentimiento(), activo);
        tipos.set(tipos.indexOf(actual), nuevo);
        return nuevo;
    }

    @Override
    public List<TramoSemanal> horario() {
        return horario.stream()
                .sorted(Comparator.comparingInt(TramoSemanal::dia).thenComparing(TramoSemanal::apertura)).toList();
    }

    @Override
    public List<TramoSemanal> guardarHorarioDia(int dia, List<TramoHorario> tramos) {
        comprobar(ValidadorHorario.validarHorarioDia(dia, tramos));
        horario.removeIf(t -> t.dia() == dia);
        tramos.forEach(t -> horario.add(new TramoSemanal(dia, t.apertura(), t.cierre())));
        return horario();
    }

    // ---- Auxiliares ----

    private TipoPrueba buscar(int id) {
        return tipos.stream().filter(t -> t.id() == id).findFirst()
                .orElseThrow(() -> new ExcepcionServicioConfiguracion(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO));
    }

    private void exigirNombreLibre(String nombre, int exceptoId) {
        String buscado = nombre.toLowerCase(Locale.ROOT);
        boolean repetido = tipos.stream()
                .anyMatch(t -> t.id() != exceptoId && t.nombre().toLowerCase(Locale.ROOT).equals(buscado));
        if (repetido) {
            throw new ExcepcionServicioConfiguracion(CodigoError.TIPO_PRUEBA_DUPLICADO);
        }
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.strip();
    }

    private static void comprobar(Optional<ErrorCampo> error) {
        error.ifPresent(e -> {
            throw new ExcepcionServicioConfiguracion(e.codigo(), e.campo(), null);
        });
    }
}
