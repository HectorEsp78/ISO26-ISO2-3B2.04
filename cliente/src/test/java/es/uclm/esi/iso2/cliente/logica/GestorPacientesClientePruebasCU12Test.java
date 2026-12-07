package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicio;
import es.uclm.esi.iso2.cliente.servicio.ServicioPacientes;
import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.ValidadorPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Pruebas cruzadas del CU12 en el cliente (DEC-052, DEC-096), diseñadas con la skill
 * {@code pruebas-cu}. Casos {@code CP-CU12-12}, {@code CP-CU12-13} y {@code CP-CU12-57} a
 * {@code CP-CU12-62}, más los casos de caja blanca {@code CP-CU12-63} a {@code CP-CU12-67}
 * añadidos en el paso 4 para cubrir las ramas que quedaban.
 *
 * <p>El servidor se sustituye por {@link ServicioFalso}, un doble propio que registra las llamadas
 * y lanza el error que necesite cada caso (sin librerías de objetos simulados).</p>
 */
class GestorPacientesClientePruebasCU12Test {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    private ServicioFalso servicio;
    private GestorPacientesCliente gestor;

    @BeforeEach
    void setUp() {
        servicio = new ServicioFalso();
        gestor = new GestorPacientesCliente(servicio, new ValidadorPaciente(HOY));
    }

    @AfterEach
    void tearDown() {
        gestor = null;
        servicio = null;
    }

    private static Paciente p0() {
        return new Paciente("12345678Z", "CMCM000000000004", "María", "Pérez Gómez", "1992-07-15",
                Paciente.MUJER, "611222333", "maria.perez@example.com", "C/ Toledo 3, Ciudad Real",
                EstadoPaciente.ACTIVO);
    }

    /**
     * Doble de {@link ServicioPacientes}: devuelve lo que recibe (o P0) y, si se le indica un
     * código de error, lanza {@link ExcepcionServicio} con él.
     */
    private static final class ServicioFalso implements ServicioPacientes {
        private final List<String> llamadas = new ArrayList<>();
        private CodigoError error;
        private CampoPaciente campoError;
        private EstadoPaciente estado = EstadoPaciente.ACTIVO;

        private void fallarCon(CodigoError codigo, CampoPaciente campo) {
            this.error = codigo;
            this.campoError = campo;
        }

        private void registrar(String llamada) {
            llamadas.add(llamada);
            if (error != null) {
                throw new ExcepcionServicio(error, campoError);
            }
        }

        @Override
        public Paciente alta(Paciente paciente) {
            registrar("alta|" + paciente.dni());
            return paciente;
        }

        @Override
        public Paciente buscar(String dni) {
            registrar("buscar|" + dni);
            return p0();
        }

        @Override
        public Paciente modificar(Paciente paciente) {
            registrar("modificar|" + paciente.dni());
            return paciente;
        }

        @Override
        public Paciente baja(String dni) {
            registrar("baja|" + dni);
            return p0().conEstado(EstadoPaciente.BAJA);
        }

        @Override
        public EstadoPaciente comprobar(String dni) {
            registrar("comprobar|" + dni);
            return estado;
        }
    }

    // ============================================================ 2.1 casos válidos (Each Use)

