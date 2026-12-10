package com.examprep.patterns;

/**
 * Behavioral Observer interface so Swing views automatically refresh on model updates.
 */
public interface DataChangeObserver {
    void onDataChanged();
}