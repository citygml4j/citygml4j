/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.xml.adapter;

import org.citygml4j.core.model.core.AbstractGenericAttribute;
import org.citygml4j.core.model.core.AbstractGenericAttributeProperty;
import org.citygml4j.core.model.core.AbstractSpace;
import org.citygml4j.core.model.core.StandardObjectClassifier;
import org.citygml4j.core.model.generics.CodeAttribute;
import org.citygml4j.core.model.generics.DoubleAttribute;
import org.citygml4j.core.model.generics.GenericAttributeSet;
import org.citygml4j.core.model.generics.MeasureAttribute;
import org.citygml4j.core.util.CityGMLConstants;
import org.citygml4j.xml.adapter.generics.CodeAttributeAdapter;
import org.xmlobjects.copy.Copier;
import org.xmlobjects.copy.CopierBuilder;
import org.xmlobjects.gml.adapter.basictypes.CodeAdapter;
import org.xmlobjects.gml.adapter.geometry.aggregates.MultiCurvePropertyAdapter;
import org.xmlobjects.gml.adapter.geometry.aggregates.MultiSurfacePropertyAdapter;
import org.xmlobjects.gml.adapter.geometry.primitives.PointPropertyAdapter;
import org.xmlobjects.gml.adapter.geometry.primitives.SolidPropertyAdapter;
import org.xmlobjects.gml.model.basictypes.Code;
import org.xmlobjects.serializer.ObjectSerializeException;
import org.xmlobjects.stream.XMLWriteException;
import org.xmlobjects.stream.XMLWriter;
import org.xmlobjects.xml.Element;
import org.xmlobjects.xml.Namespaces;

import java.util.ArrayList;
import java.util.List;

public class CityGMLSerializerHelper {
    private static final Copier COPIER = CopierBuilder.newCopier();

