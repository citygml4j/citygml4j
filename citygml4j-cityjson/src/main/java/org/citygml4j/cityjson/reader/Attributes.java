/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.reader;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.MissingNode;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public class Attributes {
    private final Map<String, JsonNode> attributes = new LinkedHashMap<>();

    Attributes() {
    }

    public boolean isEmpty() {
        return attributes.isEmpty();
    }

    public void add(String name, JsonNode value) {
        attributes.put(name, value);
    }

    public boolean contains(String name) {
        return attributes.containsKey(name);
    }

    public JsonNode consume(String name) {
        JsonNode value = attributes.remove(name);
        return value != null ? value : MissingNode.getInstance();
    }

    public <T> Optional<T> consume(String name, Function<JsonNode, T> converter) {
        JsonNode value = attributes.get(name);
        if (value == null) {
            return Optional.empty();
        }

        T result = value.isNull() ? null : converter.apply(value);
        if (result != null || value.isNull()) {
            attributes.remove(name);
        }

        return Optional.ofNullable(result);
    }

    public Map.Entry<String, JsonNode> consumeNext() {
        if (!attributes.isEmpty()) {
            Iterator<Map.Entry<String, JsonNode>> iterator = attributes.entrySet().iterator();
            if (iterator.hasNext()) {
                Map.Entry<String, JsonNode> next = iterator.next();
                iterator.remove();
                return next;
            }
        }

        return null;
    }
}
