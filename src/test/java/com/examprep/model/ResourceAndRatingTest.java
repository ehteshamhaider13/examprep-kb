package com.examprep.model;

import com.examprep.exception.InvalidResourceStateException;
import com.examprep.exception.UnauthorizedAccessException;
import com.examprep.model.Enums.RenderMode;
import com.examprep.model.Enums.ResourceCategory;
import com.examprep.model.Enums.ResourceStatus;
import com.examprep.model.Enums.UserRole;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests for domain entities, state transitions, preconditions, and boundary values.
 */
public class ResourceAndRatingTest {

    private User admin;
    private User contributor;
    private User viewer;
    private Subject subject;
    private CLO clo;

    @Before
    public void setUp() {
        admin = new User("Admin User", "admin@au.edu.pk", "hash123", UserRole.ADMIN);
        contributor = new User("Ehtesham", "242203@students.au.edu.pk", "hash123", UserRole.CONTRIBUTOR);
        viewer = new User("Shakiba", "242215@students.au.edu.pk", "hash123", UserRole.VIEWER);
        subject = new Subject("SE-321", "Software Construction");
        clo = new CLO("CLO-1", "Apply design patterns");
        subject.addCLO(clo);
    }

    // --- Boundary Value Analysis: Rating Stars (Valid: 1..5, Invalid: 0, 6) ---

    @Test
    public void testRatingLowerBoundaryValid() {
        Rating r = new Rating("res-1", viewer.getId(), 1);
        assertEquals(1, r.getStars());
    }

    @Test
    public void testRatingUpperBoundaryValid() {
        Rating r = new Rating("res-1", viewer.getId(), 5);
        assertEquals(5, r.getStars());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testRatingBelowLowerBoundaryThrows() {
        new Rating("res-1", viewer.getId(), 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testRatingAboveUpperBoundaryThrows() {
        new Rating("res-1", viewer.getId(), 6);
    }

    // --- State Machine & Precondition/Postcondition Tests ---

    @Test
    public void testResourceFullLifecycleApproveArchiveRestore() throws Exception {
        Resource res = new Resource("Notes", "Desc", ResourceCategory.NOTES, RenderMode.PLAIN,
                subject.getId(), clo.getId(), contributor.getId(), "notes.txt", "Hello", 5);
        assertEquals(ResourceStatus.PENDING, res.getStatus());

        res.approve(admin);
        assertEquals(ResourceStatus.APPROVED, res.getStatus());
        assertEquals(admin.getId(), res.getReviewedById());

        res.archive(admin);
        assertEquals(ResourceStatus.ARCHIVED, res.getStatus());

        res.restore(admin);
        assertEquals(ResourceStatus.PENDING, res.getStatus());
    }

    @Test
    public void testRejectAndResubmitFlow() throws Exception {
        Resource res = new Resource("Draft", "Desc", ResourceCategory.CODE, RenderMode.CPP,
                subject.getId(), clo.getId(), contributor.getId(), "main.cpp", "int main(){}", 12);

        res.reject(admin, "Missing comments");
        assertEquals(ResourceStatus.REJECTED, res.getStatus());
        assertEquals("Missing comments", res.getRejectionReason());

        res.resubmit(contributor, "Updated Draft", "Clean code", "int main() { return 0; }", 24);
        assertEquals(ResourceStatus.PENDING, res.getStatus());
        assertEquals("", res.getRejectionReason());
    }

    @Test(expected = UnauthorizedAccessException.class)
    public void testNonAdminCannotApproveResource() throws Exception {
        Resource res = new Resource("Notes", "Desc", ResourceCategory.NOTES, RenderMode.PLAIN,
                subject.getId(), clo.getId(), contributor.getId(), "a.txt", "abc", 3);
        res.approve(viewer);
    }

    @Test(expected = InvalidResourceStateException.class)
    public void testCannotApproveAlreadyApprovedResource() throws Exception {
        Resource res = new Resource("Notes", "Desc", ResourceCategory.NOTES, RenderMode.PLAIN,
                subject.getId(), clo.getId(), contributor.getId(), "a.txt", "abc", 3);
        res.approve(admin);
        res.approve(admin);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testResourceSizeBoundaryZeroThrows() {
        new Resource("Notes", "Desc", ResourceCategory.NOTES, RenderMode.PLAIN,
                subject.getId(), clo.getId(), contributor.getId(), "a.txt", "", 0);
    }

    @Test
    public void testVisibilityRulesAcrossRoles() throws Exception {
        Resource res = new Resource("Notes", "Desc", ResourceCategory.NOTES, RenderMode.PLAIN,
                subject.getId(), clo.getId(), contributor.getId(), "a.txt", "abc", 3);

        assertFalse(res.isVisibleTo(viewer));
        assertTrue(res.isVisibleTo(contributor));
        assertTrue(res.isVisibleTo(admin));

        res.approve(admin);
        assertTrue(res.isVisibleTo(viewer));
    }
}