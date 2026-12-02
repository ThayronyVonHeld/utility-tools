package com.sgr.utilitytools_v1.dashboard;

import com.sgr.utilitytools_v1.navigation.View;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Catálogo de atalhos disponíveis para personalização no Dashboard.
 */
public enum DashboardShortcut {
    PASSWORD_SAFE(
            "Cofre de Senhas",
            "Credenciais e acessos",
            "🔐",
            "#1E3A8A",
            true,
            View.PASSWORD_SAFE
    ),
    PHONES_CONTACTS(
            "Ramais e Contatos",
            "Telefones internos e setores",
            "☎",
            "#0F766E",
            true,
            View.PHONE_CONTACTS
    ),
    QUICK_NOTES(
            "Notas Rápidas",
            "Anotações e comandos",
            "📝",
            "#B45309",
            true,
            null
    ),
    ALARMS(
            "Alarmes",
            "Despertadores e alertas",
            "⏰",
            "#7C3AED",
            true,
            View.CLOCK
    ),
    CALENDAR_AGENDA(
            "Agenda e Tarefas",
            "Compromissos e Kanban",
            "📅",
            "#2563EB",
            false,
            View.CALENDAR
    ),
    DOCUMENTS(
            "Documentos",
            "Manuais PDF, DOCX e PPTX",
            "📄",
            "#DC2626",
            false,
            View.DOCUMENTS
    ),
    TIMER(
            "Timer e Cronômetro",
            "Contagem regressiva",
            "⏱",
            "#059669",
            false,
            View.CLOCK
    );

    private final String title;
    private final String subtitle;
    private final String badgeSymbol;
    private final String accentColor;
    private final boolean enabledByDefault;
    private final View targetView;

    DashboardShortcut(
            String title,
            String subtitle,
            String badgeSymbol,
            String accentColor,
            boolean enabledByDefault,
            View targetView
    ) {
        this.title = title;
        this.subtitle = subtitle;
        this.badgeSymbol = badgeSymbol;
        this.accentColor = accentColor;
        this.enabledByDefault = enabledByDefault;
        this.targetView = targetView;
    }

    /** Tela aberta por este atalho; vazio quando o atalho abre um diálogo próprio (ex.: Notas Rápidas). */
    public Optional<View> targetView() {
        return Optional.ofNullable(targetView);
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public String getBadgeSymbol() {
        return badgeSymbol;
    }

    public String getAccentColor() {
        return accentColor;
    }

    public boolean isEnabledByDefault() {
        return enabledByDefault;
    }

    public static List<DashboardShortcut> defaultShortcuts() {
        return Arrays.stream(values())
                .filter(DashboardShortcut::isEnabledByDefault)
                .toList();
    }
}