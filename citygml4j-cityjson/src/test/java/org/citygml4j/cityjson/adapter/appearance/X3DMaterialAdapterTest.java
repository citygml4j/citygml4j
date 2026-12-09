/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.appearance;

import org.citygml4j.cityjson.CityJSONContext;
import org.citygml4j.cityjson.reader.CityJSONReader;
import org.citygml4j.core.model.appearance.X3DMaterial;
import org.citygml4j.core.model.core.AbstractFeature;
import org.citygml4j.core.visitor.ObjectWalker;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class X3DMaterialAdapterTest {
    private static final String JSON = """
            {"type":"CityJSON","version":"2.0","transform":{"scale":[1,1,1],"translate":[0,0,0]},
             "CityObjects":{"b1":{"type":"Building","geometry":[{"type":"MultiSurface","lod":"2",
               "boundaries":[[[0,1,2,3]]],
               "material":{"M":{"values":[0]}}}]}},
             "vertices":[[0,0,0],[10,0,0],[10,10,0],[0,10,0]],
             "appearance":{"materials":[{"name":"m","diffuseColor":[0.2,0.3,0.4],
               "transparency":0.5,"isSmooth":false}]}}
            """;

    private X3DMaterial read(String json) throws Exception {
        List<X3DMaterial> materials = new ArrayList<>();
        try (CityJSONReader reader = CityJSONContext.newInstance().createCityJSONInputFactory()
                .createCityJSONReader(new StringReader(json))) {
            AbstractFeature feature = reader.next();
            feature.accept(new ObjectWalker() {
                @Override
                public void visit(X3DMaterial material) {
                    materials.add(material);
                }
            });
        }

        assertEquals(1, materials.size());
        return materials.get(0);
    }

    @Test
    void readsTransparencyAndIsSmoothIndependently() throws Exception {
        X3DMaterial material = read(JSON);
        assertEquals(0.5, material.getTransparency(), 1e-9);
        assertFalse(material.getIsSmooth());
        assertEquals(0.3, material.getDiffuseColor().getGreen(), 1e-9);

        material = read(JSON.replace("\"isSmooth\":false", "\"isSmooth\":true"));
        assertTrue(material.getIsSmooth());
    }
}
