/* Copyright (C) 2008  Arvid Berg <goglepox@users.sf.net>
 *               2010  Egon Willighagen <egonw@users.sf.net>
 *
 *  Contact: cdk-devel@list.sourceforge.net
 *
 *  This program is free software; you can redistribute it and/or
 *  modify it under the terms of the GNU Lesser General Public License
 *  as published by the Free Software Foundation; either version 2.1
 *  of the License, or (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU Lesser General Public License for more details.
 *
 *  You should have received a copy of the GNU Lesser General Public License
 *  along with this program; if not, write to the Free Software
 *  Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 */
package org.openscience.cdk.renderer.generators;

import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.renderer.RendererModel;
import org.openscience.cdk.renderer.elements.ElementGroup;
import org.openscience.cdk.renderer.elements.IRenderingElement;
import org.openscience.cdk.renderer.font.IFontManager.FontStyle;
import org.openscience.cdk.renderer.generators.parameter.AbstractGeneratorParameter;

import java.awt.Color;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

/**
 * This generator does not create any elements, but acts as a holding place
 * for various generator parameters used by most drawings, such as the zoom,
 * background color, margin, etc.
 *
 */
public class BasicSceneGenerator implements IGenerator<IAtomContainer> {

    /**
     * The width of the head of arrows.
     *
     * @author egonw
     */
    public static class ArrowHeadWidth extends AbstractGeneratorParameter<Double> {

        /** Returns the default arrow head width.
         * @return 10.0 */
        @Override
        public Double getDefault() {
            return 10.0;
        }
    }

    private final IGeneratorParameter<Double> arrowHeadWidth = new ArrowHeadWidth();

    /**
     * Determines if tooltips are to be shown.
     */
    public static class ShowTooltip extends AbstractGeneratorParameter<Boolean> {

        /** Returns the default value.
         * @return {@link Boolean}.FALSE */
        @Override
        public Boolean getDefault() {
            return Boolean.FALSE;
        }
    }

    private final ShowTooltip showTooltip = new ShowTooltip();

    /**
     * Determines if the molecule's title is depicted.
     */
    public static class ShowMoleculeTitle extends AbstractGeneratorParameter<Boolean> {

        /** Returns the default value.
         * @return {@link Boolean}.FALSE */
        @Override
        public Boolean getDefault() {
            return Boolean.FALSE;
        }
    }

    /**
     * Determines if the reaction's title is depicted.
     */
    public static class ShowReactionTitle extends AbstractGeneratorParameter<Boolean> {

        /** Returns the default value.
         * @return {@link Boolean}.FALSE */
        @Override
        public Boolean getDefault() {
            return Boolean.FALSE;
        }
    }

    private final ShowMoleculeTitle showMoleculeTitle = new ShowMoleculeTitle();

    /**
     * If true, the scale is set such that the diagram
     * fills the whole screen. */
    public static class FitToScreen extends AbstractGeneratorParameter<Boolean> {

        /** Returns the default value.
         * @return {@link Boolean}.FALSE */
        @Override
        public Boolean getDefault() {
            return Boolean.FALSE;
        }
    }

    private final FitToScreen fitToScreen = new FitToScreen();

    /**
     * The scale is the factor to multiply model coordinates by to convert the
     * coordinates to screen space coordinate, such that the entire structure
     * fits the visible screen dimension.
     */
    public static class Scale extends AbstractGeneratorParameter<Double> {

        /** Returns the default value.
         * @return 1.0 */
        @Override
        public Double getDefault() {
            return 1.0;
        }
    }

    private final IGeneratorParameter<Double> scale = new Scale();

    /**
     * The background color of the drawn image.
     */
    public static class BackgroundColor extends AbstractGeneratorParameter<Color> {

        /** Returns the default value.
         * @return {@link Color}.WHITE */
        @Override
        public Color getDefault() {
            return Color.WHITE;
        }
    }

    /**
     * The length on the screen of a typical bond.
     */
    public static class BondLength extends AbstractGeneratorParameter<Double> {

        /** Returns the default value.
         * @return 26 */
        @Override
        public Double getDefault() {
            return 26.1;
        }
    }

    private final IGeneratorParameter<Double> bondLength      = new BondLength();

    private final IGeneratorParameter<Color>  backgroundColor = new BackgroundColor();

    /**
     * The foreground color, with which objects are drawn.
     */
    public static class ForegroundColor extends AbstractGeneratorParameter<Color> {

        /** Returns the default value.
         * @return {@link Color}.BLACK*/
        @Override
        public Color getDefault() {
            return Color.BLACK;
        }
    }

    private final IGeneratorParameter<Color> foregroundColor = new ForegroundColor();


    /**
     * The highlight/hover color for a UI when an atom/bond or other object is
     * under the mouse.
     */
    public static class HoverColor extends AbstractGeneratorParameter<Color> {

        /** Returns the default value.
         * @return the highlight color */
        @Override
        public Color getDefault() {
            return new Color(141, 204, 224);
        }
    }

    private final IGeneratorParameter<Color> hoverColor = new HoverColor();

    /**
     * If set to true, uses anti-aliasing for drawing. Anti-aliasing makes
     * drawing slower, but at lower resolutions it makes drawings look more
     * smooth.
     */
    public static class UseAntiAliasing extends AbstractGeneratorParameter<Boolean> {

        /** Returns the default value.
         * @return {@link Boolean}.TRUE */
        @Override
        public Boolean getDefault() {
            return Boolean.TRUE;
        }
    }

    private final IGeneratorParameter<Boolean> useAntiAliasing = new UseAntiAliasing();

    /**
     * Area on each of the four margins to keep empty.
     */
    public static class Margin extends AbstractGeneratorParameter<Double> {

        /** Returns the default value.
         * @return 10.0 */
        @Override
        public Double getDefault() {
            return 10.0;
        }
    }

    private final IGeneratorParameter<Double> margin = new Margin();

    /**
     * The font style to use for text.
     * @deprecated use {@link FontStyleSet} which allows combinations of styles
     */
    @Deprecated
    public static class UsedFontStyle extends AbstractGeneratorParameter<FontStyle> {

        /** Returns the default value.
         * @return {@link FontStyle}.NORMAL */
        @Override
        public FontStyle getDefault() {
            return FontStyle.NORMAL;
        }
    }

    /**
     * @deprecated use {@link FontStyleSet} which allows combinations of styles
     */
    @Deprecated
    private final IGeneratorParameter<FontStyle> fontStyle = new UsedFontStyle();

    public static class FontStyleSet extends AbstractGeneratorParameter<EnumSet<FontStyle>> {

        /**
         * Returns the default value.
         * @return an empty set
         */
        @Override
        public EnumSet<FontStyle> getDefault() {
            return EnumSet.noneOf(FontStyle.class);
        }
    }

    private final IGeneratorParameter<?> fontStyleSet = new FontStyleSet();

    /**
     * Font to use for text.
     */
    public static class FontName extends AbstractGeneratorParameter<String> {

        /** Returns the default value.
         * @return Arial */
        @Override
        public String getDefault() {
            return "Arial";
        }
    }

    private final IGeneratorParameter<String> fontName = new FontName();

    /**
     * Font size to use
     */
    public static class FontSize extends AbstractGeneratorParameter<Float> {

        /**
             * Returns the default font size (in points).
         * @return Arial
         */
        @Override
        public Float getDefault() {
            return 15f;
        }
    }

    private final IGeneratorParameter<Float> fontSize = new FontSize();

    /**
     * The zoom factor which is a user oriented parameter allowing the
     * user to zoom in on parts of the molecule. When the zoom is 1.0,
     * then the molecule is depicted in its normal coordinates.
     *
     * @see Scale
     */
    public static class ZoomFactor extends AbstractGeneratorParameter<Double> {

        /** Returns the default value.
         * @return 1.0 */
        @Override
        public Double getDefault() {
            return 1.0;
        }
    }

    /** A zoom of 100% is defined to be a value of 1.0 */
    private final IGeneratorParameter<Double> zoomFactor = new ZoomFactor();

    /**
     * An empty constructor necessary for reflection.
     */
    public BasicSceneGenerator() {}

    /** {@inheritDoc} */
    @Override
    public IRenderingElement generate(IAtomContainer ac, RendererModel model) {
        return new ElementGroup();
    }

    /** {@inheritDoc} */
    @Override
    public List<IGeneratorParameter<?>> getParameters() {
        return Arrays.asList(new IGeneratorParameter<?>[]{backgroundColor, foregroundColor, hoverColor,
                                                          margin, useAntiAliasing,
                                                          fontName, fontStyle, fontStyleSet, fontSize, zoomFactor, scale, bondLength, fitToScreen, showMoleculeTitle, showTooltip,
                                                          arrowHeadWidth, new ShowReactionTitle()});
    }
}
