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

/**
 * Hub centralizado de notificações do Projeto Canivete.
 * Unifica disparos de Lembretes do Calendário, Alarmes e Timer.
 */
public final class NotificationCenterService {

    private static final NotificationCenterService INSTANCE = new NotificationCenterService();

    private final ObservableList<AppNotification> notifications = FXCollections.observableArrayList();
    private final IntegerProperty unreadCount = new SimpleIntegerProperty(0);
    private final List<Consumer<AppNotification>> liveListeners = new CopyOnWriteArrayList<>();

    private NotificationCenterService() {
    }

    public static NotificationCenterService getInstance() {
        return INSTANCE;
    }

    public AppNotification publish(
            NotificationSource source,
            String title,
            String message,
            String referenceId,
            boolean playSound
    ) {
        AppNotification notification = new AppNotification(source, title, message, referenceId);

        Runnable dispatch = () -> {
            notifications.add(0, notification);
            recalculateUnreadCount();
            for (Consumer<AppNotification> listener : liveListeners) {
                listener.accept(notification);
            }
        };

        if (Platform.isFxApplicationThread()) {
            dispatch.run();
        } else {
            try {
                Platform.runLater(dispatch);
            } catch (IllegalStateException e) {
                // Ambiente headless / testes unitários sem JavaFX Toolkit inicializado
                notifications.add(0, notification);
                recalculateUnreadCount();
                for (Consumer<AppNotification> listener : liveListeners) {
                    listener.accept(notification);
                }
            }
        }

        if (playSound) {
            try {
                AlarmSound.play();
            } catch (Throwable ignored) {
                // Evita falha caso o dispositivo de áudio não esteja disponível
            }
        }

        return notification;
    }

    public void addListener(Consumer<AppNotification> listener) {
        if (listener != null) {
            liveListeners.add(listener);
        }
    }

    public void removeListener(Consumer<AppNotification> listener) {
        liveListeners.remove(listener);
    }

    public ObservableList<AppNotification> getNotifications() {
        return FXCollections.unmodifiableObservableList(notifications);
    }

    public IntegerProperty unreadCountProperty() {
        return unreadCount;
    }

    public int getUnreadCount() {
        return unreadCount.get();
    }

    public void markAsRead(String notificationId) {
        notifications.stream()
                .filter(n -> n.getId().equals(notificationId))
                .findFirst()
                .ifPresent(AppNotification::markAsRead);
        recalculateUnreadCount();
    }

    public void markAllAsRead() {
        notifications.forEach(AppNotification::markAsRead);
        recalculateUnreadCount();
    }

    public void clearAll() {
        notifications.clear();
        recalculateUnreadCount();
    }

    private void recalculateUnreadCount() {
        int count = (int) notifications.stream().filter(n -> !n.isRead()).count();
        unreadCount.set(count);
    }
}