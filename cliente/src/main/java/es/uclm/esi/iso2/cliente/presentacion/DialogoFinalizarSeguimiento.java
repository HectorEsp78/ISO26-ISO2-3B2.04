package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.GestorSeguimientosCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Diálogo modal JavaFX para finalizar anticipadamente un seguimiento activo (CU07, flujo 6.4).
 */
public class DialogoFinalizarSeguimiento {

    private final GestorSeguimientosCliente gestor;

    public DialogoFinalizarSeguimiento(GestorSeguimientosCliente gestor) {
        this.gestor = gestor;
    }

    public Optional<PrescripcionSeguimiento> mostrar(Window dueno, PrescripcionSeguimiento seguimiento) {
        Dialog<PrescripcionSeguimiento> dialogo = new Dialog<>();
        dialogo.setTitle("Finalizar seguimiento #" + seguimiento.id());
        if (dueno != null) {
            dialogo.initOwner(dueno);
        }

        ButtonType btnConfirmar = new ButtonType("Confirmar finalización", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(btnConfirmar, ButtonType.CANCEL);

        Label info = new Label("¿Confirma finalizar el seguimiento #" + seguimiento.id()
                + " del paciente " + seguimiento.dniPaciente()
                + "? Se detendrán futuras generaciones y se conservarán las solicitudes ya creadas.");
        info.setWrapText(true);

        TextArea campoMotivo = new TextArea();
        campoMotivo.setPromptText("Indique el motivo obligatorio de finalización (máx. 255 caracteres)");
        campoMotivo.setPrefRowCount(3);
        campoMotivo.setWrapText(true);

        Label lblError = new Label();
        lblError.setStyle("-fx-text-fill: #b00020;");
        lblError.setWrapText(true);

        VBox contenido = new VBox(8, info, new Label("Motivo de finalización *:"), campoMotivo, lblError);
        contenido.setPadding(new Insets(10));
        dialogo.getDialogPane().setContent(contenido);

        AtomicReference<PrescripcionSeguimiento> resultado = new AtomicReference<>();
        Button okButton = (Button) dialogo.getDialogPane().lookupButton(btnConfirmar);
        okButton.addEventFilter(ActionEvent.ACTION, ev -> {
            ResultadoSeguimiento<PrescripcionSeguimiento> res =
                    gestor.finalizar(seguimiento.idMedico(), seguimiento.id(), campoMotivo.getText());
            if (!res.exito()) {
                lblError.setText(res.mensaje());
                ev.consume();
            } else {
                resultado.set(res.valor());
            }
        });

        dialogo.setResultConverter(btn -> btn == btnConfirmar ? resultado.get() : null);
        return dialogo.showAndWait();
    }
}
