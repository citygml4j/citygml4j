/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.writer;

import org.citygml4j.cityjson.CityJSONContext;
import org.citygml4j.cityjson.model.CityJSONVersion;
import org.citygml4j.core.model.ade.ADEObject;
import org.citygml4j.core.model.ade.ADEProperty;
import org.citygml4j.core.model.building.Building;
import org.citygml4j.core.model.building.BuildingInstallation;
import org.citygml4j.core.model.construction.AbstractFillingSurfaceProperty;
import org.citygml4j.core.model.construction.WallSurface;
import org.citygml4j.core.model.construction.WindowSurface;
import org.citygml4j.core.model.core.AbstractFeature;
import org.citygml4j.core.model.core.AbstractSpace;
import org.citygml4j.core.model.core.AbstractSpaceBoundaryProperty;
import org.citygml4j.core.model.core.Address;
import org.citygml4j.core.model.core.AddressProperty;
import org.citygml4j.core.model.core.ImplicitGeometry;
import org.citygml4j.core.model.core.ImplicitGeometryProperty;
import org.citygml4j.core.model.core.TransformationMatrix4x4;
import org.citygml4j.core.model.vegetation.SolitaryVegetationObject;
import org.citygml4j.core.util.geometry.GeometryFactory;
import org.citygml4j.core.visitor.ObjectVisitor;
import org.junit.jupiter.api.Test;
import org.xmlobjects.gml.model.geometry.DirectPosition;
import org.xmlobjects.gml.model.geometry.DirectPositionList;
import org.xmlobjects.gml.model.geometry.GeometryProperty;
import org.xmlobjects.gml.model.geometry.aggregates.MultiPoint;
import org.xmlobjects.gml.model.geometry.aggregates.MultiPointProperty;
import org.xmlobjects.gml.model.geometry.aggregates.MultiSurface;
import org.xmlobjects.gml.model.geometry.aggregates.MultiSurfaceProperty;
import org.xmlobjects.gml.model.geometry.primitives.LinearRing;
import org.xmlobjects.gml.model.geometry.primitives.Point;
import org.xmlobjects.gml.model.geometry.primitives.PointProperty;
import org.xmlobjects.gml.model.geometry.primitives.Polygon;
import org.xmlobjects.gml.model.geometry.primitives.SurfaceProperty;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CityJSONWriterTest {

    private JsonNode write(AbstractFeature... features) throws Exception {
        return write(CityJSONVersion.v2_0, features);
    }

    private JsonNode write(CityJSONVersion version, AbstractFeature... features) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (CityJSONWriter writer = CityJSONContext.newInstance().createCityJSONOutputFactory()
                .withCityJSONVersion(version)
                .createCityJSONWriter(output)) {
            for (AbstractFeature feature : features) {
                writer.writeCityObject(feature);
            }
        }

        return JsonMapper.builder().build().readTree(output.toString(StandardCharsets.UTF_8));
    }

    private SolitaryVegetationObject tree(String id, GeometryProperty<?> relativeGeometry) {
        ImplicitGeometry implicitGeometry = new ImplicitGeometry(relativeGeometry,
                new PointProperty(new Point(new DirectPosition(10, 20, 0))),
                TransformationMatrix4x4.ofRowMajor(List.of(1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0,
                        0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0)));
        SolitaryVegetationObject tree = new SolitaryVegetationObject();
        tree.setId(id);
        tree.setLod2ImplicitRepresentation(new ImplicitGeometryProperty(implicitGeometry));
        return tree;
    }

    private MultiSurface template() {
        GeometryFactory factory = GeometryFactory.newInstance();
        return factory.createMultiSurface(factory.createPolygon(new double[]{0, 0, 0, 1, 0, 0, 0, 1, 0}, 3));
    }

    private int templateIndex(JsonNode json, String id) {
        return json.path("CityObjects").path(id).path("geometry").get(0).path("template").asInt();
    }

    public static class RelatedSurface extends ADEProperty {
        private final AbstractSpaceBoundaryProperty surface;

        RelatedSurface(String reference) {
            surface = new AbstractSpaceBoundaryProperty(reference);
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

    private WallSurface relatedWall(String id, String relatedId) {
        WallSurface wall = new WallSurface();
        wall.setId(id);
        wall.addADEProperty(new RelatedSurface("#" + relatedId));
        return wall;
    }

    @Test
    void circularReferencesOfADEPropertiesAreNotFollowed() throws Exception {
        Building building = new Building();
        building.setId("b");
        building.addBoundary(new AbstractSpaceBoundaryProperty(relatedWall("w1", "w2")));
        building.addBoundary(new AbstractSpaceBoundaryProperty(relatedWall("w2", "w1")));

        try {
            assertEquals("Building", write(building).path("CityObjects").path("b").path("type").asString());
        } catch (RuntimeException e) {
            fail("Failed to write objects with circular references.", e);
        }
    }

    private WindowSurface window(double z) {
        LinearRing ring = new LinearRing(new DirectPositionList(List.of(
                0.0, 0.0, z, 1.0, 0.0, z, 1.0, 1.0, z, 0.0, 0.0, z)));
        ring.setSrsDimension(3);
        MultiSurface multiSurface = new MultiSurface();
        multiSurface.getSurfaceMember().add(new SurfaceProperty(new Polygon(ring)));
        WindowSurface window = new WindowSurface();
        window.setLod3MultiSurface(new MultiSurfaceProperty(multiSurface));
        return window;
    }

    @Test
    void referencedWindowsAreWritten() throws Exception {
        AbstractFillingSurfaceProperty property = new AbstractFillingSurfaceProperty();
        property.setReferencedObject(window(0));
        WallSurface wall = new WallSurface();
        wall.getFillingSurfaces().add(property);
        Building building = new Building();
        building.setId("b");
        building.addBoundary(new AbstractSpaceBoundaryProperty(wall));

        JsonNode geometry = write(building).path("CityObjects").path("b").path("geometry").get(0);
        assertEquals(1, geometry.path("boundaries").size());
    }

    @Test
    void windowsOfWallsLinkedByADEPropertiesAreWrittenOnce() throws Exception {
        Building building = new Building();
        building.setId("b");
        for (int i = 0; i < 2; i++) {
            WallSurface wall = relatedWall("w" + i, "w" + (1 - i));
            wall.getFillingSurfaces().add(new AbstractFillingSurfaceProperty(window(i)));
            building.addBoundary(new AbstractSpaceBoundaryProperty(wall));
        }

        JsonNode geometry = write(building).path("CityObjects").path("b").path("geometry").get(0);
        assertEquals(2, geometry.path("boundaries").size());
    }

    @Test
    void writesObjectsWithResolvedCircularReferences() throws Exception {
        int size = 100;
        Building building = new Building();
        building.setId("b");
        for (int i = 0; i < size; i++) {
            building.addBoundary(new AbstractSpaceBoundaryProperty(relatedWall("w" + i, "w" + (i + 1) % size)));
        }

        // the first run resolves the references
        for (int i = 0; i < 2; i++) {
            assertEquals("Building", write(building).path("CityObjects").path("b").path("type").asString());
        }
    }

    @Test
    void unconvertibleTemplateDoesNotShiftIndexes() throws Exception {
        JsonNode json = write(
                tree("t1", new GeometryProperty<>(new MultiSurface())),
                tree("t2", new GeometryProperty<>(template())));

        JsonNode templates = json.path("geometry-templates").path("templates");
        assertEquals(1, templates.size(), templates.toString());
        assertEquals(0, templateIndex(json, "t2"));
        assertEquals("MultiSurface", templates.get(templateIndex(json, "t2")).path("type").asString());
    }

    @Test
    void unknownTemplateReferenceDoesNotShiftIndexes() throws Exception {
        JsonNode json = write(
                tree("t1", new GeometryProperty<>("#unknown")),
                tree("t2", new GeometryProperty<>(template())));

        JsonNode templates = json.path("geometry-templates").path("templates");
        int index = templateIndex(json, "t2");
        assertTrue(index < templates.size(), templates.toString());
        assertEquals("MultiSurface", templates.get(index).path("type").asString());
    }

    @Test
    void addressLocationWithoutXALAddressIsWritten() throws Exception {
        Address address = new Address();
        address.setMultiPoint(new MultiPointProperty(new MultiPoint(List.of(
                new PointProperty(new Point(new DirectPosition(1, 2, 3)))))));
        Building building = new Building();
        building.setId("b1");
        building.getAddresses().add(new AddressProperty(address));

        JsonNode json = write(building);
        JsonNode addresses = json.path("CityObjects").path("b1").path("address");
        assertFalse(addresses.isMissingNode(), json.toString());
        assertTrue(addresses.get(0).has("location"), addresses.toString());
    }

    @Test
    void lod4BoundarySurfacesAreWrittenAsLod3() throws Exception {
        for (AbstractSpace space : List.of(new Building(), new BuildingInstallation())) {
            WallSurface wall = new WallSurface();
            wall.getDeprecatedProperties().setLod4MultiSurface(new MultiSurfaceProperty(template()));
            space.setId("s1");
            space.addBoundary(new AbstractSpaceBoundaryProperty(wall));

            JsonNode geometry = write(space).path("CityObjects").path("s1").path("geometry");
            assertEquals(1, geometry.size(), space.getClass().getSimpleName());
            assertEquals("3", geometry.get(0).path("lod").asString());
            assertEquals("WallSurface", geometry.get(0).path("semantics").path("surfaces").get(0).path("type").asString());
            assertFalse(space.hasADEProperties());
        }
    }

    @Test
    void placeholderTemplateLodMatchesVersion() throws Exception {
        for (CityJSONVersion version : CityJSONVersion.values()) {
            JsonNode json = write(version,
                    tree("t1", new GeometryProperty<>("#unknown")),
                    tree("t2", new GeometryProperty<>(template())));

            JsonNode templates = json.path("geometry-templates").path("templates");
            int index = templateIndex(json, "t2");
            boolean numeric = version == CityJSONVersion.v1_0;
            for (int i = 0; i < templates.size(); i++) {
                JsonNode lod = templates.get(i).path("lod");
                assertEquals(numeric, lod.isNumber(), version + ": " + templates);
                assertEquals(!numeric, lod.isString(), version + ": " + templates);
            }

            assertEquals("MultiSurface", templates.get(index).path("type").asString(), version.toString());
        }
    }
}
