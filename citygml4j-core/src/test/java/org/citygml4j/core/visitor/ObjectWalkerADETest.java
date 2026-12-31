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
import org.junit.jupiter.api.Test;
import org.xmlobjects.gml.model.geometry.aggregates.MultiCurve;
import org.xmlobjects.gml.model.geometry.aggregates.MultiCurveProperty;
import org.xmlobjects.gml.model.geometry.aggregates.MultiSurface;
import org.xmlobjects.gml.model.geometry.aggregates.MultiSurfaceProperty;
import org.xmlobjects.gml.model.geometry.complexes.CompositeSurface;
import org.xmlobjects.gml.model.geometry.primitives.*;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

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
            fail("Failed to walk referenced objects.", e);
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

        int visits = countWalls(building);
        assertTrue(visits >= 8 && visits < 1000, visits + " visits");
    }

    @Test
    void walksReferencedPartsOfFeaturesReferringToEachOther() {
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

        List<BuildingRoom> rooms = new ArrayList<>();
        ObjectWalker walker = new ObjectWalker() {
            @Override
            public void visit(BuildingRoom buildingRoom) {
                rooms.add(buildingRoom);
            }
        };

        // the walker can be reused
        for (int i = 1; i <= 2; i++) {
            unit.accept(walker);
            assertEquals(i, rooms.size());
        }

        assertTrue(unit.getGeometryInfo(true).hasGeometries(0));
        assertTrue(storey.getGeometryInfo(true).hasGeometries(0));
    }

    @Test
    void walksObjectForEachReference() {
        Building building = new Building();
        WallSurface wall = new WallSurface();
        WallSurface other = new WallSurface();
        wall.addADEProperty(new RelatedSurface(other));
        wall.addADEProperty(new RelatedSurface(other));
        building.addBoundary(new AbstractSpaceBoundaryProperty(wall));
        assertEquals(3, countWalls(building));
    }

    private SurfaceProperty referenceTo(AbstractSurface surface) {
        SurfaceProperty property = new SurfaceProperty();
        property.setReferencedObject(surface);
        return property;
    }

    private int countPolygons(AbstractFeature feature) {
        int[] visits = new int[1];
        feature.accept(new ObjectWalker() {
            @Override
            public void visit(Polygon polygon) {
                visits[0]++;
            }
        });

        return visits[0];
    }

    @Test
    void walksSharedGeometriesIndependentOfTheStart() {
        Polygon polygon = new Polygon();
        Shell shell = new Shell();
        shell.getSurfaceMembers().add(referenceTo(polygon));
        MultiSurface multiSurface = new MultiSurface();
        multiSurface.getSurfaceMember().add(referenceTo(polygon));

        BuildingRoom room = new BuildingRoom();
        room.setLod2Solid(new SolidProperty(new Solid(new ShellProperty(shell))));
        room.setLod2MultiSurface(new MultiSurfaceProperty(multiSurface));
        BuildingRoomProperty property = new BuildingRoomProperty();
        property.setReferencedObject(room);
        Storey storey = new Storey();
        storey.getBuildingRooms().add(property);

        assertEquals(2, countPolygons(room));
        assertEquals(2, countPolygons(storey));
    }

    @Test
    void walksGeometriesReferringToEachOther() {
        CompositeSurface first = new CompositeSurface();
        CompositeSurface second = new CompositeSurface();
        first.getSurfaceMembers().add(new SurfaceProperty(new Polygon()));
        first.getSurfaceMembers().add(referenceTo(second));
        second.getSurfaceMembers().add(referenceTo(first));

        MultiSurface multiSurface = new MultiSurface();
        multiSurface.getSurfaceMember().add(new SurfaceProperty(first));
        WallSurface wall = new WallSurface();
        wall.setLod2MultiSurface(new MultiSurfaceProperty(multiSurface));
        assertEquals(2, countPolygons(wall));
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

        int[] visits = new int[1];
        wall.accept(new ObjectWalker() {
            @Override
            public void visit(LineString lineString) {
                visits[0]++;
            }
        });

        assertEquals(2, visits[0]);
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
