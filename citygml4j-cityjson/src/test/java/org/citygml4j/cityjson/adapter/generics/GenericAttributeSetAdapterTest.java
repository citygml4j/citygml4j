/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.generics;

import org.citygml4j.cityjson.CityJSONContext;
import org.citygml4j.cityjson.model.CityJSONVersion;
import org.citygml4j.cityjson.reader.CityJSONReader;
import org.citygml4j.cityjson.writer.CityJSONWriter;
import org.citygml4j.core.model.building.Building;
import org.citygml4j.core.model.core.AbstractGenericAttribute;
import org.citygml4j.core.model.core.AbstractGenericAttributeProperty;
import org.citygml4j.core.model.generics.GenericAttributeSet;
import org.citygml4j.core.model.generics.IntAttribute;
import org.citygml4j.core.model.generics.MeasureAttribute;
import org.citygml4j.core.model.generics.StringAttribute;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.xmlobjects.gml.model.basictypes.Measure;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GenericAttributeSetAdapterTest {
    private final JsonMapper mapper = JsonMapper.builder().build();

    @ParameterizedTest
    @EnumSource(CityJSONVersion.class)
    void setIsWrittenAsObject(CityJSONVersion version) throws Exception {
        assertSet("{'a':1,'b':2}", write(version, false, set("set", number("a", 1), number("b", 2))));
        assertSet("{'b':'2'}", write(version, false, set("set", new StringAttribute("b", "2"))));
    }

    @Test
    void repeatedNamesAreGrouped() throws Exception {
        assertSet("{'a':[1,2]}", write(set("set", number("a", 1), number("a", 2))));
        assertSet("{'a':[1,2],'b':3}", write(set("set", number("a", 1), number("b", 3), number("a", 2))));
        assertSet("{'a':1,'A':2}", write(set("set", number("a", 1), number("A", 2))));
        assertSet("{'a':[{'value':1.5,'uom':'m'},2]}", write(set("set",
                new MeasureAttribute("a", new Measure(1.5, "m")), number("a", 2))));
    }

    @Test
    void nestedSetsFollowTheSameRules() throws Exception {
        assertSet("{'n':{'a':1}}", write(set("set", set("n", number("a", 1)))));
        assertSet("{'n':[[1,2],[3]]}", write(set("set",
                set("n", number("value", 1), number("value", 2)),
                set("n", number("value", 3)))));
    }

    @Test
    void attributesWithoutValueAreSkipped() throws Exception {
        assertSet("{'b':2}", write(set("set", new IntAttribute("a", null), number("b", 2))));
        assertSet("[1]", write(set("set", number("value", 1), new IntAttribute("a", null))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"[1]", "['x','y']", "[{'a':1},{'a':2}]", "{'b':'2'}", "{'a':1,'b':2}",
            "{'a':[1,2],'b':3}", "{'a':{'value':1.5,'uom':'m'}}"})
    void setsAreKeptWhenReadAndWritten(String set) throws Exception {
        assertKept(set, false);
        assertKept(set, true);
    }

    @Test
    void arraysWithValuesOfDifferentTypesAreKept() throws Exception {
        assertKept("[1,'x',[2,3]]", false);
    }

    @Test
    void repeatedNamesAreReadWithAttributeTypes() throws Exception {
        JsonNode json = write(CityJSONVersion.v2_0, true, set("set", number("a", 1), number("a", 2)));
        assertEquals("IntAttribute", json.path("+GenericAttributeTypes").path("a").asString());

        GenericAttributeSet set = assertInstanceOf(GenericAttributeSet.class, read(json.toString()));
        GenericAttributeSet values = assertInstanceOf(GenericAttributeSet.class, set.getValue().get(0).getObject());
        assertEquals("a", values.getName());
        assertEquals(List.of(1, 2), values.getValue().stream()
                .map(property -> property.getObject().getValue())
                .toList());
    }

    private void assertKept(String set, boolean writeTypes) throws Exception {
        String json = "{'type':'CityJSON','version':'2.0','transform':{'scale':[1,1,1],'translate':[0,0,0]},"
                + "'CityObjects':{'A':{'type':'Building','attributes':{'set':" + set + "}}},'vertices':[]}";
        JsonNode written = write(CityJSONVersion.v2_0, writeTypes, read(json.replace('\'', '"')));
        assertSet(set, written);
        assertSet(set, write(CityJSONVersion.v2_0, writeTypes, read(written.toString())));
    }

    private void assertSet(String expected, JsonNode json) {
        assertEquals(mapper.readTree(expected.replace('\'', '"')),
                json.path("CityObjects").path("A").path("attributes").path("set"));
    }

    private JsonNode write(AbstractGenericAttribute<?> attribute) throws Exception {
        return write(CityJSONVersion.v2_0, false, attribute);
    }

    private JsonNode write(CityJSONVersion version, boolean writeTypes, AbstractGenericAttribute<?> attribute) throws Exception {
        Building building = new Building();
        building.setId("A");
        building.getGenericAttributes().add(new AbstractGenericAttributeProperty(attribute));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (CityJSONWriter writer = CityJSONContext.newInstance().createCityJSONOutputFactory()
                .withCityJSONVersion(version)
                .writeGenericAttributeTypes(writeTypes)
                .createCityJSONWriter(output)) {
            writer.writeCityObject(building);
        }

        return mapper.readTree(output.toString(StandardCharsets.UTF_8));
    }

    private AbstractGenericAttribute<?> read(String json) throws Exception {
        try (CityJSONReader reader = CityJSONContext.newInstance().createCityJSONInputFactory()
                .chunkByTopLevelCityObjects(true)
                .createCityJSONReader(new StringReader(json))) {
            Building building = assertInstanceOf(Building.class, reader.next());
            assertEquals(1, building.getGenericAttributes().size());
            return building.getGenericAttributes().get(0).getObject();
        }
    }

    private IntAttribute number(String name, int value) {
        return new IntAttribute(name, value);
    }

    private GenericAttributeSet set(String name, AbstractGenericAttribute<?>... attributes) {
        List<AbstractGenericAttributeProperty> properties = new ArrayList<>();
        for (AbstractGenericAttribute<?> attribute : attributes) {
            properties.add(new AbstractGenericAttributeProperty(attribute));
        }

        return new GenericAttributeSet(name, properties);
    }
}
