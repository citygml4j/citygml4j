/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.reader;

import org.citygml4j.cityjson.CityJSONContext;
import org.citygml4j.cityjson.adapter.building.BuildingFurnitureAdapter;
import org.citygml4j.cityjson.model.CityJSONVersion;
import org.citygml4j.core.model.CityGMLVersion;
import org.citygml4j.core.model.ade.ADEObject;
import org.citygml4j.core.model.appearance.Appearance;
import org.citygml4j.core.model.appearance.ParameterizedTexture;
import org.citygml4j.core.model.appearance.TexCoordList;
import org.citygml4j.core.model.appearance.X3DMaterial;
import org.citygml4j.core.model.building.Building;
import org.citygml4j.core.model.building.BuildingFurniture;
import org.citygml4j.core.model.building.BuildingFurnitureProperty;
import org.citygml4j.core.model.building.BuildingInstallation;
import org.citygml4j.core.model.building.BuildingPart;
import org.citygml4j.core.model.cityfurniture.CityFurniture;
import org.citygml4j.core.model.cityobjectgroup.CityObjectGroup;
import org.citygml4j.core.model.construction.DoorSurface;
import org.citygml4j.core.model.construction.RoofSurface;
import org.citygml4j.core.model.construction.WallSurface;
import org.citygml4j.core.model.core.*;
import org.citygml4j.core.model.generics.GenericOccupiedSpace;
import org.citygml4j.core.model.generics.IntAttribute;
import org.citygml4j.core.model.generics.StringAttribute;
import org.citygml4j.core.model.relief.ReliefFeature;
import org.citygml4j.core.model.relief.TINRelief;
import org.citygml4j.core.model.transportation.Track;
import org.citygml4j.core.model.tunnel.TunnelFurniture;
import org.citygml4j.core.visitor.ObjectWalker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.xmlobjects.gml.model.geometry.complexes.CompositeSolid;
import org.xmlobjects.gml.model.geometry.primitives.LinearRing;
import org.xmlobjects.gml.model.geometry.primitives.Polygon;
import org.xmlobjects.gml.model.geometry.primitives.Solid;
import tools.jackson.databind.JsonNode;

