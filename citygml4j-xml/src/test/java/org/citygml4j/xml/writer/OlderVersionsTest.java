/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.xml.writer;

import org.citygml4j.core.model.CityGMLVersion;
import org.citygml4j.core.model.building.Building;
import org.citygml4j.core.model.construction.Height;
import org.citygml4j.core.model.construction.HeightProperty;
import org.citygml4j.core.model.construction.HeightStatusValue;
import org.citygml4j.core.model.core.AbstractGenericAttribute;
import org.citygml4j.core.model.core.AbstractGenericAttributeProperty;
import org.citygml4j.core.model.generics.CodeAttribute;
import org.citygml4j.core.model.generics.GenericAttributeSet;
import org.citygml4j.core.model.generics.IntAttribute;
import org.citygml4j.core.model.generics.MeasureAttribute;
import org.citygml4j.core.model.generics.StringAttribute;
import org.citygml4j.xml.CityGMLContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xmlobjects.gml.model.basictypes.Code;
import org.xmlobjects.gml.model.basictypes.Measure;
import org.xmlobjects.gml.model.measures.Length;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OlderVersionsTest {

    @ParameterizedTest
    @EnumSource(value = CityGMLVersion.class, names = {"v1_0", "v2_0"})
    void firstMeasuredHeightIsWritten(CityGMLVersion version) throws Exception {
        assertEquals(List.of("measuredHeight=12.5"), write(version, building(
                height(HeightStatusValue.ESTIMATED, 9.8),
                height(HeightStatusValue.MEASURED, null),
                height(HeightStatusValue.MEASURED, 12.5),
                height(HeightStatusValue.MEASURED, 13.0))));
        assertEquals(List.of(), write(version, building(
                height(HeightStatusValue.ESTIMATED, 9.8),
                height(null, 9.8))));
    }

    @ParameterizedTest
    @EnumSource(value = CityGMLVersion.class, names = {"v1_0", "v2_0"})
    void codesAreWrittenAsStrings(CityGMLVersion version) throws Exception {
        assertEquals(List.of("stringAttribute[zone]=A1"), write(version, building(code("zone", "A1"))));
    }

    @Test
    void setsAreWrittenInCityGML2() throws Exception {
        GenericAttributeSet set = set("noise", measure("value", 62, "dB"), code("zone", "A1"));
        set.setCodeSpace("http://example.com/noise");
        assertEquals(List.of("genericAttributeSet[noise, http://example.com/noise]"
                        + "(measureAttribute[value]=62.0, stringAttribute[zone]=A1)"),
                write(CityGMLVersion.v2_0, building(set)));
    }

    @Test
    void measuresAreWrittenAsDoublesInCityGML1() throws Exception {
        assertEquals(List.of("doubleAttribute[noise]=62.0"),
                write(CityGMLVersion.v1_0, building(measure("noise", 62, "dB"))));
    }

    @Test
    void membersOfSetsAreWrittenInCityGML1() throws Exception {
        assertEquals(List.of("doubleAttribute[value]=62.0", "stringAttribute[source]=traffic", "intAttribute[n]=1"),
                write(CityGMLVersion.v1_0, building(set("noise",
                        measure("value", 62, "dB"),
                        new StringAttribute("source", "traffic"),
                        set("nested", new IntAttribute("n", 1))))));
    }

    @Test
    void membersOfArraysGetTheNameOfTheSetInCityGML1() throws Exception {
        IntAttribute first = new IntAttribute("value", 1);
        GenericAttributeSet set = set("list", first, set("value", measure("value", 2, "m"), code("value", "A1")));
        assertEquals(List.of("intAttribute[list]=1", "doubleAttribute[list]=2.0", "stringAttribute[list]=A1"),
                write(CityGMLVersion.v1_0, building(set)));

        // the objects must not be changed by the writer
        assertEquals("value", first.getName());
        assertSame(first, set.getValue().get(0).getObject());
    }

    private List<String> write(CityGMLVersion version, Building building) throws Exception {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        try (CityGMLWriter writer = CityGMLContext.newInstance().createCityGMLOutputFactory(version)
                .createCityGMLWriter(stream, StandardCharsets.UTF_8.name())) {
            writer.write(building);
        }

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return toText(factory.newDocumentBuilder()
                .parse(new ByteArrayInputStream(stream.toByteArray()))
                .getDocumentElement());
    }

    private List<String> toText(Element parent) {
        List<String> result = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element) {
                String text = element.getLocalName();
                if (element.hasAttribute("name")) {
                    text += "[" + element.getAttribute("name")
                            + (element.hasAttribute("codeSpace") ? ", " + element.getAttribute("codeSpace") : "") + "]";
                }

                result.add("genericAttributeSet".equals(element.getLocalName()) ?
                        text + "(" + String.join(", ", toText(element)) + ")" :
                        text + "=" + element.getTextContent());
            }
        }

        return result;
    }

    private Building building(HeightProperty... heights) {
        Building building = new Building();
        building.getHeights().addAll(List.of(heights));
        return building;
    }

    private Building building(AbstractGenericAttribute<?> attribute) {
        Building building = new Building();
        building.getGenericAttributes().add(new AbstractGenericAttributeProperty(attribute));
        return building;
    }

    private HeightProperty height(HeightStatusValue status, Double value) {
        Height height = new Height();
        height.setStatus(status);
        if (value != null) {
            height.setValue(new Length(value, "m"));
        }

        return new HeightProperty(height);
    }

    private CodeAttribute code(String name, String value) {
        return new CodeAttribute(name, new Code(value, "http://example.com/codes"));
    }

    private MeasureAttribute measure(String name, double value, String uom) {
        return new MeasureAttribute(name, new Measure(value, uom));
    }

    private GenericAttributeSet set(String name, AbstractGenericAttribute<?>... attributes) {
        List<AbstractGenericAttributeProperty> properties = new ArrayList<>();
        for (AbstractGenericAttribute<?> attribute : attributes) {
            properties.add(new AbstractGenericAttributeProperty(attribute));
        }

        return new GenericAttributeSet(name, properties);
    }
}