    @Test
    @DisplayName("CP-CU12-12: Alta con datos válidos: éxito, mensaje de confirmación y una llamada al servidor")
    void cp12AltaValida() {
        Resultado r = gestor.alta(p0());

        assertTrue(r.exito());
        assertEquals("Paciente María Pérez Gómez dado de alta correctamente.", r.mensaje());
        assertEquals(p0(), r.paciente());
        assertEquals(List.of("alta|12345678Z"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU12-13: Baja de un paciente activo y comprobación de que existe y está activo")
    void cp13BajaYComprobarActivo() {
        Resultado baja = gestor.baja(p0());
        Resultado comprobar = gestor.comprobar("12345678Z");

        assertTrue(baja.exito());
        assertEquals("Paciente María Pérez Gómez dado de baja.", baja.mensaje());
        assertTrue(comprobar.exito());
        assertEquals("El paciente 12345678Z existe y está activo.", comprobar.mensaje());
        assertEquals(List.of("baja|12345678Z", "comprobar|12345678Z"), servicio.llamadas);
    }

    // =============================================== 2.2 casos inválidos y de excepción

    @Test
    @DisplayName("CP-CU12-57: Alta con nombre vacío y teléfono no válido: marca los dos campos y no llama al servidor")
    void cp57AltaVariosErrores() {
        Paciente p = p0();
        Paciente entrada = new Paciente(p.dni(), p.tarjetaSanitaria(), "", p.apellidos(), p.fechaNacimiento(),
                p.sexo(), "511222333", p.correo(), p.direccion(), p.estado());

        Resultado r = gestor.alta(entrada);

        assertFalse(r.exito());
        assertEquals(List.of(CampoPaciente.NOMBRE, CampoPaciente.TELEFONO), r.camposConError());
        assertTrue(r.mensaje().endsWith("Revisa también los demás campos marcados."));
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU12-58: Alta que el servidor rechaza por DNI duplicado: mensaje y campo DNI marcado")
    void cp58AltaDniDuplicadoEnServidor() {
        servicio.fallarCon(CodigoError.DNI_DUPLICADO, null);

        Resultado r = gestor.alta(p0());

        assertFalse(r.exito());
        assertEquals("Ya existe un paciente con ese DNI/NIE.", r.mensaje());
        assertEquals(List.of(CampoPaciente.DNI), r.camposConError());
        assertFalse(r.sinConexion());
    }

    @Test
    @DisplayName("CP-CU12-59: Alta sin conexión con el servidor: resultado sinConexion con su mensaje (FA-08)")
    void cp59AltaSinConexion() {
        servicio.fallarCon(CodigoError.SIN_CONEXION, null);

        Resultado r = gestor.alta(p0());

        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertEquals(MensajesError.mensaje(CodigoError.SIN_CONEXION, null), r.mensaje());
    }

    @Test
    @DisplayName("CP-CU12-60: Buscar un DNI que no existe en el servidor: informa de que no existe (FA-04)")
    void cp60BuscarNoEncontrado() {
        servicio.fallarCon(CodigoError.PACIENTE_NO_ENCONTRADO, null);

        Resultado r = gestor.buscar("12345678Z");

        assertFalse(r.exito());
        assertEquals("No existe ningún paciente con ese DNI/NIE.", r.mensaje());
        assertEquals(List.of("buscar|12345678Z"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU12-61: Buscar con un DNI no válido: marca el campo DNI y no llama al servidor")
    void cp61BuscarDniNoValido() {
        Resultado r = gestor.buscar("12345678A");

        assertFalse(r.exito());
        assertEquals(List.of(CampoPaciente.DNI), r.camposConError());
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU12-62: Modificar o dar de baja a un paciente de baja: error y no llama al servidor (CA-07)")
    void cp62OperarConPacienteDeBaja() {
        Paciente deBaja = p0().conEstado(EstadoPaciente.BAJA);
        String esperado = MensajesError.mensaje(CodigoError.PACIENTE_DE_BAJA, null);

        Resultado modificar = gestor.modificar(deBaja);
        Resultado baja = gestor.baja(deBaja);

        assertFalse(modificar.exito());
        assertEquals(esperado, modificar.mensaje());
        assertFalse(baja.exito());
        assertEquals(esperado, baja.mensaje());
        assertTrue(servicio.llamadas.isEmpty());
    }

    // ==================================== 2.3 casos de caja blanca (cobertura de ramas)

    @Test
    @DisplayName("CP-CU12-63: Modificar un paciente activo con datos válidos: se guarda y confirma")
    void cp63ModificarActivoValido() {
        Resultado r = gestor.modificar(p0());

        assertTrue(r.exito());
        assertEquals("Datos de María Pérez Gómez guardados correctamente.", r.mensaje());
        assertEquals(List.of("modificar|12345678Z"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU12-64: Modificar un paciente activo con un teléfono no válido: error y no llama al servidor")
    void cp64ModificarActivoTelefonoNoValido() {
        Paciente p = p0();
        Paciente entrada = new Paciente(p.dni(), p.tarjetaSanitaria(), p.nombre(), p.apellidos(),
                p.fechaNacimiento(), p.sexo(), "61122233", p.correo(), p.direccion(), p.estado());

        Resultado r = gestor.modificar(entrada);

        assertFalse(r.exito());
        assertEquals(List.of(CampoPaciente.TELEFONO), r.camposConError());
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU12-65: Comprobar un paciente de baja: avisa de que existe pero está dado de baja")
    void cp65ComprobarPacienteDeBaja() {
        servicio.estado = EstadoPaciente.BAJA;

        Resultado r = gestor.comprobar("12345678Z");

        assertFalse(r.exito());
        assertEquals("El paciente 12345678Z existe, pero está dado de baja.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU12-66: Comprobar con un DNI no válido: marca el campo DNI y no llama al servidor")
    void cp66ComprobarDniNoValido() {
        Resultado r = gestor.comprobar("12345678A");

        assertFalse(r.exito());
        assertEquals(List.of(CampoPaciente.DNI), r.camposConError());
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU12-67: Sin paciente seleccionado no se puede modificar")
    void cp67PuedeModificarSinPaciente() {
        assertFalse(gestor.puedeModificar(null));
        assertTrue(gestor.puedeModificar(p0()));
    }
}
