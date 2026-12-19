/* Copyright (C) 2004-2007  The Chemistry Development Kit (CDK) project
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
 */
package org.openscience.cdk.io;

import java.io.StringReader;
import java.io.StringWriter;

import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.notify.Atom;
import org.openscience.cdk.notify.Crystal;
import org.openscience.cdk.tools.CrystalGeometryTools;
import org.openscience.cdk.api.ICrystal;

/**
 */
class ShelXWriterTest {

    @Test
    void testRoundTrip() throws Exception {
        Crystal crystal = new Crystal();
        double a = 3.0;
        double b = 5.0;
        double c = 7.0;
        double alpha = 90.0;
        double beta = 110.0;
        double gamma = 100.0;
        Vector3d[] axes = CrystalGeometryTools.notionalToCartesian(a, b, c, alpha, beta, gamma);
        crystal.setA(axes[0]);
        crystal.setB(axes[1]);
        crystal.setC(axes[2]);

        // serialazing
        StringWriter sWriter = new StringWriter();
        ShelXWriter resWriter = new ShelXWriter(sWriter);
        resWriter.write(crystal);
        resWriter.close();
        String resContent = sWriter.toString();

        // deserialazing
        ShelXReader resReader = new ShelXReader(new StringReader(resContent));
        ICrystal rCrystal = resReader.read(new Crystal());

        // OK, do checking
        Assertions.assertNotNull(rCrystal);
        Assertions.assertEquals(crystal.getA().x, rCrystal.getA().x, 0.001);
        Assertions.assertEquals(crystal.getA().y, rCrystal.getA().y, 0.001);
        Assertions.assertEquals(crystal.getA().z, rCrystal.getA().z, 0.001);
        Assertions.assertEquals(crystal.getB().x, rCrystal.getB().x, 0.001);
        Assertions.assertEquals(crystal.getB().y, rCrystal.getB().y, 0.001);
        Assertions.assertEquals(crystal.getB().z, rCrystal.getB().z, 0.001);
        Assertions.assertEquals(crystal.getC().x, rCrystal.getC().x, 0.001);
        Assertions.assertEquals(crystal.getC().y, rCrystal.getC().y, 0.001);
        Assertions.assertEquals(crystal.getC().z, rCrystal.getC().z, 0.001);
    }

    @Test
    void testRoundTripFractionalCoordinates() throws Exception {
        String res = "CELL 1.54184 4 5 10 90 120 90\n"
                + "SFAC C O\n"
                + "C1 1 0.123456 0.234567 0.345678 11.00000 0.05000\n"
                + "O1 2 0.456789 0.567890 0.678901 11.00000 0.05000\n"
                + "END\n";
        ICrystal crystal = readCrystal(res);
        Assertions.assertEquals(2, crystal.getAtomCount());
        ICrystal roundTrip = readCrystal(writeCrystal(crystal));
        Assertions.assertEquals(crystal.getAtomCount(), roundTrip.getAtomCount());
        for (int i = 0; i < crystal.getAtomCount(); i++) {
            assertFractionalCoordinates(crystal.getAtom(i).getFractionalPoint3d(),
                                        roundTrip.getAtom(i).getFractionalPoint3d());
        }
    }

    @Test
    void testWriteCartesianCoordinates() throws Exception {
        Crystal crystal = monoclinicCrystal();
        crystal.addAtom(new Atom("C", new Point3d(-1.375, 1.25, 1.875 * Math.sqrt(3))));

        ICrystal roundTrip = readCrystal(writeCrystal(crystal));
        assertFractionalCoordinates(new Point3d(0.125, 0.25, 0.375), roundTrip.getAtom(0).getFractionalPoint3d());
    }

    @Test
    void testPreferFractionalCoordinates() throws Exception {
        Crystal crystal = monoclinicCrystal();
        Atom atom = new Atom("C", new Point3d(0, 0, 0));
        atom.setFractionalPoint3d(new Point3d(0.25, 0.5, 0.75));
        crystal.addAtom(atom);
        crystal.addAtom(new Atom("C", new Point3d(-1.375, 1.25, 1.875 * Math.sqrt(3))));

        ICrystal roundTrip = readCrystal(writeCrystal(crystal));
        assertFractionalCoordinates(new Point3d(0.25, 0.5, 0.75), roundTrip.getAtom(0).getFractionalPoint3d());
        assertFractionalCoordinates(new Point3d(0.125, 0.25, 0.375), roundTrip.getAtom(1).getFractionalPoint3d());
    }

    private static Crystal monoclinicCrystal() {
        Crystal crystal = new Crystal();
        crystal.setA(new Vector3d(4, 0, 0));
        crystal.setB(new Vector3d(0, 5, 0));
        crystal.setC(new Vector3d(-5, 0, 5 * Math.sqrt(3)));
        return crystal;
    }

    private static ICrystal readCrystal(String res) throws Exception {
        try (ShelXReader resReader = new ShelXReader(new StringReader(res))) {
            return resReader.read(new Crystal());
        }
    }

    private static String writeCrystal(ICrystal crystal) throws Exception {
        StringWriter sWriter = new StringWriter();
        try (ShelXWriter resWriter = new ShelXWriter(sWriter)) {
            resWriter.write(crystal);
        }
        return sWriter.toString();
    }

    private static void assertFractionalCoordinates(Point3d expected, Point3d actual) {
        Assertions.assertEquals(expected.x, actual.x, 0.000005);
        Assertions.assertEquals(expected.y, actual.y, 0.000005);
        Assertions.assertEquals(expected.z, actual.z, 0.000005);
    }
}
