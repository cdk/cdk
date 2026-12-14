/*
 * Copyright (C) 2026 John Mayfield
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public License
 * as published by the Free Software Foundation; either version 2.1
 * of the License, or (at your option) any later version.
 * All I ask is that proper credit is given for my work, which includes
 * - but is not limited to - adding the above copyright notice to the beginning
 * of your source code files, and to any copyright notice that you may distribute
 * with programs based on this work.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 */
package org.openscience.cdk.renderer.elements;

/**
 * The text input element is used to display a text entry point on the drawing
 * surface. It composes an existing {@link TextElement} along with the position
 * of the caret (where new text will be added) and any currently selected area.
 * <br/>
 * Not all {@link org.openscience.cdk.renderer.visitor.IDrawVisitor}s need to
 * handle this element, for example drawing this to a static SVG is probably
 * not that useful.
 *
 * @author John Mayfield
 */
public class TextInputElement implements IRenderingElement {

  public final TextElement t;
  public final int caret;
  public final int selectBeg;
  public final int selectEnd;

  /**
   * Create a new text input element with a caret position and selection
   * start and end. The caret and selections are bounded to ensure they are
   * in range of the string.
   *
   * @param t the text element
   * @param caret the caret position
   * @param selectStart the start of the selected text
   * @param selectEnd the end of the selected text
   */
  public TextInputElement(TextElement t,
                          int caret,
                          int selectStart,
                          int selectEnd) {
	  this.t = t;
    int len = t.text.length();
	  this.caret = Math.min(Math.max(0, caret), len);
    this.selectBeg = Math.max(0, Math.min(selectStart, selectEnd));
    this.selectEnd = Math.min(len, Math.max(selectStart, selectEnd));
  }

  /**
   * Is there an active selection.
   * @return some of the text is selected.
   */
  public boolean hasSelection() {
    return selectBeg != selectEnd && selectBeg < t.text.length();
  }
}
