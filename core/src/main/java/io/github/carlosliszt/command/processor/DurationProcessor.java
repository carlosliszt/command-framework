/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.processor;

import io.github.carlosliszt.command.message.Message;
import io.github.carlosliszt.command.processor.Processor;

import io.github.carlosliszt.command.Sender;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Durations such as {@code 30m}, {@code 7d} or {@code 1d12h}, and {@code perm} for {@link #FOREVER}.
 *
 * @author Carlos Miguel
 * @since 1.0.0
 */
public final class DurationProcessor implements Processor<Duration> {

    public static final Duration FOREVER = ChronoUnit.FOREVER.getDuration();

    private static final Pattern FORMAT = Pattern.compile("(?:(\\d{1,9})w)?(?:(\\d{1,9})d)?(?:(\\d{1,9})h)?(?:(\\d{1,9})m)?(?:(\\d{1,9})s)?");
    private static final long[] SECONDS = {604800, 86400, 3600, 60, 1};

    @Override
    public Duration process(Sender sender, String supplied) {
        String text = supplied.toLowerCase(Locale.ROOT);
        if (text.equals("perm") || text.equals("permanent") || text.equals("forever")) return FOREVER;

        Matcher matcher = FORMAT.matcher(text);
        if (text.isEmpty() || !matcher.matches()) return null;

        long total = 0;
        for (int i = 0; i < SECONDS.length; i++) {
            if (matcher.group(i + 1) != null) total += Long.parseLong(matcher.group(i + 1)) * SECONDS[i];
        }
        return total == 0 ? null : Duration.ofSeconds(total);
    }

    @Override
    public Iterable<String> suggest(Sender sender) {
        return Arrays.asList("30m", "1h", "12h", "1d", "7d", "30d", "perm");
    }

    @Override
    public Message error() {
        return Message.INVALID_DURATION;
    }
}
