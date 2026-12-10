package com.examprep.patterns;

import com.examprep.model.Enums.RenderMode;
import com.examprep.model.Resource;

/**
 * Behavioral Strategy pattern for rendering technical study content across formats.
 */
public final class ContentRenderer {

    @FunctionalInterface
    public interface RenderStrategy {
        String render(String rawContent);
    }

    private ContentRenderer() {
    }

    public static RenderStrategy forMode(RenderMode mode) {
        if (mode == null) {
            return raw -> raw;
        }
        return switch (mode) {
            case CPP -> raw -> "[C++ Syntax View]\n" + addLineNumbers(raw);
            case PYTHON -> raw -> "[Python Syntax View]\n" + addLineNumbers(raw);
            case LATEX -> raw -> "[LaTeX Formula Preview]\n" + formatLatex(raw);
            case PLAIN -> raw -> raw;
        };
    }

    public static String renderResource(Resource resource) {
        if (resource == null) {
            return "";
        }
        return forMode(resource.getLanguage()).render(resource.getContentBody());
    }

    private static String addLineNumbers(String raw) {
        String[] lines = raw.split("\\R");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            sb.append(String.format("%3d | %s%n", i + 1, lines[i]));
        }
        return sb.toString();
    }

    private static String formatLatex(String raw) {
        return raw.replace("\\alpha", "α")
                  .replace("\\beta", "β")
                  .replace("\\sum", "∑")
                  .replace("\\int", "∫")
                  .replace("\\leq", "≤")
                  .replace("\\geq", "≥");
    }
}