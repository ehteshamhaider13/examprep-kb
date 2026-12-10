package com.examprep;

import com.examprep.patterns.ExamPrepFacade;
import com.examprep.repository.JsonDataStore;
import com.examprep.view.MainFrame;
import java.nio.file.Paths;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point for the ExamPrep Collaborative Knowledge Base desktop application.
 */
public final class MainApp {

    private MainApp() {
    }

    public static void main(String[] args) {
        JsonDataStore store = new JsonDataStore(Paths.get("data", "examprep-db.json"));
        store.startAutoSaveWorker();
        Runtime.getRuntime().addShutdownHook(new Thread(store::stopAutoSaveWorker));

        ExamPrepFacade facade = new ExamPrepFacade(store);

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            MainFrame frame = new MainFrame(facade);
            frame.setVisible(true);
        });
    }
}