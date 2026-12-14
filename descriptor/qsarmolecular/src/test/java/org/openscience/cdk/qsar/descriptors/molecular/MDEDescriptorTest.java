package org.openscience.cdk.qsar.descriptors.molecular;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.ChemFile;
import org.openscience.cdk.DefaultChemObjectBuilder;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.io.ISimpleChemObjectReader;
import org.openscience.cdk.io.MDLV2000Reader;
import org.openscience.cdk.qsar.result.DoubleArrayResult;
import org.openscience.cdk.smiles.SmilesParser;
import org.openscience.cdk.tools.manipulator.ChemFileManipulator;

import java.io.InputStream;
import java.util.List;

/**
 * TestSuite that runs a test for the MDEDescriptor.
 *
 */

class MDEDescriptorTest extends MolecularDescriptorTest {

    MDEDescriptorTest() {}

    @BeforeEach
    void setUp() throws Exception {
        setDescriptor(MDEDescriptor.class);
    }

    @Test
    void testMDE1() throws Exception {
        String filename = "mdeotest.sdf";
        InputStream ins = this.getClass().getResourceAsStream(filename);
        ISimpleChemObjectReader reader = new MDLV2000Reader(ins);
        ChemFile content = reader.read(new ChemFile());
        List cList = ChemFileManipulator.getAllAtomContainers(content);
        IAtomContainer ac = (IAtomContainer) cList.get(0);

        DoubleArrayResult result = (DoubleArrayResult) descriptor.calculate(ac).getValue();

        Assertions.assertEquals(0.0000, result.get(MDEDescriptor.MDEO11), 0.0001);
        Assertions.assertEquals(1.1547, result.get(MDEDescriptor.MDEO12), 0.0001);
        Assertions.assertEquals(2.9416, result.get(MDEDescriptor.MDEO22), 0.0001);
    }

    @Test
    void secondaryCarbonDistancesInTetracosane() throws Exception {
        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("CCCCCCCCCCCCCCCCCCCCCCCC");
        DoubleArrayResult result = (DoubleArrayResult) descriptor.calculate(mol).getValue();

        // Among the 22 secondary carbons, 22-d pairs are d bonds apart.
        Assertions.assertEquals(40.0418283322, result.get(MDEDescriptor.MDEC22), 1e-6);
    }

    @Test
    void secondaryCarbonDistancesInDocosane() throws Exception {
        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("CCCCCCCCCCCCCCCCCCCCCC");
        DoubleArrayResult result = (DoubleArrayResult) descriptor.calculate(mol).getValue();

        Assertions.assertEquals(35.8026991389, result.get(MDEDescriptor.MDEC22), 1e-6);
    }
}
