package com.examprep.patterns;

import com.examprep.controller.AccountController;
import com.examprep.controller.AdminController;
import com.examprep.controller.AuthController;
import com.examprep.controller.InteractionController;
import com.examprep.controller.NotificationController;
import com.examprep.controller.ResourceController;
import com.examprep.controller.ReviewController;
import com.examprep.repository.JsonDataStore;

/**
 * Structural Facade unifying access to all ExamPrep controllers and persistence services.
 */
public class ExamPrepFacade {
    private final JsonDataStore store;
    private final AuthController authController;
    private final ResourceController resourceController;
    private final ReviewController reviewController;
    private final InteractionController interactionController;
    private final AccountController accountController;
    private final AdminController adminController;
    private final NotificationController notificationController;

    public ExamPrepFacade(JsonDataStore store) {
        this.store = store;
        this.authController = new AuthController(store);
        this.resourceController = new ResourceController(store);
        this.reviewController = new ReviewController(store);
        this.interactionController = new InteractionController(store);
        this.accountController = new AccountController(store);
        this.adminController = new AdminController(store);
        this.notificationController = new NotificationController(store);
    }

    public JsonDataStore getStore() { return store; }
    public AuthController auth() { return authController; }
    public ResourceController resources() { return resourceController; }
    public ReviewController reviews() { return reviewController; }
    public InteractionController interactions() { return interactionController; }
    public AccountController accounts() { return accountController; }
    public AdminController admin() { return adminController; }
    public NotificationController notifications() { return notificationController; }
}