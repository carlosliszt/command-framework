/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.annotation;

import io.github.carlosliszt.command.processor.Processor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * An argument. Its type decides how it is read and what is suggested, see {@link Processor}.
 *
 * @author Carlos Miguel
 * @since 1.0.0
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface Param {

    /**
     * Name shown in the usage and in errors.
     */
    String name();

    /**
     * Takes everything that is left as one text. Only for the last argument.
     */
    boolean concated() default false;

    /**
     * A missing optional argument is {@code null}, unless it has a {@link #def()}.
     */
    boolean required() default true;

    /**
     * Value of a missing argument, read like a typed one. Makes the argument optional.
     */
    String def() default "";

    /**
     * The only values accepted, in any case. The command receives them as written here.
     */
    String[] options() default {};

    /**
     * Smallest number accepted.
     */
    double min() default Double.NEGATIVE_INFINITY;

    /**
     * Largest number accepted.
     */
    double max() default Double.POSITIVE_INFINITY;
}
