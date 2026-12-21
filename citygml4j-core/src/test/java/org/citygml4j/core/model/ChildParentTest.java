/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.core.model;

import org.citygml4j.core.model.appearance.Color;
import org.citygml4j.core.model.appearance.ColorPlusOpacity;
import org.citygml4j.core.model.appearance.X3DMaterial;
import org.citygml4j.core.model.building.RoomHeight;
import org.citygml4j.core.model.construction.HeightStatusValue;
import org.citygml4j.core.model.pointcloud.PointCloud;
import org.junit.jupiter.api.Test;
import org.xmlobjects.gml.model.basictypes.Code;
import org.xmlobjects.gml.model.measures.Length;

import static org.junit.jupiter.api.Assertions.assertSame;

class ChildParentTest {

    @Test
    void x3dMaterialColorsHaveParent() {
        X3DMaterial material = new X3DMaterial();
        material.setDiffuseColor(new Color(1, 0, 0));
        material.setEmissiveColor(new Color(0, 1, 0));
        material.setSpecularColor(new Color(0, 0, 1));

        assertSame(material, material.getDiffuseColor().getParent());
        assertSame(material, material.getEmissiveColor().getParent());
        assertSame(material, material.getSpecularColor().getParent());
    }

    @Test
    void colorPlusOpacityColorHasParent() {
        ColorPlusOpacity empty = new ColorPlusOpacity();
        assertSame(empty, empty.getColor().getParent());

        ColorPlusOpacity color = new ColorPlusOpacity(1, 0, 0, 0.5);
        assertSame(color, color.getColor().getParent());

        color.setColor(new Color(0, 1, 0));
        assertSame(color, color.getColor().getParent());
    }

    @Test
    void pointCloudMimeTypeHasParent() {
        PointCloud pointCloud = new PointCloud();
        pointCloud.setMimeType(new Code("application/las"));
        assertSame(pointCloud, pointCloud.getMimeType().getParent());

        pointCloud = new PointCloud(new Code("application/las"), "points.las", null);
        assertSame(pointCloud, pointCloud.getMimeType().getParent());
    }

    @Test
    void roomHeightReferencesHaveParent() {
        RoomHeight height = new RoomHeight(new Code("ceiling"), new Code("floor"), HeightStatusValue.MEASURED,
                new Length(2.5, "m"));

        assertSame(height, height.getHighReference().getParent());
        assertSame(height, height.getLowReference().getParent());
        assertSame(height, height.getValue().getParent());
    }
}
