/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.generics;

import org.citygml4j.cityjson.annotation.CityJSONElement;
import org.citygml4j.cityjson.annotation.CityJSONElements;
import org.citygml4j.cityjson.builder.CityJSONBuildException;
import org.citygml4j.cityjson.model.CityJSONVersion;
import org.citygml4j.cityjson.model.generics.GenericAttributeType;
import org.citygml4j.cityjson.reader.Attributes;
import org.citygml4j.cityjson.reader.CityJSONBuilderHelper;
import org.citygml4j.cityjson.reader.CityJSONReadException;
import org.citygml4j.cityjson.serializer.CityJSONSerializeException;
import org.citygml4j.cityjson.util.CityJSONConstants;
import org.citygml4j.cityjson.writer.CityJSONSerializerHelper;
import org.citygml4j.cityjson.writer.CityJSONWriteException;
import org.citygml4j.core.model.core.AbstractGenericAttribute;
import org.citygml4j.core.model.core.AbstractGenericAttributeProperty;
import org.citygml4j.core.model.generics.GenericAttributeSet;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@CityJSONElements({
        @CityJSONElement(name = "GenericAttributeSet", schema = CityJSONConstants.CORE_SCHEMA, version = CityJSONVersion.v2_0),
        @CityJSONElement(name = "GenericAttributeSet", schema = CityJSONConstants.CORE_SCHEMA, version = CityJSONVersion.v1_1),
        @CityJSONElement(name = "GenericAttributeSet", schema = CityJSONConstants.CORE_SCHEMA, version = CityJSONVersion.v1_0)
})
public class GenericAttributeSetAdapter extends AbstractGenericAttributeAdapter<GenericAttributeSet> {
    private static final String ARRAY_ITEM_NAME = "value";

    @Override
    public GenericAttributeSet createObject(JsonNode node, Object parent) throws CityJSONBuildException {
        return new GenericAttributeSet();
    }

    @Override
    public void buildObject(GenericAttributeSet object, Attributes attributes, JsonNode node, Object parent, CityJSONBuilderHelper helper) throws CityJSONBuildException, CityJSONReadException {
        if (node.isArray()) {
            for (JsonNode value : node) {
                AbstractGenericAttribute<?> attribute = helper.getGenericAttribute(ARRAY_ITEM_NAME, value);
                object.getValue().add(new AbstractGenericAttributeProperty(attribute));
            }
        } else if (node.isObject()) {
            for (Map.Entry<String, JsonNode> entry : node.properties()) {
                AbstractGenericAttribute<?> attribute = helper.getGenericAttribute(entry.getKey(), entry.getValue());
                object.getValue().add(new AbstractGenericAttributeProperty(attribute));
            }
        }
    }

    @Override
    public void writeObject(GenericAttributeSet object, ObjectNode node, CityJSONSerializerHelper helper) throws CityJSONSerializeException, CityJSONWriteException {
        if (object.getName() != null && object.isSetValue()) {
            Map<String, List<JsonNode>> values = new LinkedHashMap<>();
            for (AbstractGenericAttributeProperty property : object.getValue()) {
                ObjectNode attribute = helper.getObject(property.getObject());
                if (attribute != null) {
                    for (Map.Entry<String, JsonNode> entry : attribute.properties()) {
                        values.computeIfAbsent(entry.getKey(), k -> new ArrayList<>()).add(entry.getValue());
                    }
                }
            }

            if (values.size() == 1 && values.containsKey(ARRAY_ITEM_NAME)) {
                node.putArray(object.getName()).addAll(values.get(ARRAY_ITEM_NAME));
            } else {
                ObjectNode attributes = node.putObject(object.getName());
                for (Map.Entry<String, List<JsonNode>> entry : values.entrySet()) {
                    if (entry.getValue().size() == 1) {
                        attributes.set(entry.getKey(), entry.getValue().get(0));
                    } else {
                        attributes.putArray(entry.getKey()).addAll(entry.getValue());
                    }
                }
            }

            registerType(object.getName(), GenericAttributeType.GENERIC_ATTRIBUTE_SET, helper);
        }
    }
}
