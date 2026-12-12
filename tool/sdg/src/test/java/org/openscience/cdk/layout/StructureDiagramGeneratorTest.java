/*  Copyright (C) 2003-2007  Christoph Steinbeck <steinbeck@users.sf.net>
 *                     2009  Mark Rijnbeek <markr@ebi.ac.uk>
 *                     2009  Mark Rijnbeek <mark_rynbeek@users.sf.net>
 *
 *  Contact: cdk-devel@lists.sourceforge.net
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
package org.openscience.cdk.layout;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.Atom;
import org.openscience.cdk.ChemFile;
import org.openscience.cdk.ChemObject;
import org.openscience.cdk.DefaultChemObjectBuilder;
import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.geometry.GeometryUtil;
import org.openscience.cdk.graph.Cycles;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IChemModel;
import org.openscience.cdk.interfaces.IChemObjectBuilder;
import org.openscience.cdk.interfaces.IChemSequence;
import org.openscience.cdk.interfaces.IDoubleBondStereochemistry;
import org.openscience.cdk.interfaces.IElement;
import org.openscience.cdk.interfaces.IReaction;
import org.openscience.cdk.interfaces.IRingSet;
import org.openscience.cdk.interfaces.IStereoElement;
import org.openscience.cdk.io.CMLReader;
import org.openscience.cdk.io.IChemObjectReader.Mode;
import org.openscience.cdk.io.ISimpleChemObjectReader;
import org.openscience.cdk.io.MDLReader;
import org.openscience.cdk.io.MDLV2000Reader;
import org.openscience.cdk.io.Mol2Reader;
import org.openscience.cdk.isomorphism.Pattern;
import org.openscience.cdk.sgroup.Sgroup;
import org.openscience.cdk.sgroup.SgroupBracket;
import org.openscience.cdk.sgroup.SgroupKey;
import org.openscience.cdk.sgroup.SgroupType;
import org.openscience.cdk.silent.SilentChemObjectBuilder;
import org.openscience.cdk.smiles.SmilesParser;
import org.openscience.cdk.smiles.SmilesGenerator;
import org.openscience.cdk.stereo.StereoElementFactory;
import org.openscience.cdk.templates.TestMoleculeFactory;
import org.openscience.cdk.tools.LoggingToolFactory;
import org.openscience.cdk.tools.manipulator.AtomContainerManipulator;
import org.openscience.cdk.tools.manipulator.HydrogenState;
import org.openscience.cdk.tools.manipulator.ReactionManipulator;

import javax.vecmath.Point2d;
import javax.vecmath.Vector2d;
import java.awt.geom.Line2D;
import java.io.InputStream;
import java.io.StringReader;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThan;

/**
 *  A set of test cases for the StructureDiagramGenerator
 *
 *
 *@author     steinbeck
 *@cdk.created    August 29, 2003
 */
class StructureDiagramGeneratorTest {

    @Test
    void bridgedCageSubstituentsPointOutwards() throws Exception {
        SmilesParser parser = new SmilesParser(SilentChemObjectBuilder.getInstance());
        for (String input : new String[]{"CC12COC(OC1)(OC2)C3CC3", "CC12CO[B-](OC1)(OC2)C3CC3",
                                         "CC12CCC(CC1)(CC2)C3CC3"}) {
            IAtomContainer mol = parser.parseSmiles(input);
            new StructureDiagramGenerator().generateCoordinates(mol);
            Vector2d axis = new Vector2d(mol.getAtom(4).getPoint2d());
            axis.sub(mol.getAtom(1).getPoint2d());
            Vector2d substituent = new Vector2d(mol.getAtom(9).getPoint2d());
            substituent.sub(mol.getAtom(4).getPoint2d());
            assertThat(substituent.angle(axis), closeTo(0, 1e-6));
            assertThat(substituent.length(), closeTo(1.5, 1e-6));
            Vector2d methyl = new Vector2d(mol.getAtom(0).getPoint2d());
            methyl.sub(mol.getAtom(1).getPoint2d());
            assertThat(methyl.angle(axis), closeTo(Math.PI, 1e-6));
        }
    }

    @Test
    void epoxideOnFusedRingJunction() throws Exception {
        SmilesParser parser = new SmilesParser(SilentChemObjectBuilder.getInstance());
        // The two six-membered rings and the epoxide share the same bond.
        String[] inputs = {
            "C123OC1(CCCC2)CCCC3",
            "C[C@@]12[C@](CCC1C3C(=CC2)[C@@]45O[C@@]4(CC6(OCCO6)CC5)CC3)(O)CC(=C(F)F)F"
        };
        for (String input : inputs) {
            for (boolean templates : new boolean[]{true, false}) {
                IAtomContainer mol = parser.parseSmiles(input);
                String expected = SmilesGenerator.isomeric().create(mol);
                StructureDiagramGenerator generator = new StructureDiagramGenerator();
                generator.setUseIdentityTemplates(templates);
                generator.generateCoordinates(mol);
                for (int i = 0; i < mol.getAtomCount(); i++) {
                    for (int j = i + 1; j < mol.getAtomCount(); j++) {
                        Assertions.assertTrue(mol.getAtom(i).getPoint2d().distance(mol.getAtom(j).getPoint2d()) > 0.5,
                                              "Distinct atoms must not overlap: " + i + ", " + j);
                    }
                }
                mol.setStereoElements(StereoElementFactory.using2DCoordinates(mol).createAll());
                Assertions.assertEquals(expected, SmilesGenerator.isomeric().create(mol));
            }
        }
    }

    private static final StructureDiagramGenerator SDG = new StructureDiagramGenerator();

    static {
        SDG.setUseIdentityTemplates(true);
    }

    static IAtomContainer layout(IAtomContainer mol) throws Exception {
        SDG.setMolecule(mol, false);
        SDG.generateCoordinates();
        return mol;
    }

    void visualBugPMR() throws Exception {
        String filename = "data/cml/SL0016a.cml";
        InputStream ins = this.getClass().getClassLoader().getResourceAsStream(filename);
        CMLReader reader = new CMLReader(ins);
        ChemFile chemFile = (ChemFile) reader.read((ChemObject) new ChemFile());
        IChemSequence seq = chemFile.getChemSequence(0);
        IChemModel model = seq.getChemModel(0);
        IAtomContainer mol = model.getMoleculeSet().getAtomContainer(0);
        //MoleculeViewer2D.display(mol, true, false, JFrame.DO_NOTHING_ON_CLOSE,"");

    }

    /**
     *  A unit test for JUnit
     *
     *@exception Exception  thrown if something goes wrong
     *@cdk.bug 1670871
     */
    @Test
    void testBugLecture2007() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
            //IAtomContainer mol = sp.parseSmiles("Oc1nc(nc2c(nn(c12)C)CCC)c3cc(ccc3(OCC))S(=O)(=O)N4CCN(C)CC4");
            IAtomContainer mol = sp.parseSmiles("O=C(N1CCN(CC1)CCCN(C)C)C3(C=2C=CC(=CC=2)C)(CCCCC3)");

            //IAtomContainer mol = sp.parseSmiles("C1CCC1CCCCCCCC1CC1");

            IAtomContainer ac = layout(mol);
            //		MoleculeViewer2D.display(new AtomContainer(ac), false);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

                                 /**
                                  *  A unit test for JUnit
                                  */
    @Test
    void testAlphaPinene() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer m = TestMoleculeFactory.makeAlphaPinene();
            IAtomContainer ac = layout(m);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    @Test
    void testBridgedHydrogen() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer mol = SilentChemObjectBuilder.getInstance().newAtomContainer();
            IAtom carbon1 = new Atom("C");
            IAtom carbon2 = new Atom("C");
            IAtom bridgingHydrogen = new Atom("H");
            mol.addAtom(carbon1);
            mol.addAtom(bridgingHydrogen);
            mol.addAtom(carbon2);
            mol.addBond(0, 1, IBond.Order.SINGLE);
            mol.addBond(1, 2, IBond.Order.SINGLE);
            layout(mol);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(mol));
        });
    }

    /**
     *  A unit test for JUnit
     */
    @Test
    void testBiphenyl() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer m = TestMoleculeFactory.makeBiphenyl();
            IAtomContainer ac = layout(m);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     *  A unit test for JUnit
     */
    @Test
    void test4x3CondensedRings() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer m = TestMoleculeFactory.make4x3CondensedRings();
            IAtomContainer ac = layout(m);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     *  A unit test for JUnit
     */
    @Test
    void testPhenylEthylBenzene() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer m = TestMoleculeFactory.makePhenylEthylBenzene();
            IAtomContainer ac = layout(m);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     *  A unit test for JUnit
     */
    @Test
    void testSpiroRings() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer m = TestMoleculeFactory.makeSpiroRings();
            IAtomContainer ac = layout(m);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     *  A unit test for JUnit
     */
    @Test
    void testMethylDecaline() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer m = TestMoleculeFactory.makeMethylDecaline();
            IAtomContainer ac = layout(m);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     *  A unit test for JUnit
     */
    @Test
    void testBranchedAliphatic() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer m = TestMoleculeFactory.makeBranchedAliphatic();
            IAtomContainer ac = layout(m);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     *  A unit test for JUnit
     */
    @Test
    void testDiamantane() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer m = TestMoleculeFactory.makeDiamantane();
            IAtomContainer ac = layout(m);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     *  A unit test for JUnit
     *
     *@exception  Exception  thrown if something goes wrong
     *@cdk.bug 1670871
     */
    @Test
    void testBug1670871() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
            IAtomContainer mol = sp.parseSmiles("CC(=O)OC1C=CC(SC23CC4CC(CC(C4)C2)C3)N(C1SC56CC7CC(CC(C7)C5)C6)C(C)=O");
            IAtomContainer ac = layout(mol);
            //MoleculeViewer2D.display(new AtomContainer(ac), false);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     *  A unit test for JUnit
     */
    @Test
    void testEthylCyclohexane() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer m = TestMoleculeFactory.makeEthylCyclohexane();
            IAtomContainer ac = layout(m);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     *  A unit test for JUnit
     */
    @Test
    void testBicycloRings() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer m = TestMoleculeFactory.makeBicycloRings();
            IAtomContainer ac = layout(m);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     *  A unit test for JUnit
     */
    IAtomContainer makeJhao3() throws Exception {
        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("C=C1C2=CC13(CC23)");
        return mol;
    }

    /**
     *  A unit test for JUnit
     */
    IAtomContainer makeJhao4() throws Exception {
        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("CCC3C1CC23(CC12)");
        return mol;
    }

    /**
     *  A unit test for JUnit
     */
    @Test
    void testBenzene() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
            IAtomContainer mol = sp.parseSmiles("c1ccccc1");
            IAtomContainer ac = layout(mol);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     * @cdk.bug 780545
     */
    @Test
    void testBug780545() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            IAtomContainer mol = SilentChemObjectBuilder.getInstance().newAtomContainer();
            mol.addAtom(new Atom("C"));
            IAtomContainer ac = layout(mol);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
        });
    }

    /**
     * @cdk.bug 1598409
     */
    @Test
    void testBug1598409() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            String smiles = "c1(:c(:c2-C(-c3:c(-C(=O)-c:2:c(:c:1-[H])-[H]):c(:c(:c(:c:3-[H])-[H])-N(-[H])-[H])-[H])=O)-[H])-[H]";
            SmilesParser parser = new SmilesParser(SilentChemObjectBuilder.getInstance());
            IAtomContainer cdkMol = parser.parseSmiles(smiles);
            layout(cdkMol);
        });
    }

    /**
     * @cdk.bug 1572062
     */
    @Test
    void testBug1572062() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            String filename = "sdg_test.mol";

            //		set up molecule reader
            InputStream ins = this.getClass().getResourceAsStream(filename);
            ISimpleChemObjectReader molReader = new MDLV2000Reader(ins, Mode.STRICT);

            //		read molecule
            IAtomContainer molecule = molReader.read(DefaultChemObjectBuilder.getInstance().newInstance(
                    IAtomContainer.class));

            //		rebuild 2D coordinates
            for (int i = 0; i < 10; i++) {
                layout(molecule);
            }
        });
    }

    /**
     * @cdk.bug 884993
     */
    void testBug884993() throws Exception {
        SmilesParser sp = new SmilesParser(DefaultChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("[N+](=O)([O-])C1=C(O)C(=CC(=C1)[N+](=O)[O-])[N+](=O)[O-].C23N(CCCC2)CCCC3");
        IAtomContainer ac = layout(mol);
        Assertions.assertTrue(GeometryUtil.has2DCoordinates(ac));
    }

    /**
     * Test for bug #1677912 "SDG JUnit test hangs"
     * The SMILES parsing takes hence a longer timeout.
     * @cdk.bug 1677912
     */
    @Test
    void testBug1677912SDGHangs() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            // Parse the SMILES
            String smiles = "[NH](-[CH]1-[CH]2-[CH2]-[CH]3-[CH2]-[CH]-1-[CH2]-[CH](-[CH2]-2)-[CH2]-3)-C(=O)-C(=O)-[CH2]-c1:n:c(:c(:[cH]:c:1-C(=O)-O-[CH3])-C(=O)-O-[CH3])-[CH2]-C(=O)-C(=O)-[NH]-[CH]1-[CH]2-[CH2]-[CH]3-[CH2]-[CH]-1-[CH2]-[CH](-[CH2]-2)-[CH2]-3";
            SmilesParser smilesParser = new SmilesParser(DefaultChemObjectBuilder.getInstance());
            IAtomContainer molecule = smilesParser.parseSmiles(smiles);

            // Generate 2D coordinates
            layout(molecule);

            // Test completed, no timeout occurred
        });
    }

    /**
     * @cdk.bug 1714794
     */
    @Test
    void testBug1714794() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            String problematicMol2AsSmiles = "N1c2c(c3c(c4c(c(c3O)C)OC(OC=CC(C(C(C(C(C(C(C(C=CC=C(C1=O)C)C)O)C)O)C)OC(=O)C)C)OC)(C4=O)C)c(c2C=NN(C12CC3CC(C1)CC(C2)C3)C)O)O";
            SmilesParser parser = new SmilesParser(SilentChemObjectBuilder.getInstance());
            IAtomContainer cdkMol = parser.parseSmiles(problematicMol2AsSmiles);
            long t0 = System.nanoTime();
            layout(cdkMol);
            long t1 = System.nanoTime();
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(cdkMol));

            String problematicMol2 = "@<TRIPOS>MOLECULE\n" + "mol_197219.smi\n" + " 129 135 0 0 0\n" + "SMALL\n"
                    + "GASTEIGER\n" + "Energy = 0\n" + "\n" + "@<TRIPOS>ATOM\n"
                    + "      1 N1          0.0000    0.0000    0.0000 N.am    1  <1>        -0.2782\n"
                    + "      2 H1          0.0000    0.0000    0.0000 H       1  <1>         0.1552\n"
                    + "      3 C1          0.0000    0.0000    0.0000 C.ar    1  <1>         0.0886\n"
                    + "      4 C2          0.0000    0.0000    0.0000 C.ar    1  <1>         0.1500\n"
                    + "      5 C3          0.0000    0.0000    0.0000 C.ar    1  <1>         0.0714\n"
                    + "      6 C4          0.0000    0.0000    0.0000 C.ar    1  <1>         0.0456\n"
                    + "      7 C5          0.0000    0.0000    0.0000 C.ar    1  <1>         0.0788\n"
                    + "      8 C6          0.0000    0.0000    0.0000 C.ar    1  <1>         0.1435\n"
                    + "      9 C7          0.0000    0.0000    0.0000 C.ar    1  <1>         0.0342\n"
                    + "     10 C8          0.0000    0.0000    0.0000 C.ar    1  <1>         0.1346\n"
                    + "     11 O1          0.0000    0.0000    0.0000 O.3     1  <1>        -0.5057\n"
                    + "     12 H2          0.0000    0.0000    0.0000 H       1  <1>         0.2922\n"
                    + "     13 C9          0.0000    0.0000    0.0000 C.3     1  <1>        -0.0327\n"
                    + "     14 H3          0.0000    0.0000    0.0000 H       1  <1>         0.0280\n"
                    + "     15 H4          0.0000    0.0000    0.0000 H       1  <1>         0.0280\n"
                    + "     16 H5          0.0000    0.0000    0.0000 H       1  <1>         0.0280\n"
                    + "     17 O2          0.0000    0.0000    0.0000 O.3     1  <1>        -0.4436\n"
                    + "     18 C10         0.0000    0.0000    0.0000 C.3     1  <1>         0.3143\n"
                    + "     19 O3          0.0000    0.0000    0.0000 O.2     1  <1>        -0.4528\n"
                    + "     20 C11         0.0000    0.0000    0.0000 C.2     1  <1>         0.0882\n"
                    + "     21 H6          0.0000    0.0000    0.0000 H       1  <1>         0.1022\n"
                    + "     22 C12         0.0000    0.0000    0.0000 C.2     1  <1>        -0.0208\n"
                    + "     23 H7          0.0000    0.0000    0.0000 H       1  <1>         0.0628\n"
                    + "     24 C13         0.0000    0.0000    0.0000 C.3     1  <1>         0.0854\n"
                    + "     25 H8          0.0000    0.0000    0.0000 H       1  <1>         0.0645\n"
                    + "     26 C14         0.0000    0.0000    0.0000 C.3     1  <1>         0.0236\n"
                    + "     27 H9          0.0000    0.0000    0.0000 H       1  <1>         0.0362\n"
                    + "     28 C15         0.0000    0.0000    0.0000 C.3     1  <1>         0.1131\n"
                    + "     29 H10         0.0000    0.0000    0.0000 H       1  <1>         0.0741\n"
                    + "     30 C16         0.0000    0.0000    0.0000 C.3     1  <1>         0.0200\n"
                    + "     31 H11         0.0000    0.0000    0.0000 H       1  <1>         0.0359\n"
                    + "     32 C17         0.0000    0.0000    0.0000 C.3     1  <1>         0.0661\n"
                    + "     33 H12         0.0000    0.0000    0.0000 H       1  <1>         0.0600\n"
                    + "     34 C18         0.0000    0.0000    0.0000 C.3     1  <1>         0.0091\n"
                    + "     35 H13         0.0000    0.0000    0.0000 H       1  <1>         0.0348\n"
                    + "     36 C19         0.0000    0.0000    0.0000 C.3     1  <1>         0.0661\n"
                    + "     37 H14         0.0000    0.0000    0.0000 H       1  <1>         0.0602\n"
                    + "     38 C20         0.0000    0.0000    0.0000 C.3     1  <1>         0.0009\n"
                    + "     39 H15         0.0000    0.0000    0.0000 H       1  <1>         0.0365\n"
                    + "     40 C21         0.0000    0.0000    0.0000 C.2     1  <1>        -0.0787\n"
                    + "     41 H16         0.0000    0.0000    0.0000 H       1  <1>         0.0576\n"
                    + "     42 C22         0.0000    0.0000    0.0000 C.2     1  <1>        -0.0649\n"
                    + "     43 H17         0.0000    0.0000    0.0000 H       1  <1>         0.0615\n"
                    + "     44 C23         0.0000    0.0000    0.0000 C.2     1  <1>        -0.0542\n"
                    + "     45 H18         0.0000    0.0000    0.0000 H       1  <1>         0.0622\n"
                    + "     46 C24         0.0000    0.0000    0.0000 C.2     1  <1>         0.0115\n"
                    + "     47 C25         0.0000    0.0000    0.0000 C.2     1  <1>         0.2441\n"
                    + "     48 O4          0.0000    0.0000    0.0000 O.2     1  <1>        -0.2702\n"
                    + "     49 C26         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0348\n"
                    + "     50 H19         0.0000    0.0000    0.0000 H       1  <1>         0.0279\n"
                    + "     51 H20         0.0000    0.0000    0.0000 H       1  <1>         0.0279\n"
                    + "     52 H21         0.0000    0.0000    0.0000 H       1  <1>         0.0279\n"
                    + "     53 C27         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0566\n"
                    + "     54 H22         0.0000    0.0000    0.0000 H       1  <1>         0.0236\n"
                    + "     55 H23         0.0000    0.0000    0.0000 H       1  <1>         0.0236\n"
                    + "     56 H24         0.0000    0.0000    0.0000 H       1  <1>         0.0236\n"
                    + "     57 O5          0.0000    0.0000    0.0000 O.3     1  <1>        -0.3909\n"
                    + "     58 H25         0.0000    0.0000    0.0000 H       1  <1>         0.2098\n"
                    + "     59 C28         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0577\n"
                    + "     60 H26         0.0000    0.0000    0.0000 H       1  <1>         0.0234\n"
                    + "     61 H27         0.0000    0.0000    0.0000 H       1  <1>         0.0234\n"
                    + "     62 H28         0.0000    0.0000    0.0000 H       1  <1>         0.0234\n"
                    + "     63 O6          0.0000    0.0000    0.0000 O.3     1  <1>        -0.3910\n"
                    + "     64 H29         0.0000    0.0000    0.0000 H       1  <1>         0.2098\n"
                    + "     65 C29         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0567\n"
                    + "     66 H30         0.0000    0.0000    0.0000 H       1  <1>         0.0234\n"
                    + "     67 H31         0.0000    0.0000    0.0000 H       1  <1>         0.0234\n"
                    + "     68 H32         0.0000    0.0000    0.0000 H       1  <1>         0.0234\n"
                    + "     69 O7          0.0000    0.0000    0.0000 O.3     1  <1>        -0.4608\n"
                    + "     70 C30         0.0000    0.0000    0.0000 C.2     1  <1>         0.3042\n"
                    + "     71 O8          0.0000    0.0000    0.0000 O.2     1  <1>        -0.2512\n"
                    + "     72 C31         0.0000    0.0000    0.0000 C.3     1  <1>         0.0332\n"
                    + "     73 H33         0.0000    0.0000    0.0000 H       1  <1>         0.0342\n"
                    + "     74 H34         0.0000    0.0000    0.0000 H       1  <1>         0.0342\n"
                    + "     75 H35         0.0000    0.0000    0.0000 H       1  <1>         0.0342\n"
                    + "     76 C32         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0564\n"
                    + "     77 H36         0.0000    0.0000    0.0000 H       1  <1>         0.0234\n"
                    + "     78 H37         0.0000    0.0000    0.0000 H       1  <1>         0.0234\n"
                    + "     79 H38         0.0000    0.0000    0.0000 H       1  <1>         0.0234\n"
                    + "     80 O9          0.0000    0.0000    0.0000 O.3     1  <1>        -0.3753\n"
                    + "     81 C33         0.0000    0.0000    0.0000 C.3     1  <1>         0.0372\n"
                    + "     82 H39         0.0000    0.0000    0.0000 H       1  <1>         0.0524\n"
                    + "     83 H40         0.0000    0.0000    0.0000 H       1  <1>         0.0524\n"
                    + "     84 H41         0.0000    0.0000    0.0000 H       1  <1>         0.0524\n"
                    + "     85 C34         0.0000    0.0000    0.0000 C.2     1  <1>         0.2505\n"
                    + "     86 O10         0.0000    0.0000    0.0000 O.2     1  <1>        -0.2836\n"
                    + "     87 C35         0.0000    0.0000    0.0000 C.3     1  <1>         0.0210\n"
                    + "     88 H42         0.0000    0.0000    0.0000 H       1  <1>         0.0309\n"
                    + "     89 H43         0.0000    0.0000    0.0000 H       1  <1>         0.0309\n"
                    + "     90 H44         0.0000    0.0000    0.0000 H       1  <1>         0.0309\n"
                    + "     91 C36         0.0000    0.0000    0.0000 C.ar    1  <1>         0.1361\n"
                    + "     92 C37         0.0000    0.0000    0.0000 C.ar    1  <1>         0.0613\n"
                    + "     93 C38         0.0000    0.0000    0.0000 C.2     1  <1>         0.0580\n"
                    + "     94 H45         0.0000    0.0000    0.0000 H       1  <1>         0.0853\n"
                    + "     95 N2          0.0000    0.0000    0.0000 N.2     1  <1>        -0.1915\n"
                    + "     96 N3          0.0000    0.0000    0.0000 N.pl3   1  <1>        -0.2525\n"
                    + "     97 C39         0.0000    0.0000    0.0000 C.3     1  <1>         0.0525\n"
                    + "     98 C40         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0271\n"
                    + "     99 H46         0.0000    0.0000    0.0000 H       1  <1>         0.0289\n"
                    + "    100 H47         0.0000    0.0000    0.0000 H       1  <1>         0.0289\n"
                    + "    101 C41         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0385\n"
                    + "    102 H48         0.0000    0.0000    0.0000 H       1  <1>         0.0302\n"
                    + "    103 C42         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0472\n"
                    + "    104 H49         0.0000    0.0000    0.0000 H       1  <1>         0.0271\n"
                    + "    105 H50         0.0000    0.0000    0.0000 H       1  <1>         0.0271\n"
                    + "    106 C43         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0385\n"
                    + "    107 H51         0.0000    0.0000    0.0000 H       1  <1>         0.0302\n"
                    + "    108 C44         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0271\n"
                    + "    109 H52         0.0000    0.0000    0.0000 H       1  <1>         0.0289\n"
                    + "    110 H53         0.0000    0.0000    0.0000 H       1  <1>         0.0289\n"
                    + "    111 C45         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0472\n"
                    + "    112 H54         0.0000    0.0000    0.0000 H       1  <1>         0.0271\n"
                    + "    113 H55         0.0000    0.0000    0.0000 H       1  <1>         0.0271\n"
                    + "    114 C46         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0385\n"
                    + "    115 H56         0.0000    0.0000    0.0000 H       1  <1>         0.0302\n"
                    + "    116 C47         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0271\n"
                    + "    117 H57         0.0000    0.0000    0.0000 H       1  <1>         0.0289\n"
                    + "    118 H58         0.0000    0.0000    0.0000 H       1  <1>         0.0289\n"
                    + "    119 C48         0.0000    0.0000    0.0000 C.3     1  <1>        -0.0472\n"
                    + "    120 H59         0.0000    0.0000    0.0000 H       1  <1>         0.0271\n"
                    + "    121 H60         0.0000    0.0000    0.0000 H       1  <1>         0.0271\n"
                    + "    122 C49         0.0000    0.0000    0.0000 C.3     1  <1>         0.0189\n"
                    + "    123 H61         0.0000    0.0000    0.0000 H       1  <1>         0.0444\n"
                    + "    124 H62         0.0000    0.0000    0.0000 H       1  <1>         0.0444\n"
                    + "    125 H63         0.0000    0.0000    0.0000 H       1  <1>         0.0444\n"
                    + "    126 O11         0.0000    0.0000    0.0000 O.3     1  <1>        -0.5054\n"
                    + "    127 H64         0.0000    0.0000    0.0000 H       1  <1>         0.2922\n"
                    + "    128 O12         0.0000    0.0000    0.0000 O.3     1  <1>        -0.5042\n"
                    + "    129 H65         0.0000    0.0000    0.0000 H       1  <1>         0.2923\n" + "@<TRIPOS>BOND\n"
                    + "     1     1     2    1\n" + "     2     1     3    1\n" + "     3     3     4   ar\n"
                    + "     4     4     5   ar\n" + "     5     5     6   ar\n" + "     6     6     7   ar\n"
                    + "     7     7     8   ar\n" + "     8     8     9   ar\n" + "     9     9    10   ar\n"
                    + "    10     5    10   ar\n" + "    11    10    11    1\n" + "    12    11    12    1\n"
                    + "    13     9    13    1\n" + "    14    13    14    1\n" + "    15    13    15    1\n"
                    + "    16    13    16    1\n" + "    17     8    17    1\n" + "    18    17    18    1\n"
                    + "    19    18    19    1\n" + "    20    19    20    1\n" + "    21    20    21    1\n"
                    + "    22    20    22    2\n" + "    23    22    23    1\n" + "    24    22    24    1\n"
                    + "    25    24    25    1\n" + "    26    24    26    1\n" + "    27    26    27    1\n"
                    + "    28    26    28    1\n" + "    29    28    29    1\n" + "    30    28    30    1\n"
                    + "    31    30    31    1\n" + "    32    30    32    1\n" + "    33    32    33    1\n"
                    + "    34    32    34    1\n" + "    35    34    35    1\n" + "    36    34    36    1\n"
                    + "    37    36    37    1\n" + "    38    36    38    1\n" + "    39    38    39    1\n"
                    + "    40    38    40    1\n" + "    41    40    41    1\n" + "    42    40    42    2\n"
                    + "    43    42    43    1\n" + "    44    42    44    1\n" + "    45    44    45    1\n"
                    + "    46    44    46    2\n" + "    47    46    47    1\n" + "    48     1    47   am\n"
                    + "    49    47    48    2\n" + "    50    46    49    1\n" + "    51    49    50    1\n"
                    + "    52    49    51    1\n" + "    53    49    52    1\n" + "    54    38    53    1\n"
                    + "    55    53    54    1\n" + "    56    53    55    1\n" + "    57    53    56    1\n"
                    + "    58    36    57    1\n" + "    59    57    58    1\n" + "    60    34    59    1\n"
                    + "    61    59    60    1\n" + "    62    59    61    1\n" + "    63    59    62    1\n"
                    + "    64    32    63    1\n" + "    65    63    64    1\n" + "    66    30    65    1\n"
                    + "    67    65    66    1\n" + "    68    65    67    1\n" + "    69    65    68    1\n"
                    + "    70    28    69    1\n" + "    71    69    70    1\n" + "    72    70    71    2\n"
                    + "    73    70    72    1\n" + "    74    72    73    1\n" + "    75    72    74    1\n"
                    + "    76    72    75    1\n" + "    77    26    76    1\n" + "    78    76    77    1\n"
                    + "    79    76    78    1\n" + "    80    76    79    1\n" + "    81    24    80    1\n"
                    + "    82    80    81    1\n" + "    83    81    82    1\n" + "    84    81    83    1\n"
                    + "    85    81    84    1\n" + "    86    18    85    1\n" + "    87     7    85    1\n"
                    + "    88    85    86    2\n" + "    89    18    87    1\n" + "    90    87    88    1\n"
                    + "    91    87    89    1\n" + "    92    87    90    1\n" + "    93     6    91   ar\n"
                    + "    94    91    92   ar\n" + "    95     3    92   ar\n" + "    96    92    93    1\n"
                    + "    97    93    94    1\n" + "    98    93    95    2\n" + "    99    95    96    1\n"
                    + "   100    96    97    1\n" + "   101    97    98    1\n" + "   102    98    99    1\n"
                    + "   103    98   100    1\n" + "   104    98   101    1\n" + "   105   101   102    1\n"
                    + "   106   101   103    1\n" + "   107   103   104    1\n" + "   108   103   105    1\n"
                    + "   109   103   106    1\n" + "   110   106   107    1\n" + "   111   106   108    1\n"
                    + "   112   108   109    1\n" + "   113   108   110    1\n" + "   114    97   108    1\n"
                    + "   115   106   111    1\n" + "   116   111   112    1\n" + "   117   111   113    1\n"
                    + "   118   111   114    1\n" + "   119   114   115    1\n" + "   120   114   116    1\n"
                    + "   121   116   117    1\n" + "   122   116   118    1\n" + "   123    97   116    1\n"
                    + "   124   114   119    1\n" + "   125   119   120    1\n" + "   126   119   121    1\n"
                    + "   127   101   119    1\n" + "   128    96   122    1\n" + "   129   122   123    1\n"
                    + "   130   122   124    1\n" + "   131   122   125    1\n" + "   132    91   126    1\n"
                    + "   133   126   127    1\n" + "   134     4   128    1\n" + "   135   128   129    1\n";
            Mol2Reader r = new Mol2Reader(new StringReader(problematicMol2));
            IChemModel model = r.read(SilentChemObjectBuilder.getInstance().newInstance(IChemModel.class));
            final IAtomContainer mol = model.getMoleculeSet().getAtomContainer(0);
            layout(mol);
            Assertions.assertTrue(GeometryUtil.has2DCoordinates(mol));
        });
    }

    IAtomContainer makeTetraMethylCycloButane() {
        IAtomContainer mol = DefaultChemObjectBuilder.getInstance().newInstance(IAtomContainer.class);
        mol.addAtom(new Atom("C")); // 1
        mol.addAtom(new Atom("C")); // 2
        mol.addAtom(new Atom("C")); // 3
        mol.addAtom(new Atom("C")); // 4
        mol.addAtom(new Atom("C")); // 5
        mol.addAtom(new Atom("C")); // 6
        mol.addAtom(new Atom("C")); // 7
        mol.addAtom(new Atom("C")); // 8

        mol.addBond(0, 1, IBond.Order.SINGLE); // 1
        mol.addBond(1, 2, IBond.Order.SINGLE); // 2
        mol.addBond(2, 3, IBond.Order.SINGLE); // 3
        mol.addBond(3, 0, IBond.Order.SINGLE); // 4
        mol.addBond(0, 4, IBond.Order.SINGLE); // 5
        mol.addBond(1, 5, IBond.Order.SINGLE); // 6
        mol.addBond(2, 6, IBond.Order.SINGLE); // 7
        mol.addBond(3, 7, IBond.Order.SINGLE); // 8
        return mol;
    }

    IAtomContainer makeJhao1() {
        IAtomContainer mol = DefaultChemObjectBuilder.getInstance().newInstance(IAtomContainer.class);
        mol.addAtom(new Atom("C")); // 1
        mol.addAtom(new Atom("C")); // 2
        mol.addAtom(new Atom("C")); // 3
        mol.addAtom(new Atom("C")); // 4
        mol.addAtom(new Atom("C")); // 5
        mol.addAtom(new Atom("C")); // 6
        mol.addAtom(new Atom("C")); // 7
        mol.addAtom(new Atom("O")); // 8
        mol.addAtom(new Atom("C")); // 9

        mol.addBond(0, 1, IBond.Order.SINGLE); // 1
        mol.addBond(0, 3, IBond.Order.SINGLE); // 2
        mol.addBond(0, 4, IBond.Order.SINGLE); // 3
        mol.addBond(0, 7, IBond.Order.SINGLE); // 4
        mol.addBond(1, 4, IBond.Order.SINGLE); // 5
        mol.addBond(1, 5, IBond.Order.SINGLE); // 6
        mol.addBond(1, 6, IBond.Order.SINGLE); // 7
        mol.addBond(2, 3, IBond.Order.SINGLE); // 8
        mol.addBond(2, 5, IBond.Order.SINGLE); // 9
        mol.addBond(2, 6, IBond.Order.SINGLE); // 10
        mol.addBond(2, 7, IBond.Order.SINGLE); // 11
        mol.addBond(3, 8, IBond.Order.SINGLE); // 12
        return mol;
    }

    IAtomContainer makeJhao2() {
        IAtomContainer mol = DefaultChemObjectBuilder.getInstance().newInstance(IAtomContainer.class);
        mol.addAtom(new Atom("C")); // 1
        mol.addAtom(new Atom("C")); // 2
        mol.addAtom(new Atom("C")); // 3
        mol.addAtom(new Atom("C")); // 4
        mol.addAtom(new Atom("C")); // 5
        mol.addAtom(new Atom("C")); // 6
        mol.addAtom(new Atom("C")); // 7
        mol.addAtom(new Atom("O")); // 8
        mol.addAtom(new Atom("C")); // 9

        mol.addBond(0, 1, IBond.Order.SINGLE); // 1
        mol.addBond(0, 3, IBond.Order.SINGLE); // 2
        mol.addBond(0, 4, IBond.Order.SINGLE); // 3
        mol.addBond(0, 7, IBond.Order.SINGLE); // 4
        mol.addBond(1, 5, IBond.Order.SINGLE); // 5
        mol.addBond(1, 6, IBond.Order.SINGLE); // 6
        mol.addBond(1, 7, IBond.Order.SINGLE); // 7
        mol.addBond(2, 3, IBond.Order.SINGLE); // 8
        mol.addBond(2, 4, IBond.Order.SINGLE); // 9
        mol.addBond(2, 5, IBond.Order.SINGLE); // 10
        mol.addBond(2, 6, IBond.Order.SINGLE); // 11
        mol.addBond(3, 8, IBond.Order.SINGLE); // 12
        return mol;
    }

    /**
     * @cdk.bug 1750968
     */
    IAtomContainer makeBug1750968() throws Exception {
        String filename = "data/mdl/bug_1750968.mol";

        //		set up molecule reader
        InputStream ins = this.getClass().getClassLoader().getResourceAsStream(filename);
        ISimpleChemObjectReader molReader = new MDLReader(ins, Mode.STRICT);

        //		read molecule
        return molReader.read(DefaultChemObjectBuilder.getInstance().newInstance(IAtomContainer.class));
    }

    /**
     * Test for StructureDiagramGenerator bug #1772609 "NPE with bridged rings in SDG/RingPlacer".
     * In method RingPlacer.placeBridgedRing(...) it could happen, that not all atoms of an unplaced
     * ring were selected for placing. Thus, those atoms later lacked 2D coordinates (they were null)
     * and the RingPlacer crashed with a NullPointerException such as:
     *
     * java.lang.NullPointerException
     *   at javax.vecmath.Tuple2d.<init>(Tuple2d.java:66)
     *   at javax.vecmath.Vector2d.<init>(Vector2d.java:74)
     *   at org.openscience.cdk.layout.RingPlacer.placeFusedRing(RingPlacer.java:379)
     *   at org.openscience.cdk.layout.RingPlacer.placeRing(RingPlacer.java:99)
     *   at org.openscience.cdk.layout.RingPlacer.placeConnectedRings(RingPlacer.java:663)
     *   at org.openscience.cdk.layout.StructureDiagramGenerator.layoutRingSet(StructureDiagramGenerator.java:516)
     *   at org.openscience.cdk.layout.StructureDiagramGenerator.generateCoordinates(StructureDiagramGenerator.java:379)
     *   at org.openscience.cdk.layout.StructureDiagramGenerator.generateCoordinates(StructureDiagramGenerator.java:445)
     *
     * Author: Andreas Schueller <a.schueller@chemie.uni-frankfurt.de>
     * @cdk.bug 1772609
     */
    @Test
    void testNPEWithBridgedRingsBug1772609() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            // set up molecule reader
            String filename = "bug1772609.mol";
            InputStream ins = this.getClass().getResourceAsStream(filename);
            ISimpleChemObjectReader molReader = new MDLV2000Reader(ins, Mode.STRICT);

            // read molecule
            IAtomContainer molecule = molReader.read(SilentChemObjectBuilder.getInstance().newInstance(
                    IAtomContainer.class));

            // rebuild 2D coordinates
            // repeat this 10 times since the bug does only occur by chance
            try {
                for (int i = 0; i < 10; i++) {
                    layout(molecule);
                }
            } catch (Exception ex) {
                LoggingToolFactory.createLoggingTool(StructureDiagramGeneratorTest.class)
                                  .warn("Unexpected Error:", ex);
                Assertions.fail("Test failed trying to layout bridged ring systems.");
            }
        });
    }

    /**
     * Test for bug #1784850 "SDG hangs in infinite loop".
     * Fixed by correcting the safteyCounter check.
     *
     * Author: Andreas Schueller <a.schueller@chemie.uni-frankfurt.de>
     * @exception Exception is thown if something goes wrong
     * @cdk.bug 1784850
     */
    @Test
    void testBug1784850InfiniteLoop() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            // set up molecule reader
            String filename = "bug1784850.mol";
            InputStream ins = this.getClass().getResourceAsStream(filename);
            ISimpleChemObjectReader molReader = new MDLV2000Reader(ins, Mode.STRICT);

            // read molecule
            IAtomContainer molecule = molReader.read(DefaultChemObjectBuilder.getInstance().newInstance(
                    IAtomContainer.class));

            // rebuild 2D coordinates
            layout(molecule);

            // test completed, no timeout occurred
        });
    }

    /**
    * For the SMILES compound below (the largest molecule in Chembl) a
    * handful of atoms had invalid (NaN) Double coordinates.
    *
    * @throws Exception if the test failed
    * @cdk.bug 2842445
    */
    @Test
    void testBug2843445NaNCoords() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2000), () -> {
            SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
            String smiles = "CCCC[C@H](NC(=O)[C@H](CCC(O)=O)NC(=O)[C@@H](NC(=O)[C@@H](CCCC)NC"
                    + "(=O)[C@H](CC(N)=O)NC(=O)[C@H](CCC\\N=C(\\N)N)NC(=O)[C@H](CC(C)C)NC"
                    + "(=O)[C@H](CC(C)C)NC(=O)[C@H](CC1=CNC=N1)NC(=O)[C@H](CC1=CC=CC=C1"
                    + ")NC(=O)[C@@H](NC(=O)[C@H](CC(C)C)NC(=O)[C@H](CC(O)=O)NC(=O)[C@@H"
                    + "](NC(=O)[C@H](CO)NC(=O)[C@@H](NC(=O)[C@@H]1CCCN1C(=O)[C@@H]1CCCN"
                    + "1C(=O)[C@H](CC(O)=O)NC(=O)[C@H](CC(O)=O)NC(=O)[C@@H](N)CC(N)=O)["
                    + "C@@H](C)CC)[C@@H](C)CC)[C@@H](C)O)[C@@H](C)CC)C(=O)N[C@@H](C)C(="
                    + "O)N[C@@H](CCC\\N=C(\\N)N)C(=O)N[C@@H]([C@@H](C)CC)C(=O)N[C@@H](CCC"
                    + "(O)=O)C(=O)N[C@@H](CC(N)=O)C(=O)N[C@@H](CCC(=O)OC)C(=O)N[C@@H](C"
                    + "CC\\N=C(\\N)N)C(=O)N[C@@H](CCC(O)=O)C(=O)N[C@@H](CCC(O)=O)C(=O)N[C"
                    + "@@H](C)C(=O)NCC(=O)N[C@@H](CCCCN)C(=O)N[C@@H](CC(N)=O)C(=O)N[C@@"
                    + "H](CCC\\N=C(\\N)N)C(=O)N[C@@H](CCCCN)C(=O)N[C@@H](CC1=CC=C(O)C=C1)"
                    + "C(=O)N[C@@H](CC(C)C)C(=O)N[C@@H](CC(O)=O)C(=O)N[C@@H](CCC(O)=O)C" + "(=O)N[C@@H](C(C)C)C(N)=O";
            IAtomContainer mol = sp.parseSmiles(smiles);

            layout(mol);

            int invalidCoordCount = 0;
            for (IAtom atom : mol.atoms()) {
                if (Double.isNaN(atom.getPoint2d().x) || Double.isNaN(atom.getPoint2d().y)) {
                    invalidCoordCount++;
                }
            }
            Assertions.assertEquals(0, invalidCoordCount, "No 2d coordinates should be NaN");
        });
    }

    /**
     * The following SMILES compound gets null cordinates.
     *
     * @throws Exception if the test failed
     * @cdk.bug 1234
     */
    @Test
    void testBug1234() throws Exception {
        Assertions.assertThrows(CDKException.class, () -> {
            SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
            String smiles = "C1C1";

            IAtomContainer mol = sp.parseSmiles(smiles);
            layout(mol);

            int invalidCoordCount = 0;
            for (IAtom atom : mol.atoms()) {
                if (atom.getPoint2d() == null) {
                    invalidCoordCount++;
                }
            }
            Assertions.assertEquals(0, invalidCoordCount, "No 2d coordinates should be null");
        });
    }

    /**
     * Tests case where calling generateExperimentalCoordinates threw an NPE.
     *
     * @cdk.bug 1269
     */
    @Test
    void testBug1269() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
            String smiles = "O=C(O)[C@H](N)C"; // L-alanine, but any [C@H] will do
            IAtomContainer mol = sp.parseSmiles(smiles);

            SDG.setMolecule(mol);
            SDG.generateExperimentalCoordinates(new Vector2d(0, 1));
        });
    }

    /**
     * Does the SDG handle non-connected molecules?
     *
     * @cdk.bug 1279
     */
    @Test
    void testBug1279() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(2500), () -> {
            SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
            String smiles = "[NH4+].CP(=O)(O)CCC(N)C(=O)[O-]";

            IAtomContainer mol = sp.parseSmiles(smiles);

            layout(mol);
            for (IAtom atom : mol.atoms())
                Assertions.assertNotNull(atom.getPoint2d());
        });
    }

    @Test
    void alleneWithImplHDoesNotCauseNPE() throws Exception {

        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        String smiles = "CC=[C@]=CC";

        IAtomContainer mol = sp.parseSmiles(smiles);

        layout(mol);
    }

    @Test
    void pyrroleWithIdentityTemplate() throws Exception {

        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        String smiles = "C1=CNC=C1";

        StructureDiagramGenerator generator = new StructureDiagramGenerator();
        generator.setUseIdentityTemplates(true);

        IAtomContainer mol = sp.parseSmiles(smiles);

        generator.setMolecule(mol, false);
        generator.generateCoordinates();

        IAtom nitrogen = mol.getAtom(2);

        // nitrogen is lowest point
        assertThat(nitrogen.getPoint2d().y, lessThan(mol.getAtom(0).getPoint2d().y));
        assertThat(nitrogen.getPoint2d().y, lessThan(mol.getAtom(1).getPoint2d().y));
        assertThat(nitrogen.getPoint2d().y, lessThan(mol.getAtom(3).getPoint2d().y));
        assertThat(nitrogen.getPoint2d().y, lessThan(mol.getAtom(4).getPoint2d().y));
    }

    @Test
    void pyrroleWithoutIdentityTemplate() throws Exception {

        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        String smiles = "C1=CNC=C1";

        StructureDiagramGenerator generator = new StructureDiagramGenerator();
        generator.setUseIdentityTemplates(false);

        IAtomContainer mol = sp.parseSmiles(smiles);

        generator.setMolecule(mol, false);
        generator.generateCoordinates();

        double minY = Double.MAX_VALUE;
        int i = -1;

        // note if the SDG changes the nitrogen might be at
        // the bottom by chance when generated ab initio
        for (int j = 0; j < mol.getAtomCount(); j++) {
            IAtom atom = mol.getAtom(j);
            if (atom.getPoint2d().y < minY) {
                minY = atom.getPoint2d().y;
                i = j;
            }
        }

        // N is at index 2
        assertThat(i, not(2));
    }

    @Test
    void handleFragments() throws Exception {
        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("CCOCC.o1cccc1");
        layout(mol);
        for (IAtom atom : mol.atoms())
            Assertions.assertNotNull(atom.getPoint2d());
    }

    @Test
    void ionicBondsInAlCl3() throws Exception {
        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("[Al+3].[Cl-].[Cl-].[Cl-]");
        layout(mol);
        for (IAtom atom : mol.atoms())
            Assertions.assertNotNull(atom.getPoint2d());
        assertThat(mol.getAtom(0).getPoint2d().distance(mol.getAtom(1).getPoint2d()),
                   closeTo(1.5*SDG.getBondLength(), 0.001));
        assertThat(mol.getAtom(0).getPoint2d().distance(mol.getAtom(2).getPoint2d()),
                   closeTo(1.5*SDG.getBondLength(), 0.001));
        assertThat(mol.getAtom(0).getPoint2d().distance(mol.getAtom(3).getPoint2d()),
                   closeTo(1.5*SDG.getBondLength(), 0.001));
    }

    @Test
    void ionicBondsInK2CO3() throws Exception {
        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("[K+].[O-]C(=O)[O-].[K+]");
        layout(mol);
        for (IAtom atom : mol.atoms())
            Assertions.assertNotNull(atom.getPoint2d());
        assertThat(mol.getAtom(0).getPoint2d().distance(mol.getAtom(1).getPoint2d()),
                   closeTo(1.5*SDG.getBondLength(), 0.001));
        assertThat(mol.getAtom(4).getPoint2d().distance(mol.getAtom(5).getPoint2d()),
                   closeTo(1.5*SDG.getBondLength(), 0.001));
    }

    // subjective... since the real structure is lattice but looks better than a grid
    @Test
    void ionicBondsInLiAlH4() throws Exception {
        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("[Li+].[Al+3].[Cl-].[Cl-].[Cl-].[Cl-]");
        layout(mol);
        for (IAtom atom : mol.atoms())
            Assertions.assertNotNull(atom.getPoint2d());
        for (int i = 2; i < 5; i++) {
            double distLi = mol.getAtom(0).getPoint2d().distance(mol.getAtom(i).getPoint2d());
            double distAl = mol.getAtom(1).getPoint2d().distance(mol.getAtom(i).getPoint2d());
            double diffLi = distLi - 1.5*SDG.getBondLength();
            double diffAl = distAl - 1.5*SDG.getBondLength();
            if (Math.abs(diffLi) > 0.001 && Math.abs(diffAl) > 0.001)
                Assertions.fail("Chlorine must be bond length from Al or Li atoms");
        }
    }

    @Test
    void ionicBondsInSodiumBenzoate() throws Exception {
        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("[Na+].[O-]C(=O)c1ccccc1");
        layout(mol);
        for (IAtom atom : mol.atoms())
            Assertions.assertNotNull(atom.getPoint2d());
        assertThat(mol.getAtom(0).getPoint2d().distance(mol.getAtom(1).getPoint2d()),
                   closeTo(1.5*SDG.getBondLength(), 0.001));
    }

    // SMILES have been shuffled the smiles to make it harder... otherwise we
    // get it right by chance
    @Test
    void chembl12276() throws Exception {
        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("[Cl-].C(C1=CC=CC2=C(C=CC=C12)[N+](=O)[O-])[N+](C)(CCCl)CCCl");
        layout(mol);
        for (IAtom atom : mol.atoms())
            Assertions.assertNotNull(atom.getPoint2d());
        assertThat(mol.getAtom(0).getAtomicNumber(), is(17));
        assertThat(mol.getAtom(15).getAtomicNumber(), is(7));
        // Cl should be placed to the right, we used to bond these
        // but N+ with 4 bonds and is allready congested
        assertThat(mol.getAtom(0).getPoint2d().x,
                   greaterThan(mol.getAtom(15).getPoint2d().x + 1.5));
    }

    @Test
    void calciumOxide() throws Exception {
        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("[Ca+2].[O-2]");
        layout(mol);
        for (IAtom atom : mol.atoms())
            Assertions.assertNotNull(atom.getPoint2d());
        assertThat(mol.getAtom(0).getPoint2d().distance(mol.getAtom(1).getPoint2d()),
                   closeTo(1.5*SDG.getBondLength(), 0.001));
    }

    @Test
    void ethaneHCL() throws Exception {
        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("Cl.CC");
        layout(mol);
        for (IAtom atom : mol.atoms())
            Assertions.assertNotNull(atom.getPoint2d());
    }

    // An extreme test case suggest by Roger Sayle showing Humpty Dumpty reassembly
    @Test
    void multipleSalts() throws Exception {
        SmilesParser sp = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = sp.parseSmiles("[K+].[Al+3].[Cl-].[Cl-].[K+].[Cl-].[Cl-].[Al+3].[Cl-].[Pt+2]([NH3])[NH3].[Cl-].[Cl-].[Cl-].[O-][C+]([O-])[O-]");
        layout(mol);
        for (IAtom atom : mol.atoms())
            Assertions.assertNotNull(atom.getPoint2d());

        IAtom platinum = null;
        Set<IAtom> aluminiums = new HashSet<>();
        Set<IAtom> potassiums = new HashSet<>();
        Set<IAtom> chlorines = new HashSet<>();
        Set<IAtom> oxygens = new HashSet<>();
        for (IAtom atom : mol.atoms()) {
            if (atom.getAtomicNumber() == IElement.Cl)
                chlorines.add(atom);
            else if (atom.getAtomicNumber() == IElement.O)
                oxygens.add(atom);
            else if (atom.getAtomicNumber() == IElement.Al)
                aluminiums.add(atom);
            else if (atom.getAtomicNumber() == IElement.K)
                potassiums.add(atom);
            else if (atom.getAtomicNumber() == IElement.Pt)
                platinum = atom;
        }

        Assertions.assertNotNull(platinum);
        assertThat(potassiums.size(), is(2));
        assertThat(oxygens.size(), is(3));
        assertThat(chlorines.size(), is(8));

        // platin has two chlorines...
        int ptFound = 0;
        for (IAtom chlorine : chlorines) {
            double delta = chlorine.getPoint2d().distance(platinum.getPoint2d()) - 1.5*SDG.getBondLength();
            if (Math.abs(delta) < 0.01)
                ptFound++;
        }
        assertThat(ptFound, is(2));

        // K+ each have an oxygen
        for (IAtom potassium : potassiums) {
            int kFound = 0;
            for (IAtom oxygen : oxygens) {
                double delta = oxygen.getPoint2d().distance(potassium.getPoint2d()) - 1.5*SDG.getBondLength();
                if (Math.abs(delta) < 0.01)
                    kFound++;
            }
            assertThat(kFound, is(1));
        }

        // Al+3 each have 3 chlorines
        for (IAtom aluminium : aluminiums) {
            int clFound = 0;
            for (IAtom chlorine : chlorines) {
                double delta = chlorine.getPoint2d().distance(aluminium.getPoint2d()) - 1.5*SDG.getBondLength();
                if (Math.abs(delta) < 0.01)
                    clFound++;
            }
            assertThat(clFound, is(3));
        }
    }

    @Test
    void placeCrossingSgroupBrackets() throws Exception {
        IAtomContainer mol = SilentChemObjectBuilder.getInstance().newAtomContainer();
        mol.addAtom(new org.openscience.cdk.silent.Atom("C"));
        mol.addAtom(new org.openscience.cdk.silent.Atom("C"));
        mol.addAtom(new org.openscience.cdk.silent.Atom("C"));
        mol.addAtom(new org.openscience.cdk.silent.Atom("O"));
        mol.getAtom(0).setImplicitHydrogenCount(3);
        mol.getAtom(1).setImplicitHydrogenCount(2);
        mol.getAtom(2).setImplicitHydrogenCount(2);
        mol.getAtom(3).setImplicitHydrogenCount(1);
        mol.addBond(0, 1, IBond.Order.SINGLE);
        mol.addBond(1, 2, IBond.Order.SINGLE);
        mol.addBond(2, 3, IBond.Order.SINGLE);

        Sgroup sgroup = new Sgroup();
        sgroup.setType(SgroupType.CtabStructureRepeatUnit);
        sgroup.setSubscript("n");
        sgroup.putValue(SgroupKey.CtabConnectivity, "HT");
        sgroup.addAtom(mol.getAtom(1));
        sgroup.addAtom(mol.getAtom(2));
        sgroup.addBond(mol.getBond(0));
        sgroup.addBond(mol.getBond(2));
        Sgroup.add(mol, sgroup);

        layout(mol);
        List<SgroupBracket> brackets = sgroup.getValue(SgroupKey.CtabBracket);
        Assertions.assertNotNull(brackets);
        assertThat(brackets.size(), is(2));
    }

    @Test
    void placeNonCrossingSgroupBrackets() throws Exception {
        IAtomContainer mol = SilentChemObjectBuilder.getInstance().newAtomContainer();
        mol.addAtom(new org.openscience.cdk.silent.Atom("C"));
        mol.addAtom(new org.openscience.cdk.silent.Atom("C"));
        mol.addAtom(new org.openscience.cdk.silent.Atom("C"));
        mol.addAtom(new org.openscience.cdk.silent.Atom("O"));
        mol.getAtom(0).setImplicitHydrogenCount(3);
        mol.getAtom(1).setImplicitHydrogenCount(2);
        mol.getAtom(2).setImplicitHydrogenCount(2);
        mol.getAtom(3).setImplicitHydrogenCount(1);
        mol.addBond(0, 1, IBond.Order.SINGLE);
        mol.addBond(1, 2, IBond.Order.SINGLE);
        mol.addBond(2, 3, IBond.Order.SINGLE);

        Sgroup sgroup = new Sgroup();
        sgroup.setType(SgroupType.CtabStructureRepeatUnit);
        sgroup.setSubscript("n");
        sgroup.putValue(SgroupKey.CtabConnectivity, "HT");
        for (IAtom atom : mol.atoms())
            sgroup.addAtom(atom);
        Sgroup.add(mol, sgroup);

        layout(mol);
        List<SgroupBracket> brackets = sgroup.getValue(SgroupKey.CtabBracket);
        Assertions.assertNotNull(brackets);
        assertThat(brackets.size(), is(2));
    }

    @Test
    void placeOverlappingCrossingSgroupBrackets() throws Exception {
        IAtomContainer mol = SilentChemObjectBuilder.getInstance().newAtomContainer();
        mol.addAtom(new org.openscience.cdk.silent.Atom("C"));
        mol.addAtom(new org.openscience.cdk.silent.Atom("C"));
        mol.addAtom(new org.openscience.cdk.silent.Atom("C"));
        mol.addAtom(new org.openscience.cdk.silent.Atom("C"));
        mol.addAtom(new org.openscience.cdk.silent.Atom("O"));
        mol.getAtom(0).setImplicitHydrogenCount(3);
        mol.getAtom(1).setImplicitHydrogenCount(2);
        mol.getAtom(2).setImplicitHydrogenCount(2);
        mol.getAtom(3).setImplicitHydrogenCount(2);
        mol.getAtom(3).setImplicitHydrogenCount(1);
        mol.addBond(0, 1, IBond.Order.SINGLE);
        mol.addBond(1, 2, IBond.Order.SINGLE);
        mol.addBond(2, 3, IBond.Order.SINGLE);
        mol.addBond(3, 4, IBond.Order.SINGLE);

        Sgroup sgroup1 = new Sgroup();
        sgroup1.setType(SgroupType.CtabStructureRepeatUnit);
        sgroup1.setSubscript("n");
        sgroup1.putValue(SgroupKey.CtabConnectivity, "HT");
        sgroup1.addAtom(mol.getAtom(1));
        sgroup1.addAtom(mol.getAtom(2));
        sgroup1.addBond(mol.getBond(1));
        sgroup1.addBond(mol.getBond(2));

        Sgroup sgroup2 = new Sgroup();
        sgroup2.setType(SgroupType.CtabStructureRepeatUnit);
        sgroup2.setSubscript("m");
        sgroup2.putValue(SgroupKey.CtabConnectivity, "HT");
        sgroup2.addAtom(mol.getAtom(1));
        sgroup2.addAtom(mol.getAtom(2));
        sgroup2.addAtom(mol.getAtom(3));
        sgroup2.addBond(mol.getBond(1));
        sgroup2.addBond(mol.getBond(3));
        Sgroup.add(mol, Arrays.asList(sgroup1, sgroup2));

        layout(mol);
        List<SgroupBracket> brackets1 = sgroup1.getValue(SgroupKey.CtabBracket);
        Assertions.assertNotNull(brackets1);
        assertThat(brackets1.size(), is(2));
        List<SgroupBracket> brackets2 = sgroup2.getValue(SgroupKey.CtabBracket);
        Assertions.assertNotNull(brackets2);
        assertThat(brackets2.size(), is(2));
    }

    boolean isCrossing(IBond a, IBond b) {
        Point2d p1 = a.getBegin().getPoint2d();
        Point2d p2 = a.getEnd().getPoint2d();
        Point2d p3 = b.getBegin().getPoint2d();
        Point2d p4 = b.getEnd().getPoint2d();
        return Line2D.linesIntersect(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y, p4.x, p4.y);
    }

    @Test
    void positionalVariation() throws Exception {
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smipar.parseSmiles("c1ccccc1CCCC.*[R1].*C(=O)O");

        Sgroup sgroup1 = new Sgroup();
        sgroup1.setType(SgroupType.ExtMulticenter);
        assert mol.getBond(10).contains(mol.getAtom(10));
        sgroup1.addAtom(mol.getAtom(10));
        sgroup1.addBond(mol.getBond(10));
        sgroup1.addAtom(mol.getAtom(0));
        sgroup1.addAtom(mol.getAtom(1));
        sgroup1.addAtom(mol.getAtom(2));
        sgroup1.addAtom(mol.getAtom(3));
        sgroup1.addAtom(mol.getAtom(4));
        sgroup1.addAtom(mol.getAtom(5));

        Sgroup sgroup2 = new Sgroup();
        sgroup2.setType(SgroupType.ExtMulticenter);
        assert mol.getBond(11).contains(mol.getAtom(12));
        sgroup2.addAtom(mol.getAtom(12));
        sgroup2.addBond(mol.getBond(11));
        sgroup2.addAtom(mol.getAtom(0));
        sgroup2.addAtom(mol.getAtom(1));
        sgroup2.addAtom(mol.getAtom(2));
        sgroup2.addAtom(mol.getAtom(3));
        sgroup2.addAtom(mol.getAtom(4));
        sgroup2.addAtom(mol.getAtom(5));

        Sgroup.add(mol, Arrays.asList(sgroup1, sgroup2));
        layout(mol);

        int numCrossing = 0;
        for (int i = 0; i < 6; i++) {
            if (isCrossing(mol.getBond(i), mol.getBond(10)))
                numCrossing++;
            if (isCrossing(mol.getBond(i), mol.getBond(11)))
                numCrossing++;
        }

        Assertions.assertEquals(2, numCrossing);
    }

    @Test
    void disconnectedMultigroupPlacement() throws Exception {
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smipar.parseSmiles("c1ccccc1.c1ccccc1.c1ccccc1");

        // build multiple group Sgroup
        Sgroup sgroup = new Sgroup();
        sgroup.setType(SgroupType.CtabMultipleGroup);
        for (IAtom atom : mol.atoms())
            sgroup.addAtom(atom);
        List<IAtom> patoms = new ArrayList<>(6);
        for (IAtom atom : mol.atoms()) {
            patoms.add(atom);
            if (patoms.size() == 6)
                break;
        }
        sgroup.putValue(SgroupKey.CtabParentAtomList, patoms);
        Sgroup.add(mol, sgroup);
        layout(mol);
        for (int i = 0; i < 6; i++) {
            Assertions2d.assertEquals(mol.getAtom(i).getPoint2d(),
                                      mol.getAtom(i + 6).getPoint2d(),
                                      0.01);
            Assertions2d.assertEquals(mol.getAtom(i).getPoint2d(),
                                      mol.getAtom(i + 12).getPoint2d(),
                                      0.01);
        }
    }

    /**
     * These molecules are laid out 'H2N=NH2.H2N=NH2', ensure we give them more space than
     * usual (bond length)
     */
    @Test
    void dihydroazine() throws Exception {
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smipar.parseSmiles("N=N.N=N");
        layout(mol);
        assertThat(mol.getAtom(2).getPoint2d().x - mol.getAtom(1).getPoint2d().x,
                   is(greaterThan(SDG.getBondLength())));

    }

    @Test
    void NH4OH() throws Exception {
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smipar.parseSmiles("[NH4+].[OH-]");
        layout(mol);
        assertThat(mol.getAtom(1).getPoint2d().x - mol.getAtom(0).getPoint2d().x,
                   is(greaterThan(SDG.getBondLength())));

    }

    @Test
    void fragmentDoubleBondConfiguration() throws Exception {
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smipar.parseSmiles("C(\\C)=C/C.C(\\C)=C\\C.C(\\C)=C/C.C(\\C)=C\\C");
        layout(mol);
        List<IStereoElement> elements = StereoElementFactory.using2DCoordinates(mol).createAll();
        int numCis = 0;
        int numTrans = 0;
        for (IStereoElement se : elements) {
            if (se instanceof IDoubleBondStereochemistry) {
                IDoubleBondStereochemistry.Conformation config = ((IDoubleBondStereochemistry) se).getStereo();
                if (config == IDoubleBondStereochemistry.Conformation.TOGETHER)
                    numCis++;
                else if (config == IDoubleBondStereochemistry.Conformation.OPPOSITE)
                    numTrans++;
            }
        }
        assertThat(numCis, is(2));
        assertThat(numTrans, is(2));
    }

    @Test
    void setBondLength() {
        Assertions.assertThrows(UnsupportedOperationException.class, () -> {
            StructureDiagramGenerator sdg = new StructureDiagramGenerator();
            sdg.setBondLength(2);
        });
    }

    /**
     * Reaction from US20050272744A1 [0195], a bond is broken and made. The
     * reaction layout should not crash.
     */
    @Test
    void alignReactionBondBrokenAndMade() throws CDKException {
        String smiles = "[CH3:18][NH:19][CH3:20].[cH:14]1[cH:13][cH:12][c:11]([cH:16][cH:15]1)[CH2:10][O:9][C:1](=[O:17])[NH:2][C@H:3]2[CH2:8][C:6](=[O:7])[O:5][CH2:4]2>C1CCOC1>[CH3:18][N:19]([CH3:20])[C:6](=[O:7])[CH2:8][C@H:3]([CH2:4][OH:5])[NH:2][C:1](=[O:17])[O:9][CH2:10][c:11]1[cH:12][cH:13][cH:14][cH:15][cH:16]1";
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IReaction reaction =  smipar.parseReactionSmiles(smiles);
        StructureDiagramGenerator sdg = new StructureDiagramGenerator();
        sdg.setAlignMappedReaction(true);
        sdg.generateCoordinates(reaction);
        for (IAtom atom : ReactionManipulator.toMolecule(reaction).atoms())
            Assertions.assertNotNull(atom.getPoint2d());
    }

    @Test
    void alignReactionBondBrokenAndMade2() throws CDKException {
        String smiles = "[CH2:2]1[CH2:3][CH:4]2[CH2:5][CH2:6][CH:1]1[O:7]2.[IH:8]>>[OH:7][C@H:1]1[CH2:6][CH2:5][C@H:4]([I:8])[CH2:3][CH2:2]1";
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IReaction reaction =  smipar.parseReactionSmiles(smiles);
        StructureDiagramGenerator sdg = new StructureDiagramGenerator();
        sdg.setAlignMappedReaction(true);
        sdg.generateCoordinates(reaction);
        for (IAtom atom : ReactionManipulator.toMolecule(reaction).atoms())
            Assertions.assertNotNull(atom.getPoint2d());
    }

    // check if a ring is convex by inspecting the angles between the bonds
    private void assertConvex(IAtom[] atoms) {
        int ref = RingPlacer.winding(atoms[0], atoms[1], atoms[2]);
        for (int i = 3; i < atoms.length; i++) {
            if (ref != RingPlacer.winding(atoms[i-2], atoms[i-1], atoms[i]))
                Assertions.fail("Ring is not convex!");
        }
    }

    @Test
    void testFixConcaveRingsInMacroCycles() throws CDKException {
        String smiles = "c12c(C=Cc(ccc3)cc3Oc4ccc(cc4)C=Cc(cc5O1)ccc5)cccc2";
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smipar.parseSmiles(smiles);
        StructureDiagramGenerator sdg = new StructureDiagramGenerator();
        sdg.generateCoordinates(mol);
        IRingSet rset = Cycles.all(6).find(mol).toRingSet();
        Assertions.assertEquals(4, rset.getAtomContainerCount());
        for (IAtomContainer ring : rset.atomContainers()) {
            assertConvex(AtomContainerManipulator.getAtomArray(ring));
        }
    }

    @Test
    void testAlignedCoordinatesWithoutReference() throws CDKException {
        SmilesParser parser = new SmilesParser(SilentChemObjectBuilder.getInstance());
        Pattern pattern = Pattern.findSubstructure(parser.parseSmiles("c1ccccc1"));
        StructureDiagramGenerator sdg = new StructureDiagramGenerator();
        IAtomContainer first = parser.parseSmiles("CCc1ccccc1");
        IAtomContainer second = parser.parseSmiles("OCc1ccccc1");

        sdg.generateAlignedCoordinates(first, pattern);
        sdg.generateAlignedCoordinates(second, pattern);

        for (IAtomContainer mol : Arrays.asList(first, second)) {
            for (IAtom atom : mol.atoms()) {
                Point2d point = atom.getPoint2d();
                Assertions.assertNotNull(point);
                Assertions.assertTrue(Double.isFinite(point.x));
                Assertions.assertTrue(Double.isFinite(point.y));
            }
        }

        int[] firstMapping = pattern.match(first);
        int[] secondMapping = pattern.match(second);
        Assertions.assertEquals(6, firstMapping.length);
        Assertions.assertEquals(6, secondMapping.length);
        for (int i = 0; i < firstMapping.length; i++) {
            Point2d firstPoint = first.getAtom(firstMapping[i]).getPoint2d();
            Point2d secondPoint = second.getAtom(secondMapping[i]).getPoint2d();
            Assertions.assertEquals(0, firstPoint.distance(secondPoint), 1e-6);
        }
    }

    @Test
    void testAssignWedges() throws CDKException {
        IChemObjectBuilder builder = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(builder);
        IAtomContainer mol = smipar.parseSmiles("C[C@H](O)Cl |(0.97,0.56,;-0.32,1.31,;-1.62,0.56,;-0.32,2.81,)|");
        assertWedges(mol, 0);
        new StructureDiagramGenerator().generateWedges(mol);
        assertWedges(mol, 1);
    }

    @Test
    void testAssignWedgesReaction() throws CDKException {
        IChemObjectBuilder builder = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(builder);
        IReaction reaction = smipar.parseReactionSmiles("C[C@H](Cl)[CH3]C(=O)O.CCO>[H+]>CCOC(=O)[CH3][C@@H](Cl)C.O |(-4.55,1.13,;-3.25,1.88,;-1.95,1.12,;-3.25,3.38,;-1.95,4.12,;-1.95,5.62,;-0.65,3.37,;0.65,1.12,;-0.65,1.87,;-1.95,1.13,;,,;1.95,3.37,;0.65,4.12,;-0.65,3.37,;-1.95,4.12,;-1.95,5.62,;-3.25,3.38,;-4.55,4.13,;-4.55,5.63,;-5.85,3.38,;,,)|\n");
        assertWedges(reaction, 0);
        new StructureDiagramGenerator().generateWedges(reaction);
        assertWedges(reaction, 2);
    }

    private static void assertWedges(IAtomContainer mol, int expected) {
        int wedgeCount = 0;
        for (IBond bond : mol.bonds()) {
            if (bond.getDisplay() == IBond.Display.WedgeBegin ||
                bond.getDisplay() == IBond.Display.WedgeEnd ||
                bond.getDisplay() == IBond.Display.WedgedHashBegin ||
                bond.getDisplay() == IBond.Display.WedgedHashEnd)
                wedgeCount++;
        }
        Assertions.assertEquals(expected, wedgeCount);
    }

    private static void assertWedges(IReaction reaction, int expected) {
        int wedgeCount = 0;
        for (IAtomContainer mol : reaction) {
            for (IBond bond : mol.bonds()) {
                if (bond.getDisplay() == IBond.Display.WedgeBegin ||
                    bond.getDisplay() == IBond.Display.WedgeEnd ||
                    bond.getDisplay() == IBond.Display.WedgedHashBegin ||
                    bond.getDisplay() == IBond.Display.WedgedHashEnd)
                    wedgeCount++;
            }
        }
        Assertions.assertEquals(expected, wedgeCount);
    }

    @Test
    void testEffectiveChargePolarBond() throws CDKException {
        IChemObjectBuilder builder = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(builder);
        IAtomContainer mol = smipar.parseSmiles("[O-][S+]1CCC([S-])C1.[Na+]");
        Map<IAtom,Integer> charges = StructureDiagramGenerator.calculateEffectiveCharges(mol);
        Assertions.assertEquals(2, charges.size());
        Assertions.assertEquals(-1, charges.getOrDefault(mol.getAtom(5),0)); // S-
        Assertions.assertEquals(+1, charges.getOrDefault(mol.getAtom(7),0)); // Na+
    }

    @Test
    void testEffectiveChargeMulticenter() throws CDKException {
        IChemObjectBuilder builder = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(builder);
        IAtomContainer mol = smipar.parseSmiles("*[Fe++]*.[cH-]1cccc1.[cH-]1cccc1[O-].[Na+] |m:0:3.4.5.6.7,2:8.9.10.11.12|");
        Map<IAtom,Integer> charges = StructureDiagramGenerator.calculateEffectiveCharges(mol);
        Assertions.assertEquals(2, charges.size());
        Assertions.assertEquals(-1, charges.getOrDefault(mol.getAtom(mol.getAtomCount()-2),0)); // O-
        Assertions.assertEquals(+1, charges.getOrDefault(mol.getAtom(mol.getAtomCount()-1),0)); // Na+
    }

    @Test
    void testEffectiveChargeMulticenter2() throws CDKException {
        IChemObjectBuilder builder = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(builder);
        IAtomContainer mol = smipar.parseSmiles("*[Mn+]([C-]#[O+])([C-]#[O+])[C-]#[O+].C[c-]1cccc1 |m:0:9.10.11.12.13|");
        Map<IAtom,Integer> charges = StructureDiagramGenerator.calculateEffectiveCharges(mol);
        Assertions.assertEquals(0, charges.size());
    }

    @Test
    void noOverlappingAtoms() throws Exception {
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smipar.parseSmiles("COC(=O)C=C(C(=O)O)C(CC1=C(Br)C(O)=C(O)C(Br)=C1Br)C(=O)O");
        layout(mol);
        for (int i = 0; i < mol.getAtomCount(); i++) {
            for (int j = i + 1; j < mol.getAtomCount(); j++) {
                assertThat(mol.getAtom(i).getPoint2d().distance(mol.getAtom(j).getPoint2d()),
                           is(greaterThan(SDG.getBondLength() / 4)));
            }
        }
    }

    @Test
    void testGenerateMissing() throws CDKException {
        String smi = "C1=CC=CC=C1C(=O)O |(7.374,-7.546,;;8.708,-9.856,;10.041,-9.086,;10.041,-7.546,;8.708,-6.776,;;;)|";
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smipar.parseSmiles(smi);
        int acount = mol.getAtomCount();
        Point2d[] before = new Point2d[acount];
        for (int i = 0; i < acount; i++) {
            Point2d p = mol.getAtom(i).getPoint2d();
            before[i] = p != null ? new Point2d(p) : p;
        }
        StructureDiagramGenerator.generateMissing(mol);
        for (int i=0; i<acount; i++) {
            if (before[i] == null) {
                // missing coordinates are now generated
                Assertions.assertNotNull(mol.getAtom(i).getPoint2d());
            } else {
                // old coordinates are unchanged
                Point2d p = mol.getAtom(i).getPoint2d();
                Assertions.assertEquals(before[i].x, p.x, 0.0001);
                Assertions.assertEquals(before[i].y, p.y, 0.0001);
            }
        }
    }

    @Test
    void testTerminalAlignment() throws CDKException {
        String smi = "O=C1C=C2[C@](C)(CC1)[C@H]3CC[C@]4(C)[C@H](CC[C@H]4[C@@H]3CC2)O";
        SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smipar.parseSmiles(smi);
        AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Depiction);
        StructureDiagramGenerator.generate(mol);
        int count = 0;
        for (IAtom atom : mol.atoms()) {
            if (atom.getBondCount() == 1 &&
                atom.getAtomicNumber() != IElement.O) {
                ++count;
                IBond bond = atom.bonds().iterator().next();
                Point2d pB = bond.getBegin().getPoint2d();
                Point2d pE = bond.getEnd().getPoint2d();
                Assertions.assertEquals(pB.x, pE.x, 0.01);
                Assertions.assertEquals(StructureDiagramGenerator.DEFAULT_BOND_LENGTH,
                                        Math.abs(pB.y - pE.y),
                                        0.01);
            }
        }
        Assertions.assertEquals(5, count);
    }
}