    public static String getBridgeNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_2_0_BRIDGE_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_BRIDGE_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_BRIDGE_NAMESPACE;
    }

    public static String getBuildingNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_1_0_BUILDING_NAMESPACE))
            return CityGMLConstants.CITYGML_1_0_BUILDING_NAMESPACE;
        else if (namespaces.contains(CityGMLConstants.CITYGML_2_0_BUILDING_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_BUILDING_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_BUILDING_NAMESPACE;
    }

    public static String getCityFurnitureNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_1_0_CITYFURNITURE_NAMESPACE))
            return CityGMLConstants.CITYGML_1_0_CITYFURNITURE_NAMESPACE;
        else if (namespaces.contains(CityGMLConstants.CITYGML_2_0_CITYFURNITURE_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_CITYFURNITURE_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_CITYFURNITURE_NAMESPACE;
    }

    public static String getCityObjectGroupNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_1_0_CITYOBJECTGROUP_NAMESPACE))
            return CityGMLConstants.CITYGML_1_0_CITYOBJECTGROUP_NAMESPACE;
        else if (namespaces.contains(CityGMLConstants.CITYGML_2_0_CITYOBJECTGROUP_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_CITYOBJECTGROUP_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_CITYOBJECTGROUP_NAMESPACE;
    }

    public static String getLandUseNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_1_0_LANDUSE_NAMESPACE))
            return CityGMLConstants.CITYGML_1_0_LANDUSE_NAMESPACE;
        else if (namespaces.contains(CityGMLConstants.CITYGML_2_0_LANDUSE_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_LANDUSE_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_LANDUSE_NAMESPACE;
    }

    public static String getReliefNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_1_0_RELIEF_NAMESPACE))
            return CityGMLConstants.CITYGML_1_0_RELIEF_NAMESPACE;
        else if (namespaces.contains(CityGMLConstants.CITYGML_2_0_RELIEF_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_RELIEF_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_RELIEF_NAMESPACE;
    }

    public static String getTransportationNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_1_0_TRANSPORTATION_NAMESPACE))
            return CityGMLConstants.CITYGML_1_0_TRANSPORTATION_NAMESPACE;
        else if (namespaces.contains(CityGMLConstants.CITYGML_2_0_TRANSPORTATION_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_TRANSPORTATION_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_TRANSPORTATION_NAMESPACE;
    }

    public static String getTunnelNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_2_0_TUNNEL_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_TUNNEL_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_TUNNEL_NAMESPACE;
    }

    public static String getVegetationNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_1_0_VEGETATION_NAMESPACE))
            return CityGMLConstants.CITYGML_1_0_VEGETATION_NAMESPACE;
        else if (namespaces.contains(CityGMLConstants.CITYGML_2_0_VEGETATION_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_VEGETATION_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_VEGETATION_NAMESPACE;
    }

    public static String getWaterBodyNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_1_0_WATERBODY_NAMESPACE))
            return CityGMLConstants.CITYGML_1_0_WATERBODY_NAMESPACE;
        else if (namespaces.contains(CityGMLConstants.CITYGML_2_0_WATERBODY_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_WATERBODY_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_WATERBODY_NAMESPACE;
    }

    public static String getGenericsNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_1_0_GENERICS_NAMESPACE))
            return CityGMLConstants.CITYGML_1_0_GENERICS_NAMESPACE;
        else if (namespaces.contains(CityGMLConstants.CITYGML_2_0_GENERICS_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_GENERICS_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_GENERICS_NAMESPACE;
    }

    public static String getAppearanceNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_1_0_APPEARANCE_NAMESPACE))
            return CityGMLConstants.CITYGML_1_0_APPEARANCE_NAMESPACE;
        else if (namespaces.contains(CityGMLConstants.CITYGML_2_0_APPEARANCE_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_APPEARANCE_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_APPEARANCE_NAMESPACE;
    }

    public static String getCoreNamespace(Namespaces namespaces) {
        if (namespaces.contains(CityGMLConstants.CITYGML_1_0_CORE_NAMESPACE))
            return CityGMLConstants.CITYGML_1_0_CORE_NAMESPACE;
        else if (namespaces.contains(CityGMLConstants.CITYGML_2_0_CORE_NAMESPACE))
            return CityGMLConstants.CITYGML_2_0_CORE_NAMESPACE;
        else
            return CityGMLConstants.CITYGML_3_0_CORE_NAMESPACE;
    }

    public static void writeStandardObjectClassifier(StandardObjectClassifier object, String namespaceURI, Namespaces namespaces, XMLWriter writer) throws ObjectSerializeException, XMLWriteException {
        boolean isCityGML1 = namespaces.contains(CityGMLConstants.CITYGML_1_0_CORE_NAMESPACE);
        writeClassProperty(object, namespaceURI, isCityGML1, namespaces, writer);
        writeFunctionProperties(object, namespaceURI, isCityGML1, namespaces, writer);
        writeUsageProperties(object, namespaceURI, isCityGML1, namespaces, writer);
    }

    public static void writeClassProperty(StandardObjectClassifier object, String namespaceURI, boolean isCityGML1, Namespaces namespaces, XMLWriter writer) throws ObjectSerializeException, XMLWriteException {
        if (object.getClassifier() != null) {
            writeClassifierProperty("class", object.getClassifier(), namespaceURI, isCityGML1, namespaces, writer);
        }
    }

    public static void writeFunctionProperties(StandardObjectClassifier object, String namespaceURI, boolean isCityGML1, Namespaces namespaces, XMLWriter writer) throws ObjectSerializeException, XMLWriteException {
        if (object.isSetFunctions()) {
            for (Code function : object.getFunctions()) {
                writeClassifierProperty("function", function, namespaceURI, isCityGML1, namespaces, writer);
            }
        }
    }

    public static void writeUsageProperties(StandardObjectClassifier object, String namespaceURI, boolean isCityGML1, Namespaces namespaces, XMLWriter writer) throws ObjectSerializeException, XMLWriteException {
        if (object.isSetUsages()) {
            for (Code usage : object.getUsages()) {
                writeClassifierProperty("usage", usage, namespaceURI, isCityGML1, namespaces, writer);
            }
        }
    }

    private static void writeClassifierProperty(String name, Code value, String namespaceURI, boolean isCityGML1, Namespaces namespaces, XMLWriter writer) throws ObjectSerializeException, XMLWriteException {
        Element element = Element.of(namespaceURI, name);
        if (isCityGML1) {
            writer.writeElement(element.addTextContent(value.getValue()));
        } else {
            writer.writeElementUsingSerializer(element, value, CodeAdapter.class, namespaces);
        }
    }

    public static boolean writeDefaultGeometry(AbstractSpace object, int lod, String propertyName, String namespaceURI, Namespaces namespaces, XMLWriter writer) throws ObjectSerializeException, XMLWriteException {
        if (object.getSolid(lod) != null) {
            writer.writeElementUsingSerializer(Element.of(namespaceURI, propertyName), object.getSolid(lod), SolidPropertyAdapter.class, namespaces);
            return true;
        } else if (object.getMultiSurface(lod) != null) {
            writer.writeElementUsingSerializer(Element.of(namespaceURI, propertyName), object.getMultiSurface(lod), MultiSurfacePropertyAdapter.class, namespaces);
            return true;
        } else if (object.getMultiCurve(lod) != null) {
            writer.writeElementUsingSerializer(Element.of(namespaceURI, propertyName), object.getMultiCurve(lod), MultiCurvePropertyAdapter.class, namespaces);
            return true;
        } else if (lod == 0 && object.getLod0Point() != null) {
            writer.writeElementUsingSerializer(Element.of(namespaceURI, propertyName), object.getLod0Point(), PointPropertyAdapter.class, namespaces);
            return true;
        }

        return false;
    }

    public static void writeGenericAttribute(AbstractGenericAttribute<?> attribute, Namespaces namespaces, XMLWriter writer) throws ObjectSerializeException, XMLWriteException {
        String genericsNamespace = getGenericsNamespace(namespaces);
        boolean isCityGML1 = CityGMLConstants.CITYGML_1_0_GENERICS_NAMESPACE.equals(genericsNamespace);

        if (attribute instanceof CodeAttribute codeAttribute) {
            writer.writeObjectUsingSerializer(codeAttribute, CodeAttributeAdapter.class, namespaces);
        } else if (isCityGML1 && attribute instanceof MeasureAttribute measureAttribute) {
            Double value = measureAttribute.isSetValue() ? measureAttribute.getValue().getValue() : null;
            writer.writeObject(new DoubleAttribute(measureAttribute.getName(), value), namespaces);
        } else if (isCityGML1 && attribute instanceof GenericAttributeSet attributeSet) {
            writeGenericAttributeSetMembers(attributeSet, namespaces, writer);
        } else {
            writer.writeObject(attribute, namespaces);
        }
    }

    private static void writeGenericAttributeSetMembers(GenericAttributeSet attributeSet, Namespaces namespaces, XMLWriter writer) throws ObjectSerializeException, XMLWriteException {
        if (attributeSet.isSetValue()) {
            List<AbstractGenericAttribute<?>> members = new ArrayList<>();
            for (AbstractGenericAttributeProperty property : attributeSet.getValue()) {
                if (property.getObject() != null) {
                    members.add(property.getObject());
                }
            }

            // the members of a set created from a JSON array are all named "value"
            boolean isArray = attributeSet.getName() != null
                    && members.stream().allMatch(member -> "value".equals(member.getName()));
            for (AbstractGenericAttribute<?> member : members) {
                if (isArray) {
                    member = COPIER.shallowCopy(member);
                    member.setName(attributeSet.getName());
                }

                writeGenericAttribute(member, namespaces, writer);
            }
        }
    }
}
