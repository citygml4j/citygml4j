/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.appearance.builder;

import org.citygml4j.cityjson.adapter.Fields;
import org.citygml4j.cityjson.adapter.appearance.ParameterizedTextureAdapter;
import org.citygml4j.cityjson.adapter.appearance.X3DMaterialAdapter;
import org.citygml4j.cityjson.reader.CityJSONBuilderHelper;
import org.citygml4j.core.model.appearance.*;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

public class AppearanceBuilder {
    private final CityJSONBuilderHelper helper;
    private final ArrayNode materials;
    private final ArrayNode textures;
    private final TextureVerticesBuilder textureVerticesBuilder;

    public AppearanceBuilder(ObjectNode appearance, CityJSONBuilderHelper helper) {
        this.helper = helper;
        materials = helper.getOrPutArray(Fields.MATERIALS, appearance);
        textures = helper.getOrPutArray(Fields.TEXTURES, appearance);
        textureVerticesBuilder = new TextureVerticesBuilder(helper.getOrPutArray(Fields.VERTICES_TEXTURE, appearance));
    }

    public TextureVerticesBuilder getTextureVerticesBuilder() {
        return textureVerticesBuilder;
    }

    public X3DMaterial getOrCreateMaterial(int index, String theme, AppearanceInfo appearanceInfo) {
        X3DMaterial material = appearanceInfo.getMaterial(materials, index, theme);
        if (material == null) {
            try {
                material = helper.getObjectUsingBuilder(materials.get(index), X3DMaterialAdapter.class);
                addToAppearance(material, theme, appearanceInfo);
                appearanceInfo.addMaterial(materials, index, theme, material);
            } catch (Exception e) {
                //
            }
        }

        return material;
    }

    public ParameterizedTexture getOrCreateTexture(int index, String theme, AppearanceInfo appearanceInfo) {
        ParameterizedTexture texture = appearanceInfo.getTexture(textures, index, theme);
        if (texture == null) {
            try {
                texture = helper.getObjectUsingBuilder(textures.get(index), ParameterizedTextureAdapter.class);
                addToAppearance(texture, theme, appearanceInfo);
                appearanceInfo.addTexture(textures, index, theme, texture);
            } catch (Exception e) {
                //
            }
        }

        return texture;
    }

    private void addToAppearance(AbstractSurfaceData surfaceData, String theme, AppearanceInfo appearanceInfo) {
        Appearance appearance = appearanceInfo.getAppearance(theme);
        if (appearance == null) {
            appearance = new Appearance();
            appearance.setTheme(!theme.isEmpty() ? theme : null);
            appearanceInfo.addAppearance(theme, appearance);
        }

        appearance.getSurfaceData().add(new AbstractSurfaceDataProperty(surfaceData));
    }
}
