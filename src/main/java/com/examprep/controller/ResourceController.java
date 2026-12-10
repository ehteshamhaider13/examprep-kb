package com.examprep.controller;

import com.examprep.exception.InvalidResourceStateException;
import com.examprep.exception.ResourceValidationException;
import com.examprep.exception.UnauthorizedAccessException;
import com.examprep.model.Enums.RenderMode;
import com.examprep.model.Enums.ResourceCategory;
import com.examprep.model.Enums.ResourceStatus;
import com.examprep.model.Enums.UserRole;
import com.examprep.model.Rating;
import com.examprep.model.Resource;
import com.examprep.model.Subject;
import com.examprep.model.User;
import com.examprep.patterns.ResourceFactory;
import com.examprep.repository.JsonDataStore;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Manages resource discovery, searching/filtering, uploading, and resubmission.
 */
public class ResourceController {
    private static final Logger LOGGER = Logger.getLogger(ResourceController.class.getName());
    private final JsonDataStore store;

    public ResourceController(JsonDataStore store) {
        this.store = store;
    }

    public List<Resource> search(String keyword, String subjectId, String cloId,
                                 ResourceCategory category, double minRating) {
        store.getLock().readLock().lock();
        try {
            String query = keyword == null ? "" : keyword.trim().toLowerCase();
            return store.getResources().stream()
                    .filter(r -> r.getStatus() == ResourceStatus.APPROVED)
                    .filter(r -> query.isEmpty()
                            || r.getTitle().toLowerCase().contains(query)
                            || r.getDescription().toLowerCase().contains(query))
                    .filter(r -> subjectId == null || subjectId.isBlank() || r.getSubjectId().equals(subjectId))
                    .filter(r -> cloId == null || cloId.isBlank() || r.getCloId().equals(cloId))
                    .filter(r -> category == null || r.getCategory() == category)
                    .filter(r -> getAverageRating(r.getId()) >= minRating)
                    .sorted(Comparator.comparing(Resource::isRecommended).reversed()
                            .thenComparing(Resource::getCreatedAt).reversed())
                    .collect(Collectors.toList());
        } finally {
            store.getLock().readLock().unlock();
        }
    }

    public List<Resource> getUploadsByUser(User user) {
        store.getLock().readLock().lock();
        try {
            return store.getResources().stream()
                    .filter(r -> r.getUploaderId().equals(user.getId()))
                    .collect(Collectors.toList());
        } finally {
            store.getLock().readLock().unlock();
        }
    }

    public Resource upload(String title, String description, ResourceCategory category, RenderMode language,
                           Subject subject, String cloId, User uploader, String fileName, String content)
            throws UnauthorizedAccessException, ResourceValidationException {
        if (uploader == null || !uploader.can(UserRole.CONTRIBUTOR)) {
            throw new UnauthorizedAccessException("Only Contributors or Admins can upload resources.");
        }
        store.getLock().writeLock().lock();
        try {
            Resource res = ResourceFactory.createResource(title, description, category, language,
                    subject, cloId, uploader, fileName, content);
            store.getResources().add(res);
            store.notifyObservers();
            LOGGER.info("Uploaded pending resource: " + res.getTitle() + " by " + uploader.getEmail());
            return res;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }

    public Resource resubmit(String resourceId, User owner, String newTitle, String newDesc, String newContent)
            throws UnauthorizedAccessException, InvalidResourceStateException {
        store.getLock().writeLock().lock();
        try {
            Resource res = findById(resourceId);
            long size = newContent != null ? newContent.length() : res.getSizeBytes();
            res.resubmit(owner, newTitle, newDesc, newContent, size);
            store.notifyObservers();
            LOGGER.info("Resubmitted resource: " + res.getId());
            return res;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }

    public double getAverageRating(String resourceId) {
        return store.getRatings().stream()
                .filter(rt -> rt.getResourceId().equals(resourceId))
                .mapToInt(Rating::getStars)
                .average()
                .orElse(0.0);
    }

    public Resource findById(String resourceId) {
        return store.getResources().stream()
                .filter(r -> r.getId().equals(resourceId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Resource not found: " + resourceId));
    }
}