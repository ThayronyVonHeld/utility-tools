package com.sgr.utilitytools_v1.dashboard;

import javafx.scene.Node;

/**
 * Resolve um {@link DashboardShortcut} no nó (página) que deve ser
 * exibido como overlay dentro do próprio Dashboard, quando não há
 * {@code navigationHandler} delegando a troca ao MainController.
 *
 * Lançar exceção é permitido: o controller exibe um Alert de erro
 * em vez de quebrar a UI.
 */
@FunctionalInterface
public interface DashboardPageFactory {

    Node createPage(DashboardShortcut shortcut) throws Exception;
}