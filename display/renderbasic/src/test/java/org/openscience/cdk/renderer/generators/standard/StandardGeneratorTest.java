package org.openscience.cdk.renderer.generators.standard;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.exception.InvalidSmilesException;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.layout.StructureDiagramGenerator;
import org.openscience.cdk.renderer.RendererModel;
import org.openscience.cdk.renderer.elements.IRenderingElement;
import org.openscience.cdk.renderer.generators.BasicSceneGenerator;
import org.openscience.cdk.silent.SilentChemObjectBuilder;
import org.openscience.cdk.smiles.SmilesParser;

import java.awt.Font;

class StandardGeneratorTest {

  @Test
  public void annotationsAreNotModified() throws CDKException {
    SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
    IAtomContainer mol = sp.parseSmiles("C[C@H](O)C[C@H](N)O |&1:1|");
    StructureDiagramGenerator.generate(mol);
    StandardGenerator sg = new StandardGenerator(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
    RendererModel parameters = new RendererModel();
    parameters.registerParameters(new BasicSceneGenerator());
    parameters.registerParameters(sg);
    IRenderingElement element = sg.generate(mol, parameters);
    for (IAtom atom : mol.atoms()) {
      Assertions.assertNull(atom.getProperty(StandardGenerator.ANNOTATION_LABEL));
    }
  }
}