/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.argument;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits what was typed into arguments.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class Words {

    private Words() {
    }

    /**
     * The words from a position on, without the empty ones left by repeated spaces.
     */
    public static List<String> of(String[] args, int from) {
        List<String> words = new ArrayList<>();
        for (int i = from; i < args.length; i++) {
            if (!args[i].isEmpty()) words.add(args[i]);
        }
        return words;
    }

    /**
     * Removes and returns the next argument. Text between quotes counts as one.
     */
    public static String next(List<String> words) {
        String first = words.remove(0);
        if (!first.startsWith("\"")) return first;
        if (first.length() > 1 && first.endsWith("\"")) return first.substring(1, first.length() - 1);

        for (int end = 0; end < words.size(); end++) {
            if (!words.get(end).endsWith("\"")) continue;

            List<String> inside = words.subList(0, end + 1);
            String text = first + " " + String.join(" ", inside);
            inside.clear();
            return text.substring(1, text.length() - 1);
        }
        return first;
    }
}
