/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.relief;

import org.citygml4j.cityjson.adapter.Fields;
import org.citygml4j.cityjson.adapter.geometry.builder.GeometryObject;
import org.citygml4j.cityjson.builder.CityJSONBuildException;
import org.citygml4j.cityjson.model.CityJSONVersion;
import org.citygml4j.cityjson.model.geometry.GeometryType;
import org.citygml4j.cityjson.reader.Attributes;
import org.citygml4j.cityjson.reader.CityJSONBuilderHelper;
import org.citygml4j.cityjson.reader.CityJSONReadException;
import org.citygml4j.cityjson.serializer.CityJSONSerializeException;
import org.citygml4j.cityjson.writer.CityJSONSerializerHelper;
import org.citygml4j.cityjson.writer.CityJSONWriteException;
import org.citygml4j.core.model.appearance.*;
import org.citygml4j.core.model.core.AbstractAppearanceProperty;
import org.citygml4j.core.model.relief.TINRelief;
import org.citygml4j.core.model.relief.TinProperty;
import org.xmlobjects.gml.model.geometry.complexes.CompositeSurface;
import org.xmlobjects.gml.model.geometry.primitives.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.*;
import java.util.stream.Collectors;

public class TINReliefAdapter extends AbstractReliefComponentAdapter<TINRelief> {
    private final EnumSet<GeometryType> allowedTypes = EnumSet.of(GeometryType.COMPOSITE_SURFACE);

    @Override
    public TINRelief createObject(JsonNode node, Object parent) throws CityJSONBuildException {
        return new TINRelief();
    }

    @Override
    public String createType(TINRelief object, CityJSONVersion version) throws CityJSONSerializeException {
        return "TINRelief";
    }

    @Override
    public void buildObject(TINRelief object, Attributes attributes, JsonNode node, Object parent, CityJSONBuilderHelper helper) throws CityJSONBuildException, CityJSONReadException {
        for (JsonNode geometry : node.path(Fields.GEOMETRY)) {
            GeometryType type = GeometryType.fromValue(geometry.path(Fields.TYPE).asString());
            if (type == GeometryType.COMPOSITE_SURFACE) {
                GeometryObject geometryObject = helper.getGeometry(object, geometry);
                if (geometryObject != null
                        && geometryObject.getGeometry() instanceof CompositeSurface compositeSurface) {
                    Set<String> polygons = getReferences(compositeSurface);
                    TriangulatedSurface triangulatedSurface = toTriangulatedSurface(compositeSurface);
                    if (triangulatedSurface != null) {
                        object.setLod(geometry.path(Fields.LOD).asInt(0));
                        object.setTin(new TinProperty(triangulatedSurface));
                        if (geometryObject.hasAppearances()) {
                            addAppearances(object, geometryObject.getAppearances(),
                                    "#" + helper.getOrCreateId(triangulatedSurface), polygons);
                        }
                        break;
                    }
                }
            }
        }
    }

    @Override
    public void writeObject(TINRelief object, ObjectNode node, CityJSONSerializerHelper helper) throws CityJSONSerializeException, CityJSONWriteException {
        super.writeObject(object, node, helper);

        if (object.getTin() != null) {
            helper.addGeometry(object.getTin(), object.getLod(), node, allowedTypes);
        }
    }

    private TriangulatedSurface toTriangulatedSurface(CompositeSurface compositeSurface) {
        TriangleArrayProperty triangles = new TriangleArrayProperty();

        Iterator<SurfaceProperty> iterator = compositeSurface.getSurfaceMembers().iterator();
        while (iterator.hasNext()) {
            SurfaceProperty property = iterator.next();
            if (property.getObject() instanceof Polygon polygon) {
                if (polygon.getExterior() != null
                        && polygon.getExterior().getObject() instanceof LinearRing linearRing) {
                    if (linearRing.getControlPoints() != null
                            && linearRing.getControlPoints().isSetPosList()
                            && linearRing.getControlPoints().getPosList().getValue().size() == 12) {
                        triangles.getObjects().add(new Triangle(polygon.getExterior().getObject()));
                    } else {
                        return null;
                    }
                }
            }

            iterator.remove();
        }

        if (triangles.isSetObjects()) {
            TriangulatedSurface triangulatedSurface = new TriangulatedSurface(triangles);
            triangulatedSurface.setId(compositeSurface.getId());
            return triangulatedSurface;
        } else {
            return null;
        }
    }

    private Set<String> getReferences(CompositeSurface compositeSurface) {
        return compositeSurface.getSurfaceMembers().stream()
                .map(property -> "#" + property.getObject().getId())
                .collect(Collectors.toSet());
    }

    private void addAppearances(TINRelief object, List<Appearance> appearances, String target, Set<String> polygons) {
        for (Appearance appearance : appearances) {
            appearance.getSurfaceData().removeIf(property -> !(property.getObject() instanceof X3DMaterial material ?
                    replaceTargets(material, target, polygons) :
                    property.getObject() instanceof ParameterizedTexture texture && replaceTargets(texture, target)));

            if (appearance.isSetSurfaceData()) {
                object.getAppearances().add(new AbstractAppearanceProperty(appearance));
            }
        }
    }

    private boolean replaceTargets(X3DMaterial material, String target, Set<String> polygons) {
        Set<String> targets = material.getTargets().stream()
                .map(GeometryReference::getHref)
                .collect(Collectors.toSet());
        if (targets.contains(target) || targets.containsAll(polygons)) {
            material.getTargets().clear();
            material.getTargets().add(new GeometryReference(target));
            return true;
        } else {
            return false;
        }
    }

    private boolean replaceTargets(ParameterizedTexture texture, String target) {
        TexCoordList texCoordList = new TexCoordList();
        for (TextureAssociationProperty property : texture.getTextureParameterizations()) {
            if (property.getObject().getTextureParameterization().getObject() instanceof TexCoordList source) {
                texCoordList.getTextureCoordinates().addAll(source.getTextureCoordinates());
            }
        }

        texture.getTextureParameterizations().clear();
        texture.getTextureParameterizations().add(new TextureAssociationProperty(new TextureAssociation(target,
                new AbstractTextureParameterizationProperty(texCoordList))));
        return texCoordList.isSetTextureCoordinates();
    }
}
