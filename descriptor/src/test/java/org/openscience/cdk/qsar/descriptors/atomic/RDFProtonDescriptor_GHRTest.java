package org.openscience.cdk.qsar.descriptors.atomic;

import java.io.InputStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.notify.Atom;
import org.openscience.cdk.notify.ChemFile;
import org.openscience.cdk.notify.ChemObject;
import org.openscience.cdk.notify.NotifyChemObjectBuilder;
import org.openscience.cdk.api.IAtom;
import org.openscience.cdk.api.IAtomContainer;
import org.openscience.cdk.api.IAtomContainerSet;
import org.openscience.cdk.api.IChemModel;
import org.openscience.cdk.api.IChemSequence;
import org.openscience.cdk.api.IElement;
import org.openscience.cdk.io.IChemObjectReader.Mode;
import org.openscience.cdk.io.MDLV2000Reader;
import org.openscience.cdk.qsar.DescriptorValue;
import org.openscience.cdk.qsar.result.DoubleArrayResult;
import org.openscience.cdk.qsar.result.IDescriptorResult;

/**
 */
class RDFProtonDescriptor_GHRTest extends AtomicDescriptorTest {

    RDFProtonDescriptor_GHRTest() {}

    @BeforeEach
    void setUp() throws Exception {
        setDescriptor(RDFProtonDescriptor_GHR.class);
    }

    /**
     *  @cdk.bug 1632419
     */
    @Test
    void testExample1() throws Exception {
        //firstly read file to molecule
        String filename = "hydroxyamino.mol" + "";
        InputStream ins = this.getClass().getResourceAsStream(filename);
        MDLV2000Reader reader = new MDLV2000Reader(ins, Mode.STRICT);
        ChemFile chemFile = (ChemFile) reader.read((ChemObject) new ChemFile());
        IChemSequence seq = chemFile.getChemSequence(0);
        IChemModel model = seq.getChemModel(0);
        IAtomContainerSet som = model.getMoleculeSet();
        IAtomContainer mol = som.getAtomContainer(0);

        RDFProtonDescriptor_GHR descriptor = new RDFProtonDescriptor_GHR();
        int hNumber = 0;
        for (int i = 0; i < mol.getAtomCount(); i++) {
            //			System.out.println("Atom: " + mol.getAtom(i).getSymbol());
            //			System.out.println("  charge: " + mol.getAtom(i).getCharge());
            if (mol.getAtom(i).getAtomicNumber() == IElement.H) {
                hNumber++;
                //secondly perform calculation on it.
                DescriptorValue dv = descriptor.calculate(mol.getAtom(i), mol);
                IDescriptorResult result = dv.getValue();
                //				System.out.println("array: " + result.toString());
                Assertions.assertNotNull(result);
                Assertions.assertEquals(dv.getNames().length, result.length());
            }
        }
    }

    @Test
    void testReturnsNaNForNonHydrogen() throws Exception {
        IAtomContainer mol = NotifyChemObjectBuilder.getInstance().newAtomContainer();
        IAtom atom = new Atom("O");
        mol.addAtom(atom);
        DescriptorValue dv = descriptor.calculate(atom, mol);
        IDescriptorResult result = dv.getValue();
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result instanceof DoubleArrayResult);
        DoubleArrayResult dResult = (DoubleArrayResult) result;
        for (int i = 0; i < result.length(); i++) {
            Assertions.assertEquals(Double.NaN, dResult.get(i), 0.000001);
        }
    }

}
