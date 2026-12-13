package es.uclm.esi.iso2.servidor.informesoperativos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.GrupoMotivo;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloGestionSolicitudes;
import es.uclm.esi.iso2.servidor.citaspaciente.CitaPacienteServiceImpl;
import es.uclm.esi.iso2.servidor.pacientes.CancelacionCitas;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculadoraInformesPruebasCU16Test {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 14);
    private static final Recurso RECURSO = new Recurso(1, "TAC 1");
    private static final TipoPrueba TIPO = new TipoPrueba(1, "TAC de abdomen", 30);

    @ParameterizedTest(name = "CP-CU16-100: cita {0}-{1} -> fuera de agenda")
    @CsvSource({"07:30,08:00", "07:59,08:30"})
    void citaFueraPorBorde(String inicio, String fin) {
        LineaOcupacion linea = CalculadoraInformes.ocupacion(List.of(RECURSO),
                List.of(franja(1, "08:00", "10:00", true)),
                List.of(cita(inicio, fin))).get(0);
        assertEquals(0, linea.minutosOcupados());
        assertEquals(1, linea.citasFueraDeAgenda());
    }

    @Test
    @DisplayName("CP-CU16-101: dos citas consecutivas suman 120 minutos y 100 %")
    void citasConsecutivas() {
        LineaOcupacion linea = CalculadoraInformes.ocupacion(List.of(RECURSO),
                List.of(franja(1, "08:00", "10:00", true)),
                List.of(cita("08:00", "09:00"), cita("09:00", "10:00"))).get(0);
        assertEquals(120, linea.minutosOcupados());
        assertEquals(100.0, linea.porcentaje().orElseThrow());
    }

    @Test
    @DisplayName("CP-CU16-102: cita que abarca dos franjas contiguas -> fuera de agenda")
    void citaAbarcaDosFranjas() {
        LineaOcupacion linea = CalculadoraInformes.ocupacion(List.of(RECURSO),
                List.of(franja(1, "08:00", "09:00", true), franja(1, "09:00", "10:00", true)),
                List.of(cita("08:30", "09:30"))).get(0);
        assertEquals(0, linea.minutosOcupados());
        assertEquals(1, linea.citasFueraDeAgenda());
    }

    @Test
    @DisplayName("CP-CU16-103 (corrección del caso): una franja BLOQUEADA no da tiempo disponible")
    void franjaBloqueada() {
        LineaOcupacion linea = CalculadoraInformes.ocupacion(List.of(RECURSO),
                List.of(franja(1, "08:00", "09:00", true), franja(1, "09:00", "10:00", false)),
                List.of(cita("09:15", "09:45"))).get(0);
        assertEquals(60, linea.minutosDisponibles());
        assertEquals(1, linea.citasFueraDeAgenda());
    }

    @Test
    @DisplayName("CP-CU16-104: recurso con agenda y sin citas -> línea con ceros")
    void sinCitas() {
        LineaOcupacion linea = CalculadoraInformes.ocupacion(List.of(RECURSO),
                List.of(franja(1, "08:00", "10:00", true)), List.of()).get(0);
        assertEquals(120, linea.minutosDisponibles());
        assertEquals(0, linea.minutosOcupados());
        assertEquals(0, linea.citasFueraDeAgenda());
        assertEquals(1, linea.agendas());
    }

    @Test
    @DisplayName("CP-CU16-105 (supuesto): orden de prioridades URGENTE, PREFERENTE, ORDINARIO")
    void ordenDePrioridades() {
        List<DatoEspera> entradas = List.of(
                new DatoEspera(1, Prioridad.ORDINARIO, DIA, null),
                new DatoEspera(1, Prioridad.URGENTE, DIA, null),
                new DatoEspera(1, Prioridad.PREFERENTE, DIA, null));
        List<LineaEsperas> lineas = CalculadoraInformes.esperas(List.of(TIPO), entradas, DIA);
        assertEquals(List.of(Prioridad.URGENTE, Prioridad.PREFERENTE, Prioridad.ORDINARIO),
                lineas.stream().map(LineaEsperas::prioridad).toList());
    }

    @Test
    @DisplayName("CP-CU16-106: asignada 10/12→20/12 son 10 días; en espera desde hoy son 0")
    void diasDeEspera() {
        List<DatoEspera> entradas = List.of(
                new DatoEspera(1, Prioridad.URGENTE, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 20)),
                new DatoEspera(1, Prioridad.URGENTE, LocalDate.of(2026, 12, 13), null));
        LineaEsperas linea = CalculadoraInformes.esperas(List.of(TIPO), entradas,
                LocalDate.of(2026, 12, 13)).get(0);
        assertEquals(10, linea.asignadas().totalDias());
        assertEquals(0, linea.enEspera().totalDias());
    }

    @Test
    @DisplayName("CP-CU16-107: tipo con citas y 0 canceladas -> 0,0 %; tipo sin citas -> sin línea")
    void cancelaciones() {
        List<DatoCancelacion> citas = List.of(
                new DatoCancelacion(1, false, null),
                new DatoCancelacion(1, false, null),
                new DatoCancelacion(1, false, null));
        List<LineaCancelaciones> lineas = CalculadoraInformes.cancelaciones(
                List.of(TIPO, new TipoPrueba(2, "Ecografía", 15)), citas);
        assertEquals(1, lineas.size());
        assertEquals(3, lineas.get(0).totalCitas());
        assertEquals(0.0, lineas.get(0).porcentaje().orElseThrow());
    }

    @Test
    @DisplayName("CP-CU16-108: texto fijo exacto -> su grupo; con espacios o minúsculas -> OTROS")
    void gruposDeMotivo() {
        assertEquals(GrupoMotivo.PACIENTE,
                CalculadoraInformes.grupo(CitaPacienteServiceImpl.MOTIVO_CANCELACION_PACIENTE));
        assertEquals(GrupoMotivo.MEDICO,
                CalculadoraInformes.grupo(ProtocoloGestionSolicitudes.MOTIVO_CANCELACION));
        assertEquals(GrupoMotivo.BAJA_PACIENTE, CalculadoraInformes.grupo(CancelacionCitas.MOTIVO_BAJA));
        assertEquals(GrupoMotivo.OTROS,
                CalculadoraInformes.grupo(" " + CitaPacienteServiceImpl.MOTIVO_CANCELACION_PACIENTE + " "));
        assertEquals(GrupoMotivo.OTROS, CalculadoraInformes.grupo(null));
        assertEquals(GrupoMotivo.OTROS, CalculadoraInformes.grupo("motivo libre"));
    }

    private static DatoFranja franja(long idAgenda, String inicio, String fin, boolean disponible) {
        return new DatoFranja(RECURSO.id(), idAgenda, DIA.atTime(LocalTime.parse(inicio)),
                DIA.atTime(LocalTime.parse(fin)), disponible);
    }

    private static DatoCita cita(String inicio, String fin) {
        return new DatoCita(RECURSO.id(), DIA.atTime(LocalTime.parse(inicio)),
                DIA.atTime(LocalTime.parse(fin)));
    }
}
