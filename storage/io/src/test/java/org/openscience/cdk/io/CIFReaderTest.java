/* Copyright (C) 2008  Egon Willighagen <egonw@users.sf.net>
 *
 * Contact: cdk-devel@slists.sourceforge.net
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
 */
package org.openscience.cdk.io;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IChemFile;
import org.openscience.cdk.interfaces.ICrystal;
import org.openscience.cdk.silent.ChemFile;
import org.openscience.cdk.test.io.ChemObjectIOTest;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;

import javax.vecmath.Vector3d;

import static org.hamcrest.CoreMatchers.is;

/**
 * TestCase for the reading CIF files using a test file with the {@link CIFReader}.
 *
 */
class CIFReaderTest extends ChemObjectIOTest {

    @BeforeAll
    static void setup() {
        setChemObjectIO(new CIFReader());
    }

    @Test
    void readsQuotedHermannMauguinSymbol() throws IOException, CDKException {
        Assertions.assertEquals("P 1 21/c 1", readHermannMauguinSymbol("'P 1 21/c 1'"));
    }

    @Test
    void readsUnquotedHermannMauguinSymbol() throws IOException, CDKException {
        Assertions.assertEquals("P21/c", readHermannMauguinSymbol("P21/c"));
    }

    private static String readHermannMauguinSymbol(String value) throws IOException, CDKException {
        String cif = "data_test\n_symmetry_space_group_name_H-M   " + value + "\n"
                + "_cell_length_a 5\n_cell_length_b 6\n_cell_length_c 7\n"
                + "_cell_angle_alpha 90\n_cell_angle_beta 100\n_cell_angle_gamma 90\n"
                + "loop_\n_atom_site_label\n_atom_site_fract_x\n_atom_site_fract_y\n_atom_site_fract_z\n"
                + "C1 0.1 0.2 0.3\n";
        try (CIFReader reader = new CIFReader(new StringReader(cif))) {
            IChemFile chemFile = reader.read(new ChemFile());
            return chemFile.getChemSequence(0).getChemModel(0).getCrystal().getSpaceGroup();
        }
    }

    /**
     * Ensure a CIF file from the crystallography open database can be read.
     * Example input <a href="http://www.crystallography.net/1100784.cif">1100784</a>.
     */
    @Test
    void cod1100784() throws IOException, CDKException {
        InputStream in = getClass().getResourceAsStream("1100784.cif");
        CIFReader cifReader = new CIFReader(in);
        //        try {
        IChemFile chemFile = cifReader.read(new ChemFile());
        org.hamcrest.MatcherAssert.assertThat(chemFile.getChemSequenceCount(), is(1));
        org.hamcrest.MatcherAssert.assertThat(chemFile.getChemSequence(0).getChemModelCount(), is(1));
        Assertions.assertNotNull(chemFile.getChemSequence(0).getChemModel(0).getCrystal());
        //        } finally {
        cifReader.close();
        //        }
    }

    @Test
    void cod1100784AtomCount() throws IOException, CDKException {
        InputStream in = getClass().getResourceAsStream("1100784.cif");
        CIFReader cifReader = new CIFReader(in);
        IChemFile chemFile = cifReader.read(new ChemFile());
        ICrystal crystal = chemFile.getChemSequence(0).getChemModel(0).getCrystal();
        Assertions.assertEquals(72, crystal.getAtomCount());
        cifReader.close();
    }

    @Test()
    void cod1100784CellLengths() throws IOException, CDKException {
        InputStream in = getClass().getResourceAsStream("1100784.cif");
        CIFReader cifReader = new CIFReader(in);
        IChemFile chemFile = cifReader.read(new ChemFile());
        ICrystal crystal = chemFile.getChemSequence(0).getChemModel(0).getCrystal();
        Assertions.assertTrue(Math.abs(crystal.getA().length() - 10.9754) < 1E-5);
        Assertions.assertTrue(Math.abs(crystal.getB().length() - 11.4045) < 1E-5);
        Assertions.assertTrue(Math.abs(crystal.getC().length() - 12.9314) < 1E-5);
        cifReader.close();
    }

    @Test()
    void cod1100784CellAngles() throws IOException, CDKException {
        InputStream in = getClass().getResourceAsStream("1100784.cif");
        CIFReader cifReader = new CIFReader(in);
        IChemFile chemFile = cifReader.read(new ChemFile());
        ICrystal crystal = chemFile.getChemSequence(0).getChemModel(0).getCrystal();
        Vector3d a = crystal.getA();
        Vector3d b = crystal.getB();
        Vector3d c = crystal.getC();
        double alpha = java.lang.Math.acos(b.dot(c)/(b.length()*c.length()))*180/java.lang.Math.PI;
        double beta  = java.lang.Math.acos(c.dot(a)/(c.length()*a.length()))*180/java.lang.Math.PI;
        double gamma = java.lang.Math.acos(a.dot(b)/(a.length()*b.length()))*180/java.lang.Math.PI;
        Assertions.assertTrue(Math.abs(alpha - 109.1080) < 1E-5);
        Assertions.assertTrue(Math.abs(beta  -  98.4090) < 1E-5);
        Assertions.assertTrue(Math.abs(gamma - 102.7470) < 1E-5);
        cifReader.close();
    }

    @Test
    void readsCifTypeSymbol() throws IOException, CDKException {
        ICrystal crystal = readCrystal("data_test\nloop_\n_atom_site_label\n_atom_site_fract_x\n_atom_site_type_symbol\n"
                + "MgM1 .25 Mg\n"
                + "Cl1 .50 Cu2+other\n"
                + "O1 .75 ?\n");
        IAtom atom = crystal.getAtom(0);
        Assertions.assertEquals(12, atom.getAtomicNumber());
        Assertions.assertEquals("MgM1", atom.getID());
        Assertions.assertEquals("Cl", crystal.getAtom(1).getSymbol());
        Assertions.assertEquals("O", crystal.getAtom(2).getSymbol());
    }

    @Test
    void readsDottedTypeSymbol() throws IOException, CDKException {
        ICrystal crystal = readCrystal("data_test\nloop_\n_atom_site.type_symbol\n_atom_site_fract_x\n_atom_site_label\n"
                + "Fe .25 FeA1\n"
                + "Cu2+ .50 CuA1\n"
                + "X .75 C1\n");
        Assertions.assertEquals("Fe", crystal.getAtom(0).getSymbol());
        Assertions.assertEquals("Cu", crystal.getAtom(1).getSymbol());
        Assertions.assertEquals("CuA1", crystal.getAtom(1).getID());
        Assertions.assertEquals("R", crystal.getAtom(2).getSymbol());
    }

    @Test
    void usesLabelWithoutTypeSymbolColumn() throws IOException, CDKException {
        ICrystal crystal = readCrystal("data_test\nloop_\n_atom_site_label\nCl1\n");
        Assertions.assertEquals("Cl", crystal.getAtom(0).getSymbol());
    }

    private static ICrystal readCrystal(String contents) throws IOException, CDKException {
        try (CIFReader cifReader = new CIFReader(new java.io.StringReader(contents))) {
            IChemFile chemFile = cifReader.read(new ChemFile());
            return chemFile.getChemSequence(0).getChemModel(0).getCrystal();
        }
    }

}
