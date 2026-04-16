package com.group12.miata;

import com.group12.miata.ui.MainWindow;
import com.group12.miata.ui.SwingGameUiController;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SwingGameUiController controller = new SwingGameUiController();
            new MainWindow(controller);
        });
    }
}
