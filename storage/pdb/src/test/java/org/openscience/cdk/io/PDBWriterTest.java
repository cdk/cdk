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

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Arrays;

import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.Atom;
import org.openscience.cdk.ChemFile;
import org.openscience.cdk.Crystal;
import org.openscience.cdk.DefaultChemObjectBuilder;
import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IChemFile;
import org.openscience.cdk.interfaces.IChemModel;
import org.openscience.cdk.interfaces.IChemObjectBuilder;
import org.openscience.cdk.interfaces.IChemSequence;
import org.openscience.cdk.interfaces.ICrystal;
import org.openscience.cdk.templates.TestMoleculeFactory;
import org.openscience.cdk.test.io.ChemObjectIOTest;

/**
 * TestCase for the PDBWriter class.
 *
 *
 * @author      Egon Willighagen
 * @cdk.created 2001-08-09
 */
class PDBWriterTest extends ChemObjectIOTest {

    private static IChemObjectBuilder builder;

    @BeforeAll
    static void setup() {
        builder = DefaultChemObjectBuilder.getInstance();
        setChemObjectIO(new MDLRXNWriter());
    }

    @Test
    void testRoundTrip() throws Exception {
        StringWriter sWriter = new StringWriter();
        PDBWriter writer = new PDBWriter(sWriter);

        ICrystal crystal = builder.newInstance(ICrystal.class);
        crystal.setA(new Vector3d(0, 1, 0));
        crystal.setB(new Vector3d(1, 0, 0));
        crystal.setC(new Vector3d(0, 0, 2));

        IAtom atom = builder.newInstance(IAtom.class, "C");
        atom.setPoint3d(new Point3d(0.1, 0.1, 0.3));
        crystal.addAtom(atom);

        writer.write(crystal);
        writer.close();

        String output = sWriter.toString();
        String[] records = Arrays.stream(output.split("\n"))
                                 .map(line -> line.substring(0, 6).trim())
                                 .toArray(String[]::new);
        Assertions.assertArrayEquals(new String[]{"HEADER", "CRYST1", "ATOM", "END"}, records,
                                     Arrays.toString(records));

        PDBReader reader = new PDBReader();
        ChemFile chemFile = reader.read(new ChemFile());
        reader.close();

        Assertions.assertNotNull(chemFile);
        Assertions.assertEquals(1, chemFile.getChemSequenceCount());
        IChemSequence sequence = chemFile.getChemSequence(0);
        Assertions.assertEquals(1, sequence.getChemModelCount());
        IChemModel chemModel = sequence.getChemModel(0);
        Assertions.assertNotNull(chemModel);

        // can't do further testing as the PDBReader does not read
        // Crystal structures :(
    }

    @Test
    void writeCrystalCellParameters() throws Exception {
        ICrystal crystal = builder.newInstance(ICrystal.class);
        crystal.setA(new Vector3d(10, 0, 0));
        crystal.setB(new Vector3d(-5, 5 * Math.sqrt(3), 0));
        crystal.setC(new Vector3d(0, 0, 25.125));

        StringWriter output = new StringWriter();
        try (PDBWriter writer = new PDBWriter(output)) {
            writer.write(crystal);
        }

        String cellRecord = output.toString().split("\n")[1];
        Assertions.assertTrue(cellRecord.startsWith("CRYST1   10.000   10.000   25.125  90.00  90.00 120.00"),
                              cellRecord);
    }

    @Test
    void testRoundTrip_fractionalCoordinates() throws Exception {
        StringWriter sWriter = new StringWriter();
        PDBWriter writer = new PDBWriter(sWriter);

        Crystal crystal = new Crystal();
        crystal.setA(new Vector3d(0, 1, 0));
        crystal.setB(new Vector3d(1, 0, 0));
        crystal.setC(new Vector3d(0, 0, 2));

        IAtom atom = new Atom("C");
        atom.setFractionalPoint3d(new Point3d(0.1, 0.1, 0.3));
        crystal.addAtom(atom);

        writer.write(crystal);
        writer.close();

        String output = sWriter.toString();
        Assertions.assertNotNull(output);
        Assertions.assertTrue(output.length() > 0);

        PDBReader reader = new PDBReader();
        ChemFile chemFile = reader.read(new ChemFile());
        reader.close();

        Assertions.assertNotNull(chemFile);
        Assertions.assertEquals(1, chemFile.getChemSequenceCount());
        IChemSequence sequence = chemFile.getChemSequence(0);
        Assertions.assertEquals(1, sequence.getChemModelCount());
        IChemModel chemModel = sequence.getChemModel(0);
        Assertions.assertNotNull(chemModel);

        // can't do further testing as the PDBReader does not read
        // Crystal structures :(
    }

