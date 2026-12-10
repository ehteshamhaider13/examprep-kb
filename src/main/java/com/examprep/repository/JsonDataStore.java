package com.examprep.repository;

import com.examprep.model.CLO;
import com.examprep.model.Enums.RenderMode;
import com.examprep.model.Enums.ResourceCategory;
import com.examprep.model.Enums.UserRole;
import com.examprep.model.Feedback;
import com.examprep.model.Notification;
import com.examprep.model.Rating;
import com.examprep.model.Resource;
import com.examprep.model.Subject;
import com.examprep.model.User;
import com.examprep.patterns.DataChangeObserver;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Thread-safe JSON repository with background auto-save and Observer notifications.
 * Race conditions between UI threads and the background saver are prevented via ReentrantReadWriteLock.
 */
public final class JsonDataStore {
    private static final Logger LOGGER = Logger.getLogger(JsonDataStore.class.getName());

    private final Path storagePath;
    private final Gson gson;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final List<DataChangeObserver> observers = new CopyOnWriteArrayList<>();
    private ScheduledExecutorService autoSaveExecutor;
    private volatile boolean dirty = false;

    private DatabaseSnapshot data;

    private static class DatabaseSnapshot {
        List<User> users = new ArrayList<>();
        List<Subject> subjects = new ArrayList<>();
        List<Resource> resources = new ArrayList<>();
        List<Rating> ratings = new ArrayList<>();
        List<Feedback> feedbacks = new ArrayList<>();
        List<Notification> notifications = new ArrayList<>();
    }

    public JsonDataStore(Path storagePath) {
        this.storagePath = storagePath;
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        loadOrSeed();
    }

    public void addObserver(DataChangeObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    public void notifyObservers() {
        this.dirty = true;
        for (DataChangeObserver observer : observers) {
            observer.onDataChanged();
        }
    }

    /**
     * Starts a daemon background thread that persists modified state every 15 seconds.
     */
    public void startAutoSaveWorker() {
        if (autoSaveExecutor != null && !autoSaveExecutor.isShutdown()) {
            return;
        }
        autoSaveExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ExamPrep-AutoSave-Worker");
            t.setDaemon(true);
            return t;
        });
        autoSaveExecutor.scheduleAtFixedRate(() -> {
            if (dirty) {
                saveNow();
            }
        }, 15, 15, TimeUnit.SECONDS);
        LOGGER.info("Background auto-save worker started.");
    }

    public void stopAutoSaveWorker() {
        if (autoSaveExecutor != null) {
            saveNow();
            autoSaveExecutor.shutdownNow();
            LOGGER.info("Background auto-save worker stopped.");
        }
    }

    public void saveNow() {
        lock.readLock().lock();
        try {
            if (storagePath.getParent() != null) {
                java.nio.file.Path parent = storagePath.getParent();
if (parent != null) {
    Files.createDirectories(parent);
}
            }
            String json = gson.toJson(data);
            Files.writeString(storagePath, json, StandardCharsets.UTF_8);
            dirty = false;
            LOGGER.fine("Database snapshot saved to " + storagePath);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to save JSON database snapshot", e);
        } finally {
            lock.readLock().unlock();
        }
    }

    private void loadOrSeed() {
        lock.writeLock().lock();
        try {
            if (Files.exists(storagePath)) {
                String json = Files.readString(storagePath, StandardCharsets.UTF_8);
                DatabaseSnapshot loaded = gson.fromJson(json, DatabaseSnapshot.class);
                if (loaded != null && loaded.users != null && !loaded.users.isEmpty()) {
                    this.data = loaded;
                    LOGGER.info("Loaded existing ExamPrep data from " + storagePath);
                    return;
                }
            }
            this.data = new DatabaseSnapshot();
            seedDefaultData();
            saveNow();
            LOGGER.info("Initialized fresh ExamPrep database with default Air University catalog.");
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Could not read existing storage; seeding fresh database.", e);
            this.data = new DatabaseSnapshot();
            seedDefaultData();
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void seedDefaultData() {
        User admin = new User("Dr. Itrat Fatima", "admin@au.edu.pk", hashPassword("Admin@123"), UserRole.ADMIN);
        User contrib = new User("Syed Ehtesham Haider", "242203@students.au.edu.pk",
                hashPassword("Student@123"), UserRole.CONTRIBUTOR);
        User viewer = new User("Shakiba Arshad", "242215@students.au.edu.pk",
                hashPassword("Student@123"), UserRole.VIEWER);
        data.users.add(admin);
        data.users.add(contrib);
        data.users.add(viewer);

        Subject se321 = new Subject("SE-321", "Software Construction & Development");
        CLO clo1 = new CLO("CLO-1", "Apply SOLID principles and GoF design patterns in Java");
        CLO clo2 = new CLO("CLO-2", "Implement unit testing, refactoring, and CI/CD pipelines");
        se321.addCLO(clo1).addCLO(clo2);

        Subject cs214 = new Subject("CS-214", "Data Structures & Algorithms");
        CLO dsClo = new CLO("CLO-1", "Analyze asymptotic complexity and implement trees/graphs");
        cs214.addCLO(dsClo);

        data.subjects.add(se321);
        data.subjects.add(cs214);

        String sampleCode = "public class Singleton {\n    private static volatile Singleton instance;\n"
                + "    private Singleton() {}\n    public static Singleton getInstance() {\n"
                + "        if (instance == null) { instance = new Singleton(); }\n        return instance;\n    }\n}";
        Resource approvedRes = new Resource("GoF Design Patterns Cheat Sheet",
                "Complete summary of Creational, Structural, and Behavioral patterns for SE-321.",
                ResourceCategory.CODE, RenderMode.CPP, se321.getId(), clo1.getId(),
                contrib.getId(), "gof_patterns.java", sampleCode, sampleCode.length());
        try {
            approvedRes.approve(admin);
            approvedRes.setRecommended(true);
        } catch (Exception ignored) {
        }
        data.resources.add(approvedRes);

        String pendingNotes = "Week 8 Lecture Notes: JUnit 4 assertions, boundary value analysis, and JaCoCo.";
        Resource pendingRes = new Resource("Unit Testing & JaCoCo Notes",
                "Prepared notes covering black-box and white-box testing.",
                ResourceCategory.NOTES, RenderMode.PLAIN, se321.getId(), clo2.getId(),
                contrib.getId(), "testing_notes.txt", pendingNotes, pendingNotes.length());
        data.resources.add(pendingRes);

        data.ratings.add(new Rating(approvedRes.getId(), viewer.getId(), 5));
        data.notifications.add(new Notification(contrib.getId(), approvedRes.getId(),
                "Your resource 'GoF Design Patterns Cheat Sheet' was approved!"));
    }

    public static String hashPassword(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(plain.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public ReentrantReadWriteLock getLock() { return lock; }
    public List<User> getUsers() { return data.users; }
    public List<Subject> getSubjects() { return data.subjects; }
    public List<Resource> getResources() { return data.resources; }
    public List<Rating> getRatings() { return data.ratings; }
    public List<Feedback> getFeedbacks() { return data.feedbacks; }
    public List<Notification> getNotifications() { return data.notifications; }
}