package gt.edu.cunoc.electoral.notifications.usecases.listnotifications.core;

import gt.edu.cunoc.electoral.notifications.domain.NotificationKind;
import gt.edu.cunoc.electoral.notifications.domain.NotificationStatus;

// Filtros y orden del registro administrativo
public record ListNotificationsQuery(NotificationStatus status, NotificationKind kind, int page, int size,
        String sort) { }
