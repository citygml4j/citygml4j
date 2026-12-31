/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.cityjson.writer;

import org.citygml4j.core.model.appearance.Appearance;
import org.citygml4j.core.model.cityobjectgroup.CityObjectGroup;
import org.citygml4j.core.model.core.AbstractFeature;
import org.citygml4j.core.util.reference.Referees;
import org.citygml4j.core.visitor.ObjectWalker;
import org.xmlobjects.gml.model.base.AbstractGML;
import org.xmlobjects.gml.model.base.AbstractInlineOrByReferenceProperty;
import org.xmlobjects.gml.model.base.AbstractReference;
import org.xmlobjects.gml.model.base.ResolvableAssociation;
import org.xmlobjects.gml.model.geometry.AbstractGeometry;
import org.xmlobjects.gml.visitor.Visitable;

import java.util.*;
import java.util.function.Consumer;

public class ReferenceResolver {
    private final List<CityObjectGroup> groups = new ArrayList<>();
    private final List<AbstractGeometry> templates = new ArrayList<>();
    private final Map<String, List<ResolvableAssociation<?>>> globalProperties = new HashMap<>();

    ReferenceResolver() {
    }

    List<CityObjectGroup> getCityObjectGroups() {
        return groups;
    }

    void add(CityObjectGroup group) {
        groups.add(group);
        populateProperties(group, globalProperties);
    }

    List<AbstractGeometry> getTemplateGeometries() {
        return templates;
    }

    void consumeAndRemoveTemplateGeometries(Consumer<AbstractGeometry> consumer) {
        Iterator<AbstractGeometry> iterator = templates.iterator();
        while (iterator.hasNext()) {
            AbstractGeometry template = iterator.next();
            consumer.accept(template);
            removeProperties(template);
            iterator.remove();
        }
    }

    void add(AbstractGeometry geometry) {
        if (geometry.getId() != null) {
            templates.add(geometry);
        }
    }

    void add(Appearance appearance) {
        populateProperties(appearance, globalProperties);
    }

    void initialize() {
        templates.forEach(this::resolveReferences);
    }

    void resolveReferences(Visitable visitable) {
        List<AbstractGML> objects = new ArrayList<>();
        Map<String, List<ResolvableAssociation<?>>> properties = new HashMap<>();
        populateProperties(visitable, objects, properties);

        objects.forEach(object -> {
            resolveReferences(object, properties);
            resolveReferences(object, globalProperties);
        });

        templates.forEach(template -> resolveReferences(template, properties));
    }

    private void resolveReferences(AbstractGML object, Map<String, List<ResolvableAssociation<?>>> properties) {
        List<ResolvableAssociation<?>> candidates = properties.get(object.getId());
        if (candidates != null) {
            for (ResolvableAssociation<?> candidate : candidates) {
                object.getLocalProperties()
                        .getOrSet(Referees.PROPERTY_NAME, Referees.class, Referees::new)
                        .add(candidate.getParent());

                if (properties != globalProperties) {
                    candidate.setReferencedObjectIfValid(object, false);
                }
            }
        }
    }

    private void populateProperties(AbstractFeature feature, Map<String, List<ResolvableAssociation<?>>> properties) {
        populateProperties(feature, null, properties);
    }

    private void populateProperties(Visitable visitable, List<AbstractGML> objects, Map<String, List<ResolvableAssociation<?>>> properties) {
        var walker = new ObjectWalker() {
            private final Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());
            private final Deque<Object> referencedObjects = new ArrayDeque<>();

            void walk(Visitable visitable) {
                visited.add(visitable);
                visit(visitable);

                // walk referenced objects one after the other to avoid deep recursion
                while (!referencedObjects.isEmpty()) {
                    Object object = referencedObjects.remove();
                    if (visited.add(object)) {
                        visitObject(object);
                    }
                }
            }

            @Override
            public void visit(AbstractGML object) {
                if (objects != null && object.getId() != null) {
                    objects.add(object);
                }
            }

            @Override
            public void visit(AbstractInlineOrByReferenceProperty<?> property) {
                add(property, property.getHref());
                if (property.isSetInlineObject()) {
                    if (visited.add(property.getObject())) {
                        super.visit(property);
                    }
                } else if (property.getObject() != null) {
                    referencedObjects.add(property.getObject());
                }
            }

            @Override
            public void visit(AbstractReference<?> reference) {
                add(reference, reference.getHref());
            }

            private void add(ResolvableAssociation<?> association, String reference) {
                if (reference != null && AbstractGML.class.isAssignableFrom(association.getTargetType())) {
                    int index = reference.lastIndexOf("#");
                    properties.computeIfAbsent(index != -1 ? reference.substring(index + 1) : reference,
                            v -> new ArrayList<>()).add(association);
                }
            }
        };

        walker.walk(visitable);
    }

    private void removeProperties(AbstractGeometry template) {
        template.accept(new ObjectWalker() {
            @Override
            public void visit(AbstractGML object) {
                if (object.getId() != null) {
                    globalProperties.remove(object.getId());
                }
            }
        });
    }

    void clear() {
        groups.clear();
        templates.clear();
        globalProperties.clear();
    }
}
