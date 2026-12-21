/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Claus Nagel <claus.nagel@gmail.com>
 */

package org.citygml4j.core.model.appearance;

import org.citygml4j.core.visitor.ObjectVisitor;
import org.xmlobjects.model.ChildList;

import java.util.List;

public class X3DMaterial extends AbstractSurfaceData {
    private Double ambientIntensity;
    private Color diffuseColor;
    private Color emissiveColor;
    private Color specularColor;
    private Double shininess;
    private Double transparency;
    private Boolean isSmooth;
    private List<GeometryReference> targets;

    public Double getAmbientIntensity() {
        return ambientIntensity != null ? ambientIntensity : 0.2;
    }

    public boolean isSetAmbientIntensity() {
        return ambientIntensity != null;
    }

    public void setAmbientIntensity(Double ambientIntensity) {
        if (ambientIntensity == null || (ambientIntensity >= 0 && ambientIntensity <= 1))
            this.ambientIntensity = ambientIntensity;
    }

    public Color getDiffuseColor() {
        return diffuseColor != null ? diffuseColor : new Color(0.8);
    }

    public boolean isSetDiffuseColor() {
        return diffuseColor != null;
    }

    public void setDiffuseColor(Color diffuseColor) {
        this.diffuseColor = asChild(diffuseColor);
    }

    public Color getEmissiveColor() {
        return emissiveColor != null ? emissiveColor : new Color(0);
    }

    public boolean isSetEmissiveColor() {
        return emissiveColor != null;
    }

    public void setEmissiveColor(Color emissiveColor) {
        this.emissiveColor = asChild(emissiveColor);
    }

    public Color getSpecularColor() {
        return specularColor != null ? specularColor : new Color(1);
    }

    public boolean isSetSpecularColor() {
        return specularColor != null;
    }

    public void setSpecularColor(Color specularColor) {
        this.specularColor = asChild(specularColor);
    }

    public Double getShininess() {
        return shininess != null ? shininess : 0.2;
    }

    public boolean isSetShininess() {
        return shininess != null;
    }

    public void setShininess(Double shininess) {
        if (shininess == null || (shininess >= 0 && shininess <= 1))
            this.shininess = shininess;
    }

    public Double getTransparency() {
        return transparency != null ? transparency : 0;
    }

    public boolean isSetTransparency() {
        return transparency != null;
    }

    public void setTransparency(Double transparency) {
        if (transparency == null || (transparency >= 0 && transparency <= 1))
            this.transparency = transparency;
    }

    public Boolean getIsSmooth() {
        return isSmooth != null ? isSmooth : false;
    }

    public boolean isSetIsSmooth() {
        return isSmooth != null;
    }

    public void setIsSmooth(Boolean smooth) {
        isSmooth = smooth;
    }

    public List<GeometryReference> getTargets() {
        if (targets == null)
            targets = new ChildList<>(this);

        return targets;
    }

    public boolean isSetTargets() {
        return targets != null && !targets.isEmpty();
    }

    public void setTargets(List<GeometryReference> targets) {
        this.targets = asChild(targets);
    }

    @Override
    public void accept(ObjectVisitor visitor) {
        visitor.visit(this);
    }
}
