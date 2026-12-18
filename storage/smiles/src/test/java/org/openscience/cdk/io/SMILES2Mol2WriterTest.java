/*
 * Copyright (c) 2013. John May <jwmay@users.sf.net>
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
 * Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 U
 */
package org.openscience.cdk.io;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.aromaticity.Aromaticity;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IChemObjectBuilder;
import org.openscience.cdk.silent.SilentChemObjectBuilder;
import org.openscience.cdk.smiles.SmilesParser;
import org.openscience.cdk.tools.manipulator.AtomContainerManipulator;

import java.io.StringWriter;

/**
 * TestCase for the writer MOL2 writer from smiles.
 *
 * @see org.openscience.cdk.io.Mol2Writer
 */
class SMILES2Mol2WriterTest {

    private static final IChemObjectBuilder builder = SilentChemObjectBuilder.getInstance();

    @Test
    void testWriterForVinylAmide() throws Exception {
        assertMol2Records("CC(=O)NC=C", "3 2 4 am", "4 4 5 1");
    }

    @Test
    void testWriterForVinylAmideReversed() throws Exception {
        assertMol2Records("C=CNC(C)=O", "3 3 4 am", "2 2 3 1");
    }

    @Test
    void testWriterForVinylThioamide() throws Exception {
        assertMol2Records("CC(=S)NC=C", "3 2 4 am", "4 4 5 1");
    }

    @Test
    void testWriterForImide() throws Exception {
        assertMol2Records("CC(=O)NC(C)=O", "3 2 4 am", "4 4 5 am");
    }

    @Test
    void testWriterForEsterCarbonylOxygen() throws Exception {
        assertMol2Records("CC(=O)OC", "3 O3 0.000 0.000 0.000 O.2", "4 O4 0.000 0.000 0.000 O.3");
    }

    @Test
    void testWriterForLactoneCarbonylOxygen() throws Exception {
        assertMol2Records("O=C1CCCO1", "1 O1 0.000 0.000 0.000 O.2", "6 O6 0.000 0.000 0.000 O.3");
    }

    @Test
    void testWriterForAcetateAnion() throws Exception {
        assertMol2Records("CC(=O)[O-]", "3 O3 0.000 0.000 0.000 O.co2", "4 O4 0.000 0.000 0.000 O.co2");
    }

    @Test
    void testWriterForCarboxylicAcidWithExplicitHydrogen() throws Exception {
        assertMol2Records("CC(=O)O[H]", "3 O3 0.000 0.000 0.000 O.2", "4 O4 0.000 0.000 0.000 O.3", "4 4 5 1");
    }

    private void assertMol2Records(String smiles, String... records) throws Exception {
        IAtomContainer molecule = new SmilesParser(builder).parseSmiles(smiles);
        StringWriter output = new StringWriter();
        try (Mol2Writer writer = new Mol2Writer(output)) {
            writer.write(molecule);
        }
        String mol2 = output.toString();
        for (String record : records)
            Assertions.assertTrue(mol2.contains("\n" + record + "\n"), mol2);
    }

    /**
     * @throws org.openscience.cdk.exception.CDKException
     * @throws java.io.IOException
     * @cdk.bug 2675188
     */
    @Test
    void testWriter1() throws Exception {
        SmilesParser sp = new SmilesParser(builder);
        IAtomContainer molecule = sp.parseSmiles("C([H])([H])([H])([H])");
        AtomContainerManipulator.percieveAtomTypesAndConfigureAtoms(molecule);

        StringWriter swriter = new StringWriter();
        Mol2Writer writer = new Mol2Writer(swriter);
        writer.write(molecule);
        writer.close();
        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("1 C1 0.000 0.000 0.000 C.3") > 0);
        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("1 1 2 1") > 0);
    }

    @Test
    void testWriter2() throws Exception {
        SmilesParser sp = new SmilesParser(builder);
        IAtomContainer molecule = sp.parseSmiles("c1ccccc1C=O");
        AtomContainerManipulator.percieveAtomTypesAndConfigureAtoms(molecule);
        Aromaticity.cdkLegacy().apply(molecule);

        StringWriter swriter = new StringWriter();
        Mol2Writer writer = new Mol2Writer(swriter);
        writer.write(molecule);
        writer.close();

        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("1 C1 0.000 0.000 0.000 C.ar") > 0, "Aromatic atom not properly reported");
        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("8 O8 0.000 0.000 0.000 O.2") > 0);
        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("7 C7 0.000 0.000 0.000 C.2") > 0);
        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("1 1 2 ar") > 0, "Aromatic bond not properly reported");
        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("8 7 8 2") > 0);
    }

    @Test
    void testWriterForAmide() throws Exception {
        SmilesParser sp = new SmilesParser(builder);
        IAtomContainer molecule = sp.parseSmiles("CC(=O)NC");
        AtomContainerManipulator.percieveAtomTypesAndConfigureAtoms(molecule);

        StringWriter swriter = new StringWriter();
        Mol2Writer writer = new Mol2Writer(swriter);
        writer.write(molecule);
        writer.close();

        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("1 C1 0.000 0.000 0.000 C.3") > 0);
        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("3 O3 0.000 0.000 0.000 O.") > 0);
        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("4 N4 0.000 0.000 0.000 N.a") > 0);
        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("1 1 2 1") > 0);
        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("3 2 4 am") > 0, "Amide bond not properly reported");
        Assertions.assertTrue(swriter.getBuffer().toString().indexOf("4 4 5 1") > 0);
    }
}
