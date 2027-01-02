/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.adapter.vegetation;

import org.citygml4j.cityjson.adapter.Fields;
import org.citygml4j.cityjson.annotation.CityJSONElement;
import org.citygml4j.cityjson.annotation.CityJSONElements;
import org.citygml4j.cityjson.builder.CityJSONBuildException;
import org.citygml4j.cityjson.model.CityJSONVersion;
import org.citygml4j.cityjson.reader.Attributes;
import org.citygml4j.cityjson.reader.CityJSONBuilderHelper;
import org.citygml4j.cityjson.reader.CityJSONReadException;
import org.citygml4j.cityjson.serializer.CityJSONSerializeException;
import org.citygml4j.cityjson.util.AttributeConverter;
import org.citygml4j.cityjson.util.CityJSONConstants;
import org.citygml4j.cityjson.writer.CityJSONSerializerHelper;
import org.citygml4j.cityjson.writer.CityJSONWriteException;
import org.citygml4j.core.model.vegetation.SolitaryVegetationObject;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

@CityJSONElements({
        @CityJSONElement(name = "SolitaryVegetationObject", schema = CityJSONConstants.CORE_SCHEMA, version = CityJSONVersion.v2_0),
        @CityJSONElement(name = "SolitaryVegetationObject", schema = CityJSONConstants.CORE_SCHEMA, version = CityJSONVersion.v1_1),
        @CityJSONElement(name = "SolitaryVegetationObject", schema = CityJSONConstants.CORE_SCHEMA, version = CityJSONVersion.v1_0)
})
public class SolitaryVegetationObjectAdapter extends AbstractVegetationObjectAdapter<SolitaryVegetationObject> {

    @Override
    public SolitaryVegetationObject createObject(JsonNode node, Object parent) throws CityJSONBuildException {
        return new SolitaryVegetationObject();
    }

    @Override
    public void buildObject(SolitaryVegetationObject object, Attributes attributes, JsonNode node, Object parent, CityJSONBuilderHelper helper) throws CityJSONBuildException, CityJSONReadException {
        super.buildObject(object, attributes, node, parent, helper);

        helper.buildStandardObjectClassifier(object, attributes);

        attributes.consume("species", AttributeConverter::toCode)
                .ifPresent(object::setSpecies);

        attributes.consume("height", AttributeConverter::toLength)
                .ifPresent(object::setHeight);

        attributes.consume("trunkDiameter", AttributeConverter::toLength)
                .ifPresent(object::setTrunkDiameter);

        attributes.consume("crownDiameter", AttributeConverter::toLength)
                .ifPresent(object::setCrownDiameter);

        attributes.consume("rootBallDiameter", AttributeConverter::toLength)
                .ifPresent(object::setRootBallDiameter);

        attributes.consume("maxRootBallDepth", AttributeConverter::toLength)
                .ifPresent(object::setMaxRootBallDepth);
    }

    @Override
    public String createType(SolitaryVegetationObject object, CityJSONVersion version) throws CityJSONSerializeException {
        return "SolitaryVegetationObject";
    }

    @Override
    public void writeObject(SolitaryVegetationObject object, ObjectNode node, CityJSONSerializerHelper helper) throws CityJSONSerializeException, CityJSONWriteException {
        super.writeObject(object, node, helper);
        ObjectNode attributes = helper.getOrPutObject(Fields.ATTRIBUTES, node);

        helper.writeStandardObjectClassifier(object, attributes);

        if (object.getSpecies() != null && object.getSpecies().getValue() != null) {
            attributes.put("species", object.getSpecies().getValue());
        }

        if (object.getHeight() != null && object.getHeight().getValue() != null) {
            attributes.put("height", object.getHeight().getValue());
        }

        if (object.getTrunkDiameter() != null && object.getTrunkDiameter().getValue() != null) {
            attributes.put("trunkDiameter", object.getTrunkDiameter().getValue());
        }

        if (object.getCrownDiameter() != null && object.getCrownDiameter().getValue() != null) {
            attributes.put("crownDiameter", object.getCrownDiameter().getValue());
        }

        if (object.getRootBallDiameter() != null && object.getRootBallDiameter().getValue() != null) {
            attributes.put("rootBallDiameter", object.getRootBallDiameter().getValue());
        }

        if (object.getMaxRootBallDepth() != null && object.getMaxRootBallDepth().getValue() != null) {
            attributes.put("maxRootBallDepth", object.getMaxRootBallDepth().getValue());
        }
    }
}
