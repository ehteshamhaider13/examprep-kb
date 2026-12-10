package com.examprep.patterns;

import com.examprep.exception.ResourceValidationException;
import com.examprep.model.Enums.RenderMode;
import com.examprep.model.Enums.ResourceCategory;
import com.examprep.model.Resource;
import com.examprep.model.Subject;
import com.examprep.model.User;
import java.nio.charset.StandardCharsets;

/**
 * Creational Factory pattern for constructing validated Resource instances.
 */
public final class ResourceFactory {

    private static final long MAX_BYTES = 26_214_400L; // 25 MiB

    private ResourceFactory() {
    }

    /**
     * Validates inputs and constructs a new pending Resource.
     */
    public static Resource createResource(String title, String description, ResourceCategory category,
                                          RenderMode language, Subject subject, String cloId,
                                          User uploader, String originalName, String contentBody)
            throws ResourceValidationException {
        if (uploader == null || uploader.isSuspended()) {
            throw new ResourceValidationException("Active uploader account is required.");
        }
        if (title == null || title.trim().length() < 3) {
            throw new ResourceValidationException("Title must be at least 3 characters long.");
        }
        if (subject == null || cloId == null || !subject.containsCLO(cloId)) {
            throw new ResourceValidationException("Resource must be tagged with a valid Subject and CLO.");
        }
        String safeBody = contentBody != null ? contentBody : "";
        long sizeBytes = safeBody.getBytes(StandardCharsets.UTF_8).length;
        if (sizeBytes == 0 || sizeBytes > MAX_BYTES) {
            throw new ResourceValidationException("Content size must be between 1 byte and 25 MiB.");
        }
        return new Resource(title, description, category, language, subject.getId(),
                cloId, uploader.getId(), originalName, safeBody, sizeBytes);
    }
}