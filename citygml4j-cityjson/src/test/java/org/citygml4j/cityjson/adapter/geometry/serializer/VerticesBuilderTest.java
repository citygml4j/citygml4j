/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.geometry.serializer;

import org.citygml4j.cityjson.model.geometry.Transform;
import org.citygml4j.cityjson.model.geometry.Vertex;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VerticesBuilderTest {

    @Test
    void transformRoundsToNearestInteger() {
        VerticesBuilder builder = new VerticesBuilder(3);
        builder.setTranslation(Vertex.of(0, 0, 0));
        builder.addVertices(List.of(1.005, 2.0, 3.0));

        builder.transform();
        Vertex vertex = builder.build().get(0);

        assertEquals(1005, vertex.getX());
        assertEquals(2000, vertex.getY());
        assertEquals(3000, vertex.getZ());
    }

    @Test
    void heightsHaveTheirOwnPrecision() {
        VerticesBuilder builder = new VerticesBuilder(3);
        builder.setHeightPrecision(2);
        builder.setPrecision(9);
        builder.addVertices(List.of(35.681236123, 139.767125456, 5.128));
        builder.addVertices(List.of(35.681236124, 139.767125456, 7.128));

        Transform transform = builder.transform();
        Vertex second = builder.build().get(1);

        assertEquals(1e-9, transform.getScale().getX());
        assertEquals(1e-9, transform.getScale().getY());
        assertEquals(0.01, transform.getScale().getZ());
        assertEquals(35.681236123, transform.getTranslate().getX());
        assertEquals(5.13, transform.getTranslate().getZ());
        assertEquals(1, second.getX());
        assertEquals(0, second.getY());
        assertEquals(200, second.getZ());
    }

    @Test
    void heightsUseTheVertexPrecisionByDefault() {
        VerticesBuilder builder = new VerticesBuilder(3);
        builder.setPrecision(5);
        assertEquals(5, builder.getHeightPrecision());
        assertEquals(1e-5, builder.getScale().getZ());
    }

    @Test
    void transformRoundsNegativeTranslation() {
        VerticesBuilder builder = new VerticesBuilder(3);
        builder.addVertices(List.of(-1.005, 0.0, 0.0));
        builder.addVertices(List.of(1.0, 1.0, 1.0));

        Transform transform = builder.transform();
        Vertex first = builder.build().get(0);
        Vertex second = builder.build().get(1);

        assertEquals(-1.005, transform.getTranslate().getX());
        assertEquals(0, first.getX());
        assertEquals(2005, second.getX());
        assertEquals(1000, second.getY());
    }
}
