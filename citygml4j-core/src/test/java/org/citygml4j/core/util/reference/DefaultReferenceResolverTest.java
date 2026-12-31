/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.core.util.reference;

import org.citygml4j.core.model.ade.ADEObject;
import org.citygml4j.core.model.ade.ADEProperty;
import org.citygml4j.core.model.building.Building;
import org.citygml4j.core.model.construction.WallSurface;
import org.citygml4j.core.model.core.AbstractFeature;
import org.citygml4j.core.model.core.AbstractSpaceBoundaryProperty;
import org.citygml4j.core.visitor.ObjectVisitor;
import org.junit.jupiter.api.Test;
import org.xmlobjects.gml.visitor.Visitable;

import static org.junit.jupiter.api.Assertions.*;

class DefaultReferenceResolverTest {

    @Test
    void nullScopesGiveEmptyMap() {
        DefaultReferenceResolver resolver = DefaultReferenceResolver.newInstance();
        assertTrue(resolver.getObjectsById(Building.class, (Visitable[]) null).isEmpty());
        assertNotNull(resolver.getObjectsById((Visitable[]) null));
    }

    public static class RelatedSurface extends ADEProperty {
        private final AbstractSpaceBoundaryProperty surface;

        RelatedSurface(String reference) {
            surface = new AbstractSpaceBoundaryProperty(reference);
        }

        @Override
        public Class<? extends AbstractFeature> getTargetType() {
            return WallSurface.class;
        }

        @Override
        public void accept(ObjectVisitor visitor) {
            visitor.visit((ADEObject) this);
        }
    }

    private RelatedSurface addWall(Building building, String id, String relatedId) {
        RelatedSurface related = new RelatedSurface("#" + relatedId);
        WallSurface wall = new WallSurface();
        wall.setId(id);
        wall.addADEProperty(related);
        building.addBoundary(new AbstractSpaceBoundaryProperty(wall));
        return related;
    }

    @Test
    void resolvesCircularReferencesOfADEProperties() {
        Building building = new Building();
        RelatedSurface first = addWall(building, "w1", "w2");
        RelatedSurface second = addWall(building, "w2", "w1");

        for (int i = 0; i < 2; i++) {
            try {
                DefaultReferenceResolver.newInstance().resolveReferences(building);
            } catch (RuntimeException | StackOverflowError e) {
                fail("Failed to resolve circular references.", e);
            }

            assertSame(building.getBoundaries().get(1).getObject(), first.surface.getObject());
            assertSame(building.getBoundaries().get(0).getObject(), second.surface.getObject());
        }
    }
}
