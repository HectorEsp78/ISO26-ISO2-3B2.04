package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosSeguimientos;
import es.uclm.esi.iso2.cliente.logica.GestorSeguimientosCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Formulario modal JavaFX para prescribir una nueva prueba de seguimiento (CU07, flujo 6.1).
 */
public class FormularioPrescripcionSeguimiento {

    private final GestorSeguimientosCliente gestor;

    public FormularioPrescripcionSeguimiento(GestorSeguimientosCliente gestor) {
        this.gestor = gestor;
    }

    public Optional<PrescripcionSeguimiento> mostrar(Window dueno, String idMedico) {
        Dialog<PrescripcionSeguimiento> dialogo = new Dialog<>();
        dialogo.setTitle("Nueva prescripción de seguimiento (CU07)");
        if (dueno != null) {
            dialogo.initOwner(dueno);
        }

        ButtonType btnGuardar = new ButtonType("Prescribir seguimiento", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(btnGuardar, ButtonType.CANCEL);

        TextField campoDni = new TextField();
        campoDni.setPromptText("12345678Z");

        ComboBox<TipoPrueba> comboTipo = new ComboBox<>();
        comboTipo.setConverter(new StringConverter<>() {
            @Override
            public String toString(TipoPrueba t) {
                return t == null ? "" : t.nombre();
            }

            @Override
            public TipoPrueba fromString(String s) {
                return null;
            }
        });
        ResultadoSeguimiento<List<TipoPrueba>> tipos = gestor.cargarTiposPruebaActivos();
        if (tipos.exito()) {
            comboTipo.getItems().setAll(tipos.valor());
        }

        Label lblRequisitos = new Label("Seleccione un tipo de prueba para ver sus requisitos.");
        lblRequisitos.setWrapText(true);
        comboTipo.valueProperty().addListener((obs, ant, sel) ->
                lblRequisitos.setText(sel == null
                        ? "Seleccione un tipo de prueba para ver sus requisitos."
                        : FormatosSeguimientos.requisitosTipoPrueba(sel)));

        ComboBox<Prioridad> comboPrioridad = new ComboBox<>();
        comboPrioridad.getItems().setAll(Prioridad.values());

        TextArea campoIndicacion = new TextArea();
        campoIndicacion.setPrefRowCount(2);
        campoIndicacion.setWrapText(true);

        TextArea campoJustificacion = new TextArea();
        campoJustificacion.setPrefRowCount(2);
        campoJustificacion.setWrapText(true);

        TextField campoIntervalo = new TextField();
        campoIntervalo.setPromptText("6");
        ComboBox<UnidadPeriodicidad> comboUnidad = new ComboBox<>();
        comboUnidad.getItems().setAll(UnidadPeriodicidad.values());

        TextField campoPrimera = new TextField();
        campoPrimera.setPromptText("dd/MM/yyyy");
        TextField campoFechaFin = new TextField();
        campoFechaFin.setPromptText("Opcional (dd/MM/yyyy)");
        TextField campoMaxRev = new TextField();
        campoMaxRev.setPromptText("Opcional (1-100)");

        Label lblError = new Label();
        lblError.setStyle("-fx-text-fill: #b00020;");
        lblError.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));
        grid.addRow(0, new Label("Paciente (DNI) *:"), campoDni);
        grid.addRow(1, new Label("Tipo de prueba *:"), comboTipo);
        grid.addRow(2, new Label("Requisitos:"), lblRequisitos);
        grid.addRow(3, new Label("Prioridad *:"), comboPrioridad);
        grid.addRow(4, new Label("Indicación clínica *:"), campoIndicacion);
        grid.addRow(5, new Label("Justificación *:"), campoJustificacion);
        grid.addRow(6, new Label("Intervalo *:"), campoIntervalo);
        grid.addRow(7, new Label("Unidad *:"), comboUnidad);
        grid.addRow(8, new Label("Primera revisión *:"), campoPrimera);
        grid.addRow(9, new Label("Fecha fin (opc.):"), campoFechaFin);
        grid.addRow(10, new Label("Máx. revisiones (opc.):"), campoMaxRev);

        VBox contenedor = new VBox(8, grid, lblError);
        dialogo.getDialogPane().setContent(contenedor);

        AtomicReference<PrescripcionSeguimiento> resultado = new AtomicReference<>();
        Button okButton = (Button) dialogo.getDialogPane().lookupButton(btnGuardar);
        okButton.addEventFilter(ActionEvent.ACTION, ev -> {
            TipoPrueba sel = comboTipo.getValue();
            ResultadoSeguimiento<PrescripcionSeguimiento> res = gestor.prescribirDesdeFormulario(
                    idMedico,
                    campoDni.getText(),
                    sel == null ? null : sel.id(),
                    campoIndicacion.getText(),
                    campoJustificacion.getText(),
                    comboPrioridad.getValue(),
                    campoIntervalo.getText(),
                    comboUnidad.getValue(),
                    campoPrimera.getText(),
                    campoFechaFin.getText(),
                    campoMaxRev.getText());
            if (!res.exito()) {
                lblError.setText(res.mensaje());
                ev.consume();
            } else {
                resultado.set(res.valor());
            }
        });

        dialogo.setResultConverter(btn -> btn == btnGuardar ? resultado.get() : null);
        return dialogo.showAndWait();
    }
}
