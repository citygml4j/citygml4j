/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.core.model.core;

import org.citygml4j.core.model.CityGMLObject;
import org.citygml4j.core.model.ade.ADEObject;
import org.citygml4j.core.model.ade.ADEProperty;
import org.citygml4j.core.model.common.GeometryInfo;
import org.citygml4j.core.model.deprecated.DeprecatedProperties;
import org.citygml4j.core.model.deprecated.core.DeprecatedPropertiesOfAbstractFeature;
import org.citygml4j.core.visitor.ObjectWalker;
import org.citygml4j.core.visitor.VisitableObject;
import org.xmlobjects.gml.model.base.AbstractInlineOrByReferenceProperty;
import org.xmlobjects.gml.model.geometry.Envelope;
import org.xmlobjects.gml.util.EnvelopeOptions;
import org.xmlobjects.model.ChildList;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public abstract class AbstractFeature extends org.xmlobjects.gml.model.feature.AbstractFeature implements CityGMLObject, VisitableObject {
    private DeprecatedPropertiesOfAbstractFeature deprecatedProperties;
    private List<ADEProperty> adeProperties;

    public DeprecatedPropertiesOfAbstractFeature getDeprecatedProperties() {
        return getDeprecatedProperties(DeprecatedPropertiesOfAbstractFeature.class);
    }

    protected <T extends DeprecatedProperties> T getDeprecatedProperties(Class<T> type) {
        if (!type.isInstance(deprecatedProperties)) {
            deprecatedProperties = asChild(createDeprecatedProperties());
        }

        return type.cast(deprecatedProperties);
    }

    public boolean hasDeprecatedProperties() {
        return deprecatedProperties != null;
    }

    protected DeprecatedPropertiesOfAbstractFeature createDeprecatedProperties() {
        return new DeprecatedPropertiesOfAbstractFeature();
    }

    public boolean hasADEProperties() {
        return adeProperties != null && !adeProperties.isEmpty();
    }

    public boolean isValidADEProperty(ADEProperty adeProperty) {
        return adeProperty != null && adeProperty.getTargetType().isInstance(this);
    }

    public List<ADEProperty> getADEProperties() {
        if (adeProperties == null) {
            adeProperties = new ChildList<>(this);
        }

        return adeProperties;
    }

    public <T extends ADEProperty> List<T> getADEProperties(Class<T> type) {
        return hasADEProperties() ?
                adeProperties.stream().filter(type::isInstance).map(type::cast).collect(Collectors.toList()) :
                Collections.emptyList();
    }

    public void setADEProperties(List<ADEProperty> adeProperties) {
        this.adeProperties = asChild(adeProperties);
        if (this.adeProperties != null) {
            this.adeProperties.removeIf(adeProperty -> !isValidADEProperty(adeProperty));
        }
    }

    public void addADEProperty(ADEProperty property) {
        if (isValidADEProperty(property)) {
            getADEProperties().add(property);
        }
    }

    @Override
    protected void updateEnvelope(Envelope envelope, EnvelopeOptions options) {
        if (this instanceof ADEObject && !ADEEnvelopeBuilder.HAS_UPDATE_ENVELOPE.get(getClass())) {
            ADEEnvelopeBuilder.updateEnvelope(this, envelope, options,
                    Collections.newSetFromMap(new IdentityHashMap<>()));
        }

        if (adeProperties != null) {
            for (ADEProperty property : adeProperties) {
                updateEnvelope(property, envelope, options);
            }
        }
    }

    protected final void updateEnvelope(ADEProperty property, Envelope envelope, EnvelopeOptions options) {
        ADEEnvelopeBuilder.updateEnvelope(property, envelope, options, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    public final GeometryInfo getGeometryInfo() {
        return getGeometryInfo(false);
    }

    public final GeometryInfo getGeometryInfo(boolean includeNestedFeatures) {
        GeometryInfo geometryInfo = new GeometryInfo();
        if (!includeNestedFeatures) {
            updateGeometryInfo(geometryInfo);
        } else {
            Set<AbstractFeature> visited = Collections.newSetFromMap(new IdentityHashMap<>());
            visited.add(this);

            accept(new ObjectWalker() {
                @Override
                public void visit(AbstractFeature feature) {
                    feature.updateGeometryInfo(geometryInfo);
                }

                @Override
                public void visit(AbstractInlineOrByReferenceProperty<?> property) {
                    if (property.getObject() instanceof AbstractFeature feature) {
                        if (visited.add(feature)) {
                            visitObject(feature);
                        }
                    } else {
                        super.visit(property);
                    }
                }
            });
        }

        return geometryInfo;
    }

    protected void updateGeometryInfo(GeometryInfo geometryInfo) {
        if (this instanceof ADEObject && !ADEGeometryInfoBuilder.HAS_UPDATE_GEOMETRY_INFO.get(getClass())) {
            ADEGeometryInfoBuilder.updateGeometryInfo(this, geometryInfo);
        }

        if (adeProperties != null) {
            for (ADEProperty property : adeProperties) {
                updateGeometryInfo(property, geometryInfo);
            }
        }
    }

    protected final void updateGeometryInfo(ADEProperty property, GeometryInfo geometryInfo) {
        if (ADEGeometryInfoBuilder.HAS_UPDATE_GEOMETRY_INFO.get(property.getClass())) {
            property.updateGeometryInfo(geometryInfo);
        } else {
            ADEGeometryInfoBuilder.updateGeometryInfo(property, geometryInfo);
        }
    }
}
