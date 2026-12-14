package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioConsultaSeguimientos;
import es.uclm.esi.iso2.cliente.servicio.IServicioConsultaSeguimientos;
import es.uclm.esi.iso2.cliente.servicio.ServicioConsultaSeguimientosEnMemoria;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GestorConsultaSeguimientosClienteTest {

    private static final String DNI = ServicioConsultaSeguimientosEnMemoria.PACIENTE_EJEMPLO;

    private final GestorConsultaSeguimientosCliente gestor = new GestorConsultaSeguimientosCliente(
            ServicioConsultaSeguimientosEnMemoria.conDatosDeEjemplo());

    @Test
    @DisplayName("CP-CU05-54: DNI vacío o inválido -> error en el campo")
    void dniNoValido() {
        ResultadoConsultaSeguimientos<?> vacio = gestor.listar(" ");
        assertFalse(vacio.exito());
        assertEquals("dni", vacio.campoConError());

        ResultadoConsultaSeguimientos<?> invalido = gestor.listar("12345678A");
        assertFalse(invalido.exito());
        assertEquals("dni", invalido.campoConError());
    }

    @Test
    @DisplayName("CP-CU05-55/56: listado correcto y listado vacío informativo")
    void listado() {
        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> correcto = gestor.listar(DNI);
        assertTrue(correcto.exito());
        assertEquals(4, correcto.valor().size());

        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> vacio = gestor.listar(
                ServicioConsultaSeguimientosEnMemoria.PACIENTE_SIN_SEGUIMIENTOS);
        assertTrue(vacio.exito());
        assertTrue(vacio.valor().isEmpty());
        assertEquals(MensajesConsultaSeguimientos.SIN_SEGUIMIENTOS, vacio.mensaje());
    }

    @Test
    @DisplayName("CP-CU05-57: error de negocio del servicio -> resultado con mensaje")
    void errorDeNegocio() {
        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> noExiste = gestor.listar("11111111H");
        assertFalse(noExiste.exito());
        assertEquals(MensajesConsultaSeguimientos.mensaje(CodigoError.PACIENTE_NO_ENCONTRADO, null),
                noExiste.mensaje());

        ResultadoConsultaSeguimientos<DetalleSeguimientoPaciente> ajeno = gestor.obtener(DNI, 99);
        assertFalse(ajeno.exito());
        assertEquals(MensajesConsultaSeguimientos.mensaje(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, null),
                ajeno.mensaje());
    }

    @Test
    @DisplayName("CP-CU05-58: servicio sin conexión -> resultado sin conexión")
    void sinConexion() {
        IServicioConsultaSeguimientos caido = new IServicioConsultaSeguimientos() {
            @Override
            public List<SeguimientoPaciente> listar(String dni) {
                throw new ExcepcionServicioConsultaSeguimientos(CodigoError.SIN_CONEXION);
            }

            @Override
            public DetalleSeguimientoPaciente obtener(String dni, long idSeguimiento) {
                throw new ExcepcionServicioConsultaSeguimientos(CodigoError.SIN_CONEXION);
            }
        };
        GestorConsultaSeguimientosCliente sinConexion = new GestorConsultaSeguimientosCliente(caido);
        ResultadoConsultaSeguimientos<?> resultado = sinConexion.listar(DNI);
        assertFalse(resultado.exito());
        assertTrue(resultado.sinConexion());
    }

    @Test
    @DisplayName("Detalle correcto e id no válido")
    void detalle() {
        ResultadoConsultaSeguimientos<DetalleSeguimientoPaciente> detalle = gestor.obtener(DNI, 1);
        assertTrue(detalle.exito());
        assertEquals(3, detalle.valor().revisiones().size());

        ResultadoConsultaSeguimientos<DetalleSeguimientoPaciente> idInvalido = gestor.obtener(DNI, 0);
        assertFalse(idInvalido.exito());
        assertEquals("idSeguimiento", idInvalido.campoConError());
    }
}
