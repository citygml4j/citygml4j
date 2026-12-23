/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.xml.adapter.building;

import org.citygml4j.core.model.CityGMLVersion;
import org.citygml4j.core.model.ade.ADEProperty;
import org.citygml4j.core.model.ade.generic.GenericADEOfBuildingConstructiveElement;
import org.citygml4j.core.model.ade.generic.GenericADEOfBuildingInstallation;
import org.citygml4j.core.model.building.BuildingConstructiveElement;
import org.citygml4j.core.model.building.BuildingInstallation;
import org.citygml4j.core.model.core.AbstractCityObject;
import org.citygml4j.core.model.core.AbstractCityObjectProperty;
import org.citygml4j.core.model.core.CityModel;
import org.citygml4j.xml.CityGMLContext;
import org.citygml4j.xml.reader.CityGMLReader;
import org.citygml4j.xml.writer.CityGMLWriter;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ADEPropertyTest {

    @Test
    void buildingConstructiveElementKeepsItsADEProperties() throws Exception {
        assertRoundTrip(new BuildingConstructiveElement(), GenericADEOfBuildingConstructiveElement.of(element()),
                "adeOfBuildingConstructiveElement");
    }

    @Test
    void buildingInstallationKeepsItsADEProperties() throws Exception {
        assertRoundTrip(new BuildingInstallation(), GenericADEOfBuildingInstallation.of(element()),
                "adeOfBuildingInstallation");
    }

    private void assertRoundTrip(AbstractCityObject object, ADEProperty property, String elementName)
            throws Exception {
        CityGMLContext context = CityGMLContext.newInstance();
        CityModel cityModel = new CityModel();
        object.addADEProperty(property);
        cityModel.getCityObjectMembers().add(new AbstractCityObjectProperty(object));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (CityGMLWriter writer = context.createCityGMLOutputFactory(CityGMLVersion.v3_0)
                .createCityGMLWriter(output, StandardCharsets.UTF_8.name())) {
            writer.withDefaultPrefixes().write(cityModel);
        }

        String document = output.toString(StandardCharsets.UTF_8);
        assertTrue(document.contains("<bldg:" + elementName + ">"), document);

        try (CityGMLReader reader = context.createCityGMLInputFactory()
                .createGenericADEContent(true)
                .createCityGMLReader(new ByteArrayInputStream(output.toByteArray()))) {
            AbstractCityObject read = ((CityModel) reader.next()).getCityObjectMembers().getFirst().getObject();
            assertEquals(1, read.getADEProperties(property.getClass()).size());
        }
    }

    private Element element() throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument()
                .createElementNS("http://example.com/ade", "ade:Test");
    }
}
