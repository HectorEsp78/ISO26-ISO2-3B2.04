package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ServicioInformesEnMemoria;
import es.uclm.esi.iso2.cliente.servicio.ServicioInformesEnMemoria.PruebaSimulada;
import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.dominio.ValidadorInforme;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** «Finalizar» desde el formulario guarda antes lo escrito (CU09, flujo 6.2). */
class GestorInformesGuardarYFinalizarTest {

    private static final String MEDICO = "MED1";

    private GestorInformesCliente gestor;
    private Informe borrador;

    @BeforeEach
    void preparar() {
        gestor = new GestorInformesCliente(new ServicioInformesEnMemoria(MEDICO,
                List.of(new PruebaSimulada(1, "12345678Z", MEDICO, true))));
        borrador = gestor.crear("1", "Hallazgo inicial", "Conclusión inicial").valor();
    }

    @Test
    void guardaLosCambiosYFinaliza() {
        ResultadoInformes<Informe> r = gestor.guardarYFinalizar(borrador, " Hallazgo nuevo ", "Conclusión nueva");

        assertTrue(r.exito());
        assertEquals(EstadoInforme.FINALIZADO, r.valor().estado());
        assertEquals("Hallazgo nuevo", r.valor().hallazgos());
        assertEquals("Conclusión nueva", r.valor().conclusion());
        assertEquals("Hallazgo nuevo", gestor.obtener(borrador.id()).valor().hallazgos());
    }

    @Test
    void siLosTextosNoSonValidosNoFinaliza() {
        ResultadoInformes<Informe> r = gestor.guardarYFinalizar(borrador, "", "Conclusión");

        assertFalse(r.exito());
        assertEquals(List.of(ValidadorInforme.CAMPO_HALLAZGOS), r.camposConError());
        assertEquals(EstadoInforme.BORRADOR, gestor.obtener(borrador.id()).valor().estado());
    }

    @Test
    void unInformeFinalizadoNoSePuedeVolverAFinalizar() {
        Informe finalizado = gestor.finalizar(borrador).valor();

        ResultadoInformes<Informe> r = gestor.guardarYFinalizar(finalizado, "Otro", "Otra");

        assertFalse(r.exito());
        assertEquals("El informe ya está finalizado y no se puede modificar.", r.mensaje());
    }
}
