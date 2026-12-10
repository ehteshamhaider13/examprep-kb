package com.examprep.model;

/**
 * Domain enumerations defined in the ExamPrep UML class model.
 */
public final class Enums {

    private Enums() {
    }

    public enum UserRole {
        VIEWER, CONTRIBUTOR, ADMIN
    }

    public enum ResourceStatus {
        PENDING, APPROVED, REJECTED, ARCHIVED
    }

    public enum ResourceCategory {
        NOTES, PAST_PAPER, CODE, DIAGRAM, OTHER
    }

    public enum RenderMode {
        PLAIN, CPP, PYTHON, LATEX
    }

    public enum FeedbackKind {
        HELPFUL, INACCURATE, OUTDATED
    }
}