package es.uclm.esi.iso2.servidor.operaciones;

import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;

import java.util.Map;

/** Confirma un {@link TipoOperacion#ALTA_PACIENTE} dando de alta al paciente con CU12 (DEC-112). */
public class EjecutorAltaPaciente implements EjecutorOperacion {

    private final IPacienteService pacientes;

    public EjecutorAltaPaciente(IPacienteService pacientes) {
        this.pacientes = pacientes;
    }

    @Override
    public TipoOperacion tipo() {
        return TipoOperacion.ALTA_PACIENTE;
    }

    @Override
    public String ejecutar(Map<String, String> datos) {
        Paciente paciente = new Paciente(
                datos.get(CampoPaciente.DNI.nombreProtocolo()),
                datos.get(CampoPaciente.TARJETA_SANITARIA.nombreProtocolo()),
                datos.get(CampoPaciente.NOMBRE.nombreProtocolo()),
                datos.get(CampoPaciente.APELLIDOS.nombreProtocolo()),
                datos.get(CampoPaciente.FECHA_NACIMIENTO.nombreProtocolo()),
                datos.get(CampoPaciente.SEXO.nombreProtocolo()),
                datos.get(CampoPaciente.TELEFONO.nombreProtocolo()),
                datos.get(CampoPaciente.CORREO.nombreProtocolo()),
                datos.get(CampoPaciente.DIRECCION.nombreProtocolo()),
                null);
        try {
            Paciente alta = pacientes.alta(paciente);
            return "Paciente " + alta.dni() + " dado de alta";
        } catch (PacienteException e) {
            throw new OperacionEnCursoException(e.codigo(),
                    e.campo() == null ? null : e.campo().nombreProtocolo());
        }
    }
}
