package com.sgr.utilitytools_v1.notification;

import com.sgr.utilitytools_v1.util.AlarmSound;
import javafx.application.Platform;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class NotificationCenterService {

    private static final System.Logger LOG = System.getLogger(NotificationCenterService.class.getName());

    private static final NotificationCenterService INSTANCE = new NotificationCenterService();

    private final ObservableList<AppNotification> notifications =
            FXCollections.observableArrayList();

    /** Wrapper cacheado — evita criar um novo a cada chamada e vaza listeners. */
    private final ObservableList<AppNotification> readOnlyNotifications =
            FXCollections.unmodifiableObservableList(notifications);

    private final IntegerProperty unreadCount = new SimpleIntegerProperty(0);
    private final List<Consumer<AppNotification>> liveListeners = new CopyOnWriteArrayList<>();

    private NotificationCenterService() {
    }

    public static NotificationCenterService getInstance() {
        return INSTANCE;
    }

    // ==================== PUBLICAÇÃO ====================

    public AppNotification publish(
            NotificationSource source,
            String title,
            String message,
            String referenceId,
            boolean playSound
    ) {
        AppNotification notification;
        try {
            notification = new AppNotification(source, title, message, referenceId);
        } catch (NullPointerException invalidArgs) {
            // source/title nulos: contrato é "nunca lançar", mas deixa rastro no log
            LOG.log(System.Logger.Level.WARNING, "Notificação descartada por argumentos inválidos", invalidArgs);
            return null;
        }

        runOnFxThreadOrFallback(() -> dispatchToState(notification));

        if (playSound) {
            playSoundSafely();
        }

        return notification;
    }

    private void dispatchToState(AppNotification notification) {
        notifications.add(0, notification);
        recalculateUnreadCount();
        for (Consumer<AppNotification> listener : liveListeners) {
            try {
                listener.accept(notification);
            } catch (RuntimeException e) {
                // Um listener com defeito não derruba os demais
                LOG.log(System.Logger.Level.WARNING, "Listener de notificação falhou", e);
            }
        }
    }

    // ==================== LISTENERS ====================

    public void addListener(Consumer<AppNotification> listener) {
        if (listener != null) {
            liveListeners.add(listener);
        }
    }

    public void removeListener(Consumer<AppNotification> listener) {
        liveListeners.remove(listener);
    }

    // ==================== CONSULTA / MUTAÇÃO ====================

    public ObservableList<AppNotification> getNotifications() {
        return readOnlyNotifications;
    }

    public IntegerProperty unreadCountProperty() {
        return unreadCount;
    }

    public int getUnreadCount() {
        return unreadCount.get();
    }

    public void markAsRead(String notificationId) {
        runOnFxThreadOrFallback(() -> {
            notifications.stream()
                    .filter(n -> n.getId().equals(notificationId))
                    .findFirst()
                    .ifPresent(AppNotification::markAsRead);
            recalculateUnreadCount();
        });
    }

    public void markAllAsRead() {
        runOnFxThreadOrFallback(() -> {
            notifications.forEach(AppNotification::markAsRead);
            recalculateUnreadCount();
        });
    }

    public void clearAll() {
        runOnFxThreadOrFallback(() -> {
            notifications.clear();
            recalculateUnreadCount();
        });
    }

    // ==================== HELPERS DE THREAD / SOM ====================

    private void runOnFxThreadOrFallback(Runnable action) {
        Runnable safe = () -> {
            try {
                action.run();
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Falha ao atualizar o centro de notificações", e);
            }
        };

        if (Platform.isFxApplicationThread()) {
            safe.run();
            return;
        }

        try {
            Platform.runLater(safe);
        } catch (IllegalStateException toolkitUnavailable) {
            // JavaFX não iniciado (ex.: testes): executa na própria thread.
            safe.run();
        }
    }
    
    private void playSoundSafely() {
        try {
            AlarmSound.getInstance().playOnce();
        } catch (RuntimeException e) {
            // Som é opcional: nunca propaga para o scheduler de lembretes
            LOG.log(System.Logger.Level.WARNING, "Não foi possível tocar o som de notificação", e);
        }
    }

    private void recalculateUnreadCount() {
        int count = (int) notifications.stream().filter(n -> !n.isRead()).count();
        unreadCount.set(count);
    }
}