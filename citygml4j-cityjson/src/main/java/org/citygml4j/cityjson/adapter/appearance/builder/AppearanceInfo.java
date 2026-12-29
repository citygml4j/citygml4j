/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.appearance.builder;

import org.citygml4j.core.model.appearance.Appearance;
import org.citygml4j.core.model.appearance.ParameterizedTexture;
import org.citygml4j.core.model.appearance.X3DMaterial;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class AppearanceInfo {
    private final Map<String, Appearance> appearances = new HashMap<>();
    private Map<Key, X3DMaterial> materials;
    private Map<Key, ParameterizedTexture> textures;

    private record Key(JsonNode source, int index, String theme) {
        @Override
        public boolean equals(Object object) {
            return object instanceof Key key
                    && source == key.source
                    && index == key.index
                    && theme.equals(key.theme);
        }

        @Override
        public int hashCode() {
            return Objects.hash(index, theme);
        }
    }

    public List<Appearance> getAppearances() {
        return new ArrayList<>(appearances.values());
    }

    public boolean hasAppearances() {
        return !appearances.isEmpty();
    }

    Appearance getAppearance(String theme) {
        return appearances.get(theme);
    }

    void addAppearance(String theme, Appearance appearance) {
        appearances.put(theme, appearance);
    }

    X3DMaterial getMaterial(JsonNode source, int index, String theme) {
        return materials != null ? materials.get(new Key(source, index, theme)) : null;
    }

    void addMaterial(JsonNode source, int index, String theme, X3DMaterial material) {
        if (materials == null) {
            materials = new HashMap<>();
        }

        materials.put(new Key(source, index, theme), material);
    }

    ParameterizedTexture getTexture(JsonNode source, int index, String theme) {
        return textures != null ? textures.get(new Key(source, index, theme)) : null;
    }

    void addTexture(JsonNode source, int index, String theme, ParameterizedTexture texture) {
        if (textures == null) {
            textures = new HashMap<>();
        }

        textures.put(new Key(source, index, theme), texture);
    }
}
