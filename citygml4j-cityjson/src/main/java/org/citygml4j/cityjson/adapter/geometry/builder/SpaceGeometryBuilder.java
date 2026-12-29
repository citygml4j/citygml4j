/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.geometry.builder;

import org.citygml4j.cityjson.adapter.appearance.builder.AppearanceBuilder;
import org.citygml4j.cityjson.adapter.geometry.MultiSurfaceProvider;
import org.citygml4j.cityjson.reader.CityJSONBuilderHelper;
import org.citygml4j.cityjson.util.BoundaryFilter;
import org.citygml4j.cityjson.util.lod.LodMapper;
import org.citygml4j.core.model.CityGMLVersion;
import org.citygml4j.core.model.appearance.Appearance;
import org.citygml4j.core.model.core.*;
import org.xmlobjects.gml.model.geometry.AbstractGeometry;
import org.xmlobjects.gml.model.geometry.aggregates.*;
import org.xmlobjects.gml.model.geometry.complexes.CompositeSolid;
import org.xmlobjects.gml.model.geometry.complexes.CompositeSurface;
import org.xmlobjects.gml.model.geometry.primitives.*;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class SpaceGeometryBuilder {
    private final GeometryBuilder geometryBuilder;
    private final VerticesBuilder verticesBuilder;
    private final AppearanceBuilder appearanceBuilder;
    private final MaterialBuilder materialBuilder;
    private final CityJSONBuilderHelper helper;

    SpaceGeometryBuilder(GeometryBuilder geometryBuilder, CityJSONBuilderHelper helper) {
        this.geometryBuilder = geometryBuilder;
        this.helper = helper;
        verticesBuilder = geometryBuilder.getVerticesBuilder();
        appearanceBuilder = geometryBuilder.getAppearanceBuilder();
        materialBuilder = geometryBuilder.getMaterialBuilder();
    }

    void build(AbstractSpace object, JsonNode node, BoundaryFilter filter, Map<Integer, MultiSurfaceProvider> providers) {
        LodMapper lodMapper = geometryBuilder.getLodMapper();
        GeometryObject geometryObject = GeometryObject.newInstance();

        Map<Double, List<JsonNode>> geometriesByLod = geometryBuilder.groupGeometriesByLod(node);
        lodMapper.buildMapping(geometriesByLod.keySet());

        for (int lod = 0; lod < 4; lod++) {
            List<JsonNode> geometries = geometriesByLod.getOrDefault(lodMapper.getMappingFor(lod), Collections.emptyList());
            List<SurfaceProperty> surfaces = new ArrayList<>();
            List<SolidProperty> solids = new ArrayList<>();
            List<CurveProperty> curves = new ArrayList<>();

            for (JsonNode element : geometries) {
                geometryBuilder.getGeometry(object, geometryObject, element, lod, filter, appearanceBuilder, verticesBuilder);

                if (geometryObject.isSetGeometry()) {
                    if (lod == 0
                            && geometryObject.getGeometry() instanceof MultiPoint multiPoint
                            && multiPoint.getPointMember().size() == 1) {
                        object.setLod0Point(multiPoint.getPointMember().get(0));
                    }

                    collectMembers(geometryObject, surfaces, solids, curves);
                    if (geometryObject.hasBoundaries()) {
                        for (AbstractSpaceBoundary boundary : geometryObject.getBoundaries()) {
                            object.getBoundaries().add(new AbstractSpaceBoundaryProperty(boundary));
                        }
                    }
                } else if (geometryObject.isSetImplicitGeometry() && object instanceof AbstractOccupiedSpace space) {
                    space.setImplicitRepresentation(lod, new ImplicitGeometryProperty(geometryObject.getImplicitGeometry()));
                }

                geometryObject.reset(true);
            }

            addSurfaces(object, surfaces, solids, lod, providers);
            addSolids(object, solids, lod);
            addCurves(object, curves, lod);
        }

        if (geometryObject.hasAppearances()) {
            for (Appearance appearance : geometryObject.getAppearances()) {
                object.getAppearances().add(new AbstractAppearanceProperty(appearance));
            }
        }
    }

    private void collectMembers(GeometryObject geometryObject, List<SurfaceProperty> surfaces, List<SolidProperty> solids, List<CurveProperty> curves) {
        AbstractGeometry geometry = geometryObject.getGeometry();
        if (geometry instanceof CompositeSurface compositeSurface) {
            materialBuilder.replaceTargets(geometry, compositeSurface.getSurfaceMembers(), geometryObject);
            surfaces.addAll(compositeSurface.getSurfaceMembers());
        } else if (geometry instanceof MultiSurface multiSurface) {
            materialBuilder.replaceTargets(geometry, multiSurface.getSurfaceMember(), geometryObject);
            surfaces.addAll(multiSurface.getSurfaceMember());
        } else if (geometry instanceof CompositeSolid compositeSolid) {
            solids.addAll(compositeSolid.getSolidMembers());
        } else if (geometry instanceof MultiSolid multiSolid) {
            solids.addAll(multiSolid.getSolidMember());
        } else if (geometry instanceof Solid solid) {
            solids.add(new SolidProperty(solid));
        } else if (geometry instanceof MultiCurve multiCurve) {
            curves.addAll(multiCurve.getCurveMember());
        }
    }

    private void addSurfaces(AbstractSpace space, List<SurfaceProperty> surfaces, List<SolidProperty> solids, int lod, Map<Integer, MultiSurfaceProvider> providers) {
        if (surfaces.isEmpty()
                || (helper.getTargetCityGMLVersion() == CityGMLVersion.v3_0
                && surfaces.stream().noneMatch(SurfaceProperty::isSetInlineObject))) {
            return;
        }

        if (lod != 1) {
            space.setMultiSurface(lod, new MultiSurfaceProperty(new MultiSurface(surfaces)));
        } else if (providers.containsKey(1)) {
            providers.get(1).set(new MultiSurfaceProperty(new MultiSurface(surfaces)));
        } else if (solids.isEmpty()) {
            // CityGML 3.0 lacks a LoD1 multi-surface, so use a solid unless the object already has one
            solids.add(new SolidProperty(new Solid(new Shell(surfaces))));
        }
    }

    private void addSolids(AbstractSpace space, List<SolidProperty> solids, int lod) {
        if (!solids.isEmpty()) {
            space.setSolid(lod, solids.size() == 1 ?
                    new SolidProperty(solids.get(0).getObject()) :
                    new SolidProperty(new CompositeSolid(solids)));
        }
    }

    private void addCurves(AbstractSpace space, List<CurveProperty> curves, int lod) {
        if (!curves.isEmpty()) {
            MultiCurve multiCurve = new MultiCurve();
            multiCurve.getCurveMember().addAll(curves);
            space.setMultiCurve(lod, new MultiCurveProperty(multiCurve));
        }
    }
}
