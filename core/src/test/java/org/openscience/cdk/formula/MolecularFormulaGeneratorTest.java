/* Copyright (C) 2014  Tomas Pluskal <plusik@gmail.com>
 *
 * Contact: cdk-devel@lists.sourceforge.net
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public License
 * as published by the Free Software Foundation; either version 2.1
 * of the License, or (at your option) any later version.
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
package org.openscience.cdk.formula;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.config.Isotopes;
import org.openscience.cdk.api.IChemObjectBuilder;
import org.openscience.cdk.api.IElement;
import org.openscience.cdk.api.IIsotope;
import org.openscience.cdk.api.IMolecularFormula;
import org.openscience.cdk.api.IMolecularFormulaSet;
import org.openscience.cdk.notify.MolecularFormula;
import org.openscience.cdk.impl.ChemObjectBuilder;
import org.openscience.cdk.tools.LoggingToolFactory;
import org.openscience.cdk.tools.manipulator.MolecularFormulaManipulator;

import java.time.Duration;

/**
 * Checks the functionality of the MolecularFormulaGenerator.
 *
 */
class MolecularFormulaGeneratorTest {

    private final IChemObjectBuilder builder = ChemObjectBuilder
            .getInstance();

    /**
     * Test the getNextFormula() method
     */
    @Test
    void testGetNextFormula() throws Exception {

        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 10);
        mfRange.addIsotope(h, 0, 10);
        mfRange.addIsotope(o, 0, 10);
        mfRange.addIsotope(n, 0, 10);

