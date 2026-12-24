/* Copyright (C) 1997-2007  The Chemistry Development Kit (CDK) project
 *
 * Contact: cdk-devel@lists.sourceforge.net
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public License
 * as published by the Free Software Foundation; either version 2.1
 * of the License, or (at your option) any later version.
 * All we ask is that proper credit is given for our work, which includes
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
 *  */
package org.openscience.cdk.io;

import java.io.InputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

import javax.vecmath.Point3d;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.openscience.cdk.AtomRef;
import org.openscience.cdk.ChemFile;
import org.openscience.cdk.ChemObject;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IBioPolymer;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IChemFile;
import org.openscience.cdk.interfaces.IChemModel;
import org.openscience.cdk.interfaces.IChemSequence;
import org.openscience.cdk.interfaces.IMonomer;
import org.openscience.cdk.interfaces.IPDBAtom;
import org.openscience.cdk.interfaces.IStrand;
import org.openscience.cdk.protein.data.PDBAtom;
import org.openscience.cdk.protein.data.PDBMonomer;
import org.openscience.cdk.protein.data.PDBPolymer;
import org.openscience.cdk.protein.data.PDBStrand;
import org.openscience.cdk.test.io.SimpleChemObjectReaderTest;
import org.openscience.cdk.tools.manipulator.ChemFileManipulator;

/**
 * TestCase for the PDBReader class.
 *
 *
 * @author Edgar Luttmann &lt;edgar@uni-paderborn.de&gt;
 * @author Martin Eklund &lt;martin.eklund@farmbio.uu.se&gt;
 * @cdk.created 2001-08-09
 */
class PDBReaderTest extends SimpleChemObjectReaderTest {

    private static final String FIRST_REBOND_ATOMS =
            "ATOM      1  N   GLY A   1       0.000   0.000   0.000  1.00 10.00           N\n"
            + "ATOM      2  CA  GLY A   1       1.400   0.000   0.000  1.00 10.00           C\n"
            + "HETATM    3  O1  AFO A   2       4.000   0.000   0.000  1.00 10.00           O\n";
    private static final String LATER_REBOND_ATOMS =
            "ATOM      4  N   GLY A   1       0.000   0.000   0.000  1.00 10.00           N\n"
            + "ATOM      5  CA  GLY A   1       8.000   0.000   0.000  1.00 10.00           C\n"
            + "HETATM    6  O1  AFO A   2       1.400   0.000   0.000  1.00 10.00           O\n";

    @BeforeAll
    static void setup() throws Exception {
        setSimpleChemObjectReader(new PDBReader(), "org/openscience/cdk/io/coffeine.pdb");
    }

    /**
     * Test to see if PDB files with CONECT records are handled properly.
     *
     * @throws Exception
     * @cdk.bug 2046633
     */
    @Test
    void testConnectRecords() throws Exception {
        String data = "SEQRES    111111111111111111111111111111111111111111111111111111111111111     \n"
                + "ATOM      1  N   SER A 326     103.777  74.304  20.170  1.00 21.58           N\n"
                + "ATOM      2  CA  SER A 326     102.613  74.991  20.586  1.00 18.59           C\n"
                + "ATOM      3  C   SER A 326     101.631  74.211  21.431  1.00 17.75           C\n"
                + "ATOM      4  O   SER A 326     101.653  74.549  22.634  1.00 18.51           O\n"
                + "CONECT    1    4\n" + "CONECT    4    1\n" + "END    \n";

        StringReader stringReader = new StringReader(data);
        PDBReader reader = new PDBReader(stringReader);
        reader.getSetting("UseRebondTool").setSetting("false"); // UseRebondTool
        reader.getSetting("ReadConnectSection").setSetting("true"); // ReadConnectSection

        ChemObject object = new ChemFile();
        reader.read(object);
        reader.close();
        stringReader.close();
        Assertions.assertNotNull(object);
        int bondCount = ((IChemFile) object).getChemSequence(0).getChemModel(0).getMoleculeSet().getAtomContainer(0)
                .getBondCount();
        /*
         * if ReadConnectSection=true and UseRebondTool=false then bondCount ==
         * 1 (from just the CONECT) else if ReadConnectSection=false and
         * UseRebondTool=true then bondCount == 3 (just atoms within bonding
         * distance)
         */
        Assertions.assertEquals(1, bondCount);
    }

    @Test
    void connectRecordsBondEveryMolecule() throws Exception {
        String atoms = "HETATM    1  C1  LIG A   1       0.000   0.000   0.000  1.00 10.00           C\n"
                + "HETATM    2  C2  LIG A   1       1.500   0.000   0.000  1.00 10.00           C\n";
        assertConnectRecordsInEveryModel("", atoms, false);
    }

    @Test
    void connectRecordsInsideModelStayLocal() throws Exception {
        String atoms = "HETATM    1  C1  LIG A   1       0.000   0.000   0.000  1.00 10.00           C\n"
                + "HETATM    2  C2  LIG A   1       1.500   0.000   0.000  1.00 10.00           C\n";
        String data = "MODEL        1\n" + atoms + "ENDMDL\n"
                + "MODEL        2\n" + atoms + "CONECT    1    2\nENDMDL\nEND\n";
        IChemSequence sequence = getChemFileFromString(data).getChemSequence(0);
        Assertions.assertEquals(0, sequence.getChemModel(0).getMoleculeSet().getAtomContainer(0).getBondCount());
        Assertions.assertEquals(1, sequence.getChemModel(1).getMoleculeSet().getAtomContainer(0).getBondCount());
    }

    @Test
    void connectRecordsBondEveryPolymer() throws Exception {
        String atoms = "ATOM      1  N   GLY A   1       0.000   0.000   0.000  1.00 10.00           N\n"
                + "ATOM      2  CA  GLY A   1       1.400   0.000   0.000  1.00 10.00           C\n";
        assertConnectRecordsInEveryModel("SEQRES   1 A    1  GLY\n", atoms + "TER\n", true);
    }

    /** 1HUA lists the CONECT records once, after two NMR models of the same 60 atoms. */
    @Test
    void connectRecords1HUA() throws Exception {
        try (PDBReader reader = new PDBReader(getClass().getResourceAsStream("1HUA.pdb"))) {
            IChemSequence sequence = reader.read(new ChemFile()).getChemSequence(0);
            Assertions.assertEquals(2, sequence.getChemModelCount());
            for (IChemModel model : sequence.chemModels()) {
                IAtomContainer molecule = model.getMoleculeSet().getAtomContainer(0);
                Assertions.assertEquals(60, molecule.getAtomCount());
                Assertions.assertEquals(62, molecule.getBondCount());
            }
        }
    }

    private void assertConnectRecordsInEveryModel(String header, String atoms, boolean isPolymer) throws Exception {
        String data = header
                + "MODEL        1\n" + atoms + "ENDMDL\n"
                + "MODEL        2\n" + atoms + "ENDMDL\n"
                + "CONECT    1    2\nCONECT    2    1\nEND\n";
        IChemSequence sequence = getChemFileFromString(data).getChemSequence(0);
        Assertions.assertEquals(2, sequence.getChemModelCount());
        for (IChemModel model : sequence.chemModels()) {
            IAtomContainer molecule = model.getMoleculeSet().getAtomContainer(0);
            Assertions.assertEquals(isPolymer, molecule instanceof IBioPolymer);
            Assertions.assertEquals(1, molecule.getBondCount());
            Assertions.assertSame(molecule.getAtom(0), molecule.getBond(0).getBegin());
            Assertions.assertSame(molecule.getAtom(1), molecule.getBond(0).getEnd());
        }
    }

    @Test
    void readCharge() throws Exception {
        String data = "HETATM 3486 MG    MG A 302      24.885  14.008  59.194  1.00 29.42          MG+2\n" + "END";
        IChemFile chemFile = getChemFileFromString(data);
        IAtomContainer atomContainer = getFirstAtomContainer(chemFile, 1, 1, 1);
        Assertions.assertEquals(Double.valueOf(2.0), atomContainer.getAtom(0).getCharge());
    }

    @Test
    void readFormalCharge() throws Exception {
        String data = "HETATM    1 ZN    ZN A   1       0.000   0.000   0.000  1.00 10.00          ZN2+\n"
                + "HETATM    2  OP2 PO4 A   2       3.000   0.000   0.000  1.00 10.00           O1-\n"
                + "HETATM    3 MG    MG A   3       6.000   0.000   0.000  1.00 10.00          MG+2\n"
                + "END";

        IAtomContainer atoms = getFirstAtomContainer(getChemFileFromString(data), 1, 1, 1);
        Assertions.assertAll(
                () -> Assertions.assertEquals(2, atoms.getAtom(0).getFormalCharge(), "ZN 2+"),
                () -> Assertions.assertEquals(Double.valueOf(2.0), atoms.getAtom(0).getCharge()),
                () -> Assertions.assertEquals(-1, atoms.getAtom(1).getFormalCharge(), "OP2 1-"),
                () -> Assertions.assertEquals(2, atoms.getAtom(2).getFormalCharge(), "MG +2"));
    }

    @Test
    void roundTripKeepsFormalCharge() throws Exception {
        String data = "HETATM    1 ZN    ZN A   1       0.000   0.000   0.000  1.00 10.00          ZN2+\nEND";
        IChemFile file = getChemFile(new PDBReader(new StringReader(data)), true, false);
        IAtomContainer atoms = getFirstAtomContainer(file, 1, 1, 1);
        Assertions.assertEquals("ZN.ZN", atoms.getAtom(0).getAtomTypeName());
        Assertions.assertNull(atoms.getAtom(0).getExactMass());

        StringWriter output = new StringWriter();
        try (PDBWriter writer = new PDBWriter(output)) {
            writer.write(atoms);
        }

        IAtomContainer restored = getFirstAtomContainer(getChemFileFromString(output.toString()), 1, 1, 1);
        Assertions.assertAll(
                () -> Assertions.assertEquals(2, restored.getAtom(0).getFormalCharge()),
                () -> Assertions.assertEquals(Double.valueOf(2.0), restored.getAtom(0).getCharge()));
    }

    @Test
    void oldFormatNewFormatTest() throws Exception {
        String oldFormat = "ATOM      1 1HA  UNK A   1      20.662  36.632  23.475  1.00 10.00      114D  45\nEND";
        String newFormat = "ATOM      1 1HA  UNK A   1      20.662  36.632  23.475  1.00 10.00           H\nEND";

        IChemFile oldFormatFile = getChemFileFromString(oldFormat);
        IChemFile newFormatFile = getChemFileFromString(newFormat);
        IAtomContainer acOld = getFirstAtomContainer(oldFormatFile, 1, 1, 1);
        IAtomContainer acNew = getFirstAtomContainer(newFormatFile, 1, 1, 1);
        Assertions.assertEquals("H", acOld.getAtom(0).getSymbol());
        Assertions.assertEquals("H", acNew.getAtom(0).getSymbol());
        Assertions.assertEquals(0, acOld.getAtom(0).getFormalCharge());
    }

    @Test
    void emptyFields() throws Exception {
        String data = "HEADER\n" +
                "TITLE\n" +
                "COMPND\n" +
                "KEYWDS\n" +
                "EXPDTA\n" +
                "AUTHOR\n" +
                "REVDAT\n" +
                "HET             1   13\n" +
                "HETNAM\n" +
                "FORMUL\n" +
                "END\n";
        IChemFile chemFile = getChemFileFromString(data);
        IAtomContainer atomContainer = getFirstAtomContainer(chemFile, 1, 1, 1);
    }


    @Test
    void testAccepts() {
        PDBReader reader = new PDBReader();
        Assertions.assertTrue(reader.accepts(ChemFile.class));
    }

    @Test
    void testPDBFileCoffein() throws Exception {
        String filename = "coffeine.pdb";
        InputStream ins = this.getClass().getResourceAsStream(filename);

        ISimpleChemObjectReader oReader = new PDBReader(ins);
        Assertions.assertNotNull(oReader);

        IChemFile oChemFile = oReader.read(new ChemFile());
        Assertions.assertNotNull(oChemFile);
        Assertions.assertEquals(oChemFile.getChemSequenceCount(), 1);

        IChemSequence oSeq = oChemFile.getChemSequence(0);
        Assertions.assertNotNull(oSeq);
        Assertions.assertEquals(oSeq.getChemModelCount(), 1);

        IChemModel oModel = oSeq.getChemModel(0);
        Assertions.assertNotNull(oModel);
        Assertions.assertEquals(1, oModel.getMoleculeSet().getAtomContainerCount());

        IAtomContainer container = oModel.getMoleculeSet().getAtomContainer(0);
        Assertions.assertFalse(container instanceof IBioPolymer);
        Assertions.assertTrue(container instanceof IAtomContainer);
        IAtomContainer oMol = container;
        Assertions.assertNotNull(oMol);
        Assertions.assertEquals(oMol.getAtomCount(), 14);

        IAtom nAtom = oMol.getAtom(0);
        Assertions.assertNotNull(nAtom);
        Assertions.assertTrue(nAtom instanceof IPDBAtom);
        IPDBAtom oAtom = (IPDBAtom) nAtom;
        Assertions.assertEquals("C", oAtom.getSymbol());
        Assertions.assertEquals(1, oAtom.getSerial().intValue());
        Assertions.assertEquals("C1", oAtom.getName());
        Assertions.assertEquals("MOL", oAtom.getResName());
        Assertions.assertEquals("1", oAtom.getResSeq());
        Assertions.assertEquals(1.0, oAtom.getOccupancy(), 0);
        Assertions.assertEquals(0.0, oAtom.getTempFactor(), 0);

        nAtom = oMol.getAtom(3);
        Assertions.assertNotNull(nAtom);
        Assertions.assertTrue(nAtom instanceof IPDBAtom);
        oAtom = (IPDBAtom) nAtom;
        Assertions.assertEquals("O", oAtom.getSymbol());
        Assertions.assertEquals(4, oAtom.getSerial().intValue());
        Assertions.assertEquals("O4", oAtom.getName());
        Assertions.assertEquals("MOL", oAtom.getResName());
        Assertions.assertEquals("1", oAtom.getResSeq());
        Assertions.assertEquals(1.0, oAtom.getOccupancy(), 0);
        Assertions.assertEquals(0.0, oAtom.getTempFactor(), 0);

        nAtom = oMol.getAtom(oMol.getAtomCount()-1);
        Assertions.assertNotNull(nAtom);
        Assertions.assertTrue(nAtom instanceof IPDBAtom);
        oAtom = (IPDBAtom) nAtom;
        Assertions.assertEquals("N", oAtom.getSymbol());
        Assertions.assertEquals(14, oAtom.getSerial().intValue());
        Assertions.assertEquals("N14", oAtom.getName());
        Assertions.assertEquals("MOL", oAtom.getResName());
        Assertions.assertEquals("1", oAtom.getResSeq());
        Assertions.assertEquals(1.0, oAtom.getOccupancy(), 0);
        Assertions.assertEquals(0.0, oAtom.getTempFactor(), 0);
    }

    /**
     * Tests reading a protein PDB file.
     */
    @Test
    void testProtein() throws Exception {
        String filename = "Test-1crn.pdb";
        InputStream ins = this.getClass().getResourceAsStream(filename);

        ISimpleChemObjectReader reader = new PDBReader(ins);
        Assertions.assertNotNull(reader);

        ChemFile chemFile = reader.read(new ChemFile());
        Assertions.assertNotNull(chemFile);
        Assertions.assertEquals(1, chemFile.getChemSequenceCount());

        org.openscience.cdk.interfaces.IChemSequence seq = chemFile.getChemSequence(0);
        Assertions.assertNotNull(seq);
        Assertions.assertEquals(1, seq.getChemModelCount());

        IChemModel model = seq.getChemModel(0);
        Assertions.assertNotNull(model);
        Assertions.assertEquals(1, model.getMoleculeSet().getAtomContainerCount());

        IAtomContainer container = model.getMoleculeSet().getAtomContainer(0);
        Assertions.assertTrue(container instanceof IBioPolymer);
        IBioPolymer mol = (IBioPolymer) container;
        Assertions.assertNotNull(mol);
        Assertions.assertEquals(327, mol.getAtomCount());
        Assertions.assertEquals(46, mol.getMonomerCount());
        Assertions.assertNotNull(mol.getMonomer("THRA1", "A"));
        Assertions.assertEquals(7, mol.getMonomer("THRA1", "A").getAtomCount());
        Assertions.assertNotNull(mol.getMonomer("ILEA7", "A"));
        Assertions.assertEquals(8, mol.getMonomer("ILEA7", "A").getAtomCount());

        IAtom nAtom = AtomRef.deref(mol.getAtom(94));
        Assertions.assertNotNull(nAtom);
        Assertions.assertTrue(nAtom instanceof PDBAtom);
        PDBAtom atom = (PDBAtom) nAtom;
        Assertions.assertEquals("C", atom.getSymbol());
        Assertions.assertEquals(95, atom.getSerial().intValue());
        Assertions.assertEquals("CZ", atom.getName());
        Assertions.assertEquals("PHE", atom.getResName());
        Assertions.assertEquals("13", atom.getResSeq());
        Assertions.assertEquals(1.0, atom.getOccupancy(), 0.001);
        Assertions.assertEquals(6.84, atom.getTempFactor(), 0.001);

    }

