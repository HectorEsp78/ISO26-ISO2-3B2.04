package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosInformes;
import es.uclm.esi.iso2.cliente.logica.GestorInformesCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoInformes;
import es.uclm.esi.iso2.cliente.servicio.ImagenConContenido;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.ValidadorInforme;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;

/**
 * Controlador del visor de imágenes (frontera VisorImagenes, diseño de CU09): lista las imágenes
 * de una prueba, muestra la elegida y permite añadir otra (JPG o PNG). Si una imagen no está
 * disponible se avisa y el visor sigue funcionando (FA-09).
 */
public class VisorImagenes {

    private final GestorInformesCliente gestor;
    private final String idPrueba;

    @FXML private Label titulo;
    @FXML private ListView<ImagenDiagnostica> lista;
    @FXML private Button botonAnadir;
    @FXML private ImageView vista;
    @FXML private Label detalle;
    @FXML private Label mensaje;
    @FXML private Button botonCerrar;

    /**
     * @param idPrueba número de la prueba tal como lo ha escrito el médico; lo valida
     *                 {@link GestorInformesCliente}
     */
    public VisorImagenes(GestorInformesCliente gestor, String idPrueba) {
        this.gestor = gestor;
        this.idPrueba = idPrueba;
    }

    /** Abre el visor como ventana modal y espera a que se cierre. */
    public static void abrir(Window propietaria, GestorInformesCliente gestor, String idPrueba) {
        VisorImagenes controlador = new VisorImagenes(gestor, idPrueba);
        FXMLLoader cargador = new FXMLLoader(VisorImagenes.class.getResource("VisorImagenes.fxml"));
        cargador.setControllerFactory(t -> controlador);
        Scene escena;
        try {
            escena = new Scene(cargador.load());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        escena.getStylesheets().addAll(propietaria.getScene().getStylesheets());
        Stage ventana = new Stage();
        ventana.initOwner(propietaria);
        ventana.initModality(Modality.WINDOW_MODAL);
        ventana.setTitle("Imágenes de la prueba");
        ventana.setScene(escena);
        ventana.showAndWait();
    }

    @FXML
    private void initialize() {
        titulo.setText("Imágenes de la prueba " + idPrueba.strip());
        lista.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(ImagenDiagnostica imagen, boolean vacia) {
                super.updateItem(imagen, vacia);
                setText(vacia || imagen == null ? null
                        : imagen.nombre() + " (" + FormatosInformes.tamano(imagen.tamano()) + ")");
            }
        });
        lista.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> {
            if (ahora != null) {
                mostrarImagen(ahora);
            }
        });
        cargarLista();
    }

    private void cargarLista() {
        String prueba = idPrueba;
        TareaInformes.ejecutar(() -> gestor.listarImagenes(prueba), this::ocupado, r -> {
            if (r.exito()) {
                lista.getItems().setAll(r.valor());
            }
            mostrarMensaje(r);
        });
    }

    private void mostrarImagen(ImagenDiagnostica elegida) {
        TareaInformes.ejecutar(() -> gestor.obtenerImagen(elegida.id()), this::ocupado, r -> {
            if (r.exito()) {
                ImagenConContenido imagen = r.valor();
                vista.setImage(new Image(new ByteArrayInputStream(imagen.contenido())));
                detalle.setText(imagen.imagen().nombre() + " · " + FormatosInformes.tamano(imagen.imagen().tamano())
                        + " · añadida el " + FormatosInformes.fechaHora(imagen.imagen().fechaAlta()));
                mensaje.setText("");
            } else {
                // FA-09: se avisa y el resto del visor sigue funcionando
                vista.setImage(null);
                detalle.setText("");
                mostrarMensaje(r);
            }
        });
    }

    @FXML
    private void anadir() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Elige una imagen diagnóstica");
        selector.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Imágenes JPG o PNG", "*.jpg", "*.jpeg", "*.png"));
        File fichero = selector.showOpenDialog(botonAnadir.getScene().getWindow());
        if (fichero == null) {
            return;
        }
        String prueba = idPrueba;
        TareaInformes.ejecutar(() -> subir(prueba, fichero), this::ocupado, r -> {
            if (r.exito()) {
                lista.getItems().add(r.valor());
                lista.getSelectionModel().select(r.valor());
            }
            mostrarMensaje(r);
        });
    }

    /**
     * Lee el fichero y lo sube. Solo se leen un byte más del máximo permitido: si el fichero es
     * mayor, {@link GestorInformesCliente} lo rechaza por tamaño sin cargarlo entero en memoria.
     */
    private ResultadoInformes<ImagenDiagnostica> subir(String prueba, File fichero) {
        byte[] contenido;
        try (InputStream entrada = Files.newInputStream(fichero.toPath())) {
            contenido = entrada.readNBytes(ValidadorInforme.TAMANO_MAXIMO + 1);
        } catch (IOException e) {
            return ResultadoInformes.error("No se ha podido leer el fichero «" + fichero.getName() + "».", List.of());
        }
        return gestor.subirImagen(prueba, fichero.getName(), contenido);
    }

    @FXML
    private void cerrar() {
        ((Stage) botonCerrar.getScene().getWindow()).close();
    }

    private void ocupado(boolean ocupado) {
        botonAnadir.setDisable(ocupado);
        botonCerrar.setDisable(ocupado);
        if (ocupado) {
            mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error");
            mensaje.getStyleClass().add("mensaje-info");
            mensaje.setText("Conectando con el servidor…");
        }
    }

    private void mostrarMensaje(ResultadoInformes<?> resultado) {
        mensaje.setText(resultado.mensaje() == null ? "" : resultado.mensaje());
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(resultado.exito() ? "mensaje-ok" : "mensaje-error");
    }
}
