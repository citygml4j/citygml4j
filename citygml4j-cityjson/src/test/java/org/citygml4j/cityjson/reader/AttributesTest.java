/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.reader;

import org.citygml4j.cityjson.CityJSONContext;
import org.citygml4j.cityjson.model.CityJSONVersion;
import org.citygml4j.cityjson.writer.CityJSONWriter;
import org.citygml4j.core.model.building.Building;
import org.citygml4j.core.model.core.AbstractCityObject;
import org.citygml4j.core.model.core.AbstractGenericAttribute;
import org.citygml4j.core.model.core.RelativeToTerrain;
import org.citygml4j.core.model.generics.CodeAttribute;
import org.citygml4j.core.model.generics.GenericAttributeSet;
import org.citygml4j.core.model.generics.IntAttribute;
import org.citygml4j.core.model.generics.MeasureAttribute;
import org.citygml4j.core.model.vegetation.SolitaryVegetationObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.xmlobjects.gml.model.basictypes.Code;
import org.xmlobjects.gml.model.basictypes.DoubleOrNilReason;
import org.xmlobjects.gml.model.basictypes.MeasureOrNilReasonList;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AttributesTest {
    private final JsonMapper mapper = JsonMapper.builder().build();

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
            "'1000' | 1000",
            "1000 | 1000",
            "['1000','1010'] | 1000,1010",
            "['1000',1010] | 1000,1010"})
    void severalValuesAreRead(String value, String expected) throws Exception {
        List<String> values = List.of(expected.split(","));
        Building building = building("'function':%1$s,'usage':%1$s,'name':%1$s".formatted(value));
        assertEquals(values, toValues(building.getFunctions()));
        assertEquals(values, toValues(building.getUsages()));
        assertEquals(values, toValues(building.getNames()));
        assertFalse(building.isSetGenericAttributes());
    }

    @Test
    void numericCodesAreRead() throws Exception {
        Building building = building("'class':1000,'roofType':1030");
        assertEquals("1000", building.getClassifier().getValue());
        assertEquals("1030", building.getRoofType().getValue());
        assertFalse(building.isSetGenericAttributes());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "'function':{'a':1}", "'function':['a',{'b':1}]", "'class':['a','b']", "'roofType':{'a':1}",
            "'measuredHeight':'high'", "'storeysAboveGround':'many'", "'storeyHeightsAboveGround':[1,'x']",
            "'relativeToTerrain':'somewhere'", "'dateOfConstruction':'around 1900'", "'creationDate':'yesterday'",
            "'description':5", "'spaceType':1", "'conditionOfConstruction':'good'"})
    void unsuitableValuesAreKept(String attribute) throws Exception {
        Building building = building(attribute);
        assertEquals(1, building.getGenericAttributes().size());
        assertEquals(mapper.readTree(toJson(attribute)), write(building));
    }

    @Test
    void suitableValuesAreNotGeneric() throws Exception {
        Building building = building("'relativeToTerrain':'entirelyAboveTerrain','dateOfConstruction':1985,"
                + "'storeysAboveGround':4,'description':'text','creationDate':'2024-05-01','function':[],'usage':null,"
                + "'measuredHeight':null,'class':null");
        assertEquals(RelativeToTerrain.ENTIRELY_ABOVE_TERRAIN, building.getRelativeToTerrain());
        assertEquals(LocalDate.of(1985, 1, 1), building.getDateOfConstruction());
        assertEquals(4, building.getStoreysAboveGround());
        assertEquals("text", building.getDescription().getValue());
        assertNotNull(building.getCreationDate());
        assertFalse(building.isSetGenericAttributes());
        assertFalse(building.isSetFunctions());
        assertFalse(building.isSetUsages());
        assertFalse(building.isSetHeights());
        assertNull(building.getClassifier());
    }

    @Test
    void unitsAreRead() throws Exception {
        Building building = building("'measuredHeight':{'value':41,'uom':'ft'},"
                + "'storeyHeightsAboveGround':{'value':[10.5,null],'uom':'ft'}");
        assertEquals(41, building.getHeights().get(0).getObject().getValue().getValue());
        assertEquals("ft", building.getHeights().get(0).getObject().getValue().getUom());
        assertEquals("ft", building.getStoreyHeightsAboveGround().getUom());
        assertEquals(2, building.getStoreyHeightsAboveGround().getValue().size());
        assertFalse(building.isSetGenericAttributes());

        SolitaryVegetationObject tree = read("SolitaryVegetationObject",
                "'height':{'value':30,'uom':'ft'},'crownDiameter':6.5", "", SolitaryVegetationObject.class);
        assertEquals(30, tree.getHeight().getValue());
        assertEquals("ft", tree.getHeight().getUom());
        assertEquals("m", tree.getCrownDiameter().getUom());
        assertFalse(tree.isSetGenericAttributes());
    }

    @Test
    void missingStoreyHeightsKeepTheirPosition() throws Exception {
        String attributes = "'storeyHeightsAboveGround':[3.2,null,2.8],'storeyHeightsBelowGround':[null]";
        Building building = building(attributes);
        MeasureOrNilReasonList heights = building.getStoreyHeightsAboveGround();
        assertEquals("m", heights.getUom());
        assertEquals(3, heights.getValue().size());
        assertEquals(3.2, heights.getValue().get(0).getValue());
        assertEquals(2.8, heights.getValue().get(2).getValue());

        DoubleOrNilReason missing = heights.getValue().get(1);
        assertFalse(missing.isSetValue());
        assertEquals("missing", missing.getNilReason().getValue());
        assertEquals(mapper.readTree(toJson(attributes)), write(building));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{'value':62,'source':'traffic'}", "{'value':62,'uom':'dB','source':'traffic'}",
            "{'value':'A','codeSpace':'c','source':'traffic'}", "{'value':62,'uom':5}"})
    void objectsWithOtherMembersAreSets(String value) throws Exception {
        for (String type : List.of("StringAttribute", "MeasureAttribute", "CodeAttribute")) {
            Building building = read("Building", "'a':" + value, "'+GenericAttributeTypes':{'a':'" + type + "'},",
                    Building.class);
            assertInstanceOf(GenericAttributeSet.class, attribute(building));
            assertEquals(mapper.readTree(toJson("'a':" + value)), write(building));
        }
    }

    @Test
    void objectsWithValueAreSimpleAttributes() throws Exception {
        assertEquals(62, assertInstanceOf(IntAttribute.class,
                attribute(building("'a':{'value':62}"))).getValue());
        assertEquals(62, assertInstanceOf(IntAttribute.class,
                attribute(building("'a':{'value':62,'uom':null}"))).getValue());
        assertEquals("dB", assertInstanceOf(MeasureAttribute.class,
                attribute(building("'a':{'value':62,'uom':'dB'}"))).getValue().getUom());
        assertEquals("c", assertInstanceOf(CodeAttribute.class,
                attribute(building("'a':{'value':'A','codeSpace':'c'}"))).getValue().getCodeSpace());
    }

    private AbstractGenericAttribute<?> attribute(AbstractCityObject object) {
        assertEquals(1, object.getGenericAttributes().size());
        return object.getGenericAttributes().get(0).getObject();
    }

    private List<String> toValues(List<Code> codes) {
        return codes.stream().map(Code::getValue).toList();
    }

    private String toJson(String attributes) {
        return ("{" + attributes + "}").replace('\'', '"');
    }

    private Building building(String attributes) throws Exception {
        return read("Building", attributes, "", Building.class);
    }

    private <T> T read(String type, String attributes, String members, Class<T> objectType) throws Exception {
        String json = """
                {'type':'CityJSON','version':'2.0','transform':{'scale':[1,1,1],'translate':[0,0,0]},%s
                 'CityObjects':{'A':{'type':'%s','attributes':{%s}}},'vertices':[]}
                """.formatted(members, type, attributes).replace('\'', '"');
        try (CityJSONReader reader = CityJSONContext.newInstance().createCityJSONInputFactory()
                .chunkByTopLevelCityObjects(true)
                .createCityJSONReader(new StringReader(json))) {
            return assertInstanceOf(objectType, reader.next());
        }
    }

    private JsonNode write(AbstractCityObject object) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (CityJSONWriter writer = CityJSONContext.newInstance().createCityJSONOutputFactory()
                .withCityJSONVersion(CityJSONVersion.v2_0)
                .createCityJSONWriter(output)) {
            writer.writeCityObject(object);
        }

        return mapper.readTree(output.toString(StandardCharsets.UTF_8))
                .path("CityObjects").path("A").path("attributes");
    }
}
