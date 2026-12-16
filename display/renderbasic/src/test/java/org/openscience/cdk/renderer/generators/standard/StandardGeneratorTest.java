/*
 *  Copyright (C) 2026 John Mayfield
 *
 *  This program is free software; you can redistribute it and/or
 *  modify it under the terms of the GNU Lesser General Public License
 *  as published by the Free Software Foundation; either version 2.1
 *  of the License, or (at your option) any later version.
 *  All we ask is that proper credit is given for our work, which includes
 *  - but is not limited to - adding the above copyright notice to the beginning
 *  of your source code files, and to any copyright notice that you may distribute
 *  with programs based on this work.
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
package org.openscience.cdk.renderer.generators.standard;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.layout.StructureDiagramGenerator;
import org.openscience.cdk.renderer.RendererModel;
import org.openscience.cdk.renderer.generators.BasicSceneGenerator;
import org.openscience.cdk.renderer.selection.ChemObjSelection;
import org.openscience.cdk.silent.SilentChemObjectBuilder;
import org.openscience.cdk.smiles.SmilesParser;

import java.awt.Color;
import java.awt.Font;

class StandardGeneratorTest {

  @Test
  void annotationsAreNotModified() throws CDKException {
    SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
    IAtomContainer mol = sp.parseSmiles("C[C@H](O)C[C@H](N)O |&1:1|");
    StructureDiagramGenerator.generate(mol);
    StandardGenerator sg = new StandardGenerator(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
    RendererModel parameters = new RendererModel();
    parameters.registerParameters(new BasicSceneGenerator());
    parameters.registerParameters(sg);
    Assertions.assertNotNull(sg.generate(mol, parameters));
    for (IAtom atom : mol.atoms()) {
      Assertions.assertNull(atom.getProperty(StandardGenerator.ANNOTATION_LABEL));
    }
  }

  @Test
  void testRingHighlight_Property() throws CDKException {
    SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
    IAtomContainer mol = sp.parseSmiles("c1ccccc1");
    StructureDiagramGenerator.generate(mol);
    RendererModel model = new RendererModel();
    Assertions.assertEquals(0,
                            StandardGenerator.generateRingFillHighlight(mol, model).size());
    int bcount = mol.getBondCount();
    // color the bonds one by one
    for (int i = bcount-1; i > 0; i--) {
      mol.getBond(i).setProperty(StandardGenerator.HIGHLIGHT_COLOR, Color.RED);
      Assertions.assertEquals(0,
                              StandardGenerator.generateRingFillHighlight(mol, model).size());
    }
    // only when all bonds are colored to we color the ring
    mol.getBond(0).setProperty(StandardGenerator.HIGHLIGHT_COLOR, Color.RED);
    Assertions.assertEquals(1,
                            StandardGenerator.generateRingFillHighlight(mol, model).size());
  }

  @Test
  void testRingHighlight_Selection() throws CDKException {
    SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
    IAtomContainer mol = sp.parseSmiles("c1ccccc1");
    StructureDiagramGenerator.generate(mol);
    RendererModel model = new RendererModel();
    Assertions.assertEquals(0,
                            StandardGenerator.generateRingFillHighlight(mol, model).size());
    ChemObjSelection selection = new ChemObjSelection();
    model.setSelection(selection);
    int bcount = mol.getBondCount();
    // color the bonds one by one
    for (int i = bcount-1; i > 0; i--) {
      selection.select(mol.getBond(i));
      Assertions.assertEquals(0,
                              StandardGenerator.generateRingFillHighlight(mol, model).size());
    }
    // only when all bonds are selected to we color the ring
    selection.select(mol.getBond(0));
    Assertions.assertEquals(1,
                            StandardGenerator.generateRingFillHighlight(mol, model).size());
  }

  @Test
  void testRingHighlightDiffColors() throws CDKException {
    SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
    IAtomContainer mol = sp.parseSmiles("c1ccccc1");
    StructureDiagramGenerator.generate(mol);
    RendererModel model = new RendererModel();
    Assertions.assertEquals(0,
                            StandardGenerator.generateRingFillHighlight(mol, model).size());
    int bcount = mol.getBondCount();
    for (int i = 0; i < bcount; i++) {
      mol.getBond(i).setProperty(StandardGenerator.HIGHLIGHT_COLOR, Color.RED);
    }
    Assertions.assertEquals(1,
                            StandardGenerator.generateRingFillHighlight(mol, model).size());
    // different colors => no ring fill
    mol.getBond(0).setProperty(StandardGenerator.HIGHLIGHT_COLOR, Color.BLUE);
    Assertions.assertEquals(0,
                            StandardGenerator.generateRingFillHighlight(mol, model).size());
  }
}