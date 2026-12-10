package com.examprep.model;

import com.examprep.exception.InvalidResourceStateException;
import com.examprep.exception.UnauthorizedAccessException;
import com.examprep.model.Enums.RenderMode;
import com.examprep.model.Enums.ResourceCategory;
import com.examprep.model.Enums.ResourceStatus;
import com.examprep.model.Enums.UserRole;
import java.time.Instant;
import java.util.UUID;

/**
 * Study material resource entity supporting lifecycle moderation states.
 */
public final class Resource {
    private final String id;
    private String title;
    private String description;
    private ResourceCategory category;
    private RenderMode language;
    private String subjectId;
    private String cloId;
    private final String uploaderId;
    private String originalName;
    private String contentBody;
    private long sizeBytes;
    private ResourceStatus status;
    private boolean recommended;
    private String rejectionReason;
    private String reviewedById;
    private String reviewedAt;
    private final String createdAt;

    /**
     * Constructs a pending study Resource.
     * Precondition: title, subjectId, cloId, and uploaderId must be non-blank; sizeBytes > 0.
     * Postcondition: Resource status is initialized to PENDING.
     * Invariant: id and uploaderId never change; sizeBytes <= 26_214_400 (25 MiB).
     */
    public Resource(String title, String description, ResourceCategory category, RenderMode language,
                    String subjectId, String cloId, String uploaderId, String originalName,
                    String contentBody, long sizeBytes) {
        if (title == null || title.isBlank() || subjectId == null || subjectId.isBlank()
                || cloId == null || cloId.isBlank() || uploaderId == null || uploaderId.isBlank()) {
            throw new IllegalArgumentException("Required resource metadata fields cannot be blank.");
        }
        if (sizeBytes <= 0 || sizeBytes > 26_214_400L) {
            throw new IllegalArgumentException("File size must be between 1 byte and 25 MiB.");
        }
        this.id = UUID.randomUUID().toString();
        this.title = title.trim();
        this.description = description != null ? description.trim() : "";
        this.category = category != null ? category : ResourceCategory.NOTES;
        this.language = language != null ? language : RenderMode.PLAIN;
        this.subjectId = subjectId;
        this.cloId = cloId;
        this.uploaderId = uploaderId;
        this.originalName = originalName != null ? originalName : "resource.txt";
        this.contentBody = contentBody != null ? contentBody : "";
        this.sizeBytes = sizeBytes;
        this.status = ResourceStatus.PENDING;
        this.recommended = false;
        this.rejectionReason = "";
        this.createdAt = Instant.now().toString();
    }

    /**
     * Approves a pending resource.
     * Precondition: admin has ADMIN role and resource is PENDING.
     * Postcondition: status becomes APPROVED and reviewer fields are recorded.
     */
    public Resource approve(User admin) throws UnauthorizedAccessException, InvalidResourceStateException {
        if (admin == null || !admin.can(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Only active Admins can approve resources.");
        }
        if (this.status != ResourceStatus.PENDING) {
            throw new InvalidResourceStateException("Only PENDING resources can be approved.");
        }
        this.status = ResourceStatus.APPROVED;
        this.reviewedById = admin.getId();
        this.reviewedAt = Instant.now().toString();
        this.rejectionReason = "";
        return this;
    }

    /**
     * Rejects a pending resource with a mandatory reason.
     * Precondition: admin has ADMIN role, status is PENDING, and reason is non-blank.
     * Postcondition: status becomes REJECTED with rejectionReason saved.
     */
    public Resource reject(User admin, String reason)
            throws UnauthorizedAccessException, InvalidResourceStateException {
        if (admin == null || !admin.can(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Only active Admins can reject resources.");
        }
        if (this.status != ResourceStatus.PENDING) {
            throw new InvalidResourceStateException("Only PENDING resources can be rejected.");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Rejection reason is required.");
        }
        this.status = ResourceStatus.REJECTED;
        this.rejectionReason = reason.trim();
        this.reviewedById = admin.getId();
        this.reviewedAt = Instant.now().toString();
        return this;
    }

    public Resource resubmit(User owner, String newTitle, String newDesc, String newContent, long newSize)
            throws UnauthorizedAccessException, InvalidResourceStateException {
        if (owner == null || !owner.getId().equals(this.uploaderId)) {
            throw new UnauthorizedAccessException("Only the original uploader can resubmit.");
        }
        if (this.status != ResourceStatus.REJECTED) {
            throw new InvalidResourceStateException("Only REJECTED resources can be resubmitted.");
        }
        if (newTitle != null && !newTitle.isBlank()) {
            this.title = newTitle.trim();
        }
        if (newDesc != null) {
            this.description = newDesc.trim();
        }
        if (newContent != null) {
            this.contentBody = newContent;
            this.sizeBytes = Math.max(1, newSize);
        }
        this.status = ResourceStatus.PENDING;
        this.rejectionReason = "";
        this.reviewedById = null;
        this.reviewedAt = null;
        return this;
    }

    public Resource archive(User admin) throws UnauthorizedAccessException, InvalidResourceStateException {
        if (admin == null || !admin.can(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Only active Admins can archive resources.");
        }
        if (this.status != ResourceStatus.APPROVED) {
            throw new InvalidResourceStateException("Only APPROVED resources can be archived.");
        }
        this.status = ResourceStatus.ARCHIVED;
        return this;
    }

    public Resource restore(User admin) throws UnauthorizedAccessException, InvalidResourceStateException {
        if (admin == null || !admin.can(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Only active Admins can restore resources.");
        }
        if (this.status != ResourceStatus.ARCHIVED) {
            throw new InvalidResourceStateException("Only ARCHIVED resources can be restored.");
        }
        this.status = ResourceStatus.PENDING;
        return this;
    }

    public boolean isVisibleTo(User user) {
        if (user == null || user.isSuspended()) {
            return false;
        }
        if (user.getRole() == UserRole.ADMIN) {
            return true;
        }
        if (this.status == ResourceStatus.APPROVED) {
            return true;
        }
        return this.uploaderId.equals(user.getId());
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public ResourceCategory getCategory() { return category; }
    public RenderMode getLanguage() { return language; }
    public void setLanguage(RenderMode language) { this.language = language; }
    public String getSubjectId() { return subjectId; }
    public String getCloId() { return cloId; }
    public String getUploaderId() { return uploaderId; }
    public String getOriginalName() { return originalName; }
    public String getContentBody() { return contentBody; }
    public long getSizeBytes() { return sizeBytes; }
    public ResourceStatus getStatus() { return status; }
    public boolean isRecommended() { return recommended; }
    public void setRecommended(boolean recommended) { this.recommended = recommended; }
    public String getRejectionReason() { return rejectionReason; }
    public String getReviewedById() { return reviewedById; }
    public String getReviewedAt() { return reviewedAt; }
    public String getCreatedAt() { return createdAt; }
}