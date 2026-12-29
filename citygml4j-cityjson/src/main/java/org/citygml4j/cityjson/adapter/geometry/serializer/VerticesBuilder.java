/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.geometry.serializer;

import org.citygml4j.cityjson.model.geometry.Transform;
import org.citygml4j.cityjson.model.geometry.Vertex;
import org.citygml4j.cityjson.util.ArrayBuffer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VerticesBuilder {
    private Map<VertexKey, Integer> indexes = new HashMap<>();
    private ArrayBuffer<Vertex> vertices = new ArrayBuffer<>();
    private int precision;
    private Integer heightPrecision;
    private double scaleFactor;
    private double heightScaleFactor;
    private Vertex translation;

    private record VertexKey(long x, long y, long z) {
    }

    VerticesBuilder(int precision) {
        this.precision = precision;
        updateScaleFactors();
    }

    public int getPrecision() {
        return precision;
    }

    public void setPrecision(int precision) {
        if (precision >= 0) {
            this.precision = precision;
            updateScaleFactors();
        }
    }

    public int getHeightPrecision() {
        return heightPrecision != null ? heightPrecision : precision;
    }

    public void setHeightPrecision(int heightPrecision) {
        if (heightPrecision >= 0) {
            this.heightPrecision = heightPrecision;
            updateScaleFactors();
        }
    }

    private void updateScaleFactors() {
        scaleFactor = Math.pow(10, precision);
        heightScaleFactor = Math.pow(10, getHeightPrecision());
    }

    public Vertex getTranslation() {
        return translation;
    }

    public void setTranslation(Vertex translation) {
        this.translation = translation;
    }

    public List<Integer> addVertices(List<Double> vertices) {
        List<Integer> indexes = new ArrayList<>(vertices.size() / 3);

        int size = vertices.size();
        for (int i = 0; i < size; i += 3) {
            if (i + 3 > size) {
                break;
            }

            long lx = Math.round(vertices.get(i) * scaleFactor);
            long ly = Math.round(vertices.get(i + 1) * scaleFactor);
            long lz = Math.round(vertices.get(i + 2) * heightScaleFactor);
            VertexKey key = new VertexKey(lx, ly, lz);

            Integer index = this.indexes.get(key);
            if (index == null) {
                index = this.vertices.size();
                this.vertices.add(Vertex.of(lx / scaleFactor, ly / scaleFactor, lz / heightScaleFactor));
                this.indexes.put(key, index);
            }

            indexes.add(index);
        }

        return indexes;
    }

    public Transform transform() {
        if (translation == null) {
            translation = Vertex.of(Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE);

            // get translation vector as lower left corner
            for (Vertex vertex : vertices) {
                if (vertex.getX() < translation.getX()) translation.setX(vertex.getX());
                if (vertex.getY() < translation.getY()) translation.setY(vertex.getY());
                if (vertex.getZ() < translation.getZ()) translation.setZ(vertex.getZ());
            }
        }

        // set scale factor and offset
        long offsetX = Math.round(translation.getX() * scaleFactor);
        long offsetY = Math.round(translation.getY() * scaleFactor);
        long offsetZ = Math.round(translation.getZ() * heightScaleFactor);

        // apply transformation
        for (Vertex vertex : vertices) {
            vertex.setX(Math.round(vertex.getX() * scaleFactor) - offsetX);
            vertex.setY(Math.round(vertex.getY() * scaleFactor) - offsetY);
            vertex.setZ(Math.round(vertex.getZ() * heightScaleFactor) - offsetZ);
        }

        Transform transform = new Transform();
        transform.setTranslate(translation);
        transform.setScale(getScale());

        return transform;
    }

    public ArrayBuffer<Vertex> build() {
        indexes.clear();
        return vertices;
    }

    public void reset() {
        indexes = new HashMap<>();
        vertices = new ArrayBuffer<>();
    }

    public Vertex getScale() {
        double scale = 1 / scaleFactor;
        return Vertex.of(scale, scale, 1 / heightScaleFactor);
    }

    public double round(double value) {
        return Math.round(value * scaleFactor) / scaleFactor;
    }

    public double roundHeight(double value) {
        return Math.round(value * heightScaleFactor) / heightScaleFactor;
    }
}
