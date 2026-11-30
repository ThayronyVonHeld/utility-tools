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
        } catch (Throwable invalidArgs) {
            // source/title nulos: contrato é "nunca lançar"
            return null;
        }

        runOnFxThreadOrFallback(() -> dispatchToState(notification));

        if (playSound) {
            playSoundSafely();
        }

        return notification;
    }

    private void dispatchToState(AppNotification notification) {
        try {
            notifications.add(0, notification);
            recalculateUnreadCount();
        } catch (Throwable ignored) {
        }
        for (Consumer<AppNotification> listener : liveListeners) {
            try {
                listener.accept(notification);
            } catch (Throwable ignored) {
                // Um listener com defeito não derruba os demais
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
            } catch (Throwable ignored) {
            }
        };

        if (Platform.isFxApplicationThread()) {
            safe.run();
            return;
        }

        try {
            Platform.runLater(safe);
        } catch (Throwable toolkitUnavailable) {
            safe.run();
        }
    }
    
    private void playSoundSafely() {
        try {
            AlarmSound.getInstance().playOnce();
        } catch (Throwable ignored) {
            // Som é opcional: nunca propaga para o scheduler de lembretes
        }
    }

    private void recalculateUnreadCount() {
        int count = (int) notifications.stream().filter(n -> !n.isRead()).count();
        unreadCount.set(count);
    }
}