package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.GestorRolesPermisosCliente;
import es.uclm.esi.iso2.cliente.logica.MensajesRolesPermisos;
import es.uclm.esi.iso2.cliente.logica.ResultadoRolesPermisos;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;

import java.util.Optional;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/**
 * Diálogo modal para dar de alta un usuario o modificar su nombre y su rol asignado (CU18, flujos 6.2 y 6.3).
 */
public class FormularioUsuarioRol {

    private final GestorRolesPermisosCliente gestor;

    public FormularioUsuarioRol(GestorRolesPermisosCliente gestor) {
        this.gestor = gestor;
    }

    public Optional<ResultadoRolesPermisos<UsuarioSistema>> mostrarAlta(Window propietario) {
        return mostrar(propietario, null);
    }

    public Optional<ResultadoRolesPermisos<UsuarioSistema>> mostrarModificacion(Window propietario,
            UsuarioSistema usuario) {
        return mostrar(propietario, usuario);
    }

    private Optional<ResultadoRolesPermisos<UsuarioSistema>> mostrar(Window propietario, UsuarioSistema existente) {
        boolean esAlta = existente == null;
        Dialog<ResultadoRolesPermisos<UsuarioSistema>> dialogo = new Dialog<>();
        dialogo.initOwner(propietario);
        dialogo.setTitle(esAlta ? "Nuevo usuario" : "Modificar usuario");
        dialogo.setHeaderText(esAlta
                ? "Alta de usuario del sistema (el identificador no podrá modificarse después)"
                : "Cambiar el nombre completo o el rol asignado al usuario '" + existente.idUsuario() + "'");

        ButtonType tipoGuardar = new ButtonType("Guardar usuario", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(tipoGuardar, ButtonType.CANCEL);

        TextField campoId = new TextField(esAlta ? "" : existente.idUsuario());
        campoId.setPromptText("Ej.: medico2, admin2");
        campoId.setDisable(!esAlta);

        TextField campoNombre = new TextField(esAlta ? "" : existente.nombreCompleto());
        campoNombre.setPromptText("Nombre y apellidos");

        ComboBox<Rol> selectorRol = new ComboBox<>(FXCollections.observableArrayList(Rol.values()));
        selectorRol.setCellFactory(lista -> celdaRol());
        selectorRol.setButtonCell(celdaRol());
        selectorRol.setValue(esAlta ? Rol.MEDICO : existente.rol());
        selectorRol.setMaxWidth(Double.MAX_VALUE);

        Label etiquetaError = new Label();
        etiquetaError.setStyle("-fx-text-fill: #b91c1c;");
        etiquetaError.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label("ID Usuario *:"), 0, 0);
        grid.add(campoId, 1, 0);
        grid.add(new Label("Nombre completo *:"), 0, 1);
        grid.add(campoNombre, 1, 1);
        grid.add(new Label("Rol asignado *:"), 0, 2);
        grid.add(selectorRol, 1, 2);

        VBox contenido = new VBox(10, grid, etiquetaError);
        contenido.setPadding(new Insets(12, 16, 4, 16));
        contenido.setPrefWidth(380);
        dialogo.getDialogPane().setContent(contenido);

        final ResultadoRolesPermisos<UsuarioSistema>[] ultimoResultado = new ResultadoRolesPermisos[1];
        Button botonGuardar = (Button) dialogo.getDialogPane().lookupButton(tipoGuardar);
        botonGuardar.addEventFilter(ActionEvent.ACTION, evento -> {
            ResultadoRolesPermisos<UsuarioSistema> res = esAlta
                    ? gestor.registrarUsuario(campoId.getText(), campoNombre.getText(), selectorRol.getValue())
                    : gestor.modificarUsuario(existente.idUsuario(), campoNombre.getText(), selectorRol.getValue());
            if (!res.exito()) {
                etiquetaError.setText(res.mensaje());
                evento.consume();
            } else {
                ultimoResultado[0] = res;
            }
        });

        dialogo.setResultConverter(boton -> boton == tipoGuardar ? ultimoResultado[0] : null);
        return dialogo.showAndWait();
    }

    private static ListCell<Rol> celdaRol() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Rol item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : MensajesRolesPermisos.rol(item));
            }
        };
    }
}
