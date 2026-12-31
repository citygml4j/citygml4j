/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.core.visitor;

import org.citygml4j.core.model.ade.ADEObject;
import org.citygml4j.core.model.ade.ADEProperty;
import org.citygml4j.core.model.building.*;
import org.citygml4j.core.model.construction.WallSurface;
import org.citygml4j.core.model.core.AbstractFeature;
import org.citygml4j.core.model.core.AbstractSpaceBoundaryProperty;
import org.citygml4j.core.model.core.ImplicitGeometry;
import org.citygml4j.core.model.core.ImplicitGeometryProperty;
import org.junit.jupiter.api.Test;
import org.xmlobjects.gml.model.geometry.GeometryProperty;
import org.xmlobjects.gml.model.geometry.aggregates.MultiCurve;
import org.xmlobjects.gml.model.geometry.aggregates.MultiCurveProperty;
import org.xmlobjects.gml.model.geometry.primitives.CurveProperty;
import org.xmlobjects.gml.model.geometry.primitives.LineString;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

class ObjectWalkerADETest {

    public static class BaseADEFeature extends AbstractFeature implements ADEObject {
        Building inherited;

        @Override
        public void accept(ObjectVisitor visitor) {
            visitor.visit((ADEObject) this);
        }
    }

    public static class ADEFeature extends BaseADEFeature {
        static Building shared = new Building();
        Building own;
    }

    @Test
    void walksInheritedAdeFieldsButNotStaticFields() {
        Building inherited = new Building();
        inherited.setId("inherited");
        Building own = new Building();
        own.setId("own");
        ADEFeature.shared.setId("shared");

        ADEFeature feature = new ADEFeature();
        feature.inherited = inherited;
        feature.own = own;

        List<String> visited = new ArrayList<>();
        feature.accept(new ObjectWalker() {
            @Override
            public void visit(Building building) {
                visited.add(building.getId());
            }
        });

        visited.sort(null);
        assertEquals(List.of("inherited", "own"), visited);
    }

    public static class RelatedSurface extends ADEProperty {
        final AbstractSpaceBoundaryProperty surface = new AbstractSpaceBoundaryProperty();

        RelatedSurface(WallSurface wall) {
            surface.setReferencedObject(wall);
        }

        @Override
        public Class<? extends AbstractFeature> getTargetType() {
            return WallSurface.class;
        }

        @Override
        public void accept(ObjectVisitor visitor) {
            visitor.visit((ADEObject) this);
        }
    }

    private int countWalls(Building building) {
        int[] visits = new int[1];
        try {
            building.accept(new ObjectWalker() {
                @Override
                public void visit(WallSurface wall) {
                    visits[0]++;
                    super.visit(wall);
                }
            });
        } catch (RuntimeException | StackOverflowError e) {
            fail("Failed to walk objects.", e);
        }

        return visits[0];
    }

    @Test
    void walksObjectsReferringToEachOther() {
        Building building = new Building();
        List<WallSurface> walls = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            WallSurface wall = new WallSurface();
            walls.add(wall);
            building.addBoundary(new AbstractSpaceBoundaryProperty(wall));
        }

        for (WallSurface wall : walls) {
            for (WallSurface other : walls) {
                if (wall != other) {
                    wall.addADEProperty(new RelatedSurface(other));
                }
            }
        }

        assertEquals(8, countWalls(building));
    }

    @Test
    void doesNotWalkReferencedFeatures() {
        WallSurface wall = new WallSurface();
        wall.addADEProperty(new RelatedSurface(new WallSurface()));
        Building building = new Building();
        building.addBoundary(new AbstractSpaceBoundaryProperty(wall));
        assertEquals(1, countWalls(building));
    }

    @Test
    void geometryInfoContainsReferencedFeaturesOnce() {
        BuildingRoom room = new BuildingRoom();
        room.setLod0MultiCurve(new MultiCurveProperty(new MultiCurve()));
        Storey storey = new Storey();
        BuildingUnit unit = new BuildingUnit();

        BuildingRoomProperty roomProperty = new BuildingRoomProperty();
        roomProperty.setReferencedObject(room);
        storey.getBuildingRooms().add(roomProperty);
        StoreyProperty storeyProperty = new StoreyProperty();
        storeyProperty.setReferencedObject(storey);
        unit.getStoreys().add(storeyProperty);
        BuildingUnitProperty unitProperty = new BuildingUnitProperty();
        unitProperty.setReferencedObject(unit);
        storey.getBuildingUnits().add(unitProperty);

        Building building = new Building();
        building.getBuildingRooms().add(new BuildingRoomProperty(room));
        building.getBuildingSubdivisions().add(new AbstractBuildingSubdivisionProperty(storey));
        building.getBuildingSubdivisions().add(new AbstractBuildingSubdivisionProperty(unit));

        for (AbstractFeature feature : List.of(storey, unit, building)) {
            assertEquals(1, feature.getGeometryInfo(true).getGeometries(0).size());
        }
    }

    @Test
    void walksReferencedImplicitGeometries() {
        ImplicitGeometryProperty property = new ImplicitGeometryProperty();
        property.setReferencedObject(new ImplicitGeometry(new GeometryProperty<>(new LineString())));
        BuildingFurniture furniture = new BuildingFurniture();
        furniture.setLod2ImplicitRepresentation(property);
        assertEquals(1, countLineStrings(furniture));
    }

    @Test
    void walksReferencedGeometriesForEachReference() {
        MultiCurve multiCurve = new MultiCurve();
        LineString line = new LineString();
        for (int i = 0; i < 2; i++) {
            CurveProperty property = new CurveProperty();
            property.setReferencedObject(line);
            multiCurve.getCurveMember().add(property);
        }

        MultiCurveProperty property = new MultiCurveProperty();
        property.setReferencedObject(multiCurve);
        WallSurface wall = new WallSurface();
        wall.setLod0MultiCurve(property);

        assertEquals(2, countLineStrings(wall));
    }

    private int countLineStrings(AbstractFeature feature) {
        int[] visits = new int[1];
        feature.accept(new ObjectWalker() {
            @Override
            public void visit(LineString lineString) {
                visits[0]++;
            }
        });

        return visits[0];
    }

    public static class BaseADEProperty extends ADEProperty {
        Building inherited;

        @Override
        public Class<? extends AbstractFeature> getTargetType() {
            return Building.class;
        }

        @Override
        public void accept(ObjectVisitor visitor) {
            visitor.visit((ADEObject) this);
        }
    }

    public static class DerivedADEProperty extends BaseADEProperty {
        Building own;
    }

    @Test
    void walksInheritedAdePropertyFields() {
        Building inherited = new Building();
        inherited.setId("inherited");
        Building own = new Building();
        own.setId("own");

        DerivedADEProperty property = new DerivedADEProperty();
        property.inherited = inherited;
        property.own = own;

        List<String> visited = new ArrayList<>();
        property.accept(new ObjectWalker() {
            @Override
            public void visit(Building building) {
                visited.add(building.getId());
            }
        });

        visited.sort(null);
        assertEquals(List.of("inherited", "own"), visited);
    }
}
