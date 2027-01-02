/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.util;

import org.xmlobjects.gml.model.basictypes.Code;
import org.xmlobjects.gml.model.basictypes.DoubleOrNilReason;
import org.xmlobjects.gml.model.basictypes.MeasureOrNilReasonList;
import org.xmlobjects.gml.model.basictypes.NilReasonEnumeration;
import org.xmlobjects.gml.model.measures.Length;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class AttributeConverter {

    private AttributeConverter() {
    }

    public static <T> Function<JsonNode, T> ofString(Function<String, T> converter) {
        return node -> node.isString() ? converter.apply(node.asString()) : null;
    }

    public static String toString(JsonNode node) {
        return node.isString() ? node.asString() : null;
    }

    public static Integer toInteger(JsonNode node) {
        return node.isInt() ? node.asInt() : null;
    }

    public static Double toDouble(JsonNode node) {
        return node.isNumber() ? node.asDouble() : null;
    }

    public static Boolean toBoolean(JsonNode node) {
        return node.isBoolean() ? node.asBoolean() : null;
    }

    public static Code toCode(JsonNode node) {
        return node.isString() || node.isNumber() ? new Code(node.asString()) : null;
    }

    public static List<Code> toCodes(JsonNode node) {
        List<Code> codes = new ArrayList<>();
        for (JsonNode value : node.isArray() ? node : List.of(node)) {
            Code code = toCode(value);
            if (code != null) {
                codes.add(code);
            } else if (!value.isNull()) {
                return null;
            }
        }

        return codes;
    }

    public static Length toLength(JsonNode node) {
        JsonNode value = getMeasureValue(node);
        return value.isNumber() ? new Length(value.asDouble(), getUom(node)) : null;
    }

    public static MeasureOrNilReasonList toLengths(JsonNode node) {
        JsonNode values = getMeasureValue(node);
        if (!values.isArray()) {
            return null;
        }

        MeasureOrNilReasonList measures = new MeasureOrNilReasonList();
        for (JsonNode value : values) {
            if (value.isNumber()) {
                measures.getValue().add(new DoubleOrNilReason(value.asDouble()));
            } else if (value.isNull()) {
                measures.getValue().add(new DoubleOrNilReason(NilReasonEnumeration.MISSING));
            } else {
                return null;
            }
        }

        measures.setUom(getUom(node));
        return measures;
    }

    public static boolean isMeasure(JsonNode node) {
        return hasOnlyValueAnd("uom", node);
    }

    public static boolean isCode(JsonNode node) {
        return hasOnlyValueAnd("codeSpace", node);
    }

    private static boolean hasOnlyValueAnd(String name, JsonNode node) {
        return node.size() == 2 && node.has("value") && node.path(name).isString();
    }

    private static JsonNode getMeasureValue(JsonNode node) {
        return isMeasure(node) ? node.path("value") : node;
    }

    private static String getUom(JsonNode node) {
        return isMeasure(node) ? node.path("uom").asString() : "m";
    }
}
