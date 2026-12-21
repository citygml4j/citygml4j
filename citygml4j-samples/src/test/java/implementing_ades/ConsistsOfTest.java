/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package implementing_ades;

import implementing_ades.model.BuildingUnderground;
import implementing_ades.model.BuildingUndergroundPart;
import implementing_ades.model.BuildingUndergroundPartProperty;
import org.citygml4j.core.ade.ADERegistry;
import org.citygml4j.core.model.CityGMLVersion;
import org.citygml4j.core.model.core.AbstractFeature;
import org.citygml4j.xml.CityGMLContext;
import org.citygml4j.xml.reader.CityGMLReader;
import org.citygml4j.xml.writer.CityGMLWriter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConsistsOfTest {
    private static CityGMLContext context;

    @BeforeAll
    static void loadADE() throws Exception {
        ADERegistry.getInstance().loadADE(new TestADE());
        context = CityGMLContext.newInstance();
    }

    @Test
    void partsAddedThroughGetterAreKept() {
        BuildingUnderground building = new BuildingUnderground();
        building.getConsistsOf().add(new BuildingUndergroundPartProperty(new BuildingUndergroundPart()));

        assertTrue(building.isSetConsistsOf());
        assertSame(building.getConsistsOf(), building.getConsistsOf());
    }

    @Test
    void partsSurviveRoundTrip() throws Exception {
        BuildingUnderground building = new BuildingUnderground();
        building.setId("building");
        BuildingUndergroundPart part = new BuildingUndergroundPart();
        part.setId("part");
        building.setConsistsOf(new ArrayList<>(List.of(new BuildingUndergroundPartProperty(part))));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (CityGMLWriter writer = context.createCityGMLOutputFactory(CityGMLVersion.v3_0)
                .createCityGMLWriter(output, StandardCharsets.UTF_8.name())
                .withDefaultPrefixes()) {
            writer.write(building);
        }

        String xml = output.toString(StandardCharsets.UTF_8);
        assertTrue(xml.contains("consistsOf"), "consistsOf is not written:\n" + xml);
        assertTrue(xml.contains("gml:id=\"part\""), "the part is not written:\n" + xml);

        AbstractFeature feature;
        try (CityGMLReader reader = context.createCityGMLInputFactory()
                .createCityGMLReader(new ByteArrayInputStream(output.toByteArray()))) {
            feature = reader.next();
        }

        BuildingUnderground read = assertInstanceOf(BuildingUnderground.class, feature);
        assertEquals(1, read.getConsistsOf().size(), "parts lost on reading");
        BuildingUndergroundPartProperty property = read.getConsistsOf().get(0);
        assertEquals("part", property.getObject().getId());
        assertSame(read, property.getParent());
    }
}
