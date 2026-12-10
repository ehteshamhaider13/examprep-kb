package com.examprep.view;

import com.examprep.model.CLO;
import com.examprep.model.Enums.FeedbackKind;
import com.examprep.model.Enums.RenderMode;
import com.examprep.model.Enums.ResourceCategory;
import com.examprep.model.Enums.UserRole;
import com.examprep.model.Notification;
import com.examprep.model.Resource;
import com.examprep.model.Subject;
import com.examprep.model.User;
import com.examprep.patterns.ContentRenderer;
import com.examprep.patterns.DataChangeObserver;
import com.examprep.patterns.ExamPrepFacade;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Main Swing MVC Frame observing model updates via DataChangeObserver.
 */
public class MainFrame extends JFrame implements DataChangeObserver {
    private final ExamPrepFacade facade;
    private final CardLayout rootCards = new CardLayout();
    private final JPanel rootPanel = new JPanel(rootCards);

    private JLabel headerUserLabel;
    private JTabbedPane tabs;

    // Library components
    private JTextField searchField;
    private JComboBox<String> categoryFilterBox;
    private DefaultTableModel libraryTableModel;
    private JTable libraryTable;
    private JTextArea previewArea;

    // Upload components
    private JTextField uploadTitleField;
    private JTextField uploadDescField;
    private JComboBox<ResourceCategory> uploadCatBox;
    private JComboBox<RenderMode> uploadModeBox;
    private JComboBox<Subject> uploadSubjectBox;
    private JComboBox<CLO> uploadCloBox;
    private JTextArea uploadContentArea;

    // My Uploads components
    private DefaultTableModel myUploadsModel;
    private JTable myUploadsTable;

    // Admin components
    private DefaultTableModel pendingModel;
    private JTable pendingTable;
    private JTextArea analyticsArea;

    // Account components
    private DefaultTableModel notifModel;
    private JTable notifTable;

