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
import org.citygml4j.core.model.core.AbstractFeature;
import org.xmlobjects.gml.model.basictypes.Code;
import org.xmlobjects.gml.model.basictypes.CodeWithAuthority;
import org.xmlobjects.gml.model.deprecated.StringOrRef;
import org.xmlobjects.gml.model.feature.BoundingShape;
import org.xmlobjects.gml.model.geometry.DirectPosition;
import org.xmlobjects.gml.model.geometry.Envelope;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

public abstract class AbstractFeatureAdapter<T extends AbstractFeature> implements JsonObjectBuilder<T>, JsonObjectSerializer<T> {

    @Override
    public void buildObject(T object, Attributes attributes, JsonNode node, Object parent, CityJSONBuilderHelper helper) throws CityJSONBuildException, CityJSONReadException {
        attributes.consume("identifier", AttributeConverter::toString)
                .ifPresent(identifier -> object.setIdentifier(new CodeWithAuthority(identifier,
                        helper.getProperties().getOrDefault(CityJSONConstants.IDENTIFIER_CODE_SPACE, String.class, () -> ""))));

        attributes.consume("description", AttributeConverter::toString)
                .ifPresent(description -> object.setDescription(new StringOrRef(description)));

        attributes.consume("name", AttributeConverter::toCodes)
                .ifPresent(names -> object.getNames().addAll(names));

        JsonNode extent = attributes.consume(Fields.GEOGRAPHICAL_EXTENT);
        if (extent.isArray() && extent.size() > 5) {
            Envelope envelope = new Envelope(
                    new DirectPosition(extent.get(0).asDouble(), extent.get(1).asDouble(), extent.get(2).asDouble()),
                    new DirectPosition(extent.get(3).asDouble(), extent.get(4).asDouble(), extent.get(5).asDouble()));
            envelope.setSrsDimension(3);
            object.setBoundedBy(new BoundingShape(envelope));
        }
    }

    @Override
    public void writeObject(T object, ObjectNode node, CityJSONSerializerHelper helper) throws CityJSONSerializeException, CityJSONWriteException {
        ObjectNode attributes = helper.getOrPutObject(Fields.ATTRIBUTES, node);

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

        if (object.getBoundedBy() != null && object.getBoundedBy().isSetEnvelope()) {
            ArrayNode geographicalExtent = helper.getOrPutArray(Fields.GEOGRAPHICAL_EXTENT, node);
            object.getBoundedBy().getEnvelope().toCoordinateList3D().forEach(geographicalExtent::add);
        }

        if (object.hasADEProperties()) {
            for (ADEProperty property : object.getADEProperties()) {
                helper.addADEProperty(property, node);
            }
        }
    }
}
