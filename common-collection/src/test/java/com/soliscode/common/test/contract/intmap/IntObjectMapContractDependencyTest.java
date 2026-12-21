/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.test.contract.intmap;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/// Checks that the contract package uses only what it may, so that it can move unchanged into a library of its own
/// (int-object-map.md section 5): the JDK, JUnit, AssertJ, JSpecify, soliscode-test, its own classes, and the public
/// types of `common-collection`'s main code in its exported packages. Each import (a static import cut to its class)
/// and each qualified name in the code, comments and literals stripped, must be one of those. The check is
/// `SeriesContractDependencyTest`'s, for this package.
@DisplayName("The IntObjectMap contracts depend only on what they may")
public class IntObjectMapContractDependencyTest {

    private static final String PACKAGE = IntObjectMapContract.class.getPackageName();
    private static final List<String> ALLOWED = List.of("java.", "org.junit.", "org.assertj.", "org.jspecify.",
            "com.soliscode.test.");
    private static final String LIBRARY = "com.soliscode.common.collection.";
    private static final Pattern IMPORT = Pattern.compile("^\\s*import\\s+(static\\s+)?([\\w.]+?)(\\.\\*)?\\s*;",
            Pattern.MULTILINE);
    /// Lowercase package segments, then a segment that begins in upper case, and any segments after it.
    private static final Pattern QUALIFIED = Pattern.compile(
            "(?<![\\w.])((?:[a-z]\\w*\\.)+[A-Z]\\w*(?:\\.\\w+)*)");

    /// Makes the test.
    public IntObjectMapContractDependencyTest() {
        super();
    }

    /// Returns the source with its comments, string and character literals and text blocks replaced by spaces.
    ///
    /// @param source the source
    /// @return the code alone
    static String code(final String source) {
        final StringBuilder out = new StringBuilder(source.length());
        int i = 0;
        while (i < source.length()) {
            final char c = source.charAt(i);
            final int end;
            if (source.startsWith("//", i)) {
                end = indexOrEnd(source, "\n", i);
            } else if (source.startsWith("/*", i)) {
                end = indexOrEnd(source, "*/", i + 2) + 2;
            } else if (source.startsWith("\"\"\"", i)) {
                int j = i + 3;
                while (j < source.length() && !source.startsWith("\"\"\"", j)) {
                    j += source.charAt(j) == '\\' ? 2 : 1;
                }
                end = j + 3;
            } else if (c == '"' || c == '\'') {
                int j = i + 1;
                while (j < source.length() && source.charAt(j) != c) {
                    j += source.charAt(j) == '\\' ? 2 : 1;
                }
                end = j + 1;
            } else {
                out.append(c);
                i++;
                continue;
            }
            final int stop = Math.min(end, source.length());
            out.append(source.substring(i, stop).replaceAll("[^\\n]", " "));
            i = stop;
        }
        return out.toString();
    }

    private static int indexOrEnd(final String s, final String what, final int from) {
        final int k = s.indexOf(what, from);
        return k < 0 ? s.length() : k;
    }

    /// Returns the names a source uses that the contract package may not: each with why.
    ///
    /// @param source the source of a file
    /// @return the names refused, empty if there are none
    static List<String> refused(final String source) {
        final String code = code(source);
        final List<String> names = new ArrayList<>();
        final List<String> packages = new ArrayList<>();
        final Matcher imports = IMPORT.matcher(code);
        while (imports.find()) {
            final String name = imports.group(2);
            if (imports.group(3) != null) {
                // A star import: of a package, or of a class's members if static.
                (imports.group(1) != null ? names : packages).add(name);
            } else {
                names.add(imports.group(1) != null ? name.substring(0, name.lastIndexOf('.')) : name);
            }
        }
        final Matcher qualified = QUALIFIED.matcher(IMPORT.matcher(code).replaceAll(""));
        while (qualified.find()) {
            names.add(qualified.group(1));
        }
        final List<String> refused = new ArrayList<>();
        for (final String name : packages) {
            // A library package is refused too: its test classes would then be usable by simple name.
            if (ALLOWED.stream().noneMatch((name + ".")::startsWith) && !name.equals(PACKAGE)) {
                refused.add(name + ".*: not an allowed package");
            }
        }
        for (final String name : names) {
            final String why = whyRefused(name);
            if (why != null) {
                refused.add(name + ": " + why);
            }
        }
        return refused;
    }

    /// Why a name may not be used, or `null` if it may.
    private static String whyRefused(final String name) {
        if (ALLOWED.stream().anyMatch(name::startsWith) || name.startsWith(PACKAGE + ".")) {
            return null;
        }
        if (!name.startsWith(LIBRARY)) {
            return "not in an allowed package";
        }
        final Class<?> type;
        try {
            type = namedClass(name);
        } catch (final ClassNotFoundException e) {
            return "does not load";
        }
        if (type == null) {
            return "names no class";
        }
        return whyUnreachable(type);
    }