    public MainFrame(ExamPrepFacade facade) {
        this.facade = facade;
        this.facade.getStore().addObserver(this);

        setTitle("ExamPrep Collaborative Knowledge Base — Air University");
        setSize(1050, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        rootPanel.add(buildAuthPanel(), "AUTH");
        rootPanel.add(buildWorkspacePanel(), "APP");
        add(rootPanel);

        rootCards.show(rootPanel, "AUTH");
    }

    private JPanel buildAuthPanel() {
        JPanel outer = new JPanel(new GridLayout(1, 2, 20, 20));
        outer.setBorder(BorderFactory.createEmptyBorder(40, 50, 40, 50));

        // Login Card
        JPanel loginBox = new JPanel(new GridLayout(6, 1, 8, 8));
        loginBox.setBorder(BorderFactory.createTitledBorder("Sign In (Demo Accounts Preloaded)"));
        JTextField loginEmail = new JTextField("242203@students.au.edu.pk");
        JPasswordField loginPass = new JPasswordField("Student@123");
        JButton loginBtn = new JButton("Sign In");
        JButton quickAdminBtn = new JButton("Fill Admin Demo (admin@au.edu.pk)");

        loginBox.add(new JLabel("Email:"));
        loginBox.add(loginEmail);
        loginBox.add(new JLabel("Password:"));
        loginBox.add(loginPass);
        loginBox.add(loginBtn);
        loginBox.add(quickAdminBtn);

        quickAdminBtn.addActionListener(e -> {
            loginEmail.setText("admin@au.edu.pk");
            loginPass.setText("Admin@123");
        });

        loginBtn.addActionListener(e -> {
            try {
                User user = facade.auth().login(loginEmail.getText(), new String(loginPass.getPassword()));
                enterWorkspace(user);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        // Register Card
        JPanel regBox = new JPanel(new GridLayout(8, 1, 6, 6));
        regBox.setBorder(BorderFactory.createTitledBorder("Create New Account"));
        JTextField regName = new JTextField();
        JTextField regEmail = new JTextField();
        JPasswordField regPass = new JPasswordField();
        JComboBox<UserRole> regRole = new JComboBox<>(new UserRole[]{UserRole.VIEWER, UserRole.CONTRIBUTOR});
        JButton regBtn = new JButton("Register & Sign In");

        regBox.add(new JLabel("Full Name:"));
        regBox.add(regName);
        regBox.add(new JLabel("University Email:"));
        regBox.add(regEmail);
        regBox.add(new JLabel("Password (min 6 chars):"));
        regBox.add(regPass);
        regBox.add(regRole);
        regBox.add(regBtn);

        regBtn.addActionListener(e -> {
            try {
                String plain = new String(regPass.getPassword());
                facade.auth().register(regName.getText(), regEmail.getText(), plain, (UserRole) regRole.getSelectedItem());
                User logged = facade.auth().login(regEmail.getText(), plain);
                enterWorkspace(logged);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Registration Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        outer.add(loginBox);
        outer.add(regBox);
        return outer;
    }

    private JPanel buildWorkspacePanel() {
        JPanel container = new JPanel(new BorderLayout(8, 8));
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        headerUserLabel = new JLabel("Signed in");
        headerUserLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        JButton logoutBtn = new JButton("Sign Out");
        logoutBtn.addActionListener(e -> {
            facade.auth().logout();
            rootCards.show(rootPanel, "AUTH");
        });

        topBar.add(headerUserLabel, BorderLayout.WEST);
        topBar.add(logoutBtn, BorderLayout.EAST);

        tabs = new JTabbedPane();
        tabs.addTab("Library & Preview", buildLibraryTab());
        tabs.addTab("Upload Material", buildUploadTab());
        tabs.addTab("My Uploads", buildMyUploadsTab());
        tabs.addTab("Admin Moderation", buildAdminTab());
        tabs.addTab("Account & Alerts", buildAccountTab());

        container.add(topBar, BorderLayout.NORTH);
        container.add(tabs, BorderLayout.CENTER);
        return container;
    }

    private JPanel buildLibraryTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchField = new JTextField(22);
        categoryFilterBox = new JComboBox<>(new String[]{"ALL", "NOTES", "PAST_PAPER", "CODE", "DIAGRAM", "OTHER"});
        JButton searchBtn = new JButton("Search");
        JButton rateBtn = new JButton("Rate (1-5)");
        JButton flagBtn = new JButton("Flag / Feedback");

        filterBar.add(new JLabel("Keyword:"));
        filterBar.add(searchField);
        filterBar.add(new JLabel("Category:"));
        filterBar.add(categoryFilterBox);
        filterBar.add(searchBtn);
        filterBar.add(rateBtn);
        filterBar.add(flagBtn);

        libraryTableModel = new DefaultTableModel(new String[]{"ID", "Title", "Category", "Format", "Avg Rating", "Recommended"}, 0);
        libraryTable = new JTable(libraryTableModel);
        previewArea = new JTextArea(10, 50);
        previewArea.setEditable(false);
        previewArea.setFont(new Font("Monospaced", Font.PLAIN, 13));

        libraryTable.getSelectionModel().addListSelectionListener(e -> {
            int row = libraryTable.getSelectedRow();
            if (row >= 0) {
                String id = (String) libraryTableModel.getValueAt(row, 0);
                Resource res = facade.resources().findById(id);
                previewArea.setText(ContentRenderer.renderResource(res));
            }
        });

        searchBtn.addActionListener(e -> refreshLibraryTable());

        rateBtn.addActionListener(e -> {
            int row = libraryTable.getSelectedRow();
            if (row < 0) {
                return;
            }
            String id = (String) libraryTableModel.getValueAt(row, 0);
            String input = JOptionPane.showInputDialog(this, "Enter rating (1 to 5):");
            if (input != null) {
                try {
                    int stars = Integer.parseInt(input.trim());
                    facade.interactions().rate(id, stars, facade.auth().getCurrentUser());
                    JOptionPane.showMessageDialog(this, "Rating saved!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        flagBtn.addActionListener(e -> {
            int row = libraryTable.getSelectedRow();
            if (row < 0) {
                return;
            }
            String id = (String) libraryTableModel.getValueAt(row, 0);
            FeedbackKind kind = (FeedbackKind) JOptionPane.showInputDialog(this, "Select Feedback Type:",
                    "Resource Feedback", JOptionPane.QUESTION_MESSAGE, null, FeedbackKind.values(), FeedbackKind.HELPFUL);
            if (kind != null) {
                String reason = JOptionPane.showInputDialog(this, "Enter comment / reason:");
                try {
                    facade.interactions().giveFeedback(id, kind, reason, facade.auth().getCurrentUser());
                    JOptionPane.showMessageDialog(this, "Feedback submitted!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        JPanel centerSplit = new JPanel(new GridLayout(2, 1, 6, 6));
        centerSplit.add(new JScrollPane(libraryTable));
        JScrollPane previewScroll = new JScrollPane(previewArea);
        previewScroll.setBorder(BorderFactory.createTitledBorder("Technical Content Renderer Preview"));
        centerSplit.add(previewScroll);

        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(centerSplit, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildUploadTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new GridLayout(6, 2, 8, 8));
        uploadTitleField = new JTextField();
        uploadDescField = new JTextField();
        uploadCatBox = new JComboBox<>(ResourceCategory.values());
        uploadModeBox = new JComboBox<>(RenderMode.values());
        uploadSubjectBox = new JComboBox<>();
        uploadCloBox = new JComboBox<>();

        uploadSubjectBox.addActionListener(e -> {
            Subject sel = (Subject) uploadSubjectBox.getSelectedItem();
            DefaultComboBoxModel<CLO> model = new DefaultComboBoxModel<>();
            if (sel != null) {
                sel.getClos().forEach(model::addElement);
            }
            uploadCloBox.setModel(model);
        });

        form.add(new JLabel("Resource Title:"));
        form.add(uploadTitleField);
        form.add(new JLabel("Description:"));
        form.add(uploadDescField);
        form.add(new JLabel("Category:"));
        form.add(uploadCatBox);
        form.add(new JLabel("Render Mode:"));
        form.add(uploadModeBox);
        form.add(new JLabel("Subject:"));
        form.add(uploadSubjectBox);
        form.add(new JLabel("Course Learning Outcome (CLO):"));
        form.add(uploadCloBox);

        uploadContentArea = new JTextArea(12, 50);
        JScrollPane contentScroll = new JScrollPane(uploadContentArea);
        contentScroll.setBorder(BorderFactory.createTitledBorder("Resource Content (Notes, Code, or LaTeX)"));

        JButton submitBtn = new JButton("Submit Resource for Approval");
        submitBtn.addActionListener(e -> {
            try {
                Subject subj = (Subject) uploadSubjectBox.getSelectedItem();
                CLO clo = (CLO) uploadCloBox.getSelectedItem();
                String cloId = clo != null ? clo.getId() : null;
                facade.resources().upload(
                        uploadTitleField.getText(),
                        uploadDescField.getText(),
                        (ResourceCategory) uploadCatBox.getSelectedItem(),
                        (RenderMode) uploadModeBox.getSelectedItem(),
                        subj,
                        cloId,
                        facade.auth().getCurrentUser(),
                        "submission.txt",
                        uploadContentArea.getText()
                );
                uploadTitleField.setText("");
                uploadDescField.setText("");
                uploadContentArea.setText("");
                JOptionPane.showMessageDialog(this, "Submitted! Status is now PENDING admin review.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Upload Failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        panel.add(form, BorderLayout.NORTH);
        panel.add(contentScroll, BorderLayout.CENTER);
        panel.add(submitBtn, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildMyUploadsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        myUploadsModel = new DefaultTableModel(new String[]{"ID", "Title", "Status", "Rejection Reason"}, 0);
        myUploadsTable = new JTable(myUploadsModel);

        JButton resubmitBtn = new JButton("Revise & Resubmit Rejected Resource");
        resubmitBtn.addActionListener(e -> {
            int row = myUploadsTable.getSelectedRow();
            if (row < 0) {
                return;
            }
            String id = (String) myUploadsModel.getValueAt(row, 0);
            String newContent = JOptionPane.showInputDialog(this, "Enter updated content body:");
            if (newContent != null) {
                try {
                    facade.resources().resubmit(id, facade.auth().getCurrentUser(), null, null, newContent);
                    JOptionPane.showMessageDialog(this, "Resubmitted for review!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Resubmit Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        panel.add(new JScrollPane(myUploadsTable), BorderLayout.CENTER);
        panel.add(resubmitBtn, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildAdminTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        pendingModel = new DefaultTableModel(new String[]{"ID", "Title", "Category", "Uploader ID"}, 0);
        pendingTable = new JTable(pendingModel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton approveBtn = new JButton("Approve Selected");
        JButton rejectBtn = new JButton("Reject Selected");
        JButton exportCsvBtn = new JButton("Export Analytics CSV");
        actions.add(approveBtn);
        actions.add(rejectBtn);
        actions.add(exportCsvBtn);

        approveBtn.addActionListener(e -> {
            int row = pendingTable.getSelectedRow();
            if (row < 0) {
                return;
            }
            String id = (String) pendingModel.getValueAt(row, 0);
            try {
                facade.reviews().decide(id, true, "", facade.auth().getCurrentUser());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        rejectBtn.addActionListener(e -> {
            int row = pendingTable.getSelectedRow();
            if (row < 0) {
                return;
            }
            String id = (String) pendingModel.getValueAt(row, 0);
            String reason = JOptionPane.showInputDialog(this, "Enter rejection reason:");
            if (reason != null) {
                try {
                    facade.reviews().decide(id, false, reason, facade.auth().getCurrentUser());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        exportCsvBtn.addActionListener(e -> {
            try {
                Path out = Paths.get("data", "examprep-analytics.csv");
                facade.admin().exportAnalyticsCsv(out);
                JOptionPane.showMessageDialog(this, "Exported CSV to " + out.toAbsolutePath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Export Failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        analyticsArea = new JTextArea(6, 40);
        analyticsArea.setEditable(false);
        JScrollPane analyticsScroll = new JScrollPane(analyticsArea);
        analyticsScroll.setBorder(BorderFactory.createTitledBorder("Platform Analytics Summary"));

        JPanel center = new JPanel(new GridLayout(2, 1, 6, 6));
        center.add(new JScrollPane(pendingTable));
        center.add(analyticsScroll);

        panel.add(actions, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildAccountTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        notifModel = new DefaultTableModel(new String[]{"ID", "Message", "Read"}, 0);
        notifTable = new JTable(notifModel);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton updateNameBtn = new JButton("Change Display Name");
        JButton markReadBtn = new JButton("Mark Selected Notification Read");
        top.add(updateNameBtn);
        top.add(markReadBtn);

        updateNameBtn.addActionListener(e -> {
            String newName = JOptionPane.showInputDialog(this, "Enter new display name:");
            if (newName != null) {
                try {
                    User updated = facade.accounts().updateProfile(facade.auth().getCurrentUser(), newName);
                    headerUserLabel.setText("Signed in as: " + updated.getName() + " [" + updated.getRole() + "]");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        markReadBtn.addActionListener(e -> {
            int row = notifTable.getSelectedRow();
            if (row >= 0) {
                String id = (String) notifModel.getValueAt(row, 0);
                facade.notifications().markRead(id);
            }
        });

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(notifTable), BorderLayout.CENTER);
        return panel;
    }

    private void enterWorkspace(User user) {
        headerUserLabel.setText("Signed in as: " + user.getName() + " [" + user.getRole() + "]");
        tabs.setEnabledAt(3, user.getRole() == UserRole.ADMIN);
        populateSubjects();
        refreshAllViews();
        rootCards.show(rootPanel, "APP");
    }

    private void populateSubjects() {
        DefaultComboBoxModel<Subject> model = new DefaultComboBoxModel<>();
        for (Subject s : facade.admin().listSubjects()) {
            model.addElement(s);
        }
        uploadSubjectBox.setModel(model);
        if (model.getSize() > 0) {
            uploadSubjectBox.setSelectedIndex(0);
        }
    }

    private void refreshLibraryTable() {
        libraryTableModel.setRowCount(0);
        String catStr = (String) categoryFilterBox.getSelectedItem();
        ResourceCategory cat = "ALL".equals(catStr) ? null : ResourceCategory.valueOf(catStr);
        List<Resource> results = facade.resources().search(searchField.getText(), null, null, cat, 0.0);
        for (Resource r : results) {
            double avg = facade.resources().getAverageRating(r.getId());
            libraryTableModel.addRow(new Object[]{
                r.getId(), r.getTitle(), r.getCategory(), r.getLanguage(),
                String.format("%.1f ★", avg), r.isRecommended() ? "Yes" : "No"
            });
        }
    }

    private void refreshAllViews() {
        User current = facade.auth().getCurrentUser();
        if (current == null) {
            return;
        }
        refreshLibraryTable();

        myUploadsModel.setRowCount(0);
        for (Resource r : facade.resources().getUploadsByUser(current)) {
            myUploadsModel.addRow(new Object[]{r.getId(), r.getTitle(), r.getStatus(), r.getRejectionReason()});
        }

        pendingModel.setRowCount(0);
        for (Resource r : facade.reviews().listPending()) {
            pendingModel.addRow(new Object[]{r.getId(), r.getTitle(), r.getCategory(), r.getUploaderId()});
        }

        StringBuilder stats = new StringBuilder();
        for (Map.Entry<String, Long> entry : facade.admin().getAnalyticsSummary().entrySet()) {
            stats.append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        analyticsArea.setText(stats.toString());

        notifModel.setRowCount(0);
        for (Notification n : facade.notifications().listForUser(current)) {
            notifModel.addRow(new Object[]{n.getId(), n.getMessage(), n.isRead() ? "Yes" : "Unread"});
        }
    }

    @Override
    public void onDataChanged() {
        SwingUtilities.invokeLater(this::refreshAllViews);
    }
}