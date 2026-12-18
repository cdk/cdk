/* Copyright (C) 1997-2007  Christian Hoppe <chhoppe@users.sf.net>
 *                     2006  Mario Baseda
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
package org.openscience.cdk.modeling.builder3d;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.ChemFile;
import org.openscience.cdk.ChemObject;
import org.openscience.cdk.DefaultChemObjectBuilder;
import org.openscience.cdk.config.Isotopes;
import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.geometry.GeometryUtil;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IChemObjectBuilder;
import org.openscience.cdk.interfaces.IElement;
import org.openscience.cdk.io.MDLV2000Reader;
import org.openscience.cdk.layout.StructureDiagramGenerator;
import org.openscience.cdk.silent.SilentChemObjectBuilder;
import org.openscience.cdk.smiles.SmilesParser;
import org.openscience.cdk.tools.manipulator.AtomContainerManipulator;
import org.openscience.cdk.tools.manipulator.ChemFileManipulator;
import org.openscience.cdk.tools.manipulator.HydrogenState;

import javax.vecmath.Point2d;
import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;

/**
 *  Description of the Class
 *
 *
 *@author     chhoppe
 *@cdk.created    2004-11-04
 */
class ModelBuilder3DTest {

    private boolean standAlone = false;

    /**
     * Compares two Point3d objects, and asserts that the XY coordinates
     * are identical within the given error.
     *
     * @param p1    first Point3d
     * @param p2    second Point3d
     * @param error maximal allowed error
     */
    public void assertEquals(Point3d p1, Point3d p2, double error) {
        Assertions.assertNotNull(p1, "The expected Point3d is null");
        Assertions.assertNotNull(p2, "The tested Point3d is null");
        Assertions.assertEquals(p1.x, p2.x, error);
        Assertions.assertEquals(p1.y, p2.y, error);
        Assertions.assertEquals(p1.z, p2.z, error);
    }

    /**
     *  Sets the standAlone attribute
     *
     *@param  standAlone  The new standAlone value
     */
    void setStandAlone(boolean standAlone) {
        this.standAlone = standAlone;
    }

    //  A unit test for JUnit with methylenfluoride\
    @Test
    void testModelBuilder3D_CF() throws Exception {
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        Point3d c_coord = new Point3d(1.392, 0.0, 0.0);
        Point3d f_coord = new Point3d(0.0, 0.0, 0.0);
        Point3d h1_coord = new Point3d(1.7439615035767404, 1.0558845107302222, 0.0);
        Point3d h2_coord = new Point3d(1.7439615035767404, -0.5279422553651107, 0.914422809754875);
        Point3d h3_coord = new Point3d(1.7439615035767402, -0.5279422553651113, -0.9144228097548747);

        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("CF");
        AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Explicit);
        //mb3d.setTemplateHandler();
        mol = mb3d.generate3DCoordinates(mol, false);
        assertEquals(c_coord, mol.getAtom(0).getPoint3d(), 0.0001);
        assertEquals(f_coord, mol.getAtom(1).getPoint3d(), 0.0001);
        assertEquals(h1_coord, mol.getAtom(2).getPoint3d(), 0.0001);
        assertEquals(h2_coord, mol.getAtom(3).getPoint3d(), 0.0001);
        assertEquals(h3_coord, mol.getAtom(4).getPoint3d(), 0.0001);
        checkAverageBondLength(mol);
    }

    @Test
    void testModelBuilder3D_CccccC() throws Exception {
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        String smile = "CccccC";
        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles(smile);
        AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Explicit);
        mol = mb3d.generate3DCoordinates(mol, false);
        for (int i = 0; i < mol.getAtomCount(); i++) {
            Assertions.assertNotNull(mol.getAtom(i).getPoint3d());
        }
        checkAverageBondLength(mol);
        //logger.debug("Layout molecule with SMILE: "+smile);
    }

    @Test
    void testModelBuilder3D_c1ccccc1C0() throws Exception {
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        String smile = "c1ccccc1C=O";
        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles(smile);
        AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Explicit);
        mb3d.generate3DCoordinates(mol, false);
        for (int i = 0; i < mol.getAtomCount(); i++) {
            Assertions.assertNotNull(mol.getAtom(i).getPoint3d());
        }
        checkAverageBondLength(mol);
    }

    @Test
    void testModelBuilder3D_sulfonylOxygensDoNotCoincide() throws Exception {
        IChemObjectBuilder builder = DefaultChemObjectBuilder.getInstance();
        IAtomContainer mol = new SmilesParser(builder).parseSmiles("CS(C)(=O)=O");
        AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Explicit);
        mol = ModelBuilder3D.getInstance(builder).generate3DCoordinates(mol, false);
        double distance = mol.getAtom(3).getPoint3d().distance(mol.getAtom(4).getPoint3d());
        Assertions.assertTrue(distance > 1.0, "Oxygen separation was " + distance + " angstroms");
    }

    @Test
    void testModelBuilder3D_carbonylStaysTrigonal() throws Exception {
        IChemObjectBuilder builder = DefaultChemObjectBuilder.getInstance();
        IAtomContainer mol = new SmilesParser(builder).parseSmiles("CC(=O)[H]");
        AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Explicit);
        mol = ModelBuilder3D.getInstance(builder).generate3DCoordinates(mol, false);
        Point3d center = mol.getAtom(1).getPoint3d();
        Vector3d methylBond = new Vector3d(mol.getAtom(0).getPoint3d());
        Vector3d oxygenBond = new Vector3d(mol.getAtom(2).getPoint3d());
        Vector3d hydrogenBond = new Vector3d(mol.getAtom(3).getPoint3d());
        methylBond.sub(center);
        oxygenBond.sub(center);
        hydrogenBond.sub(center);
        Assertions.assertEquals(120.0, Math.toDegrees(methylBond.angle(hydrogenBond)), 0.001);
        Assertions.assertEquals(2 * Math.PI, methylBond.angle(oxygenBond)
                + oxygenBond.angle(hydrogenBond) + hydrogenBond.angle(methylBond), 0.000001);
    }

    @Test
    @Tag("SlowTest")
    void testModelBuilder3D_Konstanz() throws Exception {

        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        String smile = "C12(-[H])-C3(-C(-[H])(-[H])-C(-C4(-C5(-C(-Cl)(-Cl)-C(-C-3-4-[H])(-Cl)-C(-Cl)(-[H])-C-5(-Cl)-[H])-Cl)-[H])(-[H])-C-2(-O-1)-[H])-[H]";
        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles(smile);
        AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Explicit);
        mol = mb3d.generate3DCoordinates(mol, false);
        for (int i = 0; i < mol.getAtomCount(); i++) {
            Assertions.assertNotNull(mol.getAtom(i).getPoint3d());
        }
        checkAverageBondLength(mol);
    }

    @Test
    void xtestModelBuilder3D_Konstanz2() throws Exception {

        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        String smile = "c1(:c(:c(:c(-[H]):c(-Cl):c:1-[H])-[H])-[H])-[H]";
        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles(smile);
        AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Explicit);
        mol = mb3d.generate3DCoordinates(mol, false);
        for (int i = 0; i < mol.getAtomCount(); i++) {
            Assertions.assertNotNull(mol.getAtom(i).getPoint3d());
        }
        checkAverageBondLength(mol);
    }

    @Test
    void testModelBuilder3D_C1CCCCCCC1CC() throws Exception {
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        String smile = "C1CCCCCCC1CC";
        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles(smile);
        AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Explicit);
        mol = mb3d.generate3DCoordinates(mol, false);
        for (int i = 0; i < mol.getAtomCount(); i++) {
            Assertions.assertNotNull(mol.getAtom(i).getPoint3d());
        }
        checkAverageBondLength(mol);
    }

    /**
     * Bug #1610997 says the modelbuilder does not work if 2d coordinates exist before - we test this here
     *
     * @cdk.bug 1610997
     */
    @Test
    void testModelBuilder3D_CCCCCCCCCC_with2d() throws Exception {
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        String smile = "CCCCCCCCCC";
        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles(smile);
        for (int i = 0; i < mol.getAtomCount(); i++) {
            mol.getAtom(i).setPoint2d(new Point2d(1, 1));
        }
        AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Explicit);
        mol = mb3d.generate3DCoordinates(mol, false);
        for (int i = 0; i < mol.getAtomCount(); i++) {
            Assertions.assertNotNull(mol.getAtom(i).getPoint3d());
        }
        checkAverageBondLength(mol);
    }

    /**
     * @cdk.bug 1315823
     */
    @Test
    @Tag("SlowTest")
    void testModelBuilder3D_232() throws Exception {
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        String filename = "allmol232.mol";
        InputStream ins = this.getClass().getResourceAsStream(filename);
        MDLV2000Reader reader = new MDLV2000Reader(ins);
        ChemFile chemFile = (ChemFile) reader.read((ChemObject) new ChemFile());
        reader.close();
        List<IAtomContainer> containersList = ChemFileManipulator.getAllAtomContainers(chemFile);
        IAtomContainer ac = SilentChemObjectBuilder.getInstance().newInstance(IAtomContainer.class, containersList.get(0));
        AtomContainerManipulator.normalizeHydrogens(ac, HydrogenState.Explicit);
        ac = mb3d.generate3DCoordinates(ac, false);
        Assertions.assertNotNull(ac.getAtom(0).getPoint3d());
        checkAverageBondLength(ac);
    }

    public static void checkAverageBondLength(IAtomContainer ac) {
        double avlength = GeometryUtil.getBondLengthAverage3D(ac);
        for (int i = 0; i < ac.getBondCount(); i++) {
            double distance = ac.getBond(i).getBegin().getPoint3d().distance(ac.getBond(i).getEnd().getPoint3d());
            Assertions.assertTrue(distance >= avlength / 2
                    && distance <= avlength * 2, "Unreasonable bond length (" + distance + ") for bond " + i);
        }
    }

    @Test
    void testModelBuilder3D_231() throws Exception {
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        String filename = "allmol231.mol";
        InputStream ins = this.getClass().getResourceAsStream(filename);
        MDLV2000Reader reader = new MDLV2000Reader(ins);
        ChemFile chemFile = (ChemFile) reader.read((ChemObject) new ChemFile());
        reader.close();
        List<IAtomContainer> containersList = ChemFileManipulator.getAllAtomContainers(chemFile);
        IAtomContainer ac = SilentChemObjectBuilder.getInstance().newInstance(IAtomContainer.class, containersList.get(0));
        AtomContainerManipulator.normalizeHydrogens(ac, HydrogenState.Explicit);
        ac = mb3d.generate3DCoordinates(ac, false);
        for (int i = 0; i < ac.getAtomCount(); i++) {
            Assertions.assertNotNull(ac.getAtom(i).getPoint3d());
        }
        checkAverageBondLength(ac);
    }

    /**
     * Test for SF bug #1309731.
     * @cdk.bug 1309731
     */
    @Test
    void testModelBuilder3D_keepChemObjectIDs() throws Exception {
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());

        IAtomContainer methanol = SilentChemObjectBuilder.getInstance().newAtomContainer();
        IChemObjectBuilder builder = methanol.getBuilder();

        IAtom carbon1 = builder.newInstance(IAtom.class, "C");
        carbon1.setID("carbon1");
        methanol.addAtom(carbon1);
        for (int i = 0; i < 3; i++) {
            IAtom hydrogen = builder.newInstance(IAtom.class, "H");
            methanol.addAtom(hydrogen);
            methanol.addBond(builder.newInstance(IBond.class, carbon1, hydrogen, IBond.Order.SINGLE));
        }
        IAtom oxygen1 = builder.newInstance(IAtom.class, "O");
        oxygen1.setID("oxygen1");
        methanol.addAtom(oxygen1);
        methanol.addBond(builder.newInstance(IBond.class, carbon1, oxygen1, IBond.Order.SINGLE));
        IAtom hydrogen = builder.newInstance(IAtom.class, "H");
        methanol.addAtom(hydrogen);
        methanol.addBond(builder.newInstance(IBond.class, hydrogen, oxygen1, IBond.Order.SINGLE));

        Assertions.assertEquals(6, methanol.getAtomCount());
        Assertions.assertEquals(5, methanol.getBondCount());

        mb3d.generate3DCoordinates(methanol, false);

        checkAverageBondLength(methanol);
        Assertions.assertEquals("carbon1", carbon1.getID());
        Assertions.assertEquals("oxygen1", oxygen1.getID());
    }

    @Test
    void testModelBuilder3D_keepsElements() throws Exception {
        IChemObjectBuilder builder = DefaultChemObjectBuilder.getInstance();
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(builder);
        SmilesParser smipar = new SmilesParser(builder);
        for (String smi : new String[]{"CSC", "c1ccsc1", "CS(C)=O", "CP(C)C", "CS(C)(=O)=O"}) {
            IAtomContainer mol = smipar.parseSmiles(smi);
            AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Explicit);
            Integer[] atomicNumbers = new Integer[mol.getAtomCount()];
            for (int i = 0; i < atomicNumbers.length; i++)
                atomicNumbers[i] = mol.getAtom(i).getAtomicNumber();
            mol = mb3d.generate3DCoordinates(mol, false);
            for (int i = 0; i < atomicNumbers.length; i++)
                Assertions.assertEquals(atomicNumbers[i], mol.getAtom(i).getAtomicNumber(), smi + " atom " + i);
        }
    }

    @Test
    void testModelBuilder3D_exactMasses() throws Exception {
        IChemObjectBuilder builder = DefaultChemObjectBuilder.getInstance();
        IAtomContainer mol = new SmilesParser(builder).parseSmiles("[13CH3]SC");
        AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Explicit);
        Double carbon13 = Isotopes.get(IElement.C, 13).getExactMass();
        mol.getAtom(0).setExactMass(carbon13);

        ModelBuilder3D.getInstance(builder).generate3DCoordinates(mol, false);

        Assertions.assertEquals(carbon13, mol.getAtom(0).getExactMass());
        Assertions.assertNotEquals(12.0, mol.getAtom(1).getExactMass());
        Assertions.assertEquals(12.0, mol.getAtom(2).getExactMass());
    }

    /*
     * this is a test contributed by mario baseda / see bug #1610997
     * @cdk.bug 1610997
     */
    @Test
    void testModel3D_bug_1610997() throws Exception {
        boolean notCalculatedResults = false;
        List<IAtomContainer> inputList = new ArrayList<>();

        ////////////////////////////////////////////////////////////////////////////////////////////
        //generate the input molecules. This are molecules without x, y, z coordinats

        String[] smiles = new String[]{"CC", "OCC", "O(C)CCC", "c1ccccc1", "C(=C)=C", "OCC=CCc1ccccc1(C=C)",
                "O(CC=C)CCN", "CCCCCCCCCCCCCCC", "OCC=CCO", "NCCCCN"};
        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer[] atomContainer = new IAtomContainer[smiles.length];
        for (int i = 0; i < smiles.length; i++) {
            atomContainer[i] = sp.parseSmiles(smiles[i]);

            inputList.add(atomContainer[i]);
        }
        ///////////////////////////////////////////////////////////////////////////////////////////
        // Generate 2D coordinates for the input molecules with the Structure Diagram Generator

        StructureDiagramGenerator str;
        List<IAtomContainer> resultList = new ArrayList<>();
        for (IAtomContainer molecules : inputList) {
            str = new StructureDiagramGenerator();
            str.setMolecule(molecules);
            str.generateCoordinates();
            resultList.add(str.getMolecule());
        }
        inputList = resultList;

        /////////////////////////////////////////////////////////////////////////////////////////////
        // Delete x and y coordinates

        for (IAtomContainer molecules : inputList) {
            for (IAtom last : molecules.atoms()) {
                last.setPoint2d(null);
            }
        }

        ////////////////////////////////////////////////////////////////////////////////////////////////////
        // Test for the method Model3DBuildersWithMM2ForceField
        IChemObjectBuilder builder = SilentChemObjectBuilder.getInstance();

        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        for (int i = 0; i < inputList.size(); i++) {
            // shallow copy
            IAtomContainer mol = builder.newInstance(IAtomContainer.class, inputList.get(i));
            try {
                mol = mb3d.generate3DCoordinates(mol, false);
                for (IAtom a : mol.atoms())
                    Assertions.assertNotNull(a.getPoint3d(), smiles[0] + " has unplaced atom");
                checkAverageBondLength(mol);
            } catch (CDKException | CloneNotSupportedException | IOException e) {
                StringWriter stackTrace = new StringWriter();
                e.printStackTrace(new PrintWriter(stackTrace));
                Assertions.fail("3D coordinated could not be generator for " + smiles[i] + ": " + stackTrace);
            }
        }
    }

    /*
     * @cdk.bug 1241421
     */
    @Test
    @Tag("SlowTest")
    void testModelBuilder3D_bug_1241421() throws Exception {
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        String filename = "bug1241421.mol";
        InputStream ins = this.getClass().getResourceAsStream(filename);
        MDLV2000Reader reader = new MDLV2000Reader(ins);
        ChemFile chemFile = (ChemFile) reader.read((ChemObject) new ChemFile());
        reader.close();
        List<IAtomContainer> containersList = ChemFileManipulator.getAllAtomContainers(chemFile);
        IAtomContainer ac = SilentChemObjectBuilder.getInstance().newInstance(IAtomContainer.class, containersList.get(0));
        ac = mb3d.generate3DCoordinates(ac, false);
        checkAverageBondLength(ac);
    }

    @Test
    @Tag("SlowTest")
    void testModelBuilder3D_reserpine() throws Exception {
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance());
        String filename = "reserpine.mol";
        InputStream ins = this.getClass().getResourceAsStream(filename);
        MDLV2000Reader reader = new MDLV2000Reader(ins);
        ChemFile chemFile = (ChemFile) reader.read((ChemObject) new ChemFile());
        reader.close();
        List<IAtomContainer> containersList = ChemFileManipulator.getAllAtomContainers(chemFile);
        IAtomContainer ac = SilentChemObjectBuilder.getInstance().newInstance(IAtomContainer.class, containersList.get(0));
        ac = mb3d.generate3DCoordinates(ac, false);
        for (int i = 0; i < ac.getAtomCount(); i++) {
            Assertions.assertNotNull(ac.getAtom(i).getPoint3d());
        }
        checkAverageBondLength(ac);
    }

    @Test
    void testAlkanes() throws CDKException, IOException, CloneNotSupportedException {
        String smiles1 = "CCCCCCCCCCCCCCCCCC";
        String smiles2 = "CCCCCC(CCCC)CCCC";
        SmilesParser parser = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer nonBranchedAlkane = parser.parseSmiles(smiles1);
        IAtomContainer branchedAlkane = parser.parseSmiles(smiles2);
        ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance()).generate3DCoordinates(nonBranchedAlkane,
                false);
        ModelBuilder3D.getInstance(DefaultChemObjectBuilder.getInstance()).generate3DCoordinates(branchedAlkane, false);
    }
    
    @Test
    void hydrogenAsFirstAtomInMethane() throws Exception {
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer methane = smipar.parseSmiles("[H]C([H])([H])[H]");
        AtomContainerManipulator.percieveAtomTypesAndConfigureAtoms(methane);
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(SilentChemObjectBuilder.getInstance());
        mb3d.generate3DCoordinates(methane, false);
        for (IAtom atom : methane.atoms())
            Assertions.assertNotNull(atom.getPoint3d());
    }

    @Test
    void hydrogenAsFirstAtomInEthane() throws Exception {
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer ethane = smipar.parseSmiles("[H]C([H])([H])C([H])([H])[H]");
        AtomContainerManipulator.percieveAtomTypesAndConfigureAtoms(ethane);
        ModelBuilder3D mb3d = ModelBuilder3D.getInstance(SilentChemObjectBuilder.getInstance());
        mb3d.generate3DCoordinates(ethane, false);
        for (IAtom atom : ethane.atoms())
            Assertions.assertNotNull(atom.getPoint3d());
    }       

}