    @Test
    void monomerContainsAllAtomsOfChainH() throws Exception {
        String data = "SEQRES   1 H    1  GLY\n"
                + "ATOM      1  N   GLY H   1       0.000   0.000   0.000  1.00 10.00           N\n"
                + "ATOM      2  CA  GLY H   1       1.400   0.000   0.000  1.00 10.00           C\n"
                + "ATOM      3  C   GLY H   1       2.000   0.000   0.000  1.00 10.00           C\n"
                + "TER\n"
                + "END\n";

        IChemFile chemFile = getChemFileFromString(data);
        IBioPolymer polymer = (IBioPolymer) getFirstAtomContainer(chemFile, 1, 1, 1);
        assertMonomerContainsAllThreeAtoms(polymer, "H");
    }

    @Test
    void monomerContainsAllAtomsInSecondModel() throws Exception {
        String atoms = "ATOM      1  N   GLY A   1       0.000   0.000   0.000  1.00 10.00           N\n"
                + "ATOM      2  CA  GLY A   1       1.400   0.000   0.000  1.00 10.00           C\n"
                + "ATOM      3  C   GLY A   1       2.000   0.000   0.000  1.00 10.00           C\n";
        String data = "SEQRES   1 A    1  GLY\n"
                + "MODEL        1\n" + atoms + "TER\nENDMDL\n"
                + "MODEL        2\n" + atoms + "TER\nENDMDL\n"
                + "END\n";

        IChemFile chemFile = getChemFileFromString(data);
        IBioPolymer firstModel = (IBioPolymer) getFirstAtomContainer(chemFile, 1, 2, 1);
        IBioPolymer secondModel = (IBioPolymer) chemFile.getChemSequence(0).getChemModel(1)
                .getMoleculeSet().getAtomContainer(0);
        assertMonomerContainsAllThreeAtoms(firstModel, "A");
        assertMonomerContainsAllThreeAtoms(secondModel, "A");
    }

    @Test
    void rebondToolReusesFirstModelBonds() throws Exception {
        assertRebondModelBonds("", "", true, 1);
        assertRebondModelBonds("SEQRES   1 A    1  GLY\n", "", true, 1);
    }

    @Test
    void rebondToolInfersBondsForDifferentAtoms() throws Exception {
        assertIndependentRebonding(LATER_REBOND_ATOMS.replace("CA  GLY A   1 ", "CA  GLY A   1A"), false);
        // The dictionary assigns oxygen to AFO.O1 even when the record says nitrogen.
        assertIndependentRebonding(LATER_REBOND_ATOMS.replace(" O\n", " N\n"), true);
    }

    private void assertIndependentRebonding(String laterAtoms, boolean useHetDictionary) throws Exception {
        String data = rebondModels(FIRST_REBOND_ATOMS, laterAtoms) + "END\n";
        try (PDBReader reader = new PDBReader(new StringReader(data))) {
            IChemSequence sequence = getChemFile(reader, true, useHetDictionary).getChemSequence(0);
            IAtomContainer second = sequence.getChemModel(1).getMoleculeSet().getAtomContainer(0);
            Assertions.assertEquals(1, second.getBondCount());
            Assertions.assertNotNull(second.getBond(second.getAtom(0), second.getAtom(2)));
        }
    }

    @Test
    void rebondToolInfersSameBondsIn1HUA() throws Exception {
        try (PDBReader reader = new PDBReader(getClass().getResourceAsStream("1HUA.pdb"))) {
            reader.getSetting("ReadConnectSection").setSetting("false");
            IChemSequence sequence = getChemFile(reader, true, false).getChemSequence(0);
            Assertions.assertEquals(2, sequence.getChemModelCount());
            IAtomContainer first = sequence.getChemModel(0).getMoleculeSet().getAtomContainer(0);
            IAtomContainer second = sequence.getChemModel(1).getMoleculeSet().getAtomContainer(0);
            Assertions.assertEquals(62, first.getBondCount());
            Assertions.assertEquals(first.getBondCount(), second.getBondCount());
            for (IBond bond : first.bonds()) {
                IAtom begin = second.getAtom(first.indexOf(bond.getBegin()));
                IAtom end = second.getAtom(first.indexOf(bond.getEnd()));
                Assertions.assertNotNull(second.getBond(begin, end));
            }
        }
    }

    @Test
    void disabledRebondToolLeavesModelsUnbonded() throws Exception {
        assertRebondModelBonds("", "", false, 0);
    }

    @Test
    void rebondToolKeepsSharedConnectRecords() throws Exception {
        assertRebondModelBonds("", "CONECT    1    2    3\n", true, 2);
        assertRebondModelBonds("SEQRES   1 A    1  GLY\n", "CONECT    1    3\n", true, 2);
    }

    @Test
    void rebondToolKeepsModelConnectRecords() throws Exception {
        String first = FIRST_REBOND_ATOMS + "CONECT    1    2    3\n";
        String second = LATER_REBOND_ATOMS + "CONECT    5    4    6\n";
        try (PDBReader reader = new PDBReader(new StringReader(rebondModels(first, second) + "END\n"))) {
            IChemSequence sequence = getChemFile(reader, true, false).getChemSequence(0);
            assertRebondAndConnectBonds(sequence.getChemModel(0).getMoleculeSet().getAtomContainer(0), 0);
            assertRebondAndConnectBonds(sequence.getChemModel(1).getMoleculeSet().getAtomContainer(0), 1);
        }
        try (PDBReader reader = new PDBReader(new StringReader(first + "END\n"))) {
            assertRebondAndConnectBonds(getFirstAtomContainer(getChemFile(reader, true, false), 1, 1, 1), 0);
        }
    }

    private static void assertRebondAndConnectBonds(IAtomContainer molecule, int conectStart) {
        Assertions.assertEquals(2, molecule.getBondCount());
        Assertions.assertNotNull(molecule.getBond(molecule.getAtom(0), molecule.getAtom(1)));
        Assertions.assertNotNull(molecule.getBond(molecule.getAtom(conectStart), molecule.getAtom(2)));
    }

    private static String rebondModels(String first, String second) {
        return "MODEL        1\n" + first + "ENDMDL\nMODEL        2\n" + second + "ENDMDL\n";
    }

    private void assertRebondModelBonds(String header, String conect, boolean useRebond, int bondCount) throws Exception {
        String laterAtoms = conect.isEmpty() ? LATER_REBOND_ATOMS : FIRST_REBOND_ATOMS;
        String data = header + rebondModels(FIRST_REBOND_ATOMS, laterAtoms) + conect + "END\n";
        try (PDBReader reader = new PDBReader(new StringReader(data))) {
            reader.getSetting("ReadConnectSection").setSetting(String.valueOf(!conect.isEmpty()));
            IChemSequence sequence = getChemFile(reader, useRebond, false).getChemSequence(0);
            Assertions.assertEquals(2, sequence.getChemModelCount());
            for (IChemModel model : sequence.chemModels()) {
                IAtomContainer molecule = model.getMoleculeSet().getAtomContainer(0);
                Assertions.assertEquals(3, molecule.getAtomCount());
                Assertions.assertEquals(bondCount, molecule.getBondCount());
                Assertions.assertEquals(useRebond, molecule.getBond(molecule.getAtom(0), molecule.getAtom(1)) != null);
                Assertions.assertEquals(bondCount == 2, molecule.getBond(molecule.getAtom(0), molecule.getAtom(2)) != null);
            }
        }
    }

    @Test
    void insertionCodesSeparateResidues() throws Exception {
        String data = "SEQRES   1 A    3  TYR TYR TYR\n"
                + "ATOM      1  N   TYR A 100       0.000   0.000   0.000  1.00 10.00           N\n"
                + "ATOM      2  CA  TYR A 100       1.400   0.000   0.000  1.00 10.00           C\n"
                + "ATOM      3  N   TYR A 100A      3.000   0.000   0.000  1.00 10.00           N\n"
                + "ATOM      4  CA  TYR A 100A      4.400   0.000   0.000  1.00 10.00           C\n"
                + "ATOM      5  N   TYR A 100B      6.000   0.000   0.000  1.00 10.00           N\n"
                + "ATOM      6  CA  TYR A 100B      7.400   0.000   0.000  1.00 10.00           C\n"
                + "TER\n"
                + "END\n";

        IChemFile chemFile = getChemFileFromString(data);
        IBioPolymer polymer = (IBioPolymer) getFirstAtomContainer(chemFile, 1, 1, 1);
        Assertions.assertEquals(3, polymer.getMonomerCount());

        String[] names = {"TYRA100", "TYRA100_A", "TYRA100_B"};
        String[] codes = {"", "A", "B"};
        for (int i = 0; i < names.length; i++) {
            PDBMonomer monomer = (PDBMonomer) polymer.getMonomer(names[i], "A");
            Assertions.assertNotNull(monomer, names[i]);
            Assertions.assertEquals(codes[i], monomer.getICode());
            Assertions.assertEquals(2, monomer.getAtomCount());
            for (IAtom atom : monomer.atoms()) {
                Assertions.assertEquals(codes[i], ((IPDBAtom) AtomRef.deref(atom)).getICode());
            }
        }
    }

    private static void assertMonomerContainsAllThreeAtoms(IBioPolymer polymer, String strandName) {
        Assertions.assertEquals(3, polymer.getAtomCount());
        IStrand strand = polymer.getStrand(strandName);
        Assertions.assertNotNull(strand);
        Assertions.assertEquals(3, strand.getAtomCount());
        Assertions.assertEquals(1, strand.getMonomerCount());

        int atomCount = strand.getMonomers().values().stream()
                .filter(monomer -> !monomer.getMonomerName().isEmpty())
                .mapToInt(IMonomer::getAtomCount)
                .sum();
        Assertions.assertEquals(3, atomCount);
    }

    IChemFile getChemFileFromString(String data) throws Exception {
        StringReader stringReader = new StringReader(data);
        PDBReader reader = new PDBReader(stringReader);
        Assertions.assertNotNull(reader);
        return getChemFile(reader);
    }

    IChemFile getChemFile(String filename) throws Exception {
        return getChemFile(filename, false);
    }

    IChemFile getChemFile(ISimpleChemObjectReader reader) throws Exception {
        return getChemFile(reader, false, false);
    }

    IChemFile getChemFile(String filename, boolean useRebond) throws Exception {
        InputStream ins = this.getClass().getResourceAsStream(filename);
        return getChemFile(new PDBReader(ins), useRebond, false);
    }

    IChemFile getChemFile(String filename, boolean useRebond, boolean useHetAtmDict) throws Exception {
        InputStream ins = this.getClass().getResourceAsStream(filename);
        return getChemFile(new PDBReader(ins), useRebond, useHetAtmDict);
    }

    IChemFile getChemFile(ISimpleChemObjectReader reader, boolean useRebond, boolean useHetAtmDict) throws Exception {
        Assertions.assertNotNull(reader);

        reader.getSetting("UseRebondTool").setSetting(String.valueOf(useRebond));
        reader.getSetting("UseHetDictionary").setSetting(String.valueOf(useHetAtmDict));

        IChemFile chemFile = reader.read(new ChemFile());
        Assertions.assertNotNull(chemFile);
        return chemFile;
    }

    IAtomContainer getFirstAtomContainer(IChemFile chemFile, int chemSequenceCount, int chemModelCount,
                                         int moleculeCount) {
        Assertions.assertNotNull(chemFile);
        Assertions.assertEquals(chemSequenceCount, chemFile.getChemSequenceCount());

        org.openscience.cdk.interfaces.IChemSequence seq = chemFile.getChemSequence(0);
        Assertions.assertNotNull(seq);
        Assertions.assertEquals(chemModelCount, seq.getChemModelCount());

        IChemModel model = seq.getChemModel(0);
        Assertions.assertNotNull(model);
        Assertions.assertEquals(moleculeCount, model.getMoleculeSet().getAtomContainerCount());
        return model.getMoleculeSet().getAtomContainer(0);
    }

    void testObjectCountsChemFile(IChemFile chemFile, int chemSequenceCount, int chemModelCount,
                                  int moleculeCount, int atomCount, int strandCount, int monomerCount, int structureCount) throws Exception {
        IAtomContainer container = getFirstAtomContainer(chemFile, chemSequenceCount, chemModelCount, moleculeCount);
        Assertions.assertTrue(container instanceof IBioPolymer);
        IBioPolymer polymer = (IBioPolymer) container;

        // chemical validation
        Assertions.assertEquals(atomCount, ChemFileManipulator.getAtomCount(chemFile));
        Assertions.assertEquals(strandCount, polymer.getStrandCount());
        Assertions.assertEquals(monomerCount, polymer.getMonomerCount());

        Assertions.assertTrue(polymer instanceof PDBPolymer);
        PDBPolymer pdb = (PDBPolymer) polymer;

        // PDB validation
        Assertions.assertEquals(structureCount, pdb.getStructures().size());
    }

    @Test
    void test114D() throws Exception {
        String filename = "114D.pdb";
        InputStream ins = this.getClass().getResourceAsStream(filename);

        ISimpleChemObjectReader reader = new PDBReader(ins);
        Assertions.assertNotNull(reader);

        IChemFile chemFile = reader.read(new ChemFile());
        Assertions.assertNotNull(chemFile);
        Assertions.assertEquals(1, chemFile.getChemSequenceCount());

        org.openscience.cdk.interfaces.IChemSequence seq = chemFile.getChemSequence(0);
        Assertions.assertNotNull(seq);
        Assertions.assertEquals(1, seq.getChemModelCount());

        IChemModel model = seq.getChemModel(0);
        Assertions.assertNotNull(model);
        Assertions.assertEquals(1, model.getMoleculeSet().getAtomContainerCount());

        IAtomContainer container = model.getMoleculeSet().getAtomContainer(0);
        Assertions.assertTrue(container instanceof IBioPolymer);
        IBioPolymer polymer = (IBioPolymer) container;

        Assertions.assertTrue(polymer.getStrand("A") instanceof PDBStrand, "Strand A is not a PDBStrand");
        PDBStrand strandA = (PDBStrand) polymer.getStrand("A");
        Iterator<String> lst = strandA.getMonomerNamesInSequentialOrder().iterator();
        String monomer1 = lst.next();
        IMonomer mono1 = strandA.getMonomer(monomer1);
        Assertions.assertNotNull(mono1);
        Assertions.assertNotNull(mono1.getMonomerName());
        Assertions.assertTrue(mono1 instanceof PDBMonomer, "Monomer is not a PDBMonomer");
        PDBMonomer pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals(pdbMonomer.getResSeq(), "1");

        String monomer2 = lst.next();
        IMonomer mono2 = strandA.getMonomer(monomer2);
        Assertions.assertTrue(mono2 instanceof PDBMonomer, "Monomer is not a PDBMonomer");
        PDBMonomer pdbMonomer2 = (PDBMonomer) mono2;
        Assertions.assertEquals(pdbMonomer2.getResSeq(), "2");

        // chemical validation
        Assertions.assertEquals(552, ChemFileManipulator.getAtomCount(chemFile));
        Assertions.assertEquals(2, polymer.getStrandCount());
        Assertions.assertEquals(24, polymer.getMonomerCount());

        Assertions.assertTrue(polymer.getStrandNames().contains("A"));
        Assertions.assertTrue(polymer.getStrandNames().contains("B"));
        Assertions.assertFalse(polymer.getStrandNames().contains("C"));
        Assertions.assertEquals(24, polymer.getMonomerCount());

        Assertions.assertTrue(polymer instanceof PDBPolymer);
        PDBPolymer pdb = (PDBPolymer) polymer;

        // PDB validation
        Assertions.assertEquals(0, pdb.getStructures().size());

    }

    @Test
    void testUnk() throws Exception {
        String filename = "unk.pdb";
        IChemFile chemFile = getChemFile(filename);
        IAtomContainer atomContainer = getFirstAtomContainer(chemFile, 1, 1, 1);
        Assertions.assertEquals(5, atomContainer.getAtomCount());
        for (IAtom atom : atomContainer.atoms()) {
            Assertions.assertFalse(atom.getSymbol().equalsIgnoreCase("1h"), "Improper element symbol " + atom.getSymbol());
        }
    }

    @Test
    void readUnknownElement() throws Exception {
        String data = "ATOM      1  CA  ALA A  11       0.000   0.000   0.000  1.00 10.00           C\n"
                + "HETATM    2  UNK UNX A  12       1.250  -2.500   3.750  1.00 10.00           X\n"
                + "END\n";
        IChemFile chemFile = getChemFileFromString(data);
        Assertions.assertEquals(2, ChemFileManipulator.getAtomCount(chemFile));

        IAtomContainer atoms = getFirstAtomContainer(chemFile, 1, 1, 1);
        Assertions.assertEquals("C", atoms.getAtom(0).getSymbol());
        IPDBAtom unknown = (IPDBAtom) AtomRef.deref(atoms.getAtom(1));
        Assertions.assertEquals("R", unknown.getSymbol());
        Assertions.assertEquals("UNK", unknown.getName());
        Assertions.assertEquals("UNX", unknown.getResName());
        Assertions.assertEquals("A", unknown.getChainID());
        Assertions.assertEquals("12", unknown.getResSeq());
        Assertions.assertEquals(2, unknown.getSerial().intValue());
        Assertions.assertEquals(new Point3d(1.25, -2.5, 3.75), unknown.getPoint3d());

        IChemFile leftAligned = getChemFileFromString(data.replace(" X\n", "X \n"));
        Assertions.assertEquals("R", getFirstAtomContainer(leftAligned, 1, 1, 1).getAtom(1).getSymbol());
    }

    @Test
    void testHetatmOnly() throws Exception {
        String filename = "hetatm_only.pdb";
        IChemFile chemFile = getChemFile(filename, true);
        IAtomContainer atomContainer = getFirstAtomContainer(chemFile, 1, 1, 1);
        Assertions.assertTrue(atomContainer instanceof IAtomContainer);
        Assertions.assertEquals(14, atomContainer.getAtomCount());
        Assertions.assertEquals(15, atomContainer.getBondCount());
    }

    @Test
    void test1SPX() throws Exception {
        String filename = "1SPX.pdb";
        IChemFile chemFile = getChemFile(filename);
        testObjectCountsChemFile(chemFile, 1, 1, 1, 1904, 1, 237, 19);
    }

    @Test
    void test1XKQ() throws Exception {
        String filename = "1XKQ.pdb";
        IChemFile chemFile = getChemFile(filename);
        testObjectCountsChemFile(chemFile, 1, 1, 1, 8955, 4, 1085, 90);
    }

    @Test
    void test1A00() throws Exception {
        String filename = "1A00.pdb";
        IChemFile chemFile = getChemFile(filename);
        testObjectCountsChemFile(chemFile, 1, 1, 1, 4770, 4, 574, 35);
    }

    @Test
    void test1BOQ() throws Exception {
        String filename = "1BOQ.pdb";
        IChemFile chemFile = getChemFile(filename);
        testObjectCountsChemFile(chemFile, 1, 1, 1, 1538, 1, 198, 21);
    }

    @Test
    void test1TOH() throws Exception {
        String filename = "1TOH.pdb";
        IChemFile chemFile = getChemFile(filename);
        testObjectCountsChemFile(chemFile, 1, 1, 1, 2804, 1, 325, 23);
    }

    void assertHetAtmTypes(IChemFile chemFile,
                           String resName,
                           String... expected)
    {
        List<String> actual = new ArrayList<>();
        for (IAtomContainer mol : ChemFileManipulator.getAllAtomContainers(chemFile)) {
            for (IAtom atom : mol.atoms()) {
                if (((IPDBAtom)atom).getResName().equals(resName))
                    actual.add(atom.getAtomTypeName());
            }
        }
        Assertions.assertArrayEquals(expected, actual.toArray(new String[0]), "Unexpected HETATOM types for res=" + resName + " was=" + actual);
    }

    @Test
    void test3PTY() throws Exception {
        String filename = "3PTY.pdb";
        IChemFile chemFile = getChemFile(filename, false, true);
        testObjectCountsChemFile(chemFile, 1, 1, 1, 2258, 1, 284, 32);
        assertHetAtmTypes(chemFile,
                          "AFO",
                          "C.sp3", "O.sp3", "C.sp3", "O.sp3", "C.sp3", "O.sp3", "C.sp3", "O.sp3", "C.sp3", "O.sp3",
                          "C.sp3", "C.sp3", "C.sp3", "C.sp3", "C.sp3", "C.sp3", "C.sp3", "C.sp3");
    }

    @Tag("SlowTest")
    @Test
    void test1CKV() throws Exception {
        String filename = "1CKV.pdb";
        IChemFile chemFile = getChemFile(filename);
        testObjectCountsChemFile(chemFile, 1, 14, 1, 31066, 1, 141, 9);
    }

    @Test
    void test1D66() throws Exception {
        String filename = "1D66.pdb";
        InputStream ins = this.getClass().getResourceAsStream(filename);

        ISimpleChemObjectReader reader = new PDBReader(ins);
        Assertions.assertNotNull(reader);

        IChemFile chemFile = reader.read(new ChemFile());
        Assertions.assertNotNull(chemFile);
        Assertions.assertEquals(1, chemFile.getChemSequenceCount());

        org.openscience.cdk.interfaces.IChemSequence seq = chemFile.getChemSequence(0);
        Assertions.assertNotNull(seq);
        Assertions.assertEquals(1, seq.getChemModelCount());

        IChemModel model = seq.getChemModel(0);
        Assertions.assertNotNull(model);
        Assertions.assertEquals(1, model.getMoleculeSet().getAtomContainerCount());

        IAtomContainer container = model.getMoleculeSet().getAtomContainer(0);
        Assertions.assertTrue(container instanceof IBioPolymer);
        IBioPolymer polymer = (IBioPolymer) container;

        Assertions.assertTrue(polymer instanceof PDBPolymer);
        PDBPolymer pdb = (PDBPolymer) polymer;
        Assertions.assertEquals(4, pdb.getStrandCount());

        Assertions.assertTrue(polymer.getStrandNames().contains("D"));
        Assertions.assertTrue(polymer.getStrand("D") instanceof PDBStrand, "Strand D is not a PDBStrand");
        Assertions.assertTrue(polymer.getStrandNames().contains("E"));
        Assertions.assertTrue(polymer.getStrand("E") instanceof PDBStrand, "Strand E is not a PDBStrand");
        Assertions.assertTrue(polymer.getStrandNames().contains("A"));
        Assertions.assertTrue(polymer.getStrand("A") instanceof PDBStrand, "Strand A is not a PDBStrand");
        Assertions.assertTrue(polymer.getStrandNames().contains("B"));
        Assertions.assertTrue(polymer.getStrand("B") instanceof PDBStrand, "Strand B is not a PDBStrand");

        //Check to pick up all 4 strands
        Assertions.assertEquals(polymer.getStrands().size(), 4);

        //The following check is to see that the first monomers in a strand
        //can be accessed consecutively
        //i.e. their resSeq numbering follows that in the File

        //Strand A
        PDBStrand strandA = (PDBStrand) polymer.getStrand("A");
        Collection<String> lst = strandA.getMonomerNamesInSequentialOrder();

        //Should be 57 monomers in strand A
        Assertions.assertEquals(57, lst.size());
        Iterator<String> lstIter = lst.iterator();

        String monomer1 = lstIter.next();
        IMonomer mono1 = strandA.getMonomer(monomer1);
        Assertions.assertNotNull(mono1);
        Assertions.assertNotNull(mono1.getMonomerName());
        Assertions.assertTrue(mono1 instanceof PDBMonomer, "Monomer is not a PDBMonomer");
        PDBMonomer pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("A", pdbMonomer.getChainID());
        Assertions.assertEquals("8", pdbMonomer.getResSeq());

        monomer1 = lstIter.next();
        mono1 = strandA.getMonomer(monomer1);
        pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("A", pdbMonomer.getChainID());
        Assertions.assertEquals("9", pdbMonomer.getResSeq());

        monomer1 = lstIter.next();
        mono1 = strandA.getMonomer(monomer1);
        pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("A", pdbMonomer.getChainID());
        Assertions.assertEquals("10", pdbMonomer.getResSeq());

        //Strand B
        PDBStrand strandB = (PDBStrand) polymer.getStrand("B");
        lst = strandB.getMonomerNamesInSequentialOrder();

        //Should be 57 monomers in strand B
        Assertions.assertEquals(57, lst.size());
        lstIter = lst.iterator();

        monomer1 = lstIter.next();
        mono1 = strandB.getMonomer(monomer1);
        Assertions.assertNotNull(mono1);
        Assertions.assertNotNull(mono1.getMonomerName());
        Assertions.assertTrue(mono1 instanceof PDBMonomer, "Monomer is not a PDBMonomer");
        pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("B", pdbMonomer.getChainID());
        Assertions.assertEquals("8", pdbMonomer.getResSeq());

        monomer1 = lstIter.next();
        mono1 = strandB.getMonomer(monomer1);
        pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("B", pdbMonomer.getChainID());
        Assertions.assertEquals("9", pdbMonomer.getResSeq());

        monomer1 = lstIter.next();
        mono1 = strandB.getMonomer(monomer1);
        pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("B", pdbMonomer.getChainID());
        Assertions.assertEquals("10", pdbMonomer.getResSeq());

        //Strand E
        PDBStrand strandE = (PDBStrand) polymer.getStrand("E");
        lst = strandE.getMonomerNamesInSequentialOrder();

        //Should be 19 monomers in strand E
        Assertions.assertEquals(19, lst.size());
        lstIter = lst.iterator();

        monomer1 = lstIter.next();
        mono1 = strandE.getMonomer(monomer1);
        Assertions.assertNotNull(mono1);
        Assertions.assertNotNull(mono1.getMonomerName());
        Assertions.assertTrue(mono1 instanceof PDBMonomer, "Monomer is not a PDBMonomer");
        pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("E", pdbMonomer.getChainID());
        Assertions.assertEquals("20", pdbMonomer.getResSeq());

        monomer1 = lstIter.next();
        mono1 = strandE.getMonomer(monomer1);
        pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("E", pdbMonomer.getChainID());
        Assertions.assertEquals("21", pdbMonomer.getResSeq());

        monomer1 = lstIter.next();
        mono1 = strandE.getMonomer(monomer1);
        pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("E", pdbMonomer.getChainID());
        Assertions.assertEquals("22", pdbMonomer.getResSeq());

        //Chain D should be 1,2,3...19
        PDBStrand strandD = (PDBStrand) polymer.getStrand("D");
        lst = strandD.getMonomerNamesInSequentialOrder();

        //Should be 19 monomers in strand D
        Assertions.assertEquals(19, lst.size());
        lstIter = lst.iterator();

        monomer1 = lstIter.next();
        mono1 = strandD.getMonomer(monomer1);
        Assertions.assertNotNull(mono1);
        Assertions.assertNotNull(mono1.getMonomerName());
        Assertions.assertTrue(mono1 instanceof PDBMonomer, "Monomer is not a PDBMonomer");
        pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("D", pdbMonomer.getChainID());
        Assertions.assertEquals("1", pdbMonomer.getResSeq());

        monomer1 = lstIter.next();
        mono1 = strandD.getMonomer(monomer1);
        pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("D", pdbMonomer.getChainID());
        Assertions.assertEquals("2", pdbMonomer.getResSeq());

        monomer1 = lstIter.next();
        mono1 = strandD.getMonomer(monomer1);
        pdbMonomer = (PDBMonomer) mono1;
        Assertions.assertEquals("D", pdbMonomer.getChainID());
        Assertions.assertEquals("3", pdbMonomer.getResSeq());

        // PDB Structures validation
        //Should have 6 helices
        Assertions.assertEquals(6, pdb.getStructures().size());

    }

    /**
     * @cdk.bug 489
     */
    @Tag("SlowTest")
    @Test
    void readFinalPump() throws Exception {
        IChemFile chemFile = new PDBReader(getClass().getResourceAsStream("finalPump96.09.06.pdb")).read(new ChemFile());
    }

}