    private IAtomContainer singleAtomMolecule() {
        return singleAtomMolecule("");
    }

    private IAtomContainer singleAtomMolecule(String id) {
        return singleAtomMolecule(id, null);
    }

    private IAtomContainer singleAtomMolecule(String id, Integer formalCharge) {
        IAtomContainer mol = DefaultChemObjectBuilder.getInstance().newAtomContainer();
        IAtom atom = new Atom("C", new Point3d(0.0, 0.0, 0.0));
        mol.addAtom(atom);
        mol.setID(id);
        if (formalCharge != null) {
            atom.setFormalCharge(formalCharge);
        }
        return mol;
    }

    private IAtomContainer singleBondMolecule() {
        IAtomContainer mol = DefaultChemObjectBuilder.getInstance().newAtomContainer();
        mol.addAtom(new Atom("C", new Point3d(0.0, 0.0, 0.0)));
        mol.addAtom(new Atom("O", new Point3d(1.0, 1.0, 1.0)));
        mol.addBond(0, 1, IBond.Order.SINGLE);
        return mol;
    }

    private String getAsString(IAtomContainer mol) throws CDKException, IOException {
        StringWriter stringWriter = new StringWriter();
        PDBWriter writer = new PDBWriter(stringWriter);
        writer.writeMolecule(mol);
        writer.close();
        return stringWriter.toString();
    }

    private String[] getAsStringArray(IAtomContainer mol) throws CDKException, IOException {
        return getAsString(mol).split("\n");
    }

    @Test
    void writeAsHET() throws CDKException, IOException {
        IAtomContainer mol = singleAtomMolecule();
        StringWriter stringWriter = new StringWriter();
        PDBWriter writer = new PDBWriter(stringWriter);
        writer.getSetting("WriteAsHET").setSetting("true");
        writer.writeMolecule(mol);
        writer.close();
        String asString = stringWriter.toString();
        Assertions.assertTrue(asString.contains("HETATM"));
    }

    @Test
    void writeAsATOM() throws CDKException, IOException {
        IAtomContainer mol = singleAtomMolecule();
        StringWriter stringWriter = new StringWriter();
        PDBWriter writer = new PDBWriter(stringWriter);
        writer.getSetting("WriteAsHET").setSetting("false");
        writer.writeMolecule(mol);
        writer.close();
        String asString = stringWriter.toString();
        Assertions.assertTrue(asString.startsWith("HEADER"));
        Assertions.assertTrue(asString.contains("ATOM"));
    }

    @Test
    void writeMolID() throws CDKException, IOException {
        IAtomContainer mol = singleAtomMolecule("ZZZ");
        Assertions.assertTrue(getAsString(mol).contains("ZZZ"));
    }

    @Test
    void writeNullMolID() throws CDKException, IOException {
        IAtomContainer mol = singleAtomMolecule(null);
        Assertions.assertTrue(getAsString(mol).contains("MOL"));
    }

    @Test
    void writeEmptyStringMolID() throws CDKException, IOException {
        IAtomContainer mol = singleAtomMolecule("");
        Assertions.assertTrue(getAsString(mol).contains("MOL"));
    }

    private String chargeField(Integer charge) throws CDKException, IOException {
        IAtomContainer mol = singleAtomMolecule();
        mol.getAtom(0).setFormalCharge(charge);
        return getAsStringArray(mol)[1].substring(78);
    }

    @Test
    void writeChargedAtom() {
        Assertions.assertAll(
                () -> Assertions.assertEquals("1+", chargeField(1)),
                () -> Assertions.assertEquals("1-", chargeField(-1)),
                () -> Assertions.assertEquals("9+", chargeField(9)),
                () -> Assertions.assertEquals("9-", chargeField(-9)),
                () -> Assertions.assertEquals("  ", chargeField(0), "neutral atom"),
                () -> Assertions.assertEquals("  ", chargeField(null), "unset charge"));
    }

