/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.collection;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.soliscode.common.collection.array.ArrayOps;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Test for Arrays")
public class ArraysTest {

    @Test
    void testTriangularArray() {
        String[][] stringArray = ArrayOps.triangularArray(String.class, 4);
        assertEquals(4, stringArray.length);
        for (int i = 0; i < 4; i++) {
            assertEquals(i + 1, stringArray[i].length);
            for (int j = 0; j < stringArray[i].length; j++) {
                stringArray[i][j] = "(" + i + "," + j + ")";
            }
        }
   }

    @Test
    void testTriangularArrayForEmptyArray() {
        Double[][] doubleArray = ArrayOps.triangularArray(Double.class, 0);
        assertEquals(0, doubleArray.length);
    }
}
