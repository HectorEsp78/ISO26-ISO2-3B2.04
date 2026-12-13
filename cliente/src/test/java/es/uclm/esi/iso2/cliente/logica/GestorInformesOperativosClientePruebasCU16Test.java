package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ServicioInformesOperativos;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformesOperativosEnMemoria;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GestorInformesOperativosClientePruebasCU16Test {

    @Test
    @DisplayName("CP-CU16-132: fechas inválidas -> error en el campo, sin llamar al servicio")
    void fechasInvalidas() {
        Espia espia = new Espia();
        GestorInformesOperativosCliente gestor = new GestorInformesOperativosCliente(espia);

        ResultadoInformesOperativos<List<LineaOcupacion>> sinDesde =
                gestor.ocupacion("", "31/12/2026", null);
        assertFalse(sinDesde.exito());
        assertEquals("desde", sinDesde.campoConError());

        ResultadoInformesOperativos<List<LineaOcupacion>> hastaInvalida =
                gestor.ocupacion("01/12/2026", "31/02/2026", null);
        assertFalse(hastaInvalida.exito());
        assertEquals("hasta", hastaInvalida.campoConError());

        assertEquals(0, espia.llamadas);
    }

    @Test
    @DisplayName("CP-CU16-133: cancelaciones añade Total; esperas sin datos informa")
    void totalYSinDatos() {
        GestorInformesOperativosCliente gestor = new GestorInformesOperativosCliente(
                ServicioInformesOperativosEnMemoria.conDatosDeEjemplo());

        ResultadoInformesOperativos<List<LineaCancelaciones>> cancelaciones =
                gestor.cancelaciones("01/12/2026", "31/12/2026", null);
        assertTrue(cancelaciones.exito());
        LineaCancelaciones ultima = cancelaciones.valor().get(cancelaciones.valor().size() - 1);
        assertEquals(0, ultima.idTipoPrueba());
        assertEquals(LineaCancelaciones.NOMBRE_TOTAL, ultima.tipoPrueba());

        ResultadoInformesOperativos<List<LineaEsperas>> esperas =
                gestor.esperas("01/01/2027", "31/01/2027", null);
        assertTrue(esperas.exito());
        assertEquals(MensajesInformesOperativos.SIN_DATOS, esperas.mensaje());
    }

    private static final class Espia implements ServicioInformesOperativos {

        private int llamadas;

        @Override
        public List<Recurso> listarRecursos() {
            llamadas++;
            return List.of();
        }

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            llamadas++;
            return List.of();
        }

        @Override
        public List<LineaOcupacion> ocupacion(LocalDate desde, LocalDate hasta, Integer idRecurso) {
            llamadas++;
            return List.of();
        }

        @Override
        public List<LineaEsperas> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            llamadas++;
            return List.of();
        }

        @Override
        public List<LineaCancelaciones> cancelaciones(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            llamadas++;
            return List.of();
        }
    }
}
