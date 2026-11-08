package com.soliscode.common.core.util;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.commons.lang3.concurrent.ConcurrentException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatRuntimeException;

@DisplayName("Tests for Initializer")
public class InitializerTest {

    @Test
    public void testInitializerOnlyCalledOnce() {

        final AtomicInteger initCount = new AtomicInteger(0);

        Initializer<String> initializer = new Initializer<String>(() -> {
            initCount.incrementAndGet();
            return "a string";
        });

        String actual = initializer.get();
        assertThat(actual).isEqualTo("a string");
        assertThat(initCount.get()).isEqualTo(1);

        String actual2 = initializer.get();
        assertThat(actual2).isSameAs(actual);
        assertThat(initCount.get()).isEqualTo(1);
    }

    @Test
    public void testGetOnlyThrowsRuntimeExceptions() {

        Initializer<String> initializer = new Initializer<String>(() -> {
            // This is a bit of hackery to get the supplier to throw a ConcurrentException for test purposes.
            throw (RuntimeException) (Exception) new ConcurrentException(new IOException());
        });

        assertThatRuntimeException().isThrownBy(() -> {
            initializer.get();
        });
    }
}
