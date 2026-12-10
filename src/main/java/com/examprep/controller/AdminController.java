package com.examprep.controller;

import com.examprep.exception.UnauthorizedAccessException;
import com.examprep.model.CLO;
import com.examprep.model.Enums.ResourceStatus;
import com.examprep.model.Enums.UserRole;
import com.examprep.model.Notification;
import com.examprep.model.Subject;
import com.examprep.model.User;
import com.examprep.repository.JsonDataStore;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Handles user role governance, Subject/CLO catalog maintenance, and CSV analytics export.
 */
public class AdminController {
    private static final Logger LOGGER = Logger.getLogger(AdminController.class.getName());
    private final JsonDataStore store;

    public AdminController(JsonDataStore store) {
        this.store = store;
    }

    public User changeAccess(String targetUserId, UserRole newRole, boolean suspended, User admin)
            throws UnauthorizedAccessException {
        if (admin == null || !admin.can(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Only Admins can modify user access.");
        }
        store.getLock().writeLock().lock();
        try {
            User target = store.getUsers().stream()
                    .filter(u -> u.getId().equals(targetUserId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("User not found."));
            target.setRole(newRole);
            target.setSuspended(suspended);
            store.getNotifications().add(new Notification(target.getId(), null,
                    "Account updated: Role=" + newRole + ", Suspended=" + suspended));
            store.notifyObservers();
            LOGGER.info("Admin updated user access for " + target.getEmail());
            return target;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }

    public Subject addSubjectWithCLO(String code, String name, String cloCode, String cloDesc, User admin)
            throws UnauthorizedAccessException {
        if (admin == null || !admin.can(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Only Admins can maintain Subjects and CLOs.");
        }
        store.getLock().writeLock().lock();
        try {
            Subject subject = store.getSubjects().stream()
                    .filter(s -> s.getCode().equalsIgnoreCase(code.trim()))
                    .findFirst()
                    .orElseGet(() -> {
                        Subject created = new Subject(code, name);
                        store.getSubjects().add(created);
                        return created;
                    });
            subject.addCLO(new CLO(cloCode, cloDesc));
            store.notifyObservers();
            return subject;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }

   public Map<String, Long> getAnalyticsSummary() {
        store.getLock().readLock().lock();
        try {
            Map<String, Long> stats = new LinkedHashMap<>();
            stats.put("Total Users", (long) store.getUsers().size());
            stats.put("Total Subjects", (long) store.getSubjects().size());
            stats.put("Total Resources", (long) store.getResources().size());
            stats.put("Approved Resources", store.getResources().stream()
                    .filter(r -> r.getStatus() == ResourceStatus.APPROVED).count());
            stats.put("Pending Reviews", store.getResources().stream()
                    .filter(r -> r.getStatus() == ResourceStatus.PENDING).count());
            stats.put("Open Reports", store.getFeedbacks().stream()
                    .filter(f -> !f.isResolved()).count());
            return stats;
        } finally {
            store.getLock().readLock().unlock();
        }
    }

    public Path exportAnalyticsCsv(Path outputPath) throws IOException {
        Map<String, Long> summary = getAnalyticsSummary();
        StringBuilder csv = new StringBuilder("Metric,Value\n");
        for (Map.Entry<String, Long> entry : summary.entrySet()) {
            csv.append(entry.getKey()).append(",").append(entry.getValue()).append("\n");
        }
        Files.writeString(outputPath, csv.toString(), StandardCharsets.UTF_8);
        return outputPath;
    }

    public List<User> listUsers() {
        return store.getUsers();
    }

    public List<Subject> listSubjects() {
        return store.getSubjects();
    }
}