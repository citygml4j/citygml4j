/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.core;

import org.citygml4j.cityjson.adapter.Fields;
import org.citygml4j.cityjson.builder.CityJSONBuildException;
import org.citygml4j.cityjson.builder.JsonObjectBuilder;
import org.citygml4j.cityjson.reader.Attributes;
import org.citygml4j.cityjson.reader.CityJSONBuilderHelper;
import org.citygml4j.cityjson.reader.CityJSONReadException;
import org.citygml4j.cityjson.serializer.CityJSONSerializeException;
import org.citygml4j.cityjson.serializer.JsonObjectSerializer;
import org.citygml4j.cityjson.util.AttributeConverter;
import org.citygml4j.cityjson.util.CityJSONConstants;
import org.citygml4j.cityjson.writer.CityJSONSerializerHelper;
import org.citygml4j.cityjson.writer.CityJSONWriteException;
import org.citygml4j.core.model.ade.ADEProperty;
import org.citygml4j.core.model.common.TopLevelFeature;
import org.citygml4j.core.model.core.*;
import org.xmlobjects.gml.model.basictypes.Code;
import org.xmlobjects.gml.model.basictypes.CodeWithAuthority;
import org.xmlobjects.gml.model.deprecated.StringOrRef;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

public abstract class AbstractSemanticObjectAdapter<T extends AbstractSpaceBoundary> implements JsonObjectBuilder<T>, JsonObjectSerializer<T> {

    @Override
    public void buildObject(T object, Attributes attributes, JsonNode node, Object parent, CityJSONBuilderHelper helper) throws CityJSONBuildException, CityJSONReadException {
        attributes.consume("id", AttributeConverter::toString)
                .ifPresent(object::setId);

        attributes.consume("identifier", AttributeConverter::toString)
                .ifPresent(identifier -> object.setIdentifier(new CodeWithAuthority(identifier,
                        helper.getProperties().getOrDefault(CityJSONConstants.IDENTIFIER_CODE_SPACE, String.class, () -> ""))));

        attributes.consume("description", AttributeConverter::toString)
                .ifPresent(description -> object.setDescription(new StringOrRef(description)));

        attributes.consume("name", AttributeConverter::toCodes)
                .ifPresent(names -> object.getNames().addAll(names));

        attributes.consume("relativeToTerrain", AttributeConverter.ofString(RelativeToTerrain::fromValue))
                .ifPresent(object::setRelativeToTerrain);

        attributes.consume("relativeToWater", AttributeConverter.ofString(RelativeToWater::fromValue))
                .ifPresent(object::setRelativeToWater);
    }

    @SuppressWarnings("unchecked")
    @Override
    public void writeObject(T object, ObjectNode node, CityJSONSerializerHelper helper) throws CityJSONSerializeException, CityJSONWriteException {
        ObjectNode attributes = isTopLevelObject(object) ?
                helper.getOrPutObject(Fields.ATTRIBUTES, node) :
                node;

        if (object.getId() != null) {
            attributes.put("id", object.getId());
        }

        if (object.getIdentifier() != null && object.getIdentifier().getValue() != null) {
            attributes.put("identifier", object.getIdentifier().getValue());
        }

        if (object.getDescription() != null && object.getDescription().getValue() != null) {
            attributes.put("description", object.getDescription().getValue());
        }

        if (object.isSetNames()) {
            for (Code name : object.getNames()) {
                if (name.getValue() != null) {
                    attributes.put("name", name.getValue());
                    break;
                }
            }
        }

        if (object.getRelativeToTerrain() != null) {
            attributes.put("relativeToTerrain", object.getRelativeToTerrain().toValue());
        }

        if (object.getRelativeToWater() != null) {
            attributes.put("relativeToWater", object.getRelativeToWater().toValue());
        }

        if (object.isSetGenericAttributes()) {
            for (AbstractGenericAttributeProperty property : object.getGenericAttributes()) {
                // skip attributes with name "type" to avoid replacing the CityJSON "type" attribute
                if (property.getObject() != null && !Fields.TYPE.equals(property.getObject().getName())) {
                    JsonObjectSerializer<?> serializer = helper.getContext().getSerializer(property.getObject().getClass(), helper.getVersion());
                    if (serializer != null) {
                        ((JsonObjectSerializer<AbstractGenericAttribute<?>>) serializer).writeObject(property.getObject(), attributes, helper);
                    }
                }
            }
        }

        if (object.hasADEProperties()) {
            for (ADEProperty property : object.getADEProperties()) {
                helper.addADEProperty(property, attributes);
            }
        }
    }

    protected final boolean isTopLevelObject(T object) {
        return object instanceof TopLevelFeature
                && !(object.getParent() instanceof AbstractSpaceBoundaryProperty);
    }
}
