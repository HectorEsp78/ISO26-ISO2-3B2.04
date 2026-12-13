package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ServicioConsultaSeguimientosEnMemoriaTest {

    private static final String DNI_NO_EXISTE = "11111111H";

    @Test
    @DisplayName("CP-CU05-49: datos de ejemplo del paciente -> listado y detalle")
    void datosDeEjemplo() {
        ServicioConsultaSeguimientosEnMemoria servicio = ServicioConsultaSeguimientosEnMemoria.conDatosDeEjemplo();
        assertEquals(4, servicio.listar(ServicioConsultaSeguimientosEnMemoria.PACIENTE_EJEMPLO).size());
        DetalleSeguimientoPaciente detalle = servicio.obtener(
                ServicioConsultaSeguimientosEnMemoria.PACIENTE_EJEMPLO, 1);
        assertEquals(1, detalle.seguimiento().id());
        assertEquals(3, detalle.revisiones().size());
        assertTrue(servicio.listar(ServicioConsultaSeguimientosEnMemoria.PACIENTE_SIN_SEGUIMIENTOS).isEmpty());
    }

    @Test
    @DisplayName("CP-CU05-50: otro paciente, seguimiento ajeno, DNI inválido o inexistente -> error")
    void errores() {
        ServicioConsultaSeguimientosEnMemoria servicio = ServicioConsultaSeguimientosEnMemoria.conDatosDeEjemplo();

        ExcepcionServicioConsultaSeguimientos ajena = assertThrows(ExcepcionServicioConsultaSeguimientos.class,
                () -> servicio.obtener(ServicioConsultaSeguimientosEnMemoria.PACIENTE_EJEMPLO, 99));
        assertEquals(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, ajena.codigo());

        ExcepcionServicioConsultaSeguimientos vacia = assertThrows(ExcepcionServicioConsultaSeguimientos.class,
                () -> servicio.listar(" "));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, vacia.codigo());
        assertEquals("dni", vacia.detalle());

        ExcepcionServicioConsultaSeguimientos baja = assertThrows(ExcepcionServicioConsultaSeguimientos.class,
                () -> servicio.listar(ServicioConsultaSeguimientosEnMemoria.PACIENTE_DE_BAJA));
        assertEquals(CodigoError.PACIENTE_DE_BAJA, baja.codigo());

        ExcepcionServicioConsultaSeguimientos noExiste = assertThrows(ExcepcionServicioConsultaSeguimientos.class,
                () -> servicio.listar(DNI_NO_EXISTE));
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, noExiste.codigo());
    }
}
