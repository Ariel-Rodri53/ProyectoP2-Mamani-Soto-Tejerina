package com.tienda.controlador;

import com.tienda.modelo.ModeloProducto;
import com.tienda.modelo.Producto;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.converter.IntegerStringConverter;

import java.sql.SQLException;
import java.util.Optional;

public class ControladorAjusteInventario {

    @FXML private TableView<Producto> tablaAjuste;
    @FXML private TableColumn<Producto, String> columnaCodigoAjuste;
    @FXML private TableColumn<Producto, String> columnaDescripcionAjuste;
    @FXML private TableColumn<Producto, Integer> columnaStockSistema;
    @FXML private TableColumn<Producto, Integer> columnaStockFisico;
    @FXML private TableColumn<Producto, Integer> columnaDiferencia;

    private ModeloProducto modeloProducto;
    private ObservableList<Producto> productos;
    private static final javafx.css.PseudoClass DISCREPANCIA_PSEUDO_CLASS = javafx.css.PseudoClass.getPseudoClass("discrepancia");

    @FXML
    private void initialize() {
        modeloProducto = new ModeloProducto();
        productos = FXCollections.observableArrayList();
        configurarColumnas();
        configurarResaltadoDiscrepancias();
        cargarProductos();
    }

    private void configurarColumnas() {
        columnaCodigoAjuste.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        columnaDescripcionAjuste.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        
        // Columna Stock Sistema (no editable)
        columnaStockSistema.setCellValueFactory(new PropertyValueFactory<>("stock"));
        
        // Columna Stock Físico (editable)
        columnaStockFisico.setCellValueFactory(new PropertyValueFactory<>("stockFisico"));
        columnaStockFisico.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        columnaStockFisico.setOnEditCommit(event -> {
            Producto producto = event.getRowValue();
            int nuevoStockFisico = event.getNewValue();
            if (nuevoStockFisico >= 0) {
                producto.setStockFisico(nuevoStockFisico);
                tablaAjuste.refresh(); // Refresca para actualizar diferencia y resaltado
            } else {
                mostrarError("El stock físico no puede ser negativo.");
                tablaAjuste.refresh();
            }
        });
        
        // Columna Diferencia (no editable, computada)
        columnaDiferencia.setCellValueFactory(new PropertyValueFactory<>("diferencia"));
    }

    private void configurarResaltadoDiscrepancias() {
        tablaAjuste.setRowFactory(tv -> new TableRow<Producto>() {
            @Override
            protected void updateItem(Producto producto, boolean empty) {
                super.updateItem(producto, empty);
                if (producto == null || empty) {
                    pseudoClassStateChanged(DISCREPANCIA_PSEUDO_CLASS, false);
                } else {
                    pseudoClassStateChanged(DISCREPANCIA_PSEUDO_CLASS, producto.getDiferencia() != 0);
                }
            }
        });
    }

    private void cargarProductos() {
        try {
            productos.setAll(modeloProducto.obtenerProductos());
            for (Producto producto : productos) {
                producto.setStockFisico(0); // Inicializa en 0 para ingreso manual
            }
            tablaAjuste.setItems(productos);
        } catch (SQLException e) {
            mostrarError("Error al cargar los productos: " + e.getMessage());
        }
    }

    @FXML
    private void confirmarAjustes() {
        Alert confirmacion = new Alert(AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar Ajustes");
        confirmacion.setHeaderText("¿Está seguro de aplicar los ajustes de inventario?");
        confirmacion.setContentText("Esto actualizará el stock del sistema al stock físico ingresado donde haya diferencias.");
        Optional<ButtonType> resultado = confirmacion.showAndWait();
        if (resultado.isPresent() && resultado.get() == ButtonType.OK) {
            guardarAjustes();
        }
    }

    private void guardarAjustes() {
        try {
            for (Producto producto : productos) {
                int stockFisico = producto.getStockFisico();
                if (stockFisico >= 0 && stockFisico != producto.getStock()) {
                    modeloProducto.actualizarStockProducto(producto.getCodigo(), stockFisico);
                    producto.setStock(stockFisico); // Actualiza el stock del sistema en el objeto
                }
            }
            mostrarInfo("Ajustes de inventario aplicados exitosamente.");
            tablaAjuste.refresh(); // Refresca para mostrar cambios y eliminar resaltado
        } catch (SQLException e) {
            mostrarError("Error al aplicar los ajustes: " + e.getMessage());
        }
    }

    @FXML
    private void cancelar() {
        cargarProductos();
    }

    private void mostrarError(String mensaje) {
        Alert alert = new Alert(AlertType.ERROR);
        alert.setTitle("Error");
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    private void mostrarInfo(String mensaje) {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle("Éxito");
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}