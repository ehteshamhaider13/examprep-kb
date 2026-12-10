package com.examprep.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Academic course subject containing composed CLO entities.
 */
public final class Subject {
    private final String id;
    private final String code;
    private String name;
    private final List<CLO> clos;

    public Subject(String code, String name) {
        if (code == null || code.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Subject code and name are required.");
        }
        this.id = UUID.randomUUID().toString();
        this.code = code.trim().toUpperCase();
        this.name = name.trim();
        this.clos = new ArrayList<>();
    }

    public Subject addCLO(CLO clo) {
        if (clo != null && !containsCLO(clo.getId())) {
            clos.add(clo);
        }
        return this;
    }

    public Subject updateCLO(CLO updated) {
        for (CLO existing : clos) {
            if (existing.getId().equals(updated.getId())) {
                existing.update(updated.getCode(), updated.getDescription());
                break;
            }
        }
        return this;
    }

    public boolean containsCLO(String cloId) {
        return clos.stream().anyMatch(c -> c.getId().equals(cloId));
    }

    public String getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public List<CLO> getClos() { return Collections.unmodifiableList(clos); }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}