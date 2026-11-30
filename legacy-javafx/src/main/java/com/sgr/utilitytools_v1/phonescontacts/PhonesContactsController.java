package com.sgr.utilitytools_v1.phonescontacts;

import com.sgr.utilitytools_v1.util.Dialogs;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class PhonesContactsController implements Initializable {

    private static final System.Logger LOG = System.getLogger(PhonesContactsController.class.getName());

    private static final List<String> PRACAS =
            List.of("Rio de Janeiro", "São Paulo", "Belo Horizonte", "Brasília");

    @FXML private Pane paineadd;
    @FXML private Label lblTituloModal;
    @FXML private TextField name;
    @FXML private TextField telefone;
    @FXML private TextField searchField;
    @FXML private ChoiceBox<String> myChoiceBox;
    @FXML private ChoiceBox<String> atribuir;
    @FXML private ListView<PhonesContacts> lista;

    // LinkedHashMap mantém a ordem das praças no ChoiceBox.
    private final Map<String, ObservableList<PhonesContacts>> contatos = new LinkedHashMap<>();
    private FilteredList<PhonesContacts> filtrada;
    private PhonesContacts editando; // null = adicionando

    private final PhonesContactsService service = PhonesContactsService.getInstance();
    // Contatos salvos em uma praça que não existe mais na lista: mantidos para não serem apagados no próximo save.
    private final List<PhonesContacts> pracaDesconhecida = new ArrayList<>();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        paineadd.setVisible(false);

        for (String praca : PRACAS) {
            contatos.put(praca, FXCollections.observableArrayList());
        }

        carregarSalvos();

        myChoiceBox.getItems().addAll(contatos.keySet());
        atribuir.getItems().addAll(contatos.keySet());

        myChoiceBox.setOnAction(e -> carregarPraca());
        searchField.textProperty().addListener((obs, oldText, newText) -> aplicarFiltro());

        myChoiceBox.getSelectionModel().selectFirst();
        carregarPraca();
    }

    private void carregarSalvos() {
        try {
            for (PhonesContacts c : service.load()) {
                ObservableList<PhonesContacts> praca = contatos.get(c.getPraca());
                if (praca != null) {
                    praca.add(c);
                } else {
                    pracaDesconhecida.add(c);
                }
            }
        } catch (IOException e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao ler contatos", e);
            Dialogs.error("Erro ao carregar contatos", "Não foi possível ler os contatos salvos.");
        }
    }

    /** Grava todos os contatos em disco. Chamado a cada alteração. */
    private boolean salvarNoDisco() {
        List<PhonesContacts> todos = new ArrayList<>();
        for (ObservableList<PhonesContacts> praca : contatos.values()) {
            todos.addAll(praca);
        }
        todos.addAll(pracaDesconhecida);
        try {
            service.save(todos);
            return true;
        } catch (IOException e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao salvar contatos", e);
            Dialogs.error("Erro ao salvar", "Não foi possível gravar os contatos no disco.");
            return false;
        }
    }

    private void carregarPraca() {
        ObservableList<PhonesContacts> base = contatos.get(myChoiceBox.getValue());
        if (base == null) return;

        filtrada = new FilteredList<>(base);
        aplicarFiltro();
        lista.setItems(filtrada);
    }

    private void aplicarFiltro() {
        if (filtrada == null) return;
        String query = searchField.getText();
        filtrada.setPredicate(c -> ContactFilter.matches(c, query));
    }

    @FXML
    public void addContatos() {
        editando = null;
        lblTituloModal.setText("Adicionar Contato");
        name.clear();
        telefone.clear();
        atribuir.setValue(myChoiceBox.getValue());
        paineadd.setVisible(true);
    }

    @FXML
    public void editarContato() {
        PhonesContacts selecionado = lista.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            Dialogs.warn("Editar contato", "Selecione um contato na lista para editar.");
            return;
        }
        editando = selecionado;
        lblTituloModal.setText("Editar Contato");
        name.setText(selecionado.getNome());
        telefone.setText(selecionado.getTelefone());
        atribuir.setValue(selecionado.getPraca());
        paineadd.setVisible(true);
    }

    @FXML
    public void salvarContato() {
        String nome = name.getText().trim();
        String fone = telefone.getText().trim();
        String praca = atribuir.getValue();

        if (nome.isEmpty() || fone.isEmpty() || praca == null) {
            Dialogs.warn("Campos obrigatórios", "Informe nome, telefone e praça.");
            return;
        }
        if (!fone.matches(".*\\d.*")) {
            Dialogs.warn("Telefone inválido", "O telefone/ramal deve conter números.");
            return;
        }

        if (editando != null) {
            contatos.get(editando.getPraca()).remove(editando);
        }
        contatos.get(praca).add(new PhonesContacts(nome, fone, praca));
        salvarNoDisco();
        editando = null;
        paineadd.setVisible(false);

        // Mostra a praça onde o contato foi salvo.
        if (!praca.equals(myChoiceBox.getValue())) {
            myChoiceBox.setValue(praca);
        }
        carregarPraca();
    }

    @FXML
    public void cancelarContato() {
        editando = null;
        paineadd.setVisible(false);
    }
}
