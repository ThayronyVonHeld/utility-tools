package com.sgr.utilitytools_v1.passwordsafe;

import com.sgr.utilitytools_v1.util.Dialogs;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.ResourceBundle;

public class PasswordSafeController implements Initializable {

    private static final System.Logger LOG = System.getLogger(PasswordSafeController.class.getName());
    private static final int MIN_MASTER_LENGTH = 8;
    private static final double CLIPBOARD_CLEAR_SECONDS = 30;

    @FXML private StackPane loginPane;
    @FXML private StackPane vaultPane;
    @FXML private Pane addPane;
    @FXML private ListView<PasswordSafe> listaSenhas;
    @FXML private Label lblLoginTitle;
    @FXML private Label lblConfirmar;
    @FXML private Label lblErro;
    @FXML private Label lblAddTitle;
    @FXML private Button btnEntrar;
    @FXML private PasswordField masterField;
    @FXML private PasswordField confirmField;
    @FXML private TextField name;
    @FXML private PasswordField senha;

    private final ObservableList<PasswordSafe> senhas = FXCollections.observableArrayList();
    private final VaultStore store = new VaultStore(VaultStore.defaultPath());

    private char[] master;      // senha mestra da sessão (apagada ao bloquear/sair da tela)
    private int editIndex = -1; // -1 = adicionando; >= 0 = editando esse item

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        listaSenhas.setItems(senhas);
        // A mensagem de erro só ocupa espaço quando existe um texto.
        lblErro.visibleProperty().bind(lblErro.textProperty().isNotEmpty());
        lblErro.managedProperty().bind(lblErro.textProperty().isNotEmpty());
        showLogin();

        // Ao sair da tela, apaga a senha mestra da memória.
        vaultPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                wipeSession();
            }
        });
    }

    // ---------- Login / bloqueio ----------

    private void showLogin() {
        boolean firstUse = !store.exists();
        lblLoginTitle.setText(firstUse ? "Crie a senha mestra do cofre" : "Cofre de Senhas");
        btnEntrar.setText(firstUse ? "Criar cofre" : "Entrar");
        // Esconder só o campo deixava o espaço dele (e o do VBox que o envolve) vazio no meio do cartão:
        // esconde o contêiner inteiro e tira do layout (managed).
        Node confirmBox = confirmField.getParent();
        confirmBox.setVisible(firstUse);
        confirmBox.setManaged(firstUse);
        lblErro.setText("");
        masterField.clear();
        confirmField.clear();
        loginPane.setVisible(true);
        vaultPane.setVisible(false);
        addPane.setVisible(false);
    }

    @FXML
    public void entrarCofre() {
        lblErro.setText("");
        char[] typed = masterField.getText().toCharArray();

        if (!store.exists()) {
            if (typed.length < MIN_MASTER_LENGTH) {
                lblErro.setText("A senha mestra deve ter pelo menos " + MIN_MASTER_LENGTH + " caracteres.");
                return;
            }
            if (!masterField.getText().equals(confirmField.getText())) {
                lblErro.setText("As senhas não conferem.");
                return;
            }
            master = typed;
            senhas.clear();
            if (!persist()) {
                wipeSession();
                return;
            }
        } else {
            try {
                senhas.setAll(store.load(typed));
                master = typed;
            } catch (VaultStore.InvalidMasterPasswordException e) {
                lblErro.setText("Senha mestra incorreta.");
                return;
            } catch (IOException | GeneralSecurityException e) {
                LOG.log(System.Logger.Level.ERROR, "Falha ao abrir o cofre", e);
                lblErro.setText("Não foi possível abrir o cofre.");
                return;
            }
        }

        masterField.clear();
        confirmField.clear();
        loginPane.setVisible(false);
        vaultPane.setVisible(true);
    }

    @FXML
    public void bloquear() {
        wipeSession();
        showLogin();
    }

    private void wipeSession() {
        if (master != null) {
            Arrays.fill(master, '\0');
            master = null;
        }
        senhas.clear();
        editIndex = -1;
    }

    // ---------- CRUD ----------

    @FXML
    public void abrirSenha() {
        editIndex = -1;
        lblAddTitle.setText("Adicionar Senha");
        name.clear();
        senha.clear();
        addPane.setVisible(true);
    }

    @FXML
    public void editar() {
        int index = listaSenhas.getSelectionModel().getSelectedIndex();
        if (index < 0) {
            Dialogs.warn("Editar", "Selecione uma senha na lista para editar.");
            return;
        }
        PasswordSafe current = senhas.get(index);
        editIndex = index;
        lblAddTitle.setText("Editar Senha");
        name.setText(current.getName());
        senha.setText(current.getPassword());
        addPane.setVisible(true);
    }

    @FXML
    public void salvarSenha() {
        String entryName = name.getText().trim();
        String entryPassword = senha.getText();
        if (entryName.isEmpty() || entryPassword.isEmpty()) {
            Dialogs.warn("Campos obrigatórios", "Informe o nome e a senha.");
            return;
        }

        PasswordSafe entry = new PasswordSafe(entryName, entryPassword);
        if (editIndex >= 0 && editIndex < senhas.size()) {
            senhas.set(editIndex, entry);
        } else {
            senhas.add(entry);
        }
        persist();
        cancelar();
    }

    @FXML
    public void cancelar() {
        editIndex = -1;
        name.clear();
        senha.clear();
        addPane.setVisible(false);
    }

    @FXML
    public void remover() {
        int index = listaSenhas.getSelectionModel().getSelectedIndex();
        if (index < 0) {
            Dialogs.warn("Remover", "Selecione uma senha na lista para remover.");
            return;
        }
        senhas.remove(index);
        persist();
    }

    @FXML
    public void copiarSenha() {
        PasswordSafe selected = listaSenhas.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.warn("Copiar", "Selecione uma senha na lista para copiar.");
            return;
        }

        String password = selected.getPassword();
        ClipboardContent content = new ClipboardContent();
        content.putString(password);
        Clipboard.getSystemClipboard().setContent(content);

        // Limpa a área de transferência depois de um tempo, se ainda for a mesma senha.
        PauseTransition clear = new PauseTransition(Duration.seconds(CLIPBOARD_CLEAR_SECONDS));
        clear.setOnFinished(e -> {
            Clipboard cb = Clipboard.getSystemClipboard();
            if (password.equals(cb.getString())) {
                cb.clear();
            }
        });
        clear.play();
    }

    /** Grava o cofre criptografado. Retorna false (e avisa o usuário) se falhar. */
    private boolean persist() {
        if (master == null) {
            return false;
        }
        try {
            store.save(new ArrayList<>(senhas), master);
            return true;
        } catch (IOException | GeneralSecurityException e) {
            LOG.log(System.Logger.Level.ERROR, "Falha ao salvar o cofre", e);
            Dialogs.error("Cofre de Senhas", "Não foi possível salvar o cofre no disco.");
            return false;
        }
    }
}
