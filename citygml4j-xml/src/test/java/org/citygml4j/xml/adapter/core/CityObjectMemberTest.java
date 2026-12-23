/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.xml.adapter.core;

import org.citygml4j.core.model.CityGMLVersion;
import org.citygml4j.core.model.building.Building;
import org.citygml4j.core.model.core.AbstractCityObjectProperty;
import org.citygml4j.core.model.core.AbstractFeatureProperty;
import org.citygml4j.core.model.core.Address;
import org.citygml4j.core.model.core.CityModel;
import org.citygml4j.xml.CityGMLContext;
import org.citygml4j.xml.reader.CityGMLReader;
import org.citygml4j.xml.writer.CityGMLWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.xmlobjects.gml.model.xlink.ActuateType;
import org.xmlobjects.gml.model.xlink.ShowType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class CityObjectMemberTest {
    private static final String BUILDING = "<bldg:Building gml:id=\"building\"/>";
    private static final String ADDRESS = "<core:Address gml:id=\"address\"/>";
    private static final String UNKNOWN = "<ex:Unknown xmlns:ex=\"http://example.com/unknown\"/>";
    private static final String ATTRIBUTES = " xlink:href=\"#other\" xlink:role=\"role\" xlink:arcrole=\"arcrole\"" +
            " xlink:title=\"title\" xlink:show=\"embed\" xlink:actuate=\"onLoad\" gml:remoteSchema=\"schema\"" +
            " nilReason=\"unknown\" owns=\"true\"";

    @ParameterizedTest
    @ValueSource(strings = {"1.0", "2.0"})
    void readsCityObjectAsCityObjectMember(String version) throws Exception {
        CityModel cityModel = read(version, member(" xlink:title=\"title\"", BUILDING), false);

        assertEquals(1, cityModel.getCityObjectMembers().size());
        assertFalse(cityModel.isSetFeatureMembers());

        AbstractCityObjectProperty property = cityModel.getCityObjectMembers().getFirst();
        Building building = assertInstanceOf(Building.class, property.getObject());
        assertEquals("building", building.getId());
        assertEquals("title", property.getTitle());
        assertSame(property, building.getParent());
        assertSame(cityModel, property.getParent());
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.0", "2.0"})
    void readsOtherFeatureAsFeatureMember(String version) throws Exception {
        CityModel cityModel = read(version, member(" xlink:title=\"title\"", ADDRESS) + member("", BUILDING), false);

        assertEquals(1, cityModel.getCityObjectMembers().size());
        assertInstanceOf(Building.class, cityModel.getCityObjectMembers().getFirst().getObject());
        assertEquals(1, cityModel.getFeatureMembers().size());

        AbstractFeatureProperty property = cityModel.getFeatureMembers().getFirst();
        Address address = assertInstanceOf(Address.class, property.getObject());
        assertEquals("address", address.getId());
        assertEquals("title", property.getTitle());
        assertSame(property, address.getParent());
        assertSame(cityModel, property.getParent());
    }

    @Test
    void readsOtherFeatureAsFeatureMemberWithGenericADEContent() throws Exception {
        CityModel cityModel = read("2.0", member("", ADDRESS), true);

        assertFalse(cityModel.isSetCityObjectMembers());
        assertEquals(1, cityModel.getFeatureMembers().size());
        assertInstanceOf(Address.class, cityModel.getFeatureMembers().getFirst().getObject());
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.0", "2.0"})
    void keepsReferenceAsCityObjectMember(String version) throws Exception {
        CityModel cityModel = read(version, member(ATTRIBUTES, ""), false);

        assertFalse(cityModel.isSetFeatureMembers());
        assertEquals(1, cityModel.getCityObjectMembers().size());
        assertAttributes(cityModel.getCityObjectMembers().getFirst());
    }

    @Test
    void keepsUnknownContentAsCityObjectMember() throws Exception {
        CityModel cityModel = read("2.0", member(ATTRIBUTES, UNKNOWN), true);

        assertFalse(cityModel.isSetFeatureMembers());
        assertEquals(1, cityModel.getCityObjectMembers().size());

        AbstractCityObjectProperty property = cityModel.getCityObjectMembers().getFirst();
        assertAttributes(property);
        assertTrue(property.isSetGenericElement());
        assertEquals("Unknown", property.getGenericElement().getContent().getLocalName());
        assertSame(property, property.getGenericElement().getParent());
    }

    @Test
    void writesOtherFeatureAsFeatureMember() throws Exception {
        String members = member("", BUILDING) + member("", ADDRESS);

        String v2 = write(read("2.0", members, false), CityGMLVersion.v2_0);
        assertTrue(v2.matches("(?s).*<(core:)?cityObjectMember>\\s*<bldg:Building .*"), v2);
        assertTrue(v2.matches("(?s).*<gml:featureMember>\\s*<(core:)?Address .*"), v2);

        String v3 = write(read("2.0", members, false), CityGMLVersion.v3_0);
        assertTrue(v3.matches("(?s).*<(core:)?cityObjectMember>\\s*<bldg:Building .*"), v3);
        assertTrue(v3.matches("(?s).*<(core:)?featureMember>\\s*<(core:)?Address .*"), v3);
    }

    private void assertAttributes(AbstractCityObjectProperty property) {
        assertFalse(property.isSetObject());
        assertEquals("#other", property.getHref());
        assertEquals("role", property.getRole());
        assertEquals("arcrole", property.getArcRole());
        assertEquals("title", property.getTitle());
        assertEquals(ShowType.EMBED, property.getShow());
        assertEquals(ActuateType.ON_LOAD, property.getActuate());
        assertEquals("schema", property.getRemoteSchema());
        assertEquals("unknown", property.getNilReason().getValue());
        assertEquals(true, property.getOwns());
    }

    private String member(String attributes, String content) {
        return "<core:cityObjectMember" + attributes + ">" + content + "</core:cityObjectMember>";
    }

    private CityModel read(String version, String members, boolean createGenericADEContent) throws Exception {
        String document = "<core:CityModel xmlns:core=\"http://www.opengis.net/citygml/" + version + "\"" +
                " xmlns:bldg=\"http://www.opengis.net/citygml/building/" + version + "\"" +
                " xmlns:gml=\"http://www.opengis.net/gml\" xmlns:xlink=\"http://www.w3.org/1999/xlink\">" +
                members + "</core:CityModel>";

        try (CityGMLReader reader = CityGMLContext.newInstance().createCityGMLInputFactory()
                .createGenericADEContent(createGenericADEContent)
                .createCityGMLReader(new ByteArrayInputStream(document.getBytes(StandardCharsets.UTF_8)))) {
            return (CityModel) reader.next();
        }
    }

    private String write(CityModel cityModel, CityGMLVersion version) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (CityGMLWriter writer = CityGMLContext.newInstance().createCityGMLOutputFactory(version)
                .createCityGMLWriter(output, StandardCharsets.UTF_8.name())) {
            writer.withDefaultPrefixes().write(cityModel);
        }

        return output.toString(StandardCharsets.UTF_8);
    }
}
