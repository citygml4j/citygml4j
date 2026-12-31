/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.core.model.common;

import org.citygml4j.core.model.bridge.Bridge;
import org.citygml4j.core.model.bridge.BridgeConstructiveElement;
import org.citygml4j.core.model.building.Building;
import org.citygml4j.core.model.cityfurniture.CityFurniture;
import org.citygml4j.core.model.construction.DoorSurface;
import org.citygml4j.core.model.core.AbstractFeature;
import org.citygml4j.core.model.generics.GenericOccupiedSpace;
import org.citygml4j.core.model.tunnel.Tunnel;
import org.junit.jupiter.api.Test;
import org.xmlobjects.gml.model.geometry.aggregates.MultiCurve;
import org.xmlobjects.gml.model.geometry.aggregates.MultiCurveProperty;
import org.xmlobjects.gml.model.geometry.aggregates.MultiSurface;
import org.xmlobjects.gml.model.geometry.aggregates.MultiSurfaceProperty;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GeometryInfoTest {

    @Test
    void containsDeprecatedTerrainIntersectionCurves() {
        MultiCurveProperty curve = new MultiCurveProperty(new MultiCurve());

        Bridge bridge = new Bridge();
        bridge.getDeprecatedProperties().setLod4TerrainIntersectionCurve(curve);
        assertGeometry(bridge, 4, curve);

        BridgeConstructiveElement element = new BridgeConstructiveElement();
        element.getDeprecatedProperties().setLod4TerrainIntersectionCurve(curve);
        assertGeometry(element, 4, curve);

        Building building = new Building();
        building.getDeprecatedProperties().setLod4TerrainIntersectionCurve(curve);
        assertGeometry(building, 4, curve);

        CityFurniture cityFurniture = new CityFurniture();
        cityFurniture.getDeprecatedProperties().setLod4TerrainIntersectionCurve(curve);
        assertGeometry(cityFurniture, 4, curve);

        Tunnel tunnel = new Tunnel();
        tunnel.getDeprecatedProperties().setLod4TerrainIntersectionCurve(curve);
        assertGeometry(tunnel, 4, curve);

        GenericOccupiedSpace lod4 = new GenericOccupiedSpace();
        lod4.getDeprecatedProperties().setLod4TerrainIntersectionCurve(curve);
        assertGeometry(lod4, 4, curve);

        GenericOccupiedSpace lod0 = new GenericOccupiedSpace();
        lod0.getDeprecatedProperties().setLod0TerrainIntersectionCurve(curve);
        assertGeometry(lod0, 0, curve);
    }

    private void assertGeometry(AbstractFeature feature, int lod, MultiCurveProperty expected) {
        assertEquals(List.of(expected), feature.getGeometryInfo().getGeometries(lod));
    }

    @Test
    void containsLod4SurfaceOfFillingSurfacesOnce() {
        MultiSurfaceProperty property = new MultiSurfaceProperty(new MultiSurface());
        DoorSurface door = new DoorSurface();
        door.getDeprecatedProperties().setLod4MultiSurface(property);
        assertEquals(List.of(property), door.getGeometryInfo().getGeometries(4));
    }
}
