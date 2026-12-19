/* Copyright (C) 2003-2007  The Chemistry Development Kit (CDK) project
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
 *  */
package org.openscience.cdk.io.program;

import java.io.StringWriter;

import javax.vecmath.Point3d;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.notify.Atom;
import org.openscience.cdk.notify.NotifyChemObjectBuilder;
import org.openscience.cdk.api.IAtomContainer;
import org.openscience.cdk.test.io.ChemObjectIOTest;
import org.openscience.cdk.templates.TestMoleculeFactory;

/**
 * TestCase for the reading MDL mol files using one test file.
 * A test case for SDF files is available as separate Class.
 *
 *
 * @see org.openscience.cdk.io.GaussianInputWriter
 */
class GaussianInputWriterTest extends ChemObjectIOTest {

    @BeforeAll
    static void setup() {
        setChemObjectIO(new GaussianInputWriter());
    }

    @Test
    void writeRamanFrequencyRoute() throws Exception {
        IAtomContainer molecule = NotifyChemObjectBuilder.getInstance().newAtomContainer();
        molecule.addAtom(new Atom("H", new Point3d(0, 0, 0)));
        molecule.addAtom(new Atom("H", new Point3d(0, 0, 0.74)));

        StringWriter output = new StringWriter();
        try (GaussianInputWriter writer = new GaussianInputWriter(output)) {
            writer.getSetting("Command").setSetting("IR frequency calculation (with Raman)");
            writer.write(molecule);
        }
        String route = output.toString().split("\n", 2)[0];
        Assertions.assertTrue(route.endsWith(" freq=raman"), route);
    }

    @Test
    void testAccepts() {
        GaussianInputWriter reader = new GaussianInputWriter();
        Assertions.assertTrue(reader.accepts(IAtomContainer.class));
    }

    /**
     * @cdk.bug 2501715
     */
    @Test
    void testWrite() throws Exception {
        IAtomContainer molecule = TestMoleculeFactory.makeAlphaPinene();
        StringWriter writer = new StringWriter();
        GaussianInputWriter gaussianWriter = new GaussianInputWriter(writer);
        gaussianWriter.write(molecule);
        gaussianWriter.close();
        String output = writer.toString();
        Assertions.assertNotSame(0, output.length());
    }

    @Test
    void writeMolecularCharge() throws Exception {
        IAtomContainer hydroxide = NotifyChemObjectBuilder.getInstance().newAtomContainer();
        Atom hydrogen = new Atom("H", new Point3d(0.0, 0.0, 0.0));
        hydrogen.setFormalCharge(null);
        hydroxide.addAtom(hydrogen);
        Atom oxygen = new Atom("O", new Point3d(0.0, 0.0, 0.97));
        oxygen.setFormalCharge(-1);
        hydroxide.addAtom(oxygen);

        StringWriter output = new StringWriter();
        try (GaussianInputWriter writer = new GaussianInputWriter(output)) {
            writer.write(hydroxide);
        }
        Assertions.assertEquals("-1 1", output.toString().split("\n\n")[2].split("\n")[0]);
    }

    @Test
    void testIndependentWriters() throws Exception {
        IAtomContainer helium = NotifyChemObjectBuilder.getInstance().newAtomContainer();
        helium.addAtom(new Atom("He", new Point3d(0.0, 0.0, 0.0)));
        IAtomContainer neon = NotifyChemObjectBuilder.getInstance().newAtomContainer();
        neon.addAtom(new Atom("Ne", new Point3d(0.0, 0.0, 0.0)));
        StringWriter heliumOutput = new StringWriter();
        StringWriter neonOutput = new StringWriter();

        try (GaussianInputWriter heliumWriter = new GaussianInputWriter(heliumOutput)) {
            try (GaussianInputWriter neonWriter = new GaussianInputWriter(neonOutput)) {
                heliumWriter.write(helium);
                neonWriter.write(neon);
            }
            helium.getAtom(0).setPoint3d(new Point3d(1.0, 0.0, 0.0));
            heliumWriter.write(helium);
        }

        Assertions.assertTrue(heliumOutput.toString().contains("He 0 0.0 0.0 0.0"));
        Assertions.assertTrue(heliumOutput.toString().contains("He 0 1.0 0.0 0.0"));
        Assertions.assertFalse(heliumOutput.toString().contains("Ne 0 "));
        Assertions.assertTrue(neonOutput.toString().contains("Ne 0 0.0 0.0 0.0"));
        Assertions.assertFalse(neonOutput.toString().contains("He 0 "));
    }
}