    @Test
    void writeOutOfRangeCharge() throws IOException {
        for (int charge : new int[]{10, -10}) {
            try (PDBWriter writer = new PDBWriter()) {
                CDKException exception = Assertions.assertThrows(CDKException.class,
                        () -> writer.write(singleAtomMolecule("", charge)));
                Assertions.assertEquals("Error while writing file: Atom 1 has formal charge " + charge
                        + " outside the PDB range -9 to 9", exception.getMessage());
                Assertions.assertInstanceOf(IOException.class, exception.getCause());
            }
        }
    }

    @Test
    void elementColumnsPreserveHalogens() throws Exception {
        IAtomContainer mol = builder.newAtomContainer();
        String[] symbols = {"Cl", "C", "Br"};
        String[] elementFields = {"CL", " C", "BR"};

        for (int i = 0; i < symbols.length; i++) {
            IAtom atom = new Atom(symbols[i], new Point3d(1.5 * i, 0, 0));
            atom.setFormalCharge(0);
            atom.setImplicitHydrogenCount(i == 1 ? 2 : 0);
            mol.addAtom(atom);
        }
        mol.addBond(0, 1, IBond.Order.SINGLE);
        mol.addBond(1, 2, IBond.Order.SINGLE);

        String output = getAsString(mol);
        int atomLines = 0;
        for (String line : output.split("\n")) {
            if (line.startsWith("ATOM  ") || line.startsWith("HETATM")) {
                Assertions.assertEquals(elementFields[atomLines], line.substring(76, 78));
                atomLines++;
            }
        }
        Assertions.assertEquals(3, atomLines);

        ChemFile file;
        try (PDBReader reader = new PDBReader(new StringReader(output))) {
            file = reader.read(new ChemFile());
        }

        Assertions.assertEquals(1, file.getChemSequenceCount());
        IChemSequence sequence = file.getChemSequence(0);
        Assertions.assertEquals(1, sequence.getChemModelCount());
        IChemModel model = sequence.getChemModel(0);
        Assertions.assertNotNull(model.getMoleculeSet());
        Assertions.assertEquals(1, model.getMoleculeSet().getAtomContainerCount());

        IAtomContainer restored = model.getMoleculeSet().getAtomContainer(0);
        Assertions.assertEquals(3, restored.getAtomCount());
        Assertions.assertEquals(2, restored.getBondCount());
        Assertions.assertNotNull(restored.getBond(restored.getAtom(0), restored.getAtom(1)));
        Assertions.assertNotNull(restored.getBond(restored.getAtom(1), restored.getAtom(2)));
        for (int i = 0; i < symbols.length; i++) {
            Assertions.assertEquals(symbols[i], restored.getAtom(i).getSymbol());
            Assertions.assertEquals(1.5 * i, restored.getAtom(i).getPoint3d().x, 0.001);
        }
    }

    @Test
    void writeMoleculeWithBond() throws CDKException, IOException {
        IAtomContainer mol = singleBondMolecule();
        String[] lines = getAsStringArray(mol);
        String lastLineButTwo = lines[lines.length - 3];
        String lastLineButOne = lines[lines.length - 2];
        Assertions.assertEquals("CONECT    1    2", lastLineButTwo);
        Assertions.assertEquals("CONECT    2    1", lastLineButOne);
    }

    private void setCoordinatesToZero(IAtomContainer mol) {
        for (IAtom atom : mol.atoms()) {
            atom.setPoint3d(new Point3d(0.0, 0.0, 0.0));
        }
    }

    @Test
    void molfactoryRoundtripTest() throws Exception {
        IAtomContainer original = TestMoleculeFactory.makePyrrole();
        setCoordinatesToZero(original);
        StringWriter stringWriter = new StringWriter();
        PDBWriter writer = new PDBWriter(stringWriter);
        writer.writeMolecule(original);
        writer.close();
        String output = stringWriter.toString();
        PDBReader reader = new PDBReader(new StringReader(output));
        IChemFile chemFile = reader.read(new ChemFile());
        reader.close();
        IAtomContainer reconstructed = chemFile.getChemSequence(0).getChemModel(0).getMoleculeSet().getAtomContainer(0);
        Assertions.assertEquals(original.getAtomCount(), reconstructed.getAtomCount());
        Assertions.assertEquals(original.getBondCount(), reconstructed.getBondCount());
    }
}
