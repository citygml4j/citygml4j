/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.reader;

import org.citygml4j.cityjson.CityJSONContext;
import org.citygml4j.core.model.building.Building;
import org.citygml4j.core.model.core.AbstractGenericAttribute;
import org.citygml4j.core.model.generics.GenericAttributeSet;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.xmlobjects.gml.model.basictypes.Code;
import org.xmlobjects.gml.model.basictypes.Measure;

import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.*;

class GenericAttributeTypesTest {

    @ParameterizedTest
    @ValueSource(strings = {"StringAttribute", "IntAttribute", "DoubleAttribute", "DateAttribute", "UriAttribute",
            "CodeAttribute", "MeasureAttribute", "GenericAttributeSet"})
    void valuesAreKeptIfTheTypeDoesNotFit(String type) throws Exception {
        assertEquals("x", toText(read(type, "'x'")));
        assertEquals("", toText(read(type, "''")));
        assertEquals("NaN", toText(read(type, "'NaN'")));
        assertEquals("2020-01-01", toText(read(type, "'2020-01-01'")));
        assertEquals(1, Double.parseDouble(toText(read(type, "1"))));
        assertEquals(1.5, Double.parseDouble(toText(read(type, "1.5"))));
        assertEquals("1.5", toText(read(type, "'1.5'")));
        assertEquals(5, Double.parseDouble(toText(read(type, "'5.0'"))));
        assertEquals(3000000000.0, Double.parseDouble(toText(read(type, "3000000000"))));
        assertEquals("true", toText(read(type, "true")));
        assertEquals("[b=x]", toText(read(type, "{'b':'x'}")));
        assertEquals("[value=x, value=y]", toText(read(type, "['x','y']")));
        assertEquals(type.equals("GenericAttributeSet") ? "[value=1.5, uom=m]" : "1.5",
                toText(read(type, "{'value':1.5,'uom':'m'}")));
        assertEquals(type.equals("GenericAttributeSet") ? "[value=x, codeSpace=c]" : "x",
                toText(read(type, "{'value':'x','codeSpace':'c'}")));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
            "StringAttribute | '2020-01-01'",
            "DateAttribute | '2020-01-01'",
            "UriAttribute | 'x'",
            "CodeAttribute | 'x'",
            "IntAttribute | 1",
            "IntAttribute | '1'",
            "DoubleAttribute | 1",
            "DoubleAttribute | '1.5'",
            "MeasureAttribute | 1",
            "MeasureAttribute | '1.5'",
            "GenericAttributeSet | {'value':1,'b':2}"})
    void suitableTypesAreUsed(String type, String value) throws Exception {
        assertEquals(type, read(type, value).getClass().getSimpleName());
    }

    private AbstractGenericAttribute<?> read(String type, String value) throws Exception {
        String json = """
                {'type':'CityJSON','version':'2.0','transform':{'scale':[1,1,1],'translate':[0,0,0]},
                 '+GenericAttributeTypes':{'a':'%s'},
                 'CityObjects':{'A':{'type':'Building','attributes':{'a':%s}}},'vertices':[]}
                """.formatted(type, value).replace('\'', '"');
        try (CityJSONReader reader = CityJSONContext.newInstance().createCityJSONInputFactory()
                .chunkByTopLevelCityObjects(true)
                .createCityJSONReader(new StringReader(json))) {
            Building building = assertInstanceOf(Building.class, reader.next());
            assertEquals(1, building.getGenericAttributes().size());
            return building.getGenericAttributes().get(0).getObject();
        }
    }

    private String toText(AbstractGenericAttribute<?> attribute) {
        if (attribute instanceof GenericAttributeSet set) {
            return set.getValue().stream()
                    .map(property -> property.getObject().getName() + "=" + toText(property.getObject()))
                    .toList()
                    .toString();
        } else if (attribute.getValue() instanceof Code code) {
            return code.getValue();
        } else if (attribute.getValue() instanceof Measure measure) {
            return String.valueOf(measure.getValue());
        } else {
            return String.valueOf(attribute.getValue());
        }
    }
}
