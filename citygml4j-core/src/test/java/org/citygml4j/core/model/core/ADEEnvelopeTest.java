/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.core.model.core;

import org.citygml4j.core.model.ade.ADEObject;
import org.citygml4j.core.model.ade.ADEProperty;
import org.citygml4j.core.model.construction.WallSurface;
import org.citygml4j.core.visitor.ObjectVisitor;
import org.junit.jupiter.api.Test;
import org.xmlobjects.gml.model.base.AbstractGML;
import org.xmlobjects.gml.model.base.AbstractProperty;
import org.xmlobjects.gml.model.geometry.DirectPosition;
import org.xmlobjects.gml.model.geometry.DirectPositionList;
import org.xmlobjects.gml.model.geometry.Envelope;
import org.xmlobjects.gml.model.geometry.GeometryProperty;
import org.xmlobjects.gml.model.geometry.aggregates.MultiCurve;
import org.xmlobjects.gml.model.geometry.aggregates.MultiCurveProperty;
import org.xmlobjects.gml.model.geometry.primitives.CurveProperty;
import org.xmlobjects.gml.model.geometry.primitives.LineString;
import org.xmlobjects.gml.model.geometry.primitives.Point;
import org.xmlobjects.gml.model.geometry.primitives.PointProperty;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

class ADEEnvelopeTest {

    public static class RelatedSurface extends ADEProperty {
        private final AbstractSpaceBoundaryProperty surface = new AbstractSpaceBoundaryProperty();

        @Override
        public Class<? extends AbstractFeature> getTargetType() {
            return WallSurface.class;
        }

        @Override
        public void accept(ObjectVisitor visitor) {
            visitor.visit((ADEObject) this);
        }
    }

    private WallSurface wall(double max) {
        LineString line = new LineString(new DirectPositionList(List.of(0.0, 0.0, 0.0, max, max, max)));
        line.setSrsDimension(3);
        MultiCurve curve = new MultiCurve();
        curve.getCurveMember().add(new CurveProperty(line));
        WallSurface wall = new WallSurface();
        wall.setLod0MultiCurve(new MultiCurveProperty(curve));
        return wall;
    }

    private void assertMaximum(double expected, WallSurface wall) {
        Envelope envelope = null;
        try {
            envelope = wall.computeEnvelope();
        } catch (RuntimeException | StackOverflowError e) {
            fail("Failed to compute the envelope.", e);
        }

        assertEquals(List.of(expected, expected, expected), envelope.getUpperCorner().toCoordinateList3D());
    }

    @Test
    void containsInlineFeaturesOfADEProperties() {
        RelatedSurface property = new RelatedSurface();
        property.surface.setInlineObject(wall(2));
        WallSurface wall = wall(1);
        wall.addADEProperty(property);
        assertMaximum(2, wall);
    }

    @Test
    void doesNotContainReferencedFeaturesOfADEProperties() {
        WallSurface first = wall(1);
        WallSurface second = wall(2);
        RelatedSurface toSecond = new RelatedSurface();
        toSecond.surface.setReferencedObject(second);
        first.addADEProperty(toSecond);
        RelatedSurface toFirst = new RelatedSurface();
        toFirst.surface.setReferencedObject(first);
        second.addADEProperty(toFirst);

        assertMaximum(1, first);
        assertMaximum(2, second);
    }

    public static class Node extends AbstractGML implements ADEObject {
        private AbstractSpaceBoundaryProperty member;

        @Override
        public void accept(ObjectVisitor visitor) {
            visitor.visit((ADEObject) this);
        }
    }

    public static class NodeProperty extends AbstractProperty<Node> {
        @Override
        public Class<Node> getTargetType() {
            return Node.class;
        }
    }

    public static class RelatedNode extends ADEProperty {
        private final NodeProperty node = new NodeProperty();
        private final MultiCurveProperty geometry = new MultiCurveProperty();
        private final ImplicitGeometryProperty implicitGeometry = new ImplicitGeometryProperty();

        @Override
        public Class<? extends AbstractFeature> getTargetType() {
            return WallSurface.class;
        }

        @Override
        public void accept(ObjectVisitor visitor) {
            visitor.visit((ADEObject) this);
        }
    }

    @Test
    void doesNotFollowReferencesToADEObjectsContainingTheFeature() {
        WallSurface inner = wall(2);
        Node node = new Node();
        node.member = new AbstractSpaceBoundaryProperty(inner);

        RelatedNode toNode = new RelatedNode();
        toNode.node.setInlineObject(node);
        WallSurface outer = wall(1);
        outer.addADEProperty(toNode);

        RelatedNode back = new RelatedNode();
        back.node.setReferencedObject(node);
        inner.addADEProperty(back);

        assertMaximum(2, outer);
        assertMaximum(2, inner);
    }

    @Test
    void containsImplicitGeometriesOfADEProperties() {
        for (boolean inline : new boolean[]{true, false}) {
            ImplicitGeometry implicitGeometry = new ImplicitGeometry();
            implicitGeometry.setRelativeGeometry(new GeometryProperty<>(wall(2).getLod0MultiCurve().getObject()));
            implicitGeometry.setReferencePoint(new PointProperty(new Point(new DirectPosition(3.0, 3.0, 3.0))));
            implicitGeometry.setTransformationMatrix(TransformationMatrix4x4.ofRowMajor(List.of(
                    1.0, 0.0, 0.0, 0.0,
                    0.0, 1.0, 0.0, 0.0,
                    0.0, 0.0, 1.0, 0.0,
                    0.0, 0.0, 0.0, 1.0)));

            RelatedNode property = new RelatedNode();
            if (inline) {
                property.implicitGeometry.setInlineObject(implicitGeometry);
            } else {
                property.implicitGeometry.setReferencedObject(implicitGeometry);
            }

            WallSurface wall = wall(1);
            wall.addADEProperty(property);
            assertMaximum(5, wall);
        }
    }

    @Test
    void containsReferencedGeometriesOfADEProperties() {
        RelatedNode property = new RelatedNode();
        property.geometry.setReferencedObject(wall(2).getLod0MultiCurve().getObject());
        WallSurface wall = wall(1);
        wall.addADEProperty(property);
        assertMaximum(2, wall);
    }
}