        double minMass = 100.0;
        double maxMass = 100.05;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormula f = gen.getNextFormula();
        Assertions.assertNotNull(f);

    }

    /**
     * Test the getAllFormulas() method
     */
    @Test
    void testGetAllFormulas() throws Exception {

        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 10);
        mfRange.addIsotope(h, 0, 10);
        mfRange.addIsotope(o, 0, 10);
        mfRange.addIsotope(n, 0, 10);

        double minMass = 100.0;
        double maxMass = 100.05;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertNotNull(mfSet);
        Assertions.assertNotEquals(0, mfSet.size());
    }

    /**
     * Test the getFinishedPercentage() method
     */
    @Test
    void testGetFinishedPercentage() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 10);
        mfRange.addIsotope(h, 0, 10);
        mfRange.addIsotope(o, 0, 10);
        mfRange.addIsotope(n, 0, 10);

        double minMass = 100.0;
        double maxMass = 100.05;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);

        double finishedPerc, lastFinishedPerc = 0d;

        // The initial value must be 0
        finishedPerc = gen.getFinishedPercentage();
        Assertions.assertEquals(0d, finishedPerc, 0.0001);

        // The value must increase after each generated formula
        while (gen.getNextFormula() != null) {
            finishedPerc = gen.getFinishedPercentage();
            Assertions.assertTrue(finishedPerc > lastFinishedPerc);
            lastFinishedPerc = finishedPerc;
        }

        // The final value must be 1
        finishedPerc = gen.getFinishedPercentage();
        Assertions.assertEquals(1d, finishedPerc, 0.0001);

    }

    /**
     * Test the cancel() method called from another thread. This test must
     * finish in 1000 ms.
     */
    @Test
    void testCancel() throws Exception {
        Assertions.assertTimeout(Duration.ofMillis(1000), () -> {
    
            IIsotope c = Isotopes.major(IElement.C);
            IIsotope h = Isotopes.major(IElement.H);
            IIsotope n = Isotopes.major(IElement.N);
            IIsotope o = Isotopes.major(IElement.O);
            IIsotope p = Isotopes.major(IElement.P);
            IIsotope s = Isotopes.major(IElement.S);

            MolecularFormulaRange mfRange = new MolecularFormulaRange();
            mfRange.addIsotope(c, 0, 1000);
            mfRange.addIsotope(h, 0, 1000);
            mfRange.addIsotope(o, 0, 1000);
            mfRange.addIsotope(n, 0, 1000);
            mfRange.addIsotope(p, 0, 1000);
            mfRange.addIsotope(s, 0, 1000);

            double minMass = 100000.0;
            double maxMass = 100000.001;

            final MolecularFormulaGenerator gen = new MolecularFormulaGenerator(
                    builder, minMass, maxMass, mfRange);

            Runnable cancelThread = new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(5);
                    } catch (InterruptedException e) {
                        LoggingToolFactory.createLoggingTool(MolecularFormulaCheckerTest.class)
                                          .warn("Thread Interrupted:", e);
                        Thread.currentThread().interrupt();
                    }
                    gen.cancel();
                }
            };
            new Thread(cancelThread).run();

            // We will get stuck in the next method call until the cancel thread
            // calls the cancel() method
            gen.getAllFormulas();

            // Next getNextFormula() call should return null
            IMolecularFormula f = gen.getNextFormula();
            Assertions.assertNull(f);
        });
    }

    /**
     * Test empty molecular formula range
     *
     */
    @Test
    void testEmptyMFRange() throws Exception {
        Assertions.assertThrows(IllegalArgumentException.class,
                                () -> {
                                    new MolecularFormulaGenerator(builder, 0, 100,
                                                                  new MolecularFormulaRange());
                                });
    }

                                /**
     * Test negative mass
     */
    @Test
    void testNegativeMass() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 100);
        Assertions.assertThrows(IllegalArgumentException.class,
                                () -> {
                                    new MolecularFormulaGenerator(builder, -20, -10,
                                                                  new MolecularFormulaRange());
                                });
    }

    /**
     * Test if the generator respects minimal element counts
     *
     */
    @Test
    void testMinCounts() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 5, 20);
        mfRange.addIsotope(h, 5, 20);
        mfRange.addIsotope(o, 5, 20);
        mfRange.addIsotope(n, 5, 20);

        // The minimal formula MF=C5H5O5N5 MW=215.0290682825
        double minMass = 100;
        double maxMass = 250;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        // Check that all element counts in the formula are >= 5
        for (IMolecularFormula f : mfSet.molecularFormulas()) {
            for (IIsotope i : f.isotopes()) {
                int count = f.getIsotopeCount(i);
                Assertions.assertTrue(count >= 5);
            }
        }

    }

    /**
     * Test if the generator respects maximal element counts
     *
     */
    @Test
    void testMaxCounts() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 3, 7);
        mfRange.addIsotope(h, 3, 7);
        mfRange.addIsotope(o, 3, 7);
        mfRange.addIsotope(n, 3, 7);

        // The maximal formula MF=C7H7O7N7 MW=301.0406955954
        double minMass = 250;
        double maxMass = 400;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        // Check that all element counts in the formula are <= 7
        for (IMolecularFormula f : mfSet.molecularFormulas()) {
            for (IIsotope i : f.isotopes()) {
                int count = f.getIsotopeCount(i);
                Assertions.assertTrue(count <= 7);
            }
        }
    }

    /**
     * Test to find a single carbon.
     */
    @Test
    void testSingleCarbon() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 100);

        double minMass = 5;
        double maxMass = 15;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertNotNull(mfSet);
        Assertions.assertEquals(1, mfSet.size());
        Assertions.assertEquals("C", MolecularFormulaManipulator.getString(mfSet
                .getMolecularFormula(0)));
    }

    @Test
    void testDisabledElementsDoNotChangeCarbonFormulas() throws Exception {
        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(Isotopes.major(IElement.C), 0, 10);

        MolecularFormulaGenerator generator = new MolecularFormulaGenerator(builder, 119.9, 120.1, mfRange);
        IMolecularFormulaSet expected = generator.getAllFormulas();
        Assertions.assertEquals(1, expected.size());
        Assertions.assertEquals("C10", MolecularFormulaManipulator.getString(expected.getMolecularFormula(0)));

        mfRange.addIsotope(Isotopes.major(IElement.H), 0, 0);
        mfRange.addIsotope(Isotopes.major(IElement.O), 0, 0);

        generator = new MolecularFormulaGenerator(builder, 119.9, 120.1, mfRange);
        Assertions.assertTrue(generator.formulaGenerator instanceof FullEnumerationFormulaGenerator);
        IMolecularFormulaSet actual = generator.getAllFormulas();
        Assertions.assertEquals(expected.size(), actual.size());
        Assertions.assertEquals(MolecularFormulaManipulator.getString(expected.getMolecularFormula(0)),
                                MolecularFormulaManipulator.getString(actual.getMolecularFormula(0)));
    }

    @Test
    void testUseFullEnumerationWithTwoEnabledElements() throws Exception {
        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(Isotopes.major(IElement.C), 0, 10);
        mfRange.addIsotope(Isotopes.major(IElement.H), 0, 20);
        mfRange.addIsotope(Isotopes.major(IElement.O), 0, 0);

        MolecularFormulaGenerator generator = new MolecularFormulaGenerator(builder, 26.015, 26.016, mfRange);
        Assertions.assertTrue(generator.formulaGenerator instanceof FullEnumerationFormulaGenerator);
        IMolecularFormulaSet formulas = generator.getAllFormulas();
        Assertions.assertEquals(1, formulas.size());
        Assertions.assertEquals("C2H2", MolecularFormulaManipulator.getString(formulas.getMolecularFormula(0)));
    }

    @Test
    void testAllElementsDisabled() throws Exception {
        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(Isotopes.major(IElement.C), 0, 0);
        mfRange.addIsotope(Isotopes.major(IElement.H), 0, 0);
        mfRange.addIsotope(Isotopes.major(IElement.O), 0, 0);

        MolecularFormulaGenerator generator = new MolecularFormulaGenerator(builder, 0, 0.1, mfRange);
        Assertions.assertTrue(generator.formulaGenerator instanceof FullEnumerationFormulaGenerator);
        IMolecularFormulaSet formulas = generator.getAllFormulas();
        Assertions.assertEquals(1, formulas.size());
        Assertions.assertEquals(0, formulas.getMolecularFormula(0).getIsotopeCount());
        Assertions.assertNull(generator.getNextFormula());

        generator = new MolecularFormulaGenerator(builder, 119.9, 120.1, mfRange);
        Assertions.assertEquals(0, generator.getAllFormulas().size());
    }

    /**
     * Test to find MF=C10000, MW=120000.0 using only carbons.
     */
    @Test
    void testCarbons() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 100000);

        double minMass = 120000.0 - 1;
        double maxMass = 120000.0 + 1;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertNotNull(mfSet);
        Assertions.assertEquals(1, mfSet.size());
        Assertions.assertEquals("C10000", MolecularFormulaManipulator
                .getString(mfSet.getMolecularFormula(0)));
    }

    /**
     * Test to find H2O in a range of 1-20.
     */
    @Test
    void testWater() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);
        IIsotope p = Isotopes.major(IElement.P);
        IIsotope s = Isotopes.major(IElement.S);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 10);
        mfRange.addIsotope(h, 0, 10);
        mfRange.addIsotope(o, 0, 10);
        mfRange.addIsotope(n, 0, 10);
        mfRange.addIsotope(p, 0, 10);
        mfRange.addIsotope(s, 0, 10);

        double minMass = 1;
        double maxMass = 20;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertNotNull(mfSet);

        boolean found = false;
        for (IMolecularFormula formula : mfSet.molecularFormulas()) {
            String mf = MolecularFormulaManipulator.getString(formula);
            if (mf.equals("H2O")) {
                found = true;
                break;
            }
        }
        Assertions.assertTrue(found, "The molecular formula H2O should be found");
    }

    /**
     * MolecularFormulaGenerator should use full enumeration method when smallest element has large weight
     */
    @Test
    void testUseFullEnumerationWhenNoHydrogen() throws Exception {

        IIsotope c = Isotopes.major(IElement.C);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 50);
        mfRange.addIsotope(o, 0, 30);
        mfRange.addIsotope(n, 0, 10);

        MolecularFormulaGenerator generator = new MolecularFormulaGenerator(builder, 1023.000, 1023.002, mfRange);
        Assertions.assertTrue(generator.formulaGenerator instanceof FullEnumerationFormulaGenerator, "generator implementation should be instance of FullEnumerationFormulaGenerator");

        mfRange.addIsotope(Isotopes.major(IElement.H), 0, 0);
        generator = new MolecularFormulaGenerator(builder, 1023.000, 1023.002, mfRange);
        Assertions.assertTrue(generator.formulaGenerator instanceof FullEnumerationFormulaGenerator);
    }

    /**
     * MolecularFormulaGenerator should use full enumeration method when the mass deviation is very large (i.e. as
     * large as the smallest weight)
     */
    @Test
    void testUseFullEnumerationWhenSuperLargeMassDeviation() throws Exception {

        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 20);
        mfRange.addIsotope(h, 0, 30);
        mfRange.addIsotope(o, 0, 15);
        mfRange.addIsotope(n, 0, 10);

        MolecularFormulaGenerator generator = new MolecularFormulaGenerator(builder, 13, 14, mfRange);
        Assertions.assertTrue(generator.formulaGenerator instanceof FullEnumerationFormulaGenerator, "generator implementation should be instance of FullEnumerationFormulaGenerator");
    }


    /**
     * MolecularFormulaGenerator should use full enumeration method when mass to decompose is too large to encode
     * it as 32 bit integer with default blowup factor
     */
    @Test
    void testUseFullEnumerationWhenExceedIntegerSpace() throws Exception {

        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 20);
        mfRange.addIsotope(h, 0, 30);
        mfRange.addIsotope(o, 0, 15);
        mfRange.addIsotope(n, 0, 10);

        MolecularFormulaGenerator generator = new MolecularFormulaGenerator(builder, 1300000, 1300000.1, mfRange);
        Assertions.assertTrue(generator.formulaGenerator instanceof FullEnumerationFormulaGenerator, "generator implementation should be instance of FullEnumerationFormulaGenerator");
    }


    /**
     * MolecularFormulaGenerator should use Round Robin when using proper input
     */
    @Test
    void testUseRoundRobinWheneverPossible() throws Exception {

        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 20);
        mfRange.addIsotope(h, 0, 30);
        mfRange.addIsotope(o, 0, 15);
        mfRange.addIsotope(n, 0, 10);

        MolecularFormulaGenerator generator = new MolecularFormulaGenerator(builder, 230.002, 230.004, mfRange);
        Assertions.assertTrue(generator.formulaGenerator instanceof RoundRobinFormulaGenerator, "generator implementation should be instance of RoundRobinFormulaGenerator");

        mfRange.addIsotope(Isotopes.major(IElement.S), 0, 0);
        generator = new MolecularFormulaGenerator(builder, 230.002, 230.004, mfRange);
        Assertions.assertTrue(generator.formulaGenerator instanceof RoundRobinFormulaGenerator);
    }

    /**
     * Test to find MF=C5H11N2O, MW=115.08714
     */
    @Test
    void testSmallMass() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 20);
        mfRange.addIsotope(h, 0, 30);
        mfRange.addIsotope(o, 0, 15);
        mfRange.addIsotope(n, 0, 10);

        double minMass = 115.08714 - 0.0001;
        double maxMass = 115.08714 + 0.0001;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertNotNull(mfSet);
        Assertions.assertEquals(1, mfSet.size());
        Assertions.assertEquals("C5H11N2O", MolecularFormulaManipulator
                .getString(mfSet.getMolecularFormula(0)));
    }

    /**
     * Test to find pentacarboxyporphyrin, MF=C37H38N4O10 MW=698.25879
     * 
     */
    @Test
    void testMiddleMass() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 50);
        mfRange.addIsotope(h, 0, 100);
        mfRange.addIsotope(o, 0, 30);
        mfRange.addIsotope(n, 0, 10);

        double minMass = 698.25879 - 0.0001;
        double maxMass = 698.25879 + 0.0001;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertNotNull(mfSet);
        Assertions.assertEquals(1, mfSet.size());
        Assertions.assertEquals("C37H38N4O10", MolecularFormulaManipulator
                .getString(mfSet.getMolecularFormula(0)));
    }

    /**
     * Test to find ubiquitin: MF=C374H623N103O116S MW=8445.573784
     *
     */
    @Test
    void testHighMass() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);
        IIsotope s = Isotopes.major(IElement.S);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 350, 400);
        mfRange.addIsotope(h, 620, 650);
        mfRange.addIsotope(o, 100, 150);
        mfRange.addIsotope(n, 100, 150);
        mfRange.addIsotope(s, 0, 10);

        double minMass = 8445.573784 - 0.00001;
        double maxMass = 8445.573784 + 0.00001;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertNotNull(mfSet);
        Assertions.assertEquals(1, mfSet.size());
        Assertions.assertEquals("C374H623N103O116S", MolecularFormulaManipulator
                .getString(mfSet.getMolecularFormula(0)));


        //////////////////
    }

    /**
     * 
     *
     * Test if formula MF=C4H11NO4 MW=137.06881 is found in mass range
     * 137-137.2.
     *
     */
    @Test
    void testFormulaFoundInRange() throws Exception {

        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 1, 50);
        mfRange.addIsotope(h, 1, 100);
        mfRange.addIsotope(o, 1, 50);
        mfRange.addIsotope(n, 1, 50);

        double minMass = 137.0;
        double maxMass = 137.2;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertEquals(48, mfSet.size());
        boolean found = false;
        for (IMolecularFormula formula : mfSet.molecularFormulas()) {
            String mf = MolecularFormulaManipulator.getString(formula);
            if (mf.equals("C4H11NO4")) {
                found = true;
                break;
            }
        }
        Assertions.assertTrue(found, "The molecular formula C4H11NO4 should be found");
    }

    /**
     * Test if formula MF=C11H10NO2 MW=188.07115 is found in mass range 187-189.
     *
     */
    @Test
    void testFormulaFoundInRange2() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 1, 50);
        mfRange.addIsotope(h, 1, 100);
        mfRange.addIsotope(o, 1, 50);
        mfRange.addIsotope(n, 1, 50);

        double minMass = 187;
        double maxMass = 189;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertEquals(528, mfSet.size());
        boolean found = false;
        for (IMolecularFormula formula : mfSet.molecularFormulas()) {
            String mf = MolecularFormulaManipulator.getString(formula);
            if (mf.equals("C11H10NO2")) {
                found = true;
                break;
            }
        }
        Assertions.assertTrue(found, "The molecular formula C11H10NO2 should be found");
    }

    /**
     * Test if formula with 7 different elements is found in a narrow mass
     * range. MF=C8H9Cl3NO2PS MW=318.915719
     *
     */
    @Test
    void testCompoundWith7Elements() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);
        IIsotope s = Isotopes.major(IElement.S);
        IIsotope p = Isotopes.major(IElement.P);
        IIsotope cl = Isotopes.major(IElement.Cl);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 7, 9);
        mfRange.addIsotope(h, 8, 10);
        mfRange.addIsotope(o, 1, 3);
        mfRange.addIsotope(n, 0, 2);
        mfRange.addIsotope(s, 0, 2);
        mfRange.addIsotope(p, 0, 2);
        mfRange.addIsotope(cl, 2, 4);

        double minMass = 318.915719 - 0.0001;
        double maxMass = 318.915719 + 0.0001;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertNotNull(mfSet);
        Assertions.assertEquals(1, mfSet.size());
        Assertions.assertEquals("C8H9Cl3NO2PS", MolecularFormulaManipulator
                .getString(mfSet.getMolecularFormula(0)));

    }

    /**
     * Test if C13 isotope-containing formula is found. MF=C(^12)3C(^13)H5
     */
    @Test
    void testDifferentIsotopes() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope c13 = Isotopes.get(IElement.C, 13); // 13
        IIsotope h = Isotopes.major(IElement.H);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 11);
        mfRange.addIsotope(c13, 0, 10);
        mfRange.addIsotope(h, 0, 10);

        double minMass = 54.04193 - 0.001;
        double maxMass = 54.04193 + 0.001;

        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                minMass, maxMass, mfRange);
        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertNotNull(mfSet);
        Assertions.assertEquals(1, mfSet.size());

        IMolecularFormula trueFormula = new MolecularFormula(); // C3CH5
        trueFormula.addIsotope(c, 3);
        trueFormula.addIsotope(c13, 1);
        trueFormula.addIsotope(h, 5);

        Assertions.assertEquals(trueFormula.getIsotopeCount(), mfSet
                .getMolecularFormula(0).getIsotopeCount());
        Assertions.assertEquals(trueFormula.getIsotopeCount(c), mfSet
                .getMolecularFormula(0).getIsotopeCount(c));
        Assertions.assertEquals(trueFormula.getIsotopeCount(c13), mfSet
                .getMolecularFormula(0).getIsotopeCount(c13));

    }

    /**
     * Test if formula MF=C7H15N2O4 MW=191.10318 is found properly if we fix the
     * element counts
     */
    @Test
    void testFixedElementCounts() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 7, 7);
        mfRange.addIsotope(h, 15, 15);
        mfRange.addIsotope(o, 4, 4);
        mfRange.addIsotope(n, 2, 2);

        double massMin = 10d;
        double massMax = 1000d;
        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                massMin, massMax, mfRange);

        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertNotNull(mfSet);
        Assertions.assertEquals(1, mfSet.size());
        Assertions.assertEquals("C7H15N2O4", MolecularFormulaManipulator
                .getString(mfSet.getMolecularFormula(0)));

    }

    /**
     * Test if zero results are returned in case the target mass range is too
     * high
     */
    @Test
    void testMassRangeTooHigh() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 0, 10);
        mfRange.addIsotope(h, 0, 10);
        mfRange.addIsotope(o, 0, 10);
        mfRange.addIsotope(n, 0, 10);

        double massMin = 1000d;
        double massMax = 2000d;
        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                massMin, massMax, mfRange);

        IMolecularFormulaSet mfSet = gen.getAllFormulas();

        Assertions.assertNotNull(mfSet);
        Assertions.assertEquals(0, mfSet.size());

    }

    /**
     * Test if zero results are returned in case the target mass range is too
     * low
     */
    @Test
    void testMassRangeTooLow() throws Exception {


        IIsotope c = Isotopes.major(IElement.C);
        IIsotope h = Isotopes.major(IElement.H);
        IIsotope n = Isotopes.major(IElement.N);
        IIsotope o = Isotopes.major(IElement.O);

        MolecularFormulaRange mfRange = new MolecularFormulaRange();
        mfRange.addIsotope(c, 100, 200);
        mfRange.addIsotope(h, 100, 200);
        mfRange.addIsotope(o, 100, 200);
        mfRange.addIsotope(n, 100, 200);

        double massMin = 50d;
        double massMax = 100d;
        MolecularFormulaGenerator gen = new MolecularFormulaGenerator(builder,
                massMin, massMax, mfRange);

        IMolecularFormulaSet mfSet = gen.getAllFormulas();
        Assertions.assertNotNull(mfSet);
        Assertions.assertEquals(0, mfSet.size());

    }

}
