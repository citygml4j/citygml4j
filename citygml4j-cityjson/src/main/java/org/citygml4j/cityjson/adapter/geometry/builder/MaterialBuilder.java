/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.geometry.builder;

import org.citygml4j.cityjson.adapter.Fields;
import org.citygml4j.cityjson.adapter.appearance.builder.AppearanceBuilder;
import org.citygml4j.cityjson.reader.CityJSONBuilderHelper;
import org.citygml4j.core.model.appearance.AbstractSurfaceDataProperty;
import org.citygml4j.core.model.appearance.Appearance;
import org.citygml4j.core.model.appearance.GeometryReference;
import org.citygml4j.core.model.appearance.X3DMaterial;
import org.xmlobjects.gml.model.geometry.AbstractGeometry;
import org.xmlobjects.gml.model.geometry.aggregates.MultiSurface;
import org.xmlobjects.gml.model.geometry.complexes.CompositeSurface;
import org.xmlobjects.gml.model.geometry.primitives.AbstractSurface;
import org.xmlobjects.gml.model.geometry.primitives.Shell;
import org.xmlobjects.gml.model.geometry.primitives.SurfaceProperty;
import org.xmlobjects.gml.visitor.GeometryWalker;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

public class MaterialBuilder {
    private final CityJSONBuilderHelper helper;

    MaterialBuilder(CityJSONBuilderHelper helper) {
        this.helper = helper;
    }

    void build(JsonNode geometry, List<SurfaceProperty> geometries, AppearanceBuilder appearanceBuilder, GeometryObject geometryObject) {
        for (Map.Entry<String, JsonNode> entry : geometry.path(Fields.MATERIAL).properties()) {
            int value = entry.getValue().path(Fields.VALUE).asInt(-1);
            if (value == -1) {
                List<JsonNode> values = SurfaceValues.of(entry.getValue().path(Fields.VALUES), geometry, geometries.size());
                for (int index = 0; index < values.size() && index < geometries.size(); index++) {
                    int materialIndex = values.get(index).asInt(-1);
                    if (materialIndex != -1) {
                        AbstractSurface surface = geometries.get(index).getObject();
                        addMaterial(materialIndex, entry.getKey(), helper.getOrCreateId(surface),
                                appearanceBuilder, geometryObject);
                    }
                }
            } else {
                geometryObject.getGeometry().accept(new GeometryWalker() {
                    @Override
                    public void visit(MultiSurface multiSurface) {
                        addMaterial(value, entry.getKey(), helper.getOrCreateId(multiSurface),
                                appearanceBuilder, geometryObject);
                    }

                    @Override
                    public void visit(CompositeSurface compositeSurface) {
                        addMaterial(value, entry.getKey(), helper.getOrCreateId(compositeSurface),
                                appearanceBuilder, geometryObject);
                    }

                    @Override
                    public void visit(Shell shell) {
                        addMaterial(value, entry.getKey(), helper.getOrCreateId(shell),
                                appearanceBuilder, geometryObject);
                    }
                });
            }
        }
    }

    void replaceTargets(AbstractGeometry geometry, List<SurfaceProperty> surfaces, GeometryObject geometryObject) {
        if (geometry.getId() == null) {
            return;
        }

        String target = "#" + geometry.getId();
        for (Appearance appearance : geometryObject.getAppearances()) {
            for (AbstractSurfaceDataProperty property : appearance.getSurfaceData()) {
                if (property.getObject() instanceof X3DMaterial material
                        && material.getTargets().removeIf(reference -> target.equals(reference.getHref()))) {
                    for (SurfaceProperty surface : surfaces) {
                        material.getTargets().add(new GeometryReference(surface.isSetInlineObject() ?
                                "#" + helper.getOrCreateId(surface.getObject()) :
                                surface.getHref()));
                    }
                }
            }
        }
    }

    private void addMaterial(int index, String theme, String target, AppearanceBuilder appearanceBuilder, GeometryObject geometryObject) {
        X3DMaterial material = appearanceBuilder.getOrCreateMaterial(index, theme, geometryObject.getAppearanceInfo());
        if (material != null) {
            material.getTargets().add(new GeometryReference("#" + target));
        }
    }
}