    /// Why a class of `common-collection` may not be used, or `null` if it may: it must be public, in an exported
    /// package, and in the main code.
    private static String whyUnreachable(final Class<?> type) {
        if (!Modifier.isPublic(type.getModifiers())) {
            return "not public";
        }
        // Since #62: a public class of a package the module does not export is not reachable from the test library
        // the contracts are written to move to. The tests run in the module, so its exports are read here.
        if (!type.getModule().isExported(type.getPackageName())) {
            return "not in an exported package";
        }
        final var source = type.getProtectionDomain().getCodeSource();
        if (source == null || source.getLocation()
                .equals(IntObjectMapContract.class.getProtectionDomain().getCodeSource().getLocation())) {
            return "not in common-collection's main code";
        }
        return null;
    }

    /// The class a qualified name names, a nested class's segments included, or `null` if it names none: its
    /// first segment that starts with an upper-case letter is the top-level class.
    private static Class<?> namedClass(final String name) throws ClassNotFoundException {
        final String[] segments = name.split("\\.");
        int u = 0;
        while (u < segments.length && !Character.isUpperCase(segments[u].charAt(0))) {
            u++;
        }
        if (u == segments.length) {
            return null;
        }
        Class<?> type = Class.forName(String.join(".", List.of(segments).subList(0, u + 1)));
        for (int k = u + 1; k < segments.length && Character.isUpperCase(segments[k].charAt(0)); k++) {
            type = Class.forName(type.getName() + "$" + segments[k]);
        }
        return type;
    }

    /// The directory of the contract package's sources, found from where [IntObjectMapContract] was compiled to.
    private static Path sourceDirectory() throws URISyntaxException {
        final Path classes = Path.of(IntObjectMapContract.class.getProtectionDomain().getCodeSource().getLocation()
                .toURI());
        return classes.getParent().getParent().resolve("src/test/java").resolve(PACKAGE.replace('.', '/'));
    }

    /// Tests that no source of the contract package uses a name it may not, and that the sources were read.
    @Test
    @DisplayName("The contract package uses only the JDK, JUnit, AssertJ, JSpecify, soliscode-test and the library")
    void contractsUseOnlyAllowedNames() throws IOException, URISyntaxException {
        final List<String> read = new ArrayList<>();
        final List<String> refused = new ArrayList<>();
        try (Stream<Path> files = Files.list(sourceDirectory())) {
            for (final Path file : files.filter(f -> f.toString().endsWith(".java")).sorted().toList()) {
                read.add(file.getFileName().toString());
                for (final String r : refused(Files.readString(file, StandardCharsets.UTF_8))) {
                    refused.add(file.getFileName() + ": " + r);
                }
            }
        }
        assertThat(read).as("the sources read").contains("IntObjectMapContract.java",
                "ConcurrentIntObjectMapContract.java");
        assertThat(refused).as("the names refused").isEmpty();
    }

    /// Tests that the check refuses what it should: a test class of this module, by import, static import or a
    /// qualified name in code; `common-core`; a package outside the allowed ones; and a public main class of a package
    /// the module does not export (#62).
    @Test
    @DisplayName("The check refuses test classes, common-core and other packages")
    void checkRefusesForbiddenNames() {
        final String testClass = "com.soliscode.common.collection.map.IntObjectMapContractTest";
        assertThat(refused("import " + testClass + ";")).hasSize(1);
        assertThat(refused("import static " + testClass + ".helper;")).hasSize(1);
        assertThat(refused("class A { Object o = new " + testClass + "(); }")).hasSize(1);
        assertThat(refused("import com.soliscode.common.core.util.Preconditions;")).hasSize(1);
        assertThat(refused("import com.google.common.collect.ImmutableList;")).hasSize(1);
        assertThat(refused("import com.soliscode.common.collection.map.NoSuchClass;")).hasSize(1);
        assertThat(refused("import com.soliscode.common.core.util.*;")).hasSize(1);
        assertThat(refused("import com.soliscode.common.collection.map.*;")).hasSize(1);
        assertThat(refused("import static " + testClass + ".*;")).hasSize(1);
        assertThat(refused("class A { Object o = com.acme.myPkg.Foo.BAR; }")).hasSize(1);
        final String hidden = "com.soliscode.common.collection.view.unmodifiable.UnmodifiableSortedListView";
        assertThat(refused("import " + hidden + ";")).as("a public main class of an unexported package (#62)")
                .containsExactly(hidden + ": not in an exported package");
    }

    /// Tests that the check accepts what it should: the allowed packages, the library's public main classes, nested
    /// ones included, and a forbidden name inside a comment, a string, a character literal and a text block.
    @Test
    @DisplayName("The check accepts allowed names, and forbidden ones in comments and literals")
    void checkAcceptsAllowedNames() {
        assertThat(refused("""
                import java.util.Map;
                import static org.assertj.core.api.Assertions.assertThat;
                import com.soliscode.common.collection.map.IntObjectMap;
                import com.soliscode.test.AbstractTest;
                import java.util.concurrent.*;
                class A {
                    Map.Entry<String, String> e = null;
                    java.util.List<String> l = com.soliscode.common.collection.map.ConcurrentIntObjectArrayMap.class
                            .getName().lines().toList();
                    // com.google.Bad
                    /* com.soliscode.common.collection.map.IntObjectMapContractTest */
                    String s = "com.google.Bad";
                    char c = '"';
                    String t = \"""
                            com.google.Bad
                            \""";
                }
                """)).isEmpty();
    }
}
