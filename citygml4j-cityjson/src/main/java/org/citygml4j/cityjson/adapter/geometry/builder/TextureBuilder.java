/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.geometry.builder;

import org.citygml4j.cityjson.adapter.Fields;
import org.citygml4j.cityjson.adapter.appearance.builder.AppearanceBuilder;
import org.citygml4j.cityjson.adapter.appearance.builder.TextureVerticesBuilder;
import org.citygml4j.cityjson.reader.CityJSONBuilderHelper;
import org.citygml4j.core.model.appearance.*;
import org.xmlobjects.gml.model.geometry.primitives.LinearRing;
import org.xmlobjects.gml.model.geometry.primitives.Polygon;
import org.xmlobjects.gml.model.geometry.primitives.SurfaceProperty;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;

import java.util.List;
import java.util.Map;

public class TextureBuilder {
    private final CityJSONBuilderHelper helper;

    TextureBuilder(CityJSONBuilderHelper helper) {
        this.helper = helper;
    }

    void build(JsonNode geometry, List<SurfaceProperty> geometries, AppearanceBuilder appearanceBuilder, GeometryObject geometryObject) {
        TextureVerticesBuilder textureVerticesBuilder = appearanceBuilder.getTextureVerticesBuilder();
        for (Map.Entry<String, JsonNode> entry : geometry.path(Fields.TEXTURE).properties()) {
            List<JsonNode> values = SurfaceValues.ofRings(entry.getValue().path(Fields.VALUES), geometry);

            for (int index = 0; index < values.size() && index < geometries.size(); index++) {
                JsonNode surface = values.get(index);
                Polygon polygon = (Polygon) geometries.get(index).getObject();

                ParameterizedTexture texture = null;
                TexCoordList texCoordList = new TexCoordList();

                for (int ringNo = 0; ringNo < surface.size(); ringNo++) {
                    JsonNode ring = surface.get(ringNo);
                    int textureIndex = ring.path(0).asInt(-1);
                    if (textureIndex == -1) {
                        if (ringNo == 0) {
                            break;
                        } else {
                            continue;
                        }
                    }

                    if (texture == null) {
                        texture = appearanceBuilder.getOrCreateTexture(
                                textureIndex, entry.getKey(),
                                geometryObject.getAppearanceInfo());
                        if (texture == null) {
                            break;
                        }
                    }

                    List<Double> textureVertices = textureVerticesBuilder.getTextureVertices((ArrayNode) ring);
                    if (!textureVertices.isEmpty()) {
                        RingReference target = getRingReference(polygon, ringNo);
                        if (target != null) {
                            texCoordList.getTextureCoordinates().add(new TextureCoordinates(textureVertices, target));
                        }
                    }
                }

                if (texture != null && texCoordList.isSetTextureCoordinates()) {
                    TextureAssociation textureAssociation = new TextureAssociation();
                    textureAssociation.setTarget(new GeometryReference("#" + helper.getOrCreateId(polygon)));
                    textureAssociation.setTextureParameterization(new AbstractTextureParameterizationProperty(texCoordList));
                    texture.getTextureParameterizations().add(new TextureAssociationProperty(textureAssociation));
                }
            }
        }
    }

    private RingReference getRingReference(Polygon polygon, int ringNo) {
        LinearRing linearRing = null;
        if (ringNo == 0) {
            linearRing = (LinearRing) polygon.getExterior().getObject();
        } else if (polygon.isSetInterior() && --ringNo < polygon.getInterior().size()) {
            linearRing = (LinearRing) polygon.getInterior().get(ringNo).getObject();
        }

        return linearRing != null ?
                new RingReference("#" + helper.getOrCreateId(linearRing)) :
                null;
    }
}
