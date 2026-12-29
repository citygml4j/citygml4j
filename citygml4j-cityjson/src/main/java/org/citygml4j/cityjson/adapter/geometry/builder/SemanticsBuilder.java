/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.geometry.builder;

import org.citygml4j.cityjson.adapter.Fields;
import org.citygml4j.cityjson.adapter.generics.GenericThematicSurfaceAdapter;
import org.citygml4j.cityjson.reader.CityJSONBuilderHelper;
import org.citygml4j.cityjson.util.BoundaryFilter;
import org.citygml4j.cityjson.util.CityJSONConstants;
import org.citygml4j.core.model.CityGMLVersion;
import org.citygml4j.core.model.construction.*;
import org.citygml4j.core.model.core.AbstractGenericAttributeProperty;
import org.citygml4j.core.model.core.AbstractSpace;
import org.citygml4j.core.model.core.AbstractThematicSurface;
import org.citygml4j.core.model.generics.GenericThematicSurface;
import org.citygml4j.core.model.generics.StringAttribute;
import org.citygml4j.core.model.transportation.HoleSurface;
import org.citygml4j.core.model.transportation.Marking;
import org.xmlobjects.copy.Copier;
import org.xmlobjects.copy.CopierBuilder;
import org.xmlobjects.gml.model.geometry.aggregates.MultiSurface;
import org.xmlobjects.gml.model.geometry.aggregates.MultiSurfaceProperty;
import org.xmlobjects.gml.model.geometry.primitives.SurfaceProperty;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SemanticsBuilder {
    private final CityJSONBuilderHelper helper;
    private final Copier copier = CopierBuilder.newCopier();

    SemanticsBuilder(CityJSONBuilderHelper helper) {
        this.helper = helper;
    }

    void build(AbstractSpace object, JsonNode geometry, BoundaryFilter filter, List<SurfaceProperty> geometries, int lod, GeometryObject geometryObject) {
        JsonNode node = geometry.path(Fields.SEMANTICS);
        JsonNode values = node.path(Fields.VALUES);
        JsonNode surfaces = node.path(Fields.SURFACES);
        if (!values.isArray() || !surfaces.isArray()) {
            return;
        }

        if (filter == null) {
            filter = object::isValidBoundary;
        }

        Map<Integer, AbstractThematicSurface> boundaries = new HashMap<>();

        createBoundaries((ArrayNode) surfaces, boundaries, filter);
        Map<Integer, AbstractThematicSurface> topLevel = new HashMap<>(boundaries);
        rebuildHierarchies((ArrayNode) surfaces, topLevel, filter);
        cleanupBoundaries((ArrayNode) surfaces, filter, topLevel, boundaries);
        assignGeometries(boundaries, SurfaceValues.of(values, geometry, geometries.size()), geometries, lod);
        topLevel.values().removeIf(boundary -> isEmpty(boundary, lod));

        if (!topLevel.isEmpty()) {
            geometryObject.setBoundaries(new ArrayList<>(topLevel.values()));
        }
    }

    private boolean isEmpty(AbstractThematicSurface boundary, int lod) {
        if (boundary instanceof AbstractConstructionSurface constructionSurface
                && constructionSurface.isSetFillingSurfaces()) {
            constructionSurface.getFillingSurfaces().removeIf(property -> isEmpty(property.getObject(), lod));
            if (constructionSurface.isSetFillingSurfaces()) {
                return false;
            }
        }

        return boundary.getMultiSurface(lod) == null;
    }

    private void createBoundaries(ArrayNode surfaces, Map<Integer, AbstractThematicSurface> boundaries, BoundaryFilter filter) {
        for (int i = 0; i < surfaces.size(); i++) {
            try {
                JsonNode surface = surfaces.get(i).deepCopy();
                String type = surface.path(Fields.TYPE).asString();

                AbstractThematicSurface boundary = helper.getObject(type, surface, AbstractThematicSurface.class);
                if (boundary == null
                        && helper.isMapUnsupportedTypesToGenerics()
                        && filter.isValidBoundary(GenericThematicSurface.class)) {
                    boundary = helper.getObjectUsingBuilder(surface, GenericThematicSurfaceAdapter.class);
                    addGenericTypeAttribute(type, boundary);
                }

                if (boundary != null) {
                    boundaries.put(i, boundary);
                }
            } catch (Exception e) {
                //
            }
        }
    }

    private void rebuildHierarchies(ArrayNode surfaces, Map<Integer, AbstractThematicSurface> boundaries, BoundaryFilter filter) {
        for (int i = 0; i < surfaces.size(); i++) {
            JsonNode surface = surfaces.get(i);
            AbstractThematicSurface boundary = boundaries.get(i);

            if (boundary instanceof AbstractConstructionSurface constructionSurface && filter.isValidBoundary(boundary)) {
                for (JsonNode element : surface.path(Fields.CHILDREN)) {
                    int index = element.asInt(-1);
                    AbstractThematicSurface child = boundaries.get(index);
                    if (child instanceof AbstractFillingSurface fillingSurface) {
                        constructionSurface
                                .getFillingSurfaces()
                                .add(new AbstractFillingSurfaceProperty(fillingSurface));
                        boundaries.remove(index);
                    }
                }
            } else if (boundary instanceof AbstractFillingSurface fillingSurface) {
                AbstractThematicSurface parent = boundaries.get(surface.path(Fields.PARENT).asInt(-1));
                if (parent instanceof AbstractConstructionSurface constructionSurface && filter.isValidBoundary(parent)) {
                    constructionSurface
                            .getFillingSurfaces()
                            .add(new AbstractFillingSurfaceProperty(fillingSurface));
                    boundaries.remove(i);
                }
            }
        }
    }

    private void cleanupBoundaries(ArrayNode surfaces, BoundaryFilter filter, Map<Integer, AbstractThematicSurface> topLevel, Map<Integer, AbstractThematicSurface> boundaries) {
        List<Map.Entry<Integer, AbstractThematicSurface>> entries = topLevel.entrySet().stream()
                .filter(e -> !filter.isValidBoundary(e.getValue()))
                .toList();

        if (!entries.isEmpty()) {
            if (helper.isMapUnsupportedTypesToGenerics()
                    && filter.isValidBoundary(GenericThematicSurface.class)) {
                for (Map.Entry<Integer, AbstractThematicSurface> entry : entries) {
                    GenericThematicSurface boundary = new GenericThematicSurface();
                    copier.shallowCopy(entry.getValue(), boundary, AbstractThematicSurface.class);

                    JsonNode surface = surfaces.get(entry.getKey());
                    addGenericTypeAttribute(surface.path(Fields.TYPE).asString(), boundary);
                    topLevel.put(entry.getKey(), boundary);
                    boundaries.put(entry.getKey(), boundary);
                }
            } else {
                for (Integer index : entries.stream().map(Map.Entry::getKey).toList()) {
                    topLevel.remove(index);
                    boundaries.remove(index);
                }
            }
        }
    }

    private void assignGeometries(Map<Integer, AbstractThematicSurface> boundaries, List<JsonNode> values, List<SurfaceProperty> geometries, int lod) {
        for (int index = 0; index < values.size() && index < geometries.size(); index++) {
            int value = values.get(index).asInt(-1);

            AbstractThematicSurface boundary = boundaries.get(value);
            if (boundary != null && isAvailableForLod(boundary, lod)) {
                MultiSurface multiSurface = getOrCreateMultiSurface(boundary, lod);
                if (multiSurface != null) {
                    SurfaceProperty property = geometries.get(index);
                    multiSurface.getSurfaceMember().add(new SurfaceProperty(property.getObject()));
                    property.setHref("#" + helper.getOrCreateId(property.getObject()));
                    property.setInlineObject(null);
                }
            }
        }
    }

    private MultiSurface getOrCreateMultiSurface(AbstractThematicSurface boundary, int lod) {
        MultiSurfaceProperty property = boundary.getMultiSurface(lod);
        if (property == null) {
            property = new MultiSurfaceProperty(new MultiSurface());
            if (!boundary.setMultiSurface(lod, property)) {
                return null;
            }
        }

        return property.getObject();
    }

    private boolean isAvailableForLod(AbstractThematicSurface boundary, int lod) {
        if (helper.getTargetCityGMLVersion() == CityGMLVersion.v3_0) {
            return lod >= 0 && lod < 4;
        } else {
            if (boundary instanceof DoorSurface
                    || boundary instanceof WindowSurface
                    || boundary instanceof InteriorWallSurface
                    || boundary instanceof CeilingSurface
                    || boundary instanceof FloorSurface) {
                return lod == 3;
            } else if (boundary instanceof Marking
                    || boundary instanceof HoleSurface
                    || boundary instanceof GenericThematicSurface) {
                return false;
            }

            return lod >= 2 && lod < 4;
        }
    }

    private void addGenericTypeAttribute(String type, AbstractThematicSurface boundary) {
        if (type.startsWith("+")) {
            type = type.substring(1);
        }

        StringAttribute stringAttribute = new StringAttribute(CityJSONConstants.GENERIC_TYPE_ATTRIBUTE, type);
        boundary.getGenericAttributes().add(new AbstractGenericAttributeProperty(stringAttribute));
    }
}