import java.io.StringReader;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class CityJSONReaderTest {
    private static final String VERTICES = "[0,0,0],[1,0,0],[0,1,0],[0,0,1],[1,0,1],[0,1,1],[0,0,2],[1,0,2],[0,1,2],[0,0,3],[1,0,3],[0,1,3]";
    private static final String MATERIALS = ",\"appearance\":{\"materials\":[{\"name\":\"m0\"},{\"name\":\"m1\"}]}";
    private static final String S0 = "[[0,1,2]]";
    private static final String S1 = "[[3,4,5]]";
    private static final String S2 = "[[6,7,8]]";
    private static final String S3 = "[[9,10,11]]";

    private CityGMLVersion version = CityGMLVersion.v3_0;
    private boolean replaceTemplates;
    private boolean registerADE;
    private Set<String> filter;

    @Test
    void integersOutOfRangeAreReadAsStrings() throws Exception {
        Building building = building("\"attributes\":{\"a\":12345678901,\"b\":7}");
        assertEquals("12345678901", assertInstanceOf(StringAttribute.class,
                building.getGenericAttributes().get(0).getObject()).getValue());
        assertEquals(7, assertInstanceOf(IntAttribute.class, building.getGenericAttributes().get(1).getObject()).getValue());
    }

    @ParameterizedTest
    @EnumSource(CityGMLVersion.class)
    void templatesWithSemanticsKeepTheirSurfaces(CityGMLVersion version) throws Exception {
        this.version = version;
        String template = surface("2", "[" + S0 + "," + S1 + "]", semantics("[0,1]", "RoofSurface", "WallSurface"));
        for (boolean replace : new boolean[]{false, true}) {
            replaceTemplates = replace;
            for (String type : List.of("CityFurniture", "Building")) {
                assertEquals(2, polygons(read(object("A", type, geometry("""
                        {"type":"GeometryInstance","template":0,"boundaries":[0],
                         "transformationMatrix":[1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1]}""")), """
                        ,"geometry-templates":{"templates":[%s],"vertices-templates":[%s]}""".formatted(template, VERTICES))));
            }
        }
    }

    @Test
    void geometriesOfSameLodAreMerged() throws Exception {
        Building building = building(geometry(surface("2", "[" + S0 + "]", ""), surface("2", "[" + S1 + "]", ""),
                solid("2", "[[" + S2 + "]]"), solid("2", "[[" + S3 + "]]"),
                line("2", "[0,1]"), line("2", "[1,2]")));

        assertEquals(2, building.getLod2MultiSurface().getObject().getSurfaceMember().size());
        assertEquals(2, assertInstanceOf(CompositeSolid.class, building.getLod2Solid().getObject()).getSolidMembers().size());
        assertEquals(2, building.getLod2MultiCurve().getObject().getCurveMember().size());
    }

    @Test
    void solidsArePreferredOverSurfacesInLod1() throws Exception {
        String solid = solid("1", "[[" + S0 + "," + S1 + "]]");
        String surface = surface("1", "[" + S2 + "]", "");
        for (String geometry : List.of(geometry(solid, surface), geometry(surface, solid))) {
            version = CityGMLVersion.v3_0;
            Building building = building(geometry);
            assertEquals(2, assertInstanceOf(Solid.class, building.getLod1Solid().getObject())
                    .getExterior().getObject().getSurfaceMembers().size());

            version = CityGMLVersion.v2_0;
            building = building(geometry);
            assertInstanceOf(Solid.class, building.getLod1Solid().getObject());
            assertEquals(1, building.getDeprecatedProperties().getLod1MultiSurface().getObject().getSurfaceMember().size());
        }

        version = CityGMLVersion.v3_0;
        assertEquals(1, assertInstanceOf(Solid.class, building(geometry(surface)).getLod1Solid().getObject())
                .getExterior().getObject().getSurfaceMembers().size());
    }

    @Test
    void childrenOfUnknownTypeAreReadAsTopLevelObjects() throws Exception {
        Map<String, AbstractFeature> features = read("""
                "A":{"type":"Building","children":["M","P"]},
                "M":{"type":"+MyPart","parents":["A"],"attributes":{"a":1}},
                "P":{"type":"BuildingPart","parents":["A"]}""", "");

        assertEquals(Set.of("A", "M"), features.keySet());
        assertEquals(1, assertInstanceOf(Building.class, features.get("A")).getBuildingParts().size());
        assertEquals(1, assertInstanceOf(GenericOccupiedSpace.class, features.get("M")).getGenericAttributes().stream()
                .filter(property -> property.getObject() instanceof IntAttribute)
                .count());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void groupMembersStayWithTheirParent(boolean groupFirst) throws Exception {
        String group = "\"G\":{\"type\":\"CityObjectGroup\",\"children\":[\"A\",\"P\",\"Q\"]}";
        String objects = """
                "A":{"type":"Building","children":["P"]%s},
                "P":{"type":"BuildingPart","parents":["A","G"]},
                "Q":{"type":"BuildingPart","parents":["A","G"]}""";
        for (String parents : List.of("", ",\"parents\":[\"G\"]")) {
            String content = objects.formatted(parents);
            Map<String, AbstractFeature> features = read(groupFirst ? group + "," + content : content + "," + group, "");

            assertEquals(Set.of("A", "G", "Q"), features.keySet());
            assertEquals(1, assertInstanceOf(Building.class, features.get("A")).getBuildingParts().size());
            assertEquals(3, assertInstanceOf(CityObjectGroup.class, features.get("G")).getGroupMembers().size());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void groupMembersOfUnsupportedParentsAreKept(boolean groupFirst) throws Exception {
        String group = "\"G\":{\"type\":\"CityObjectGroup\",\"children\":[\"P\"]}";
        String objects = """
                "N":{"type":"+MyBuilding","children":["P"]},
                "P":{"type":"BuildingPart","parents":["N","G"]}""";
        Map<String, AbstractFeature> features = read(groupFirst ? group + "," + objects : objects + "," + group, "");

        assertEquals(Set.of("G", "N", "P"), features.keySet());
        assertEquals(1, assertInstanceOf(CityObjectGroup.class, features.get("G")).getGroupMembers().size());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void groupMembersNotNamingTheGroupStayWithTheirParent(boolean groupFirst) throws Exception {
        String group = "\"G\":{\"type\":\"CityObjectGroup\",\"children\":[\"P\"]}";
        String objects = """
                "A":{"type":"Building","children":["P"]},
                "P":{"type":"BuildingPart","parents":["A"]}""";
        Map<String, AbstractFeature> features = read(groupFirst ? group + "," + objects : objects + "," + group, "");

        assertEquals(Set.of("A", "G"), features.keySet());
        assertEquals(1, assertInstanceOf(Building.class, features.get("A")).getBuildingParts().size());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void groupMembersOfUnsupportedParentsKeepTheirAttributes(boolean groupFirst) throws Exception {
        String group = "\"G\":{\"type\":\"CityObjectGroup\",\"children\":[\"P\"]}";
        String objects = """
                "N":{"type":"+MyBuilding","children":["P"]},
                "P":{"type":"BuildingPart","parents":["N","G"],"attributes":{"a":1}}""";
        Map<String, AbstractFeature> features = read(groupFirst ? group + "," + objects : objects + "," + group, "");

        assertEquals(1, assertInstanceOf(BuildingPart.class, features.get("P")).getGenericAttributes().size());
    }

    @Test
    void lod0PointIsReadNextToOtherPoints() throws Exception {
        String point = "{\"type\":\"MultiPoint\",\"lod\":\"0\",\"boundaries\":[%s]}";
        for (String other : List.of("1", "1,2,3")) {
            Building building = building(geometry(point.formatted("0"), point.formatted(other)));
            assertNotNull(building.getLod0Point());
        }
    }

    @Test
    void childrenOfUnknownTypeAreFiltered() throws Exception {
        String json = json("""
                "A":{"type":"Building","children":["M"]},
                "M":{"type":"+MyPart","parents":["A"]}""", "");
        for (Set<String> types : List.of(Set.of("Building"), Set.of("Building", "+MyPart"))) {
            CityJSONInputFactory factory = createFactory();
            int count = 0;
            try (CityJSONReader reader = factory.createFilteredCityJSONReader(
                    factory.createCityJSONReader(new StringReader(json)), types::contains)) {
                while (reader.hasNext()) {
                    reader.next();
                    count++;
                }
            }

            assertEquals(types.size(), count);
        }
    }

    @Test
    void extensionsAreAvailableWithoutCityObjects() throws Exception {
        try (CityJSONReader reader = createFactory().createCityJSONReader(new StringReader(
                json("", ",\"extensions\":{\"E\":{\"url\":\"https://example.org/e.json\",\"version\":\"1.0\"}}")))) {
            assertTrue(reader.hasExtensions());
            assertEquals(1, reader.getExtensions().size());
        }
    }

    @Test
    void templateMaterialsAreNotMixedWithFeatureMaterials() throws Exception {
        replaceTemplates = true;
        String material = ",\"material\":{\"t\":{\"values\":[0]}}";
        String header = json("", """
                ,"appearance":{"materials":[{"name":"header"}]},
                "geometry-templates":{"templates":[%s],"vertices-templates":[%s]}""".formatted(
                surface("1", "[" + S0 + "]", material), VERTICES));
        String feature = """
                {"type":"CityJSONFeature","id":"A","CityObjects":{%s},"vertices":[%s],
                 "appearance":{"materials":[{"name":"feature"}]}}""".formatted(
                object("A", "CityFurniture", geometry("""
                        {"type":"GeometryInstance","template":0,"boundaries":[0],
                         "transformationMatrix":[1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1]}""",
                        surface("2", "[" + S1 + "]", material))), VERTICES);

        List<String> names = new ArrayList<>();
        read(header + "\n" + feature).get("A").accept(new ObjectWalker() {
            @Override
            public void visit(X3DMaterial material) {
                names.add(material.getNames().get(0).getValue());
            }
        });

        assertEquals(List.of("feature", "header"), names.stream().sorted().toList());
    }

    @Test
    void largeGroupsAreReadWithoutChunking() throws Exception {
        int size = 20000;
        StringBuilder members = new StringBuilder();
        StringBuilder objects = new StringBuilder();
        for (int i = 0; i < size; i++) {
            members.append(i > 0 ? "," : "").append("\"b").append(i).append("\"");
            objects.append(",\"b").append(i).append("\":{\"type\":\"Building\",\"parents\":[\"G\"],\"children\":[\"p").append(i)
                    .append("\"]},\"p").append(i).append("\":{\"type\":\"BuildingPart\",\"parents\":[\"b").append(i).append("\"]}");
        }

        String json = json("\"G\":{\"type\":\"CityObjectGroup\",\"children\":[" + members + "]}" + objects, "");
        CityJSONInputFactory factory = createFactory().chunkByTopLevelCityObjects(false);
        try (CityJSONReader reader = factory.createCityJSONReader(new StringReader(json))) {
            assertEquals(size + 1, ((CityModel) reader.next()).getCityObjectMembers().size());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void groupMembersNotSupportedByTheirParentAreKept(boolean groupFirst) throws Exception {
        String group = "\"G\":{\"type\":\"CityObjectGroup\",\"children\":[\"F\"]}";
        for (String parent : List.of("Building", "LandUse", "Road")) {
            String objects = """
                    "A":{"type":"%s","children":["F"]},
                    "F":{"type":"CityFurniture","parents":["A","G"],"attributes":{"a":1}}""".formatted(parent);
            Map<String, AbstractFeature> features = read(groupFirst ? group + "," + objects : objects + "," + group, "");

            assertEquals(Set.of("A", "F", "G"), features.keySet());
            assertEquals(1, assertInstanceOf(CityFurniture.class, features.get("F")).getGenericAttributes().size());
        }
    }

    @Test
    void valuesWithWrongNestingAreAssignedInOrder() throws Exception {
        String surfaces = "[" + String.join(",", S0, S1, S2, S3) + "]";
        String types = "\"surfaces\":[{\"type\":\"RoofSurface\"},{\"type\":\"WallSurface\"}]";
        String solid = solid("2", "[" + surfaces + "]").replace("}", ",\"semantics\":{" + types + ",\"values\":[0,null,1,1]}}");
        String multiSurface = surface("2", surfaces, ",\"semantics\":{" + types + ",\"values\":[[0,null,1,1]]}");
        for (String geometry : List.of(solid, multiSurface)) {
            Map<Class<?>, List<Double>> heights = new HashMap<>();
            for (AbstractSpaceBoundaryProperty property : building(geometry(geometry)).getBoundaries()) {
                AbstractThematicSurface boundary = (AbstractThematicSurface) property.getObject();
                heights.put(boundary.getClass(), boundary.getLod2MultiSurface().getObject().getSurfaceMember().stream()
                        .map(member -> (Polygon) member.getObject())
                        .map(polygon -> ((LinearRing) polygon.getExterior().getObject()).toCoordinateList3D().get(2))
                        .toList());
            }

            assertEquals(Map.of(RoofSurface.class, List.of(0.0), WallSurface.class, List.of(2.0, 3.0)), heights);
        }
    }

    @Test
    void declaredAttributeTypesAreKept() throws Exception {
        Building building = assertInstanceOf(Building.class, read(object("A", "Building",
                "\"attributes\":{\"i\":5.0,\"s\":\"7\",\"d\":\"1.5\",\"l\":12345678901}"), """
                ,"+GenericAttributeTypes":{"i":"IntAttribute","s":"IntAttribute","d":"DoubleAttribute","l":"IntAttribute"}""").get("A"));

        assertEquals(List.of(5, 7, 1.5, "12345678901"), building.getGenericAttributes().stream()
                .map(property -> (Object) property.getObject().getValue())
                .toList());
    }

    @Test
    void globalAppearancesAreAddedOnce() throws Exception {
        String header = json("", """
                ,"appearance":{"materials":[{"name":"header"}]},
                "geometry-templates":{"templates":[%s],"vertices-templates":[%s]}""".formatted(
                surface("1", "[" + S0 + "]", ",\"material\":{\"t\":{\"values\":[0]}}"), VERTICES));
        String instance = geometry("""
                {"type":"GeometryInstance","template":0,"boundaries":[0],
                 "transformationMatrix":[1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1]}""");
        StringBuilder json = new StringBuilder(header);
        for (String id : List.of("A", "B", "C")) {
            json.append("\n{\"type\":\"CityJSONFeature\",\"id\":\"").append(id).append("\",\"CityObjects\":{")
                    .append(object(id, "CityFurniture", instance)).append("},\"vertices\":[").append(VERTICES).append("]}");
        }

        CityJSONInputFactory factory = createFactory().chunkByTopLevelCityObjects(false);
        try (CityJSONReader reader = factory.createCityJSONReader(new StringReader(json.toString()))) {
            CityModel cityModel = (CityModel) reader.next();
            assertEquals(3, cityModel.getCityObjectMembers().size());
            assertEquals(1, cityModel.getAppearanceMembers().size());
        }
    }

    @Test
    void replacedTemplatesKeepTheirSurfaceAttributes() throws Exception {
        replaceTemplates = true;
        String instance = geometry("""
                {"type":"GeometryInstance","template":0,"boundaries":[0],
                 "transformationMatrix":[1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1]}""");
        Map<String, AbstractFeature> features = read(object("A", "Building", instance) + "," + object("B", "Building", instance), """
                ,"geometry-templates":{"templates":[%s],"vertices-templates":[%s]}""".formatted(
                surface("2", "[" + S0 + "]", """
                        ,"semantics":{"surfaces":[{"type":"RoofSurface","slope":5}],"values":[0]}"""), VERTICES));

        for (AbstractFeature feature : features.values()) {
            RoofSurface roof = (RoofSurface) ((Building) feature).getBoundaries().get(0).getObject();
            assertEquals(1, roof.getGenericAttributes().size());
        }
    }

    @Test
    void tunnelFurnitureIsReadWithoutInstallations() throws Exception {
        for (String type : List.of("Tunnel", "TunnelHollowSpace")) {
            Map<String, AbstractFeature> features = read("""
                    "A":{"type":"%s","children":["F"]},
                    "F":{"type":"TunnelFurniture","parents":["A"]}""".formatted(type), "");
            int[] count = {0};
            features.get("A").accept(new ObjectWalker() {
                @Override
                public void visit(TunnelFurniture furniture) {
                    count[0]++;
                }
            });

            assertEquals(1, count[0]);
        }
    }

    @Test
    void materialsAreAssignedPerTheme() throws Exception {
        Building building = assertInstanceOf(Building.class, read(object("A", "Building", geometry(
                surface("2", "[" + S0 + "," + S1 + "]", """
                        ,"material":{"summer":{"values":[0,1]},"winter":{"values":[1,1]}}"""))), MATERIALS).get("A"));

        Map<String, Integer> targets = new HashMap<>();
        for (AbstractAppearanceProperty property : building.getAppearances()) {
            Appearance appearance = (Appearance) property.getObject();
            targets.put(appearance.getTheme(), appearance.getSurfaceData().stream()
                    .mapToInt(data -> ((X3DMaterial) data.getObject()).getTargets().size())
                    .sum());
        }

        assertEquals(Map.of("summer", 2, "winter", 2), targets);
    }

    @ParameterizedTest
    @EnumSource(CityGMLVersion.class)
    void singleMaterialTargetsExistingGeometries(CityGMLVersion version) throws Exception {
        this.version = version;
        String material = ",\"material\":{\"t\":{\"value\":0}}";
        String surfaces = "[" + S0 + "," + S1 + "]";
        for (String geometry : List.of(surface("1", surfaces, material),
                surface("2", surfaces, material + semantics("[0,0]", "RoofSurface")),
                surface("2", surfaces, material).replace("MultiSurface", "CompositeSurface"),
                solid("2", "[" + surfaces + "]").replace("}", material + "}"))) {
            for (String type : List.of("Building", "LandUse")) {
                Set<String> ids = new HashSet<>();
                List<String> targets = new ArrayList<>();
                read(object("A", type, geometry(geometry)), MATERIALS).get("A").accept(new ObjectWalker() {
                    @Override
                    public void visit(org.xmlobjects.gml.model.base.AbstractGML object) {
                        ids.add("#" + object.getId());
                        super.visit(object);
                    }

                    @Override
                    public void visit(X3DMaterial material) {
                        material.getTargets().forEach(target -> targets.add(target.getHref()));
                    }
                });

                boolean solid = geometry.contains("\"Solid\"");
                assertEquals(!solid ? 2 : type.equals("Building") ? 1 : 0, targets.size());
                assertTrue(ids.containsAll(targets));
            }
        }
    }

    @Test
    void singleMaterialTargetsTriangulatedSurface() throws Exception {
        String geometry = surface("1", "[" + S0 + "," + S1 + "]", ",\"material\":{\"t\":{\"value\":0}}")
                .replace("MultiSurface", "CompositeSurface");
        ReliefFeature relief = assertInstanceOf(ReliefFeature.class,
                read(object("A", "TINRelief", geometry(geometry)), MATERIALS).get("A"));

        TINRelief tinRelief = assertInstanceOf(TINRelief.class, relief.getReliefComponents().get(0).getObject());
        Appearance appearance = (Appearance) tinRelief.getAppearances().get(0).getObject();
        X3DMaterial material = (X3DMaterial) appearance.getSurfaceData().get(0).getObject();
        assertEquals("#" + tinRelief.getTin().getObject().getId(), material.getTargets().get(0).getHref());
    }

    @Test
    void nullValuesOfNestedArraysAreExpanded() throws Exception {
        Building building = assertInstanceOf(Building.class, read(object("A", "Building", geometry("""
                {"type":"MultiSolid","lod":"2","boundaries":[[[%s,%s]],[[%s,%s]]],
                 "semantics":{"surfaces":[{"type":"RoofSurface"}],"values":[null,[[null,0]]]},
                 "material":{"t":{"values":[null,[[null,0]]]}}}""".formatted(S0, S1, S2, S3))), MATERIALS).get("A"));

        RoofSurface roof = assertInstanceOf(RoofSurface.class, building.getBoundaries().get(0).getObject());
        Polygon polygon = (Polygon) roof.getLod2MultiSurface().getObject().getSurfaceMember().get(0).getObject();
        assertEquals(3, ((LinearRing) polygon.getExterior().getObject()).toCoordinateList3D().get(2));

        Appearance appearance = (Appearance) building.getAppearances().get(0).getObject();
        assertEquals("#" + polygon.getId(),
                ((X3DMaterial) appearance.getSurfaceData().get(0).getObject()).getTargets().get(0).getHref());
    }

    @ParameterizedTest
    @EnumSource(CityGMLVersion.class)
    void surfacesWithUnsupportedSemanticsAreKept(CityGMLVersion version) throws Exception {
        this.version = version;
        for (String type : List.of("Road", "Building", "CityFurniture")) {
            assertEquals(2, polygons(read(object("A", type, geometry(surface("2", "[" + S0 + "," + S1 + "]",
                    semantics("[0,1]", "WallSurface", "TrafficArea")))), "")));
        }
    }

    @Test
    void doorsStayWithWallsWithoutGeometry() throws Exception {
        Building building = building(geometry(surface("3", "[" + S0 + "]", """
                ,"semantics":{"surfaces":[{"type":"WallSurface","children":[1]},{"type":"Door","parent":0}],"values":[1]}""")));
        WallSurface wall = assertInstanceOf(WallSurface.class, building.getBoundaries().get(0).getObject());
        assertInstanceOf(DoorSurface.class, wall.getFillingSurfaces().get(0).getObject());
    }

    @Test
    void metadataIsAvailableWithoutCityObjects() throws Exception {
        try (CityJSONReader reader = createFactory().createCityJSONReader(new StringReader(
                json("", ",\"metadata\":{\"title\":\"T\",\"referenceSystem\":\"EPSG 7415\"}")))) {
            assertEquals("T", reader.getMetadata().getTitle());
        }
    }

    @Test
    void invalidTypesFailWithReadException() {
        assertThrows(CityJSONReadException.class, () -> read("\"A\":{\"type\":[\"x\"]}", ""));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void groupMembersBelowFilteredObjectsAreKept(boolean groupFirst) throws Exception {
        filter = Set.of("CityObjectGroup");
        Map<String, AbstractFeature> features = readWithGroup(groupFirst, """
                "A":{"type":"Building","children":["P"]},
                "P":{"type":"BuildingPart","parents":["A"],"children":["I"]},
                "I":{"type":"BuildingInstallation","parents":["P","G"],"attributes":{"a":1}}""", "I");

        assertEquals(Set.of("G", "I"), features.keySet());
        assertEquals(1, assertInstanceOf(BuildingInstallation.class, features.get("I")).getGenericAttributes().size());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void membersOfVersion10GroupsAreKept(boolean groupFirst) throws Exception {
        for (String parents : List.of("\"A\"", "\"A\",\"G\"")) {
            String group = "\"G\":{\"type\":\"CityObjectGroup\",\"members\":[\"F\",\"P\"]}";
            String objects = """
                    "A":{"type":"Building","children":["F","P"]},
                    "F":{"type":"CityFurniture","parents":[%s]},
                    "P":{"type":"BuildingPart","parents":[%s]}""".formatted(parents, parents);
            Map<String, AbstractFeature> features = read(json(groupFirst ? group + "," + objects : objects + "," + group, "")
                    .replace("\"version\":\"2.0\"", "\"version\":\"1.0\""));

            assertEquals(Set.of("A", "F", "G"), features.keySet());
            assertEquals(1, assertInstanceOf(Building.class, features.get("A")).getBuildingParts().size());
            assertEquals(2, assertInstanceOf(CityObjectGroup.class, features.get("G")).getGroupMembers().size());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void membersOfFilteredGroupsAreFiltered(boolean groupFirst) throws Exception {
        String objects = """
                "A":{"type":"Building","children":["F"]},
                "F":{"type":"CityFurniture","parents":["A","G"]}""";
        filter = Set.of("Building");
        assertEquals(Set.of("A"), readWithGroup(groupFirst, objects, "F").keySet());
        filter = Set.of("Building", "CityObjectGroup");
        assertEquals(Set.of("A", "F", "G"), readWithGroup(groupFirst, objects, "F").keySet());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void groupMembersAreReadWithoutTheirGroup(boolean groupFirst) throws Exception {
        String objects = """
                "A":{"type":"Building","parents":["G"],"children":["P"]},
                "P":{"type":"BuildingPart","parents":["A"]}""";
        filter = Set.of("Building");
        Map<String, AbstractFeature> features = readWithGroup(groupFirst, objects, "A");
        assertEquals(Set.of("A"), features.keySet());
        assertEquals(1, assertInstanceOf(Building.class, features.get("A")).getBuildingParts().size());

        // members of accepted groups are read even if their type is rejected
        for (Set<String> types : List.of(Set.of("CityObjectGroup"), Set.of("Building", "CityObjectGroup"))) {
            filter = types;
            assertEquals(Set.of("A", "G"), readWithGroup(groupFirst, objects, "A").keySet());
        }

        filter = Set.of("Road");
        assertEquals(Set.of(), readWithGroup(groupFirst, objects, "A").keySet());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void groupMembersNotNamingTheirParentStayWithTheirParent(boolean groupFirst) throws Exception {
        String objects = """
                "P":{"type":"BuildingPart","parents":["G"]},
                "A":{"type":"Building","children":["P"]}""";
        for (Set<String> types : Arrays.asList(null, Set.of("Building", "BuildingPart"))) {
            filter = types;
            Map<String, AbstractFeature> features = readWithGroup(groupFirst, objects, "P");
            assertEquals(types == null ? Set.of("A", "G") : Set.of("A"), features.keySet());
            assertEquals(1, assertInstanceOf(Building.class, features.get("A")).getBuildingParts().size());
        }
    }

    @Test
    void childrenOfLandUsesAreReadAsTopLevelObjects() throws Exception {
        String objects = """
                "A":{"type":"LandUse","children":["M","F"]},
                "M":{"type":"+MyPart","parents":["A"]},
                "F":{"type":"CityFurniture","parents":["A"]}""";
        assertEquals(Set.of("A", "M", "F"), read(objects, "").keySet());
        filter = Set.of("LandUse");
        assertEquals(Set.of("A"), read(objects, "").keySet());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void adeChildrenAreReadOnce(boolean groupFirst) throws Exception {
        registerADE = true;
        String objects = """
                "A":{"type":"%s","children":["E"]},
                "E":{"type":"+TestFurniture","parents":["A","G"],"attributes":{"a":1}}""";

        Map<String, AbstractFeature> features = readWithGroup(groupFirst, objects.formatted("Building"), "E");
        assertEquals(Set.of("A", "G"), features.keySet());
        BuildingFurniture furniture = assertInstanceOf(Building.class, features.get("A")).getBuildingFurniture().get(0).getObject();
        assertEquals("E", furniture.getId());
        assertEquals(1, furniture.getGenericAttributes().size());

        // the ADE object does not attach itself to a land use
        features = readWithGroup(groupFirst, objects.formatted("LandUse"), "E");
        assertEquals(Set.of("A", "E", "G"), features.keySet());
        assertEquals(1, assertInstanceOf(TestFurniture.class, features.get("E")).getGenericAttributes().size());
    }

    @Test
    void childrenNotSupportedByTheirParentAreReadAsTopLevelObjects() throws Exception {
        String objects = """
                "N":{"type":"+MyBuilding","children":["P"]},
                "P":{"type":"BuildingPart","parents":["N"],"children":["I"],"attributes":{"a":1}},
                "I":{"type":"BuildingInstallation","parents":["P"]},
                "A":{"type":"Building","children":["F"]},
                "F":{"type":"CityFurniture","parents":["A"]}""";
        Map<String, AbstractFeature> features = read(objects, "");
        assertEquals(Set.of("N", "P", "A", "F"), features.keySet());
        BuildingPart part = assertInstanceOf(BuildingPart.class, features.get("P"));
        assertEquals(1, part.getGenericAttributes().size());
        assertEquals(1, part.getBuildingInstallations().size());
    }

    @Test
    void childrenNotSupportedByTheirParentAreFiltered() throws Exception {
        String objects = """
                "N":{"type":"+MyBuilding","children":["P"]},
                "P":{"type":"BuildingPart","parents":["N"]},
                "A":{"type":"Building","children":["F"]},
                "F":{"type":"CityFurniture","parents":["A"]}""";
        filter = Set.of("+MyBuilding", "Building");
        assertEquals(Set.of("N", "A"), read(objects, "").keySet());

        // children of rejected objects are not read, even if their type is accepted
        filter = Set.of("BuildingPart", "CityFurniture");
        assertEquals(Set.of(), read(objects, "").keySet());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void groupMembersStayWithParentsReadAsTopLevelObjects(boolean groupFirst) throws Exception {
        Map<String, AbstractFeature> features = readWithGroup(groupFirst, """
                "N":{"type":"+MyBuilding","children":["P"]},
                "P":{"type":"BuildingPart","parents":["N"],"children":["I"]},
                "I":{"type":"BuildingInstallation","parents":["P","G"]}""", "I");

        assertEquals(Set.of("G", "N", "P"), features.keySet());
        assertEquals(1, assertInstanceOf(BuildingPart.class, features.get("P")).getBuildingInstallations().size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Road", "Railway", "Waterway", "Building"})
    void missingChildrenAreIgnored(String type) throws Exception {
        assertEquals(Set.of("A"), read(object("A", type, "\"children\":[\"missing\"]"), "").keySet());
    }

    @Test
    void missingChildrenOfTracksAreIgnored() throws Exception {
        String track = "\"attributes\":{\"class\":\"Track\"},\"children\":[\"missing\"]";
        assertInstanceOf(Track.class, read(object("A", "Road", track), "").get("A"));
    }

    @Test
    void texturesWithWrongNestingAreAssignedInOrder() throws Exception {
        String appearance = """
                ,"appearance":{"textures":[{"type":"PNG","image":"a.png"}],"vertices-texture":[[0,0],[1,0],[1,1]]}""";
        String surfaces = "[" + String.join(",", S0, S1, S2) + "]";
        String values = "[[[null]],[[0,0,1,2]],[[0,0,1,2]]]";
        String texture = ",\"texture\":{\"t\":{\"values\":%s}}";
        String solid = solid("2", "[" + surfaces + "]");
        for (String geometry : List.of(
                surface("2", surfaces, texture.formatted(values)),
                surface("2", surfaces, texture.formatted("[" + values + "]")),
                solid.replace("}", texture.formatted("[" + values + "]") + "}"),
                solid.replace("}", texture.formatted(values) + "}"))) {
            Map<String, Double> heights = new HashMap<>();
            Set<String> targets = new HashSet<>();
            read(object("A", "Building", geometry(geometry)), appearance).get("A").accept(new ObjectWalker() {
                @Override
                public void visit(LinearRing ring) {
                    heights.put("#" + ring.getId(), ring.toCoordinateList3D().get(2));
                }

                @Override
                public void visit(ParameterizedTexture texture) {
                    texture.getTextureParameterizations().stream()
                            .map(property -> property.getObject().getTextureParameterization().getObject())
                            .flatMap(list -> ((TexCoordList) list).getTextureCoordinates().stream())
                            .forEach(coordinates -> targets.add(coordinates.getRing().getHref()));
                }
            });

            assertEquals(Set.of(1.0, 2.0), targets.stream().map(heights::get).collect(Collectors.toSet()), geometry);
        }
    }

    @Test
    void texturesOfTrianglesTargetTheTriangulatedSurface() throws Exception {
        TINRelief relief = tinRelief(",\"texture\":{\"t\":{\"values\":[[[0,0,1,2]],[[1,2,1,0]],[[0,2,0,1]]]}}");

        String target = "#" + relief.getTin().getObject().getId();
        List<LinearRing> rings = new ArrayList<>();
        relief.getTin().getObject().accept(new ObjectWalker() {
            @Override
            public void visit(LinearRing ring) {
                rings.add(ring);
            }
        });

        // image -> ring -> first texture coordinate
        Map<String, Map<Integer, List<Double>>> textures = new HashMap<>();
        relief.accept(new ObjectWalker() {
            @Override
            public void visit(ParameterizedTexture texture) {
                assertEquals(1, texture.getTextureParameterizations().size());
                var association = texture.getTextureParameterizations().get(0).getObject();
                assertEquals(target, association.getTarget().getHref());
                TexCoordList list = assertInstanceOf(TexCoordList.class, association.getTextureParameterization().getObject());
                list.getTextureCoordinates().forEach(coordinates -> {
                    int index = rings.stream().map(ring -> "#" + ring.getId()).toList().indexOf(coordinates.getRing().getHref());
                    textures.computeIfAbsent(texture.getImageURI(), k -> new HashMap<>())
                            .put(index, coordinates.getValue().subList(0, 2));
                });
            }
        });

        assertEquals(Map.of(
                "0.png", Map.of(0, List.of(0.0, 0.0), 2, List.of(1.0, 1.0)),
                "1.png", Map.of(1, List.of(1.0, 1.0))), textures);
    }

    @Test
    void materialSharedByAllTrianglesTargetsTheTriangulatedSurface() throws Exception {
        TINRelief relief = tinRelief(",\"material\":{\"all\":{\"values\":[1,1,1]},\"some\":{\"values\":[0,null,0]}}");

        List<String> targets = new ArrayList<>();
        relief.accept(new ObjectWalker() {
            @Override
            public void visit(X3DMaterial material) {
                material.getTargets().forEach(reference -> targets.add(reference.getHref()));
            }
        });

        assertEquals(List.of("#" + relief.getTin().getObject().getId()), targets);
    }

    private TINRelief tinRelief(String appearance) throws Exception {
        String json = json(object("T", "TINRelief", geometry("""
                {"type":"CompositeSurface","lod":"2","boundaries":[%s,%s,%s]%s}""".formatted(S0, S1, S2, appearance))), """
                ,"appearance":{"materials":[{"name":"m0"},{"name":"m1"}],
                 "textures":[{"type":"PNG","image":"0.png"},{"type":"PNG","image":"1.png"}],
                 "vertices-texture":[[0,0],[1,0],[1,1]]}""");
        List<TINRelief> reliefs = new ArrayList<>();
        read(json).values().forEach(feature -> feature.accept(new ObjectWalker() {
            @Override
            public void visit(TINRelief relief) {
                reliefs.add(relief);
            }
        }));

        assertEquals(1, reliefs.size());
        return reliefs.get(0);
    }

    private int polygons(Map<String, AbstractFeature> features) {
        int[] count = new int[1];
        features.values().forEach(feature -> feature.accept(new ObjectWalker() {
            @Override
            public void visit(Polygon polygon) {
                count[0]++;
            }
        }));

        return count[0];
    }

    private Building building(String content) throws Exception {
        return assertInstanceOf(Building.class, read(object("A", "Building", content), "").get("A"));
    }

    private CityJSONInputFactory createFactory() throws Exception {
        CityJSONContext context = CityJSONContext.newInstance();
        if (registerADE) {
            context.registerBuilder(new TestFurnitureAdapter(), "+TestFurniture", CityJSONVersion.v2_0);
        }

        return context.createCityJSONInputFactory()
                .chunkByTopLevelCityObjects(true)
                .withTargetCityGMLVersion(version)
                .transformTemplateGeometries(replaceTemplates);
    }

    private Map<String, AbstractFeature> read(String cityObjects, String properties) throws Exception {
        return read(json(cityObjects, properties));
    }

    private Map<String, AbstractFeature> readWithGroup(boolean groupFirst, String objects, String member) throws Exception {
        String group = object("G", "CityObjectGroup", "\"children\":[\"" + member + "\"]");
        return read(groupFirst ? group + "," + objects : objects + "," + group, "");
    }

    private CityJSONReader createReader(CityJSONInputFactory factory, String json) throws Exception {
        CityJSONReader reader = factory.createCityJSONReader(new StringReader(json));
        return filter != null ? factory.createFilteredCityJSONReader(reader, filter::contains) : reader;
    }

    private Map<String, AbstractFeature> read(String json) throws Exception {
        Map<String, AbstractFeature> features = new LinkedHashMap<>();
        try (CityJSONReader reader = createReader(createFactory(), json)) {
            while (reader.hasNext()) {
                AbstractFeature feature = reader.next();
                assertNull(features.put(feature.getId(), feature));
            }
        }

        CityJSONInputFactory simpleFactory = createFactory().chunkByTopLevelCityObjects(false);
        try (CityJSONReader reader = createReader(simpleFactory, json)) {
            CityModel cityModel = (CityModel) reader.next();
            assertEquals(features.size(), cityModel.getCityObjectMembers().size() + cityModel.getFeatureMembers().size());
        }

        return features;
    }

    private String json(String cityObjects, String properties) {
        return """
                {"type":"CityJSON","version":"2.0","transform":{"scale":[1,1,1],"translate":[0,0,0]},
                 "CityObjects":{%s},"vertices":[%s]%s}""".formatted(cityObjects, VERTICES, properties);
    }

    private String object(String id, String type, String content) {
        return "\"" + id + "\":{\"type\":\"" + type + "\"" + (content.isEmpty() ? "" : "," + content) + "}";
    }

    private String geometry(String... geometries) {
        return "\"geometry\":[" + String.join(",", geometries) + "]";
    }

    private String surface(String lod, String boundaries, String properties) {
        return "{\"type\":\"MultiSurface\",\"lod\":\"" + lod + "\",\"boundaries\":" + boundaries + properties + "}";
    }

    private String solid(String lod, String boundaries) {
        return "{\"type\":\"Solid\",\"lod\":\"" + lod + "\",\"boundaries\":" + boundaries + "}";
    }

    private String line(String lod, String points) {
        return "{\"type\":\"MultiLineString\",\"lod\":\"" + lod + "\",\"boundaries\":[" + points + "]}";
    }

    private String semantics(String values, String... types) {
        return ",\"semantics\":{\"surfaces\":[" + Arrays.stream(types)
                .map(type -> "{\"type\":\"" + type + "\"}")
                .collect(Collectors.joining(",")) + "],\"values\":" + values + "}";
    }

    public static class TestFurniture extends BuildingFurniture implements ADEObject {
    }

    public static class TestFurnitureAdapter extends BuildingFurnitureAdapter {
        @Override
        public TestFurniture createObject(JsonNode node, Object parent) {
            TestFurniture furniture = new TestFurniture();
            if (parent instanceof Building building) {
                building.getBuildingFurniture().add(new BuildingFurnitureProperty(furniture));
            }

            return furniture;
        }
    }
}
