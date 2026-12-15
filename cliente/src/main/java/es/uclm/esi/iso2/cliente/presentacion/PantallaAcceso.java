package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.GestorAccesoCliente;
import es.uclm.esi.iso2.comun.dominio.Sesion;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.function.Consumer;

/**
 * Controlador de la pantalla de CU23 (frontera PantallaAcceso). Solo muestra lo que devuelve
 * {@link GestorAccesoCliente}; no contiene lógica (DEC-059, DEC-060 y DEC-163).
 */
public class PantallaAcceso {

    private final GestorAccesoCliente gestor;
    private final Consumer<Sesion> alEntrar;

    @FXML private TextField campoIdentificador;
    @FXML private PasswordField campoContrasena;
    @FXML private Button botonEntrar;
    @FXML private Label mensaje;

    /**
     * @param alEntrar se llama, en el hilo de JavaFX, con la sesión abierta cuando las credenciales son correctas
     */
    public PantallaAcceso(GestorAccesoCliente gestor, Consumer<Sesion> alEntrar) {
        this.gestor = gestor;
        this.alEntrar = alEntrar;
    }

    @FXML
    private void initialize() {
        informar("Escribe tu identificador y tu contraseña.");
    }

    @FXML
    private void entrar() {
        quitarMarcas();
        TareaAcceso.ejecutar(() -> gestor.iniciarSesion(campoIdentificador.getText(), campoContrasena.getText()),
                this::ocupado, resultado -> {
                    campoContrasena.clear();
                    if (resultado.exito()) {
                        alEntrar.accept(resultado.valor());
                        return;
                    }
                    mensaje.setText(resultado.mensaje());
                    estilo("mensaje-error");
                    resultado.campo().ifPresent(this::marcar);
                });
    }

    private void marcar(String campo) {
        Control afectado = switch (campo) {
            case ProtocoloAcceso.CAMPO_IDENTIFICADOR -> campoIdentificador;
            case ProtocoloAcceso.CAMPO_CONTRASENA -> campoContrasena;
            default -> null;
        };
        if (afectado != null) {
            afectado.getStyleClass().add("campo-error");
            afectado.requestFocus();
        }
    }

    private void quitarMarcas() {
        for (Control control : List.of(campoIdentificador, campoContrasena)) {
            control.getStyleClass().remove("campo-error");
        }
    }

    private void ocupado(boolean ocupado) {
        for (Control control : List.of(campoIdentificador, campoContrasena, botonEntrar)) {
            control.setDisable(ocupado);
        }
        if (ocupado) {
            informar("Comprobando…");
        }
    }

    private void informar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }
}
