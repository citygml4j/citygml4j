/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.geometry.builder;

import org.citygml4j.cityjson.adapter.Fields;
import org.citygml4j.cityjson.model.geometry.GeometryType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.MissingNode;

import java.util.ArrayList;
import java.util.List;

class SurfaceValues {
    private final List<JsonNode> values = new ArrayList<>();

    private SurfaceValues() {
    }

    static List<JsonNode> of(JsonNode values, JsonNode geometry, int size) {
        List<JsonNode> flatValues = new ArrayList<>();
        flatten(values, flatValues);
        return flatValues.size() == size ? flatValues : of(values, geometry);
    }

    static List<JsonNode> ofRings(JsonNode values, JsonNode geometry) {
        // the values of a surface are nested in an array per ring
        int depth = getDepth(values) - 2;
        if (depth < 1 || depth == getSurfaceDepth(geometry)) {
            return of(values, geometry);
        }

        SurfaceValues surfaceValues = new SurfaceValues();
        surfaceValues.add(values, MissingNode.getInstance(), depth);
        return surfaceValues.values;
    }

    static List<JsonNode> of(JsonNode values, JsonNode geometry) {
        int depth = getSurfaceDepth(geometry);
        SurfaceValues surfaceValues = new SurfaceValues();
        surfaceValues.add(values, geometry.path(Fields.BOUNDARIES), depth);
        return surfaceValues.values;
    }

    private static int getSurfaceDepth(JsonNode geometry) {
        return switch (GeometryType.fromValue(geometry.path(Fields.TYPE).asString())) {
            case SOLID -> 2;
            case MULTI_SOLID, COMPOSITE_SOLID -> 3;
            default -> 1;
        };
    }

    private static int getDepth(JsonNode values) {
        for (JsonNode value : values) {
            if (value.isNumber()) {
                return 1;
            } else if (value.isArray()) {
                int depth = getDepth(value);
                if (depth > 0) {
                    return depth + 1;
                }
            }
        }

        return 0;
    }

    private static void flatten(JsonNode values, List<JsonNode> flatValues) {
        for (JsonNode value : values) {
            if (value.isArray()) {
                flatten(value, flatValues);
            } else {
                flatValues.add(value);
            }
        }
    }

    private void add(JsonNode values, JsonNode boundaries, int depth) {
        for (int i = 0; i < values.size(); i++) {
            JsonNode value = values.path(i);
            if (depth == 1) {
                this.values.add(value);
            } else if (value.isArray()) {
                add(value, boundaries.path(i), depth - 1);
            } else if (value.isNull()) {
                addMissing(boundaries.path(i), depth - 1);
            } else {
                this.values.add(value);
            }
        }
    }

    private void addMissing(JsonNode boundaries, int depth) {
        for (JsonNode boundary : boundaries) {
            if (depth == 1) {
                values.add(MissingNode.getInstance());
            } else {
                addMissing(boundary, depth - 1);
            }
        }
    }
}
