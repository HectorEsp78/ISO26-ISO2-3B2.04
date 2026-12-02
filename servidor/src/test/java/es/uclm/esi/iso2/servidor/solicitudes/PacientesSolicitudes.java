package es.uclm.esi.iso2.servidor.solicitudes;

import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;

/**
 * Versión simulada de {@code IPacienteService} para las pruebas de CU06. Solo implementa
 * {@code comprobar(dni)}; el resto de operaciones no se usan.
 */
public final class PacientesSolicitudes implements IPacienteService {

    public static final String ACTIVO = "12345678Z";
    public static final String OTRO_ACTIVO = "X1234567L";
    public static final String DE_BAJA = "87654321X";
    /** DNI con formato correcto que no está registrado. */
    public static final String NO_EXISTE = "11111111H";
    /** DNI con formato correcto que el servicio de pacientes rechaza como no válido. */
    public static final String RECHAZADO = "22222222J";

    @Override
    public Paciente alta(Paciente paciente) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Paciente buscar(String dni) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Paciente modificar(Paciente paciente) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Paciente baja(String dni) {
        throw new UnsupportedOperationException();
    }

    @Override
    public EstadoPaciente comprobar(String dni) {
        return switch (dni) {
            case ACTIVO, OTRO_ACTIVO -> EstadoPaciente.ACTIVO;
            case DE_BAJA -> EstadoPaciente.BAJA;
            case RECHAZADO -> throw new PacienteException(CodigoError.CAMPO_NO_VALIDO, CampoPaciente.DNI);
            default -> throw new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO);
        };
    }
}
