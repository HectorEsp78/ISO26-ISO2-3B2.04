package es.uclm.esi.iso2.servidor.historial;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.ValidadorHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.citas.ComprobacionPaciente;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Reglas de CU03 «Consultar historial de pruebas» (DEC-099 a DEC-102).
 *
 * <p>Antes de cada consulta valida el DNI/NIE y comprueba con CU12 que el paciente existe y está
 * activo (la misma comprobación que usa CU13, DEC-064). Después lee el historial con
 * {@link HistorialDAO}, que solo consulta.</p>
 */
public class HistorialService implements IHistorialService {

    private final HistorialDAO dao;
    private final ComprobacionPaciente pacientes;

    public HistorialService(HistorialDAO dao, ComprobacionPaciente pacientes) {
        this.dao = dao;
        this.pacientes = pacientes;
    }

    @Override
    public List<PruebaHistorial> consultarHistorial(String dni, LocalDate desde, LocalDate hasta) {
        // Flujo 6.1: primero se validan el DNI/NIE y las fechas (paso 4) y después se comprueba
        // el paciente (paso 5), así un rango invertido da CAMPO_NO_VALIDO sea cual sea el paciente.
        comprobar(ValidadorHistorial.validarDni(dni));
        comprobar(ValidadorHistorial.validarRango(desde, hasta));
        String paciente = pacienteActivo(dni);
        return dao.buscarPorPaciente(paciente, desde, hasta);
    }

    @Override
    public DetallePruebaHistorial consultarPrueba(String dni, long idPrueba) {
        String paciente = pacienteActivo(dni);
        return dao.buscarDetalle(paciente, idPrueba)
                .orElseThrow(() -> new HistorialException(CodigoError.PRUEBA_NO_ENCONTRADA));
    }

    /**
     * Valida el DNI/NIE y comprueba que el paciente existe y no está de baja.
     *
     * @return el DNI/NIE normalizado
     */
    private String pacienteActivo(String dni) {
        comprobar(ValidadorHistorial.validarDni(dni));
        String normalizado = Paciente.normalizarDni(dni);
        EstadoPaciente estado;
        try {
            estado = pacientes.comprobar(normalizado);
        } catch (PacienteException e) {
            throw new HistorialException(e.codigo());
        }
        if (estado == EstadoPaciente.BAJA) {
            throw new HistorialException(CodigoError.PACIENTE_DE_BAJA);
        }
        return normalizado;
    }

    private static void comprobar(Optional<ErrorCampo> error) {
        error.ifPresent(e -> {
            throw new HistorialException(e.codigo(), e.campo());
        });
    }
}
