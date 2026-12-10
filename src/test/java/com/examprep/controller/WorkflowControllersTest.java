package com.examprep.controller;

import com.examprep.exception.ResourceValidationException;
import com.examprep.exception.UnauthorizedAccessException;
import com.examprep.model.CLO;
import com.examprep.model.Enums.FeedbackKind;
import com.examprep.model.Enums.RenderMode;
import com.examprep.model.Enums.ResourceCategory;
import com.examprep.model.Enums.UserRole;
import com.examprep.model.Resource;
import com.examprep.model.Subject;
import com.examprep.model.User;
import com.examprep.patterns.ContentRenderer;
import com.examprep.patterns.ExamPrepFacade;
import com.examprep.repository.JsonDataStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

/**
 * Black-box and white-box integration tests across all ExamPrep controllers.
 */
public class WorkflowControllersTest {

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    private ExamPrepFacade facade;
    private User admin;
    private User contributor;
    private User viewer;
    private Subject subject;
    private CLO clo;

    @Before
    public void setUp() throws Exception {
        Path dbFile = tempFolder.newFile("test-db.json").toPath();
        Files.deleteIfExists(dbFile);
        JsonDataStore store = new JsonDataStore(dbFile);
        facade = new ExamPrepFacade(store);

        admin = facade.auth().login("admin@au.edu.pk", "Admin@123");
        contributor = facade.auth().login("242203@students.au.edu.pk", "Student@123");
        viewer = facade.auth().login("242215@students.au.edu.pk", "Student@123");
        subject = facade.admin().listSubjects().get(0);
        clo = subject.getClos().get(0);
    }

    @Test
    public void testRegisterAndLoginNewUser() throws Exception {
        User created = facade.auth().register("Muhammad Irfan", "242223@students.au.edu.pk",
                "Pass@123", UserRole.CONTRIBUTOR);
        assertEquals(UserRole.CONTRIBUTOR, created.getRole());

        User signedIn = facade.auth().login("242223@students.au.edu.pk", "Pass@123");
        assertEquals(created.getId(), signedIn.getId());
    }

    @Test(expected = UnauthorizedAccessException.class)
    public void testSuspendedUserCannotLogin() throws Exception {
        facade.admin().changeAccess(viewer.getId(), UserRole.VIEWER, true, admin);
        facade.auth().login("242215@students.au.edu.pk", "Student@123");
    }

    @Test(expected = UnauthorizedAccessException.class)
    public void testViewerCannotUploadResource() throws Exception {
        facade.resources().upload("Title", "Desc", ResourceCategory.NOTES, RenderMode.PLAIN,
                subject, clo.getId(), viewer, "note.txt", "Body");
    }

    @Test(expected = ResourceValidationException.class)
    public void testUploadTitleBoundaryTooShortThrows() throws Exception {
        facade.resources().upload("AB", "Desc", ResourceCategory.NOTES, RenderMode.PLAIN,
                subject, clo.getId(), contributor, "note.txt", "Body");
    }

    @Test
    public void testEndToEndUploadApproveSearchRateAndReport() throws Exception {
        Resource uploaded = facade.resources().upload("Binary Search Trees", "AVL and BST rotations",
                ResourceCategory.CODE, RenderMode.PYTHON, subject, clo.getId(),
                contributor, "bst.py", "def insert(root, key):\n    return root");

        // Not visible in approved search yet
        assertTrue(facade.resources().search("Binary Search Trees", null, null, null, 0).isEmpty());

        // Admin approves
        facade.reviews().decide(uploaded.getId(), true, "", admin);

        // Now searchable
        List<Resource> results = facade.resources().search("Binary Search", subject.getId(),
                clo.getId(), ResourceCategory.CODE, 0.0);
        assertEquals(1, results.size());

        // Viewer rates and flags
        double avg = facade.interactions().rate(uploaded.getId(), 4, viewer);
        assertEquals(4.0, avg, 0.01);

        facade.interactions().giveFeedback(uploaded.getId(), FeedbackKind.OUTDATED, "Add deletion", viewer);
        assertEquals(1, facade.reviews().listOpenReports().size());

        int resolved = facade.reviews().resolveReports(uploaded.getId(), admin);
        assertEquals(1, resolved);
    }

    @Test
    public void testContentRendererStrategies() {
        String cpp = ContentRenderer.forMode(RenderMode.CPP).render("int x = 1;");
        assertTrue(cpp.contains("1 | int x = 1;"));

        String latex = ContentRenderer.forMode(RenderMode.LATEX).render("\\alpha + \\beta");
        assertTrue(latex.contains("α + β"));
    }

    @Test
    public void testAdminAnalyticsAndCsvExport() throws Exception {
        Map<String, Long> summary = facade.admin().getAnalyticsSummary();
        assertTrue(summary.get("Total Users") >= 3);

        Path csv = tempFolder.newFile("analytics.csv").toPath();
        facade.admin().exportAnalyticsCsv(csv);
        String content = Files.readString(csv);
        assertTrue(content.contains("Total Users,"));
    }

    @Test
    public void testAccountProfileAndNotifications() throws Exception {
        facade.accounts().updateProfile(viewer, "Shakiba A.");
        assertEquals("Shakiba A.", viewer.getName());

        facade.accounts().changePassword(viewer, "Student@123", "NewPass@123");
        assertNotNull(facade.auth().login("242215@students.au.edu.pk", "NewPass@123"));

        assertFalse(facade.notifications().listForUser(contributor).isEmpty());
        String notifId = facade.notifications().listForUser(contributor).get(0).getId();
        assertTrue(facade.notifications().markRead(notifId));
    }
}