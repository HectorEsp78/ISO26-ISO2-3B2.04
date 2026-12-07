package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ValidadorPruebaPruebasCU10Test {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 26, 10, 0);
    private static final NuevaIncidencia INCIDENCIA = new NuevaIncidencia(TipoIncidencia.TECNICA, "Fallo del equipo");

    private static void assertError(String campo, CodigoError codigo,
            java.util.Optional<ErrorCampo> error) {
        assertEquals(new ErrorCampo(campo, codigo), error.orElseThrow());
    }

    @Test
    @DisplayName("CP-CU10-01: Medico valido entre 1 y 20 caracteres")
    void medicoValido() {
        assertTrue(ValidadorPrueba.validarMedico("medico1").isEmpty());
        assertTrue(ValidadorPrueba.validarMedico("x".repeat(20)).isEmpty());
        assertTrue(ValidadorPrueba.validarMedico("A").isEmpty());
    }

    @Test
    @DisplayName("CP-CU10-10: Medico vacio o nulo -> CAMPO_OBLIGATORIO")
    void medicoObligatorio() {
        assertError("idMedico", CodigoError.CAMPO_OBLIGATORIO, ValidadorPrueba.validarMedico("  "));
        assertError("idMedico", CodigoError.CAMPO_OBLIGATORIO, ValidadorPrueba.validarMedico(null));
    }

    @Test
    @DisplayName("CP-CU10-11: Medico de 21 caracteres -> CAMPO_NO_VALIDO")
    void medicoDemasiadoLargo() {
        assertError("idMedico", CodigoError.CAMPO_NO_VALIDO, ValidadorPrueba.validarMedico("x".repeat(21)));
    }

    @Test
    @DisplayName("CP-CU10-02: Realizacion valida con fecha no futura y observaciones al maximo")
    void realizacionValida() {
        assertTrue(ValidadorPrueba.validarRealizacion(AHORA, "", List.of(), AHORA).isEmpty());
        assertTrue(ValidadorPrueba.validarRealizacion(AHORA.minusHours(1), "x".repeat(1000), null, AHORA)
                .isEmpty());
        assertTrue(ValidadorPrueba.validarRealizacion(AHORA, null, List.of(INCIDENCIA), AHORA).isEmpty());
    }

    @Test
    @DisplayName("CP-CU10-16: Fecha futura -> FECHA_FUTURA")
    void fechaFutura() {
        assertError("fechaHora", CodigoError.FECHA_FUTURA,
                ValidadorPrueba.validarRealizacion(AHORA.plusMinutes(1), "", List.of(), AHORA));
    }

    @Test
    @DisplayName("CP-CU10-17: Fecha nula -> CAMPO_OBLIGATORIO")
    void fechaNula() {
        assertError("fechaHora", CodigoError.CAMPO_OBLIGATORIO,
                ValidadorPrueba.validarRealizacion(null, "", List.of(), AHORA));
    }

    @Test
    @DisplayName("CP-CU10-18: Observaciones de 1001 caracteres -> CAMPO_NO_VALIDO")
    void observacionesDemasiadoLargas() {
        assertError("observaciones", CodigoError.CAMPO_NO_VALIDO,
                ValidadorPrueba.validarRealizacion(AHORA, "x".repeat(1001), List.of(), AHORA));
    }

    @Test
    @DisplayName("CP-CU10-19: Incidencia con tipo nulo -> CAMPO_OBLIGATORIO")
    void incidenciaTipoNulo() {
        assertError("tipo", CodigoError.CAMPO_OBLIGATORIO, ValidadorPrueba.validarRealizacion(AHORA, "",
                List.of(INCIDENCIA, new NuevaIncidencia(null, "x")), AHORA));
    }

    @Test
    @DisplayName("CP-CU10-20: Incidencia con descripcion vacia -> CAMPO_OBLIGATORIO")
    void incidenciaDescripcionVacia() {
        assertError("descripcion", CodigoError.CAMPO_OBLIGATORIO, ValidadorPrueba.validarRealizacion(AHORA, "",
                List.of(new NuevaIncidencia(TipoIncidencia.OTRA, " ")), AHORA));
    }

    @Test
    @DisplayName("CP-CU10-21: Incidencia con descripcion de 501 caracteres -> CAMPO_NO_VALIDO")
    void incidenciaDescripcionDemasiadoLarga() {
        assertError("descripcion", CodigoError.CAMPO_NO_VALIDO, ValidadorPrueba.validarRealizacion(AHORA, "",
                List.of(new NuevaIncidencia(TipoIncidencia.OTRA, "x".repeat(501))), AHORA));
    }

    @Test
    @DisplayName("CP-CU10-24: Motivo valido entre 1 y 255 caracteres")
    void motivoValido() {
        assertTrue(ValidadorPrueba.validarMotivo("Paciente ausente").isEmpty());
        assertTrue(ValidadorPrueba.validarMotivo("x".repeat(255)).isEmpty());
        assertTrue(ValidadorPrueba.validarMotivo("x").isEmpty());
    }

    @Test
    @DisplayName("CP-CU10-25: Motivo vacio o solo espacios -> CAMPO_OBLIGATORIO")
    void motivoObligatorio() {
        assertError("motivo", CodigoError.CAMPO_OBLIGATORIO, ValidadorPrueba.validarMotivo(" "));
        assertError("motivo", CodigoError.CAMPO_OBLIGATORIO, ValidadorPrueba.validarMotivo(null));
    }

    @Test
    @DisplayName("CP-CU10-25b: Motivo de 256 caracteres -> CAMPO_NO_VALIDO")
    void motivoDemasiadoLargo() {
        assertError("motivo", CodigoError.CAMPO_NO_VALIDO, ValidadorPrueba.validarMotivo("x".repeat(256)));
    }

    @Test
    @DisplayName("CP-CU10-28: Incidencia tipo nulo -> CAMPO_OBLIGATORIO")
    void incidenciaTipoNuloDirecto() {
        assertError("tipo", CodigoError.CAMPO_OBLIGATORIO,
                ValidadorPrueba.validarIncidencia(new NuevaIncidencia(null, "x")));
    }

    @Test
    @DisplayName("CP-CU10-29: Incidencia descripcion vacia -> CAMPO_OBLIGATORIO")
    void incidenciaDescripcionVaciaDirecta() {
        assertError("descripcion", CodigoError.CAMPO_OBLIGATORIO,
                ValidadorPrueba.validarIncidencia(new NuevaIncidencia(TipoIncidencia.OTRA, " ")));
    }

    @Test
    @DisplayName("CP-CU10-30: Incidencia descripcion de 501 caracteres -> CAMPO_NO_VALIDO")
    void incidenciaDescripcionDemasiadoLargaDirecta() {
        assertError("descripcion", CodigoError.CAMPO_NO_VALIDO,
                ValidadorPrueba.validarIncidencia(new NuevaIncidencia(TipoIncidencia.OTRA, "x".repeat(501))));
    }

    @Test
    @DisplayName("CP-CU10-33: Filtro con hasta anterior a desde -> CAMPO_NO_VALIDO")
    void filtroHastaAntesQueDesde() {
        LocalDate dia = LocalDate.of(2026, 11, 26);
        assertError("hasta", CodigoError.CAMPO_NO_VALIDO,
                ValidadorPrueba.validarFiltro(new FiltroPruebas(null, null, dia, dia.minusDays(1), null)));
    }

    @Test
    @DisplayName("CP-CU10-08: Filtro sin filtros es valido")
    void filtroSinFiltros() {
        assertTrue(ValidadorPrueba.validarFiltro(FiltroPruebas.SIN_FILTROS).isEmpty());
        LocalDate dia = LocalDate.of(2026, 11, 26);
        assertTrue(ValidadorPrueba.validarFiltro(new FiltroPruebas(null, null, dia, dia, null)).isEmpty());
    }
}
