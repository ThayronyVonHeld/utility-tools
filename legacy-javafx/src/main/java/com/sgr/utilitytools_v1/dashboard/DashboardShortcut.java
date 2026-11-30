package com.sgr.utilitytools_v1.dashboard;

import java.util.Arrays;
import java.util.List;

/**
 * Catálogo de atalhos disponíveis para personalização no Dashboard.
 */
public enum DashboardShortcut {
    PASSWORD_SAFE(
            "Cofre de Senhas",
            "Credenciais e acessos",
            "🔐",
            "#1E3A8A",
            true
    ),
    PHONES_CONTACTS(
            "Ramais e Contatos",
            "Telefones internos e setores",
            "☎",
            "#0F766E",
            true
    ),
    QUICK_NOTES(
            "Notas Rápidas",
            "Anotações e comandos",
            "📝",
            "#B45309",
            true
    ),
    ALARMS(
            "Alarmes",
            "Despertadores e alertas",
            "⏰",
            "#7C3AED",
            true
    ),
    CALENDAR_AGENDA(
            "Agenda e Tarefas",
            "Compromissos e Kanban",
            "📅",
            "#2563EB",
            false
    ),
    DOCUMENTS(
            "Documentos",
            "Manuais PDF, DOCX e PPTX",
            "📄",
            "#DC2626",
            false
    ),
    TIMER(
            "Timer e Cronômetro",
            "Contagem regressiva",
            "⏱",
            "#059669",
            false
    );

    private final String title;
    private final String subtitle;
    private final String badgeSymbol;
    private final String accentColor;
    private final boolean enabledByDefault;

    DashboardShortcut(
            String title,
            String subtitle,
            String badgeSymbol,
            String accentColor,
            boolean enabledByDefault
    ) {
        this.title = title;
        this.subtitle = subtitle;
        this.badgeSymbol = badgeSymbol;
        this.accentColor = accentColor;
        this.enabledByDefault = enabledByDefault;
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