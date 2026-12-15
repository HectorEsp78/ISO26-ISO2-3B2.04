package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.dominio.ValidadorSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.net.URI;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Sistemas externos simulados en memoria, para probar el cliente sin servidor (modo {@code memoria},
 * DEC-059). Aplica las mismas reglas que el servidor: validación de los datos, nombre único sin
 * distinguir mayúsculas, sistemas que solo se desactivan, prueba solo de sistemas activos y la misma
 * simulación del sistema externo (los servidores {@code .invalid} no responden, DEC-155).
 */
public class ServicioIntegracionEnMemoria implements ServicioIntegracion {

    private final List<SistemaExterno> sistemas = new ArrayList<>();
    private final Clock reloj;
    private int siguienteId;

    public ServicioIntegracionEnMemoria(List<SistemaExterno> sistemas, Clock reloj) {
        this.sistemas.addAll(sistemas);
        this.reloj = reloj;
        this.siguienteId = sistemas.stream().mapToInt(SistemaExterno::id).max().orElse(0) + 1;
    }

    /** Los mismos sistemas de ejemplo de {@code 02_datos.sql}. */
    public static ServicioIntegracionEnMemoria conDatosDeEjemplo() {
        return new ServicioIntegracionEnMemoria(List.of(
                new SistemaExterno(1, "Historia clínica del hospital", TipoSistemaExterno.HCE,
                        "https://hce.hospital.example/fhir", true, EstadoConexion.SIN_PROBAR, null),
                new SistemaExterno(2, "Admisión del hospital", TipoSistemaExterno.ADMISION,
                        "mllp://admision.hospital.example:2575", true, EstadoConexion.SIN_PROBAR, null),
                new SistemaExterno(3, "PACS de radiología", TipoSistemaExterno.RIS_PACS,
                        "dicom://pacs.hospital.example:104", true, EstadoConexion.SIN_PROBAR, null),
                new SistemaExterno(4, "PACS antiguo", TipoSistemaExterno.RIS_PACS,
                        "dicom://pacs-antiguo.invalid:104", false, EstadoConexion.SIN_PROBAR, null)),
                Clock.systemDefaultZone());
    }

    @Override
    public List<SistemaExterno> sistemas() {
        return sistemas.stream().sorted(Comparator.comparing(SistemaExterno::nombre).thenComparingInt(SistemaExterno::id))
                .toList();
    }

    @Override
    public SistemaExterno crear(String nombre, TipoSistemaExterno tipo, String direccion) {
        comprobar(ValidadorSistemaExterno.validarDatos(nombre, tipo, direccion));
        String limpio = nombre.strip();
        exigirNombreLibre(limpio, 0);
        SistemaExterno nuevo = new SistemaExterno(siguienteId++, limpio, tipo, direccion.strip(), true,
                EstadoConexion.SIN_PROBAR, null);
        sistemas.add(nuevo);
        return nuevo;
    }

    @Override
    public SistemaExterno modificar(int id, String nombre, TipoSistemaExterno tipo, String direccion) {
        comprobar(ValidadorSistemaExterno.validarDatos(nombre, tipo, direccion));
        SistemaExterno actual = buscar(id);
        String limpio = nombre.strip();
        exigirNombreLibre(limpio, id);
        String dir = direccion.strip();
        boolean reiniciar = actual.tipo() != tipo || !actual.direccion().equals(dir);
        SistemaExterno nuevo = new SistemaExterno(id, limpio, tipo, dir, actual.activo(),
                reiniciar ? EstadoConexion.SIN_PROBAR : actual.estadoConexion(),
                reiniciar ? null : actual.ultimaPrueba());
        sistemas.set(sistemas.indexOf(actual), nuevo);
        return nuevo;
    }

    @Override
    public SistemaExterno cambiarEstado(int id, boolean activo) {
        SistemaExterno actual = buscar(id);
        SistemaExterno nuevo = actual.conActivo(activo);
        sistemas.set(sistemas.indexOf(actual), nuevo);
        return nuevo;
    }

    @Override
    public PruebaConexion probarConexion(int id) {
        SistemaExterno actual = buscar(id);
        if (!actual.activo()) {
            throw new ExcepcionServicioIntegracion(CodigoError.SISTEMA_EXTERNO_INACTIVO);
        }
        String servidor = URI.create(actual.direccion()).getHost().toLowerCase(Locale.ROOT);
        boolean responde = !servidor.endsWith(".invalid");
        SistemaExterno nuevo = actual.conPrueba(responde ? EstadoConexion.CORRECTA : EstadoConexion.FALLIDA,
                LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MINUTES));
        sistemas.set(sistemas.indexOf(actual), nuevo);
        String mensaje = "El sistema " + actual.tipo().descripcion() + " de " + servidor
                + (responde ? " responde con " + actual.tipo().estandar() : " no responde") + " (sistema simulado).";
        return new PruebaConexion(nuevo, mensaje);
    }

    // ---- Auxiliares ----

    private SistemaExterno buscar(int id) {
        return sistemas.stream().filter(s -> s.id() == id).findFirst()
                .orElseThrow(() -> new ExcepcionServicioIntegracion(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO));
    }

    private void exigirNombreLibre(String nombre, int exceptoId) {
        String buscado = nombre.toLowerCase(Locale.ROOT);
        boolean repetido = sistemas.stream()
                .anyMatch(s -> s.id() != exceptoId && s.nombre().toLowerCase(Locale.ROOT).equals(buscado));
        if (repetido) {
            throw new ExcepcionServicioIntegracion(CodigoError.SISTEMA_EXTERNO_DUPLICADO);
        }
    }

    private static void comprobar(Optional<ErrorCampo> error) {
        error.ifPresent(e -> {
            throw new ExcepcionServicioIntegracion(e.codigo(), e.campo(), null);
        });
    }
}
