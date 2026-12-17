/* Copyright (C) 2026  Rajarshi Guha <rajarshi.guha@gmail.com>
 *                     Tom Weiß <tom.weiss@uni-jena.de>
 *                     Jonas Schaub <jonas.schaub@uni-jena.de>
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
package org.openscience.cdk.fragment;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IPseudoAtom;
import org.openscience.cdk.silent.Atom;
import org.openscience.cdk.silent.SilentChemObjectBuilder;
import org.openscience.cdk.smiles.SmiFlavor;
import org.openscience.cdk.smiles.SmilesGenerator;
import org.openscience.cdk.smiles.SmilesParser;
import org.openscience.cdk.tools.manipulator.AtomContainerManipulator;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Test exhaustive fragmenter.
 * This test class covers various scenarios for the {@link ExhaustiveFragmenter},
 * including different saturation settings:
 * <ul>
 * <li>{@link org.openscience.cdk.fragment.ExhaustiveFragmenter.Saturation#UNSATURATED_FRAGMENTS}</li>
 * <li>{@link org.openscience.cdk.fragment.ExhaustiveFragmenter.Saturation#HYDROGEN_SATURATED_FRAGMENTS}</li>
 * <li>{@link org.openscience.cdk.fragment.ExhaustiveFragmenter.Saturation#R_SATURATED_FRAGMENTS}</li>
 * </ul>
 * and minimum fragment size.
 *
 * @see ExhaustiveFragmenter
 */
class ExhaustiveFragmenterTest {
    private static SmilesParser smilesParser;

    @BeforeAll
    static void setup() {
        smilesParser = new SmilesParser(SilentChemObjectBuilder.getInstance());
    }

    // --- Unsaturated Fragments Tests ---

    /**
     * Tests that a simple linear alkane (propane) with no splittable bonds
     * yields no fragments when using the unsaturated setting.
     */
    @Test
    void testEF1Unsaturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("CCC");
        ExhaustiveFragmenter unsaturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS);
        unsaturatedFragmenter.generateFragments(mol);
        String[] frags = unsaturatedFragmenter.getFragments();
        Assertions.assertEquals(0, frags.length);
    }

    /**
     * Tests that a simple cycloalkane (cyclopentane) with no non-ring, non-terminal bonds
     * yields no fragments when using the unsaturated setting.
     */
    @Test
    void testEF2Unsaturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1CCCC1");
        ExhaustiveFragmenter unsaturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS);
        unsaturatedFragmenter.generateFragments(mol);
        String[] frags = unsaturatedFragmenter.getFragments();
        Assertions.assertEquals(0, frags.length);
    }

    /**
     * Tests fragmentation of ethylcyclohexane with unsaturated fragments.
     * Expects "[CH]1CCCCC1" as a fragment, representing the cyclohexyl radical.
     */
    @Test
    void testEF3Unsaturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1CCCCC1CC");
        ExhaustiveFragmenter unsaturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS);
        unsaturatedFragmenter.generateFragments(mol);
        String[] frags = unsaturatedFragmenter.getFragments();
        Assertions.assertArrayEquals(new String[]{"[CH]1CCCCC1"}, frags);
    }

    /**
     * Tests fragmentation of ethylbenzene with unsaturated fragments.
     * Expects "[c]1ccccc1" as a fragment, representing the phenyl radical.
     */
    @Test
    void testEF4Unsaturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1CC");
        ExhaustiveFragmenter unsaturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS);
        unsaturatedFragmenter.generateFragments(mol);
        String[] frags = unsaturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        Assertions.assertArrayEquals(new String[]{"[c]1ccccc1"}, frags);
    }

    /**
     * Tests fragmentation of diphenylmethane with unsaturated fragments.
     * Expects "[CH2]c1ccccc1" (benzyl radical) and "[c]1ccccc1" (phenyl radical).
     */
    @Test
    void testEF5Unsaturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1Cc1ccccc1");
        ExhaustiveFragmenter unsaturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS);
        unsaturatedFragmenter.generateFragments(mol);
        String[] frags = unsaturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        assertFragsEqual(
                new String[]{
                        "[CH2]c1ccccc1",
                        "[c]1ccccc1"
                }, frags
        );
        Assertions.assertNotNull(unsaturatedFragmenter.getFragmentsAsContainers());
        Assertions.assertEquals(2, unsaturatedFragmenter.getFragmentsAsContainers().length);
    }

    /**
     * Tests fragmentation of biphenyl with unsaturated fragments.
     * Expects only "[c]1ccccc1" as the fragment.
     */
    @Test
    void testEF6Unsaturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1c1ccccc1");
        ExhaustiveFragmenter unsaturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS);
        unsaturatedFragmenter.generateFragments(mol);
        String[] frags = unsaturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        Assertions.assertArrayEquals(new String[]{"[c]1ccccc1"}, frags);

        Assertions.assertNotNull(unsaturatedFragmenter.getFragmentsAsContainers());
        Assertions.assertEquals(1, unsaturatedFragmenter.getFragmentsAsContainers().length);

    }

    /**
     * Tests a complex molecule with unsaturated fragments.
     * Expected fragments include phenyl and various complex radical fragments.
     * Note: The number of fragments (26) is higher than the saturated version below (25)
     * because unsaturated fragments explicitly show radical centers, which can lead to
     * unique SMILES for fragments that would be canonicalized identically when saturated
     * due to differences in hydrogen counts or explicit radical representation.
     */
    @Test
    void testEF7Unsaturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1(c2ccccc2)(CC(CC1)CCc1ccccc1)CC1C=CC=C1");
        ExhaustiveFragmenter unsaturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS);
        unsaturatedFragmenter.generateFragments(mol);
        String[] frags = unsaturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        // There is one additional fragment in comparison to the saturated version because there are following fragments:
        // [C]1CCC([CH2])C1
        // [CH2][C]1C[CH]CC1
        // these fragments only differ in the number of hydrogen's bonded to their respective carbon atoms. So these
        // fragments would show up as one if saturated.
        Assertions.assertEquals(26, frags.length);

        Assertions.assertNotNull(unsaturatedFragmenter.getFragmentsAsContainers());
        Assertions.assertEquals(26, unsaturatedFragmenter.getFragmentsAsContainers().length);

        assertFragsContain(
                new String[]{
                        "[c]1ccccc1",
                        "[CH2]CC1CCC(c2ccccc2)(CC3C=CC=C3)C1",
                        "[CH2]C1CCC([CH2])(c2ccccc2)C1"
                }, frags
        );
    }

    // --- Hydrogen-Saturated Fragments Tests ---

    /**
     * Tests that a simple linear alkane (propane) with no splittable bonds
     * yields no fragments when using the hydrogen-saturated setting.
     */
    @Test
    void testEF1Saturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("CCC");
        ExhaustiveFragmenter fragmenterSaturated = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        fragmenterSaturated.generateFragments(mol);
        String[] frags = fragmenterSaturated.getFragments();
        Assertions.assertEquals(0, frags.length);
    }

    /**
     * Tests that a simple cycloalkane (cyclopentane) with no non-ring, non-terminal bonds
     * yields no fragments when using the hydrogen-saturated setting.
     */
    @Test
    void testEF2Saturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1CCCC1");
        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        saturatedFragmenter.generateFragments(mol);
        String[] frags = saturatedFragmenter.getFragments();
        Assertions.assertEquals(0, frags.length);
    }

    /**
     * Tests fragmentation of ethylcyclohexane with hydrogen-saturated fragments.
     * Expects "C1CCCCC1" as a fragment, representing cyclohexane.
     */
    @Test
    void testEF3Saturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1CCCCC1CC");
        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        saturatedFragmenter.generateFragments(mol);
        String[] frags = saturatedFragmenter.getFragments();
        Assertions.assertArrayEquals(new String[]{"C1CCCCC1"}, frags);
    }

    /**
     * Tests fragmentation of ethylbenzene with hydrogen-saturated fragments.
     * Expects "c1ccccc1" as a fragment, representing benzene.
     */
    @Test
    void testEF4Saturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1CC");
        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        saturatedFragmenter.generateFragments(mol);
        String[] frags = saturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        Assertions.assertArrayEquals(new String[]{"c1ccccc1"}, frags);
    }

    /**
     * Tests fragmentation of diphenylmethane with hydrogen-saturated fragments.
     * Expects "c1ccc(cc1)C" (toluene) and "c1ccccc1" (benzene).
     */
    @Test
    void testEF5Saturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1Cc1ccccc1");
        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        saturatedFragmenter.generateFragments(mol);
        String[] frags = saturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        assertFragsEqual(
                new String[]{
                        "c1ccc(cc1)C",
                        "c1ccccc1"
                }, frags
        );
        Assertions.assertNotNull(saturatedFragmenter.getFragmentsAsContainers());
        Assertions.assertEquals(2, saturatedFragmenter.getFragmentsAsContainers().length);
    }

    /**
     * Tests fragmentation of biphenyl with hydrogen-saturated fragments.
     * Expects only "c1ccccc1" (benzene) as the fragment.
     */
    @Test
    void testEF6Saturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1c1ccccc1");
        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        saturatedFragmenter.generateFragments(mol);
        String[] frags = saturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        Assertions.assertArrayEquals(new String[]{"c1ccccc1"}, frags);

        Assertions.assertNotNull(saturatedFragmenter.getFragmentsAsContainers());
        Assertions.assertEquals(1, saturatedFragmenter.getFragmentsAsContainers().length);
    }

    /**
     * Tests a complex molecule with hydrogen-saturated fragments.
     * Expected fragments include benzene and various complex saturated fragments.
     * Compared to the unsaturated version above, some fragments might canonicalize to the same SMILES
     * after saturation, resulting in a slightly lower count (25 vs 26).
     */
    @Test
    void testEF7Saturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1(c2ccccc2)(CC(CC1)CCc1ccccc1)CC1C=CC=C1");
        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        saturatedFragmenter.generateFragments(mol);
        String[] frags = saturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        Assertions.assertEquals(25, frags.length);

        Assertions.assertNotNull(saturatedFragmenter.getFragmentsAsContainers());
        Assertions.assertEquals(25, saturatedFragmenter.getFragmentsAsContainers().length);

        assertFragsContain(
                new String[]{
                        "c1ccccc1",
                        "c1ccc(cc1)C2(CCC(CC)C2)CC3C=CC=C3",
                        "c1ccc(cc1)C2(C)CCC(C)C2"
                }, frags
        );
    }

    // --- R-Group Saturated Fragments Tests ---

    /**
     * Tests fragmentation of ethylcyclohexane with R-group saturated fragments.
     * Expects "*C1CCCCC1" as a fragment, representing the cyclohexyl group with an R-atom.
     */
    @Test
    void testEF3RestSaturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1CCCCC1CC");
        ExhaustiveFragmenter rSaturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.R_SATURATED_FRAGMENTS);
        rSaturatedFragmenter.generateFragments(mol);
        String[] frags = rSaturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        Assertions.assertArrayEquals(new String[]{"*C1CCCCC1"}, frags);
    }

    /**
     * Tests fragmentation of diphenylmethane with R-group saturated fragments.
     * Expects "*c1ccccc1" (phenyl with R-atom) and "*Cc1ccccc1" (benzyl with R-atom).
     */
    @Test
    void testEF5RestSaturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1Cc1ccccc1");
        ExhaustiveFragmenter rSaturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.R_SATURATED_FRAGMENTS);
        rSaturatedFragmenter.generateFragments(mol);
        String[] frags = rSaturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        assertFragsEqual(
                new String[]{
                        "*c1ccccc1",
                        "*Cc1ccccc1"
                }, frags
        );
        Assertions.assertEquals(2, rSaturatedFragmenter.getFragmentsAsContainers().length);
    }

    /**
     * Tests fragmentation of biphenyl with R-group saturated fragments.
     * Expects only "*c1ccccc1" as the fragment.
     */
    @Test
    void testEF6RestSaturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1c1ccccc1");
        ExhaustiveFragmenter rSaturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.R_SATURATED_FRAGMENTS);
        rSaturatedFragmenter.generateFragments(mol);
        String[] frags = rSaturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        Assertions.assertArrayEquals(new String[]{"*c1ccccc1"}, frags);
        Assertions.assertEquals(1, rSaturatedFragmenter.getFragmentsAsContainers().length);
    }

    /**
     * Tests a complex molecule with R-group saturated fragments.
     * The number of fragments can differ from hydrogen-saturated or unsaturated versions above
     * due to the R-group affecting the size of the fragments.
     */
    @Test
    void testEF7RestSaturated() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1(c2ccccc2)(CC(CC1)CCc1ccccc1)CC1C=CC=C1");
        ExhaustiveFragmenter fragmenterRSaturated = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.R_SATURATED_FRAGMENTS);
        fragmenterRSaturated.generateFragments(mol);
        String[] frags = fragmenterRSaturated.getFragments();
        Assertions.assertNotNull(frags);
        // Needs to have the same number of fragments as the unsaturated version.
        Assertions.assertEquals(26, fragmenterRSaturated.getFragmentsAsContainers().length);
        assertFragsContain(
                new String[]{
                        "*c1ccccc1",
                        "*C1CCC(c2ccccc2)(CC3C=CC=C3)C1",
                        "*C1CCC(*)(c2ccccc2)C1"
                }, frags
        );
    }

    // --- General Fragmenter Tests ---

    /**
     * Tests the minimum fragment size setting.
     * With a minimum size of 6, only the larger ring (cyclohexane) should be returned
     * from a molecule composed of a cyclopentane and a cyclohexane connected by a single bond.
     */
    @Test
    void testMinSize() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1CCCC1C2CCCCC2");
        ExhaustiveFragmenter fragmenterSaturated = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        fragmenterSaturated.setMinimumFragmentSize(6);
        fragmenterSaturated.generateFragments(mol);
        String[] frags = fragmenterSaturated.getFragments();
        Assertions.assertNotNull(frags);
        Assertions.assertEquals(1, frags.length);
        Assertions.assertEquals("C1CCCCC1", frags[0]);
    }

    /**
     * Tests that lowering the minimum fragment size allows smaller fragments to be returned.
     * For "C1CCCC1C2CCCCC2", setting min size to 5 should yield both rings.
     */
    @Test
    void testMinSizeLowered() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1CCCC1C2CCCCC2");
        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        saturatedFragmenter.setMinimumFragmentSize(5);
        saturatedFragmenter.generateFragments(mol);
        String[] frags = saturatedFragmenter.getFragments();
        Assertions.assertNotNull(frags);
        assertFragsEqual(
                new String[]{
                        "C1CCCCC1",
                        "C1CCCC1"
                }, frags
        );
    }

    /**
     * Verifies that the SMILES representations obtained from fragments match
     * the SMILES generated directly from their corresponding {@link IAtomContainer} objects,
     * which are returned at the same indices.
     */
    @Test
    void testEqualityOfSmilesAndContainers() throws Exception {
        SmilesGenerator smilesGenerator = new SmilesGenerator(SmiFlavor.UseAromaticSymbols | SmiFlavor.Unique);
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1CC(N)C(=O)O"); // Phenylalanine
        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        saturatedFragmenter.generateFragments(mol);
        String[] smilesFrags = saturatedFragmenter.getFragments();
        IAtomContainer[] containerFrags = saturatedFragmenter.getFragmentsAsContainers();
        Assertions.assertNotEquals(0, smilesFrags.length);
        Assertions.assertEquals(smilesFrags.length, containerFrags.length);
        for (int i = 0; i < containerFrags.length; i++) {
            Assertions.assertEquals(smilesFrags[i], smilesGenerator.create(containerFrags[i]));
        }
    }

    /**
     * Tests the {@link ExhaustiveFragmenter#getSplittableBonds(IAtomContainer)} method
     * for a linear alkane (propane), which should have no splittable bonds.
     */
    @Test
    void testGetSplittableBondsLinearMolecule() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("CCC"); // Propane
        IBond[] splittableBonds = ExhaustiveFragmenter.getSplittableBonds(mol);
        Assertions.assertEquals(0, splittableBonds.length);
    }

    /**
     * Tests the {@link ExhaustiveFragmenter#getSplittableBonds(IAtomContainer)} method
     * for a cyclic alkane (cyclopentane), which should have no splittable bonds (all bonds are in a ring).
     */
    @Test
    void testGetSplittableBondsCyclicMolecule() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1CCCC1"); // Cyclopentane
        IBond[] splittableBonds = ExhaustiveFragmenter.getSplittableBonds(mol);
        Assertions.assertEquals(0, splittableBonds.length);
    }

    /**
     * Tests that {@link ExhaustiveFragmenter#getSplittableBonds(IAtomContainer)}
     * returns no bonds for an empty molecule, which
     * {@link ExhaustiveFragmenter#generateFragments(IAtomContainer)} accepts
     * without fragments, so the recommended check of the number of
     * splittable bonds works for empty molecules as well.
     */
    @Test
    void testGetSplittableBondsEmptyMolecule() throws Exception {
        IAtomContainer mol = SilentChemObjectBuilder.getInstance().newAtomContainer();
        Assertions.assertEquals(0, ExhaustiveFragmenter.getSplittableBonds(mol).length);
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter();
        fragmenter.generateFragments(mol);
        Assertions.assertEquals(0, fragmenter.getFragments().length);
    }

    /**
     * Tests the {@link ExhaustiveFragmenter#getSplittableBonds(IAtomContainer)} method
     * for ethylbenzene, which should have one splittable bond (the bond between the phenyl and ethyl groups).
     */
    @Test
    void testGetSplittableBondsBenzeneWithSideChain() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1CC"); // Ethylbenzene
        Assertions.assertArrayEquals(new String[]{"5-6"}, splittableBondAtomIndices(mol));
    }

    /**
     * Tests the {@link ExhaustiveFragmenter#getSplittableBonds(IAtomContainer)} method
     * for biphenyl, which should have one splittable bond (the bond connecting the two phenyl rings).
     */
    @Test
    void testGetSplittableBondsBiphenyl() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1c1ccccc1"); // Biphenyl
        Assertions.assertArrayEquals(new String[]{"5-6"}, splittableBondAtomIndices(mol));
    }

    /**
     * Tests that the internal bonds of octane are splittable both with
     * implicit and with explicit hydrogen atoms, because hydrogen atoms do
     * not make a bond non-terminal.
     */
    @Test
    void testGetSplittableBondsOctaneWithExplicitHydrogens() throws Exception {
        assertSplittableBondsBeforeAndAfterHydrogenExpansion(smilesParser.parseSmiles("CCCCCCCC"),
                "1-2", "2-3", "3-4", "4-5", "5-6");
    }

    /**
     * Tests that ethanol has no splittable bonds both with implicit and with
     * explicit hydrogen atoms, because both of its bonds are terminal if
     * hydrogen atoms are ignored.
     */
    @Test
    void testGetSplittableBondsEthanolWithExplicitHydrogens() throws Exception {
        assertSplittableBondsBeforeAndAfterHydrogenExpansion(smilesParser.parseSmiles("CCO"));
    }

    /**
     * Terminal pseudo atoms are treated like hydrogen atoms: their bonds are
     * not split, and they do not make their neighbor non-terminal.
     */
    @Test
    void testGetSplittableBondsWithTerminalPseudoAtoms() throws Exception {
        // same splittable bonds as the internal bonds of hexane
        assertSplittableBondsBeforeAndAfterHydrogenExpansion(smilesParser.parseSmiles("*CCCCCC"),
                "2-3", "3-4", "4-5");
        // an R-saturated fragment behaves like its hydrogen-saturated counterpart (butane)
        assertSplittableBondsBeforeAndAfterHydrogenExpansion(smilesParser.parseSmiles("*CCCC*"),
                "2-3");
        // a carbon atom whose only other neighbors are terminal pseudo atoms is terminal
        assertSplittableBondsBeforeAndAfterHydrogenExpansion(smilesParser.parseSmiles("*C(*)CC"));
    }

    /**
     * Non-terminal pseudo atoms are treated like any other atom: they make
     * their neighbors non-terminal and their own bonds can be split.
     */
    @Test
    void testGetSplittableBondsWithNonTerminalPseudoAtoms() throws Exception {
        // same splittable bonds as the internal bonds of heptane
        assertSplittableBondsBeforeAndAfterHydrogenExpansion(smilesParser.parseSmiles("CCC*CCC"),
                "1-2", "2-3", "3-4", "4-5");
        assertSplittableBondsBeforeAndAfterHydrogenExpansion(smilesParser.parseSmiles("C*CCC"),
                "1-2", "2-3");
        // terminal pseudo atoms next to a linker are still treated like
        // hydrogen atoms, so only the bonds of the linker are split
        assertSplittableBondsBeforeAndAfterHydrogenExpansion(smilesParser.parseSmiles("*CC*CC*"),
                "2-3", "3-4");
    }

    /**
     * Atoms without an atomic number that are not pseudo atoms are rejected,
     * also by the fragmentation of molecules too small to be fragmented.
     */
    @Test
    void testUnsetAtomicNumberIsRejected() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("CCCCCCC");
        mol.getAtom(3).setAtomicNumber(null);
        Assertions.assertThrows(NullPointerException.class, () -> ExhaustiveFragmenter.getSplittableBonds(mol));
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter();
        Assertions.assertThrows(NullPointerException.class, () -> fragmenter.generateFragments(mol));

        IAtomContainer small = smilesParser.parseSmiles("CC");
        small.getAtom(0).setAtomicNumber(null);
        Assertions.assertThrows(NullPointerException.class, () -> fragmenter.generateFragments(small));
    }

    /**
     * Atoms that are not pseudo atoms must have an implicit hydrogen count for
     * the fragmentation, also if the molecule is too small to be fragmented.
     * The selection of splittable bonds does not need implicit hydrogen counts.
     */
    @Test
    void testUnsetImplicitHydrogenCountIsRejected() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("CCCCCCC");
        mol.getAtom(3).setImplicitHydrogenCount(null);
        Assertions.assertEquals(4, ExhaustiveFragmenter.getSplittableBonds(mol).length);
        for (ExhaustiveFragmenter.Saturation saturation : ExhaustiveFragmenter.Saturation.values()) {
            ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(saturation);
            Assertions.assertThrows(NullPointerException.class, () -> fragmenter.generateFragments(mol));
        }

        IAtomContainer small = smilesParser.parseSmiles("CC");
        small.getAtom(0).setImplicitHydrogenCount(null);
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter();
        Assertions.assertThrows(NullPointerException.class, () -> fragmenter.generateFragments(small));
    }

    /**
     * Pseudo atoms do not need an implicit hydrogen count.
     */
    @Test
    void testUnsetImplicitHydrogenCountOfPseudoAtomIsAccepted() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("*CCCCCCC");
        mol.getAtom(0).setImplicitHydrogenCount(null);
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(5);
        fragmenter.generateFragments(mol);
        Assertions.assertEquals(
                new HashSet<>(Arrays.asList("*CCCC[CH2]", "[CH2]CCCC")),
                new HashSet<>(Arrays.asList(fragmenter.getFragments())));
    }

    /**
     * Pseudo atoms of the input are copied as pseudo atoms, keeping their
     * labels and attachment point numbers.
     */
    @Test
    void testFragmentsKeepPseudoAtomLabelsAndAttachmentPoints() throws Exception {
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(1);
        fragmenter.generateFragments(smilesParser.parseSmiles("[R1]CCCCCC[R2]"));
        Set<String> labels = new HashSet<>();
        for (IAtomContainer fragment : fragmenter.getFragmentsAsContainers()) {
            for (IAtom atom : fragment.atoms()) {
                if (atom.getAtomicNumber() == null || atom.getAtomicNumber() == 0) {
                    Assertions.assertInstanceOf(IPseudoAtom.class, atom);
                    labels.add(((IPseudoAtom) atom).getLabel());
                }
            }
        }
        Assertions.assertEquals(new HashSet<>(Arrays.asList("R1", "R2")), labels);

        fragmenter.generateFragments(smilesParser.parseSmiles("*CCCCCC |$_AP1$|"));
        boolean foundAttachmentPoint = false;
        for (IAtomContainer fragment : fragmenter.getFragmentsAsContainers()) {
            for (IAtom atom : fragment.atoms()) {
                if (atom instanceof IPseudoAtom) {
                    Assertions.assertEquals(1, ((IPseudoAtom) atom).getAttachPointNum());
                    foundAttachmentPoint = true;
                }
            }
        }
        Assertions.assertTrue(foundAttachmentPoint);
    }

    /**
     * Pseudo atoms without a label are copied as pseudo atoms with the
     * default label ("*" for the CDK implementations) instead of failing.
     */
    @Test
    void testPseudoAtomWithoutLabelIsSafe() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("*CCCCCCC");
        ((IPseudoAtom) mol.getAtom(0)).setLabel(null);
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(5);
        fragmenter.generateFragments(mol);
        Assertions.assertEquals(new HashSet<>(Arrays.asList("*CCCC[CH2]", "[CH2]CCCC")),
                new HashSet<>(Arrays.asList(fragmenter.getFragments())));
        boolean foundPseudoAtom = false;
        for (IAtomContainer fragment : fragmenter.getFragmentsAsContainers()) {
            for (IAtom atom : fragment.atoms()) {
                if (atom instanceof IPseudoAtom) {
                    Assertions.assertEquals("*", ((IPseudoAtom) atom).getLabel());
                    foundPseudoAtom = true;
                }
            }
        }
        Assertions.assertTrue(foundPseudoAtom);
    }

    /**
     * Pseudo atoms of the input are not counted for the minimum fragment size,
     * like the R atoms added by the R saturation.
     */
    @Test
    void testPseudoAtomsAreNotCountedForFragmentSize() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("*CCCCCCC");
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(5);
        fragmenter.generateFragments(mol);
        Assertions.assertEquals(new HashSet<>(Arrays.asList("*CCCC[CH2]", "[CH2]CCCC")),
                new HashSet<>(Arrays.asList(fragmenter.getFragments())));
        fragmenter.setMinimumFragmentSize(6);
        fragmenter.generateFragments(mol);
        Assertions.assertEquals(0, fragmenter.getFragments().length);
    }

    /**
     * Terminal pseudo atoms are never saturated because their bonds are not
     * split. A non-terminal pseudo atom (the linker L1) whose bond is split
     * is left unsaturated with every saturation setting: it gets neither an
     * implicit hydrogen atom nor an R atom and keeps its implicit hydrogen
     * count, also if it has none. Only the other atom of the split bond is
     * saturated.
     */
    @Test
    void testSaturationOfPseudoAtoms() throws Exception {
        SmilesGenerator cxSmilesGenerator = new SmilesGenerator(
                SmiFlavor.Unique | SmiFlavor.UseAromaticSymbols | SmiFlavor.CxSmiles);
        String[] unsaturated = {
                "C(C*)* |$;;L1;R1$|",
                "C(C*)* |$;;R2;L1$|",
                "[CH2]C* |$;;R1$|",
                "[CH2]C* |$;;R2$|"
        };
        String[] hydrogenSaturated = {
                "C(C*)* |$;;L1;R1$|",
                "C(C*)* |$;;R2;L1$|",
                "CC* |$;;R1$|",
                "CC* |$;;R2$|"
        };
        String[] rSaturated = {
                "C(C*)* |$;;_AP1;R1$|",
                "C(C*)* |$;;R2;_AP1$|",
                "C(C*)* |$;;L1;R1$|",
                "C(C*)* |$;;R2;L1$|"
        };
        for (boolean unsetLinkerHydrogenCount : new boolean[]{false, true}) {
            IAtomContainer mol = smilesParser.parseSmiles("[R1]CC[L1]CC[R2]");
            if (unsetLinkerHydrogenCount) {
                mol.getAtom(3).setImplicitHydrogenCount(null);
            }
            Assertions.assertArrayEquals(new String[]{"2-3", "3-4"}, splittableBondAtomIndices(mol));
            ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(
                    cxSmilesGenerator,
                    1,
                    ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS,
                    27,
                    false
            );
            fragmenter.generateFragments(mol);
            assertFragsEqual(unsaturated, fragmenter.getFragments());

            fragmenter.setSaturationSetting(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
            fragmenter.generateFragments(mol);
            assertFragsEqual(hydrogenSaturated, fragmenter.getFragments());

            fragmenter.setSaturationSetting(ExhaustiveFragmenter.Saturation.R_SATURATED_FRAGMENTS);
            fragmenter.generateFragments(mol);
            assertFragsEqual(rSaturated, fragmenter.getFragments());

            Integer linkerHydrogenCount = mol.getAtom(3).getImplicitHydrogenCount();
            for (ExhaustiveFragmenter.Saturation saturation : ExhaustiveFragmenter.Saturation.values()) {
                fragmenter.setSaturationSetting(saturation);
                fragmenter.generateFragments(mol);
                boolean foundLinker = false;
                for (IAtomContainer fragment : fragmenter.getFragmentsAsContainers()) {
                    for (IAtom atom : fragment.atoms()) {
                        if (atom instanceof IPseudoAtom && "L1".equals(((IPseudoAtom) atom).getLabel())) {
                            Assertions.assertEquals(linkerHydrogenCount, atom.getImplicitHydrogenCount(),
                                    saturation.name());
                            Assertions.assertEquals(1, fragment.getConnectedAtomsCount(atom), saturation.name());
                            foundLinker = true;
                        }
                    }
                }
                Assertions.assertTrue(foundLinker, saturation.name());
            }
        }
    }

    /**
     * Atoms with atomic number 0 that are not {@link IPseudoAtom} instances are
     * treated as pseudo atoms and copied as pseudo atoms, keeping their
     * implicit hydrogen count and their symbol as label ("R" for the CDK atom
     * implementations).
     */
    @Test
    void testAtomicNumberZeroIsTreatedAsPseudoAtom() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("CCCCCCC");
        mol.getAtom(3).setAtomicNumber(0);
        Assertions.assertFalse(mol.getAtom(3) instanceof IPseudoAtom);
        Assertions.assertArrayEquals(new String[]{"1-2", "2-3", "3-4", "4-5"}, splittableBondAtomIndices(mol));
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(1);
        fragmenter.generateFragments(mol);
        boolean foundPseudoAtom = false;
        for (IAtomContainer fragment : fragmenter.getFragmentsAsContainers()) {
            for (IAtom atom : fragment.atoms()) {
                if (atom.getAtomicNumber() == 0) {
                    Assertions.assertInstanceOf(IPseudoAtom.class, atom);
                    Assertions.assertEquals(0, atom.getAtomicNumber());
                    Assertions.assertEquals(2, atom.getImplicitHydrogenCount());
                    Assertions.assertEquals("R", ((IPseudoAtom) atom).getLabel());
                    foundPseudoAtom = true;
                }
            }
        }
        Assertions.assertTrue(foundPseudoAtom);
    }

    /**
     * The label of a copied atom with atomic number 0 that is not an
     * {@link IPseudoAtom} is the symbol the atom reports, also if an atom
     * implementation reports a symbol other than "R".
     */
    @Test
    void testAtomicNumberZeroKeepsSymbolAsLabel() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("CCCCCCC");
        IAtom customAtom = new Atom(0, 2) {
            @Override
            public String getSymbol() {
                return "Q";
            }
        };
        mol.setAtom(3, customAtom);
        Assertions.assertArrayEquals(new String[]{"1-2", "2-3", "3-4", "4-5"}, splittableBondAtomIndices(mol));
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(1);
        fragmenter.generateFragments(mol);
        Set<String> labels = new HashSet<>();
        for (IAtomContainer fragment : fragmenter.getFragmentsAsContainers()) {
            for (IAtom atom : fragment.atoms()) {
                if (atom.getAtomicNumber() == 0) {
                    labels.add(((IPseudoAtom) atom).getLabel());
                }
            }
        }
        Assertions.assertEquals(new HashSet<>(Arrays.asList("Q")), labels);
    }

    /**
     * Getting fragments before generating any throws a
     * {@link NullPointerException}.
     */
    @Test
    void testGetFragmentsBeforeGenerationThrows() {
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter();
        Assertions.assertThrows(NullPointerException.class, fragmenter::getFragments);
        Assertions.assertThrows(NullPointerException.class, fragmenter::getFragmentsAsContainers);
    }

    /**
     * A failed fragmentation leaves no fragments behind, neither on the first
     * call nor after an earlier successful call.
     */
    @Test
    void testFailedGenerationLeavesNoFragments() throws Exception {
        IAtomContainer invalid = smilesParser.parseSmiles("CCCCCCCC");
        invalid.getAtom(3).setImplicitHydrogenCount(null);
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(1);
        Assertions.assertThrows(NullPointerException.class, () -> fragmenter.generateFragments(invalid));
        Assertions.assertEquals(0, fragmenter.getFragments().length);
        Assertions.assertEquals(0, fragmenter.getFragmentsAsContainers().length);

        fragmenter.generateFragments(smilesParser.parseSmiles("CCCCCCCC"));
        Assertions.assertNotEquals(0, fragmenter.getFragments().length);
        Assertions.assertThrows(NullPointerException.class, () -> fragmenter.generateFragments(invalid));
        Assertions.assertEquals(0, fragmenter.getFragments().length);
        Assertions.assertEquals(0, fragmenter.getFragmentsAsContainers().length);
    }

    /**
     * A fragment whose SMILES code cannot be generated is skipped, and the
     * fragmentation continues with the other fragments.
     */
    @Test
    void testFragmentWithoutSmilesIsSkipped() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1CCC1CCCCC1");
        // a SMILES generator without aromatic symbols cannot write aromatic
        // bonds with unset bond orders, so it fails for all fragments that
        // contain the benzene ring
        for (IBond bond : mol.bonds()) {
            if (bond.isAromatic()) {
                bond.setOrder(IBond.Order.UNSET);
            }
        }
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(
                new SmilesGenerator(SmiFlavor.Unique),
                6,
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS,
                ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS,
                false
        );
        fragmenter.generateFragments(mol);
        // cyclohexane, methylcyclohexane, and ethylcyclohexane
        Assertions.assertEquals(
                new HashSet<>(Arrays.asList("C1CCCCC1", "CC1CCCCC1", "CCC1CCCCC1")),
                new HashSet<>(Arrays.asList(fragmenter.getFragments())));
        Assertions.assertEquals(3, fragmenter.getFragmentsAsContainers().length);
    }

    /**
     * Explicit hydrogen atoms are kept in the fragments and appear in their
     * SMILES codes, but, like implicit hydrogen atoms, they do not count
     * towards the minimum fragment size. Pentane is split at the same bonds
     * in both cases, so its ethyl (2 heavy atoms, 7 atoms with hydrogen
     * atoms) and propyl (3 heavy atoms, 10 atoms with hydrogen atoms)
     * fragments are returned at a minimum size of 2 and not at 6, with
     * implicit and with explicit hydrogen atoms alike.
     */
    @Test
    void testExplicitHydrogensDoNotCountForFragmentSize() throws Exception {
        IAtomContainer implicitMol = smilesParser.parseSmiles("CCCCC");
        IAtomContainer explicitMol = smilesParser.parseSmiles("CCCCC");
        AtomContainerManipulator.convertImplicitToExplicitHydrogens(explicitMol);

        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(6);
        fragmenter.generateFragments(implicitMol);
        Assertions.assertEquals(0, fragmenter.getFragments().length);
        fragmenter.generateFragments(explicitMol);
        Assertions.assertEquals(0, fragmenter.getFragments().length,
                Arrays.toString(fragmenter.getFragments()));

        fragmenter.setMinimumFragmentSize(2);
        fragmenter.generateFragments(implicitMol);
        assertFragsEqual(new String[]{"[CH2]C", "[CH2]CC"}, fragmenter.getFragments());

        fragmenter.generateFragments(explicitMol);
        String[] frags = fragmenter.getFragments();
        Assertions.assertEquals(2, frags.length, Arrays.toString(frags));
        for (String smiles : frags) {
            Assertions.assertTrue(smiles.contains("[H]"), smiles);
        }
        int[] atomCounts = Arrays.stream(fragmenter.getFragmentsAsContainers())
                .mapToInt(IAtomContainer::getAtomCount)
                .sorted()
                .toArray();
        Assertions.assertArrayEquals(new int[]{7, 10}, atomCounts);
    }

    /**
     * Mass numbers are copied to the fragments, so isotope labels, including
     * those of explicit deuterium atoms, are kept. They appear in the SMILES
     * codes if the SMILES generator has {@link SmiFlavor#AtomicMass}.
     */
    @Test
    void testFragmentsKeepMassNumbers() throws Exception {
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(
                new SmilesGenerator(SmiFlavor.Unique | SmiFlavor.AtomicMass),
                1,
                ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS,
                27,
                false
        );
        fragmenter.generateFragments(smilesParser.parseSmiles("CC[13CH2]CCCCC"));
        Set<String> fragments = new HashSet<>(Arrays.asList(fragmenter.getFragments()));
        Assertions.assertTrue(fragments.contains("[13CH2]"), fragments.toString());
        boolean foundIsotope = false;
        for (IAtomContainer fragment : fragmenter.getFragmentsAsContainers()) {
            for (IAtom atom : fragment.atoms()) {
                if (atom.getMassNumber() != null) {
                    Assertions.assertEquals(13, atom.getMassNumber());
                    foundIsotope = true;
                }
            }
        }
        Assertions.assertTrue(foundIsotope);

        fragmenter.generateFragments(smilesParser.parseSmiles("[2H]CCCCCCC"));
        Assertions.assertTrue(Arrays.stream(fragmenter.getFragments()).anyMatch(smi -> smi.contains("[2H]")),
                Arrays.toString(fragmenter.getFragments()));
    }

    /**
     * Single electrons (radicals) are copied to the fragments.
     */
    @Test
    void testFragmentsKeepSingleElectrons() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("CCCCCCC");
        mol.addSingleElectron(3);
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(1);
        fragmenter.generateFragments(mol);
        boolean foundRadical = false;
        for (IAtomContainer fragment : fragmenter.getFragmentsAsContainers()) {
            Assertions.assertTrue(fragment.getSingleElectronCount() <= 1);
            if (fragment.getSingleElectronCount() == 1) {
                IAtom radicalAtom = fragment.getSingleElectron(0).getAtom();
                Assertions.assertTrue(fragment.contains(radicalAtom));
                Assertions.assertEquals(2, radicalAtom.getImplicitHydrogenCount());
                foundRadical = true;
            }
        }
        Assertions.assertTrue(foundRadical);
    }

    /**
     * Tests that bonds to a bridging hydrogen atom, here deuterium between
     * two boron atoms, are not split, and that the hydrogen atom does not
     * make the boron atoms non-terminal, so the B-C bonds are not split
     * either.
     */
    @Test
    void testGetSplittableBondsWithBridgingDeuterium() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("CB[2H]BC");
        Assertions.assertArrayEquals(new String[0], splittableBondAtomIndices(mol));
    }

    /**
     * Tests that a molecule with more than {@link ExhaustiveFragmenter#MAX_SPLITTABLE_BONDS}
     * splittable bonds is rejected instead of being enumerated with an
     * overflowing counter (which never terminated for 31 splittable bonds).
     */
    @Test
    @Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void testGenerateFragmentsRejectsTooManySplittableBonds() throws Exception {
        for (int splittableBonds = ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS + 1;
             splittableBonds <= ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS + 3;
             splittableBonds++) {
            // a linear alkane with n + 3 carbon atoms has n splittable bonds
            IAtomContainer mol = smilesParser.parseSmiles(
                    String.join("", Collections.nCopies(splittableBonds + 3, "C")));
            Assertions.assertEquals(splittableBonds, ExhaustiveFragmenter.getSplittableBonds(mol).length);
            ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter();
            Assertions.assertThrows(CDKException.class, () -> fragmenter.generateFragments(mol));
            Assertions.assertEquals(0, fragmenter.getFragments().length);
        }
    }

    /**
     * Tests that a molecule with exactly {@link ExhaustiveFragmenter#MAX_SPLITTABLE_BONDS}
     * splittable bonds is fragmented. A tree depth of 1 keeps the number of
     * fragmentations small, although all bond combinations are enumerated.
     */
    @Test
    @Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void testGenerateFragmentsAcceptsMaxSplittableBonds() throws Exception {
        // a linear alkane with 33 carbon atoms has 30 splittable bonds
        IAtomContainer mol = smilesParser.parseSmiles(String.join("", Collections.nCopies(33, "C")));
        Assertions.assertEquals(ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS,
                ExhaustiveFragmenter.getSplittableBonds(mol).length);
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(
                new SmilesGenerator(SmiFlavor.Unique),
                6,
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS,
                1,
                false
        );
        fragmenter.generateFragments(mol);
        // each single cut yields two alkanes with 2 to 31 carbon atoms in
        // total, of which those with at least 6 carbon atoms are kept
        String[] expected = new String[26];
        for (int i = 0; i < expected.length; i++) {
            expected[i] = String.join("", Collections.nCopies(i + 6, "C"));
        }
        assertFragsEqual(expected, fragmenter.getFragments());
    }

    /**
     * Tests that a molecule with more than {@link ExhaustiveFragmenter#MAX_SPLITTABLE_BONDS}
     * splittable bonds is rejected even if it is smaller than the minimum
     * fragment size.
     */
    @Test
    @Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void testTooManySplittableBondsAreRejectedBelowMinimumFragmentSize() throws Exception {
        // a linear alkane with 34 carbon atoms has 31 splittable bonds
        IAtomContainer mol = smilesParser.parseSmiles(String.join("", Collections.nCopies(34, "C")));
        Assertions.assertEquals(ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS + 1,
                ExhaustiveFragmenter.getSplittableBonds(mol).length);
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(100);
        Assertions.assertThrows(CDKException.class, () -> fragmenter.generateFragments(mol));
        Assertions.assertEquals(0, fragmenter.getFragments().length);
    }

    private static void assertSplittableBondsBeforeAndAfterHydrogenExpansion(IAtomContainer mol, String... expected) {
        Assertions.assertArrayEquals(expected, splittableBondAtomIndices(mol), "before hydrogen expansion");
        AtomContainerManipulator.convertImplicitToExplicitHydrogens(mol);
        Assertions.assertArrayEquals(expected, splittableBondAtomIndices(mol), "after hydrogen expansion");
    }

    private static String[] splittableBondAtomIndices(IAtomContainer mol) {
        return Arrays.stream(ExhaustiveFragmenter.getSplittableBonds(mol))
                .map(bond -> mol.indexOf(bond.getBegin()) + "-" + mol.indexOf(bond.getEnd()))
                .toArray(String[]::new);
    }

    /**
     * Tests the internal helper method `generateSubset` which creates subsets
     * based on the bit representation of an index.
     * This ensures the combinatorial generation of bond subsets works correctly.
     */
    @Test
    void testGenerateSubset() {
        int[] nums = new int[]{10, 20, 30, 40};

        // index = 1 (0001) -> {nums[0]}
        Assertions.assertArrayEquals(
                new int[]{10},
                ExhaustiveFragmenter.generateSubset(1, nums)
        );

        // index = 2 (0010) -> {nums[1]}
        Assertions.assertArrayEquals(
                new int[]{20},
                ExhaustiveFragmenter.generateSubset(2, nums)
        );

        // index = 3 (0011) -> {nums[0], nums[1]}
        Assertions.assertArrayEquals(
                new int[]{10, 20},
                ExhaustiveFragmenter.generateSubset(3, nums)
        );

        // index = 4 (0100) -> {nums[2]}
        Assertions.assertArrayEquals(
                new int[]{30},
                ExhaustiveFragmenter.generateSubset(4, nums)
        );

        // index = 5 (0101) -> {nums[0], nums[2]}
        Assertions.assertArrayEquals(
                new int[]{10, 30},
                ExhaustiveFragmenter.generateSubset(5, nums)
        );

        // index = 7 (0111) -> {nums[0], nums[1], nums[2]}
        Assertions.assertArrayEquals(
                new int[]{10, 20, 30},
                ExhaustiveFragmenter.generateSubset(7, nums)
        );

        // index = 15 (1111) -> {nums[0], nums[1], nums[2], nums[3]}
        Assertions.assertArrayEquals(
                new int[]{10, 20, 30, 40},
                ExhaustiveFragmenter.generateSubset(15, nums)
        );
    }

    /**
     * Tests that {@code generateSubset} rejects indices with bits beyond the
     * given array instead of filling the subset with zeros, and accepts all
     * bits, including the sign bit, for arrays of 32 or more elements.
     */
    @Test
    void testGenerateSubsetRejectsBitsBeyondNums() {
        int[] nums = new int[]{10, 20, 30, 40};
        for (int index : new int[]{16, 17, 31, Integer.MIN_VALUE, -1}) {
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> ExhaustiveFragmenter.generateSubset(index, nums),
                    "index " + index);
        }
        Assertions.assertArrayEquals(new int[0], ExhaustiveFragmenter.generateSubset(0, new int[0]));

        int[] many = new int[Integer.SIZE];
        for (int i = 0; i < many.length; i++) {
            many[i] = i;
        }
        Assertions.assertArrayEquals(new int[]{0, 31}, ExhaustiveFragmenter.generateSubset(Integer.MIN_VALUE | 1, many));
    }

    /**
     * Tests the functionality of providing a custom SmilesGenerator to the ExhaustiveFragmenter.
     * This test uses a SmilesGenerator that does NOT use aromatic symbols, expecting kekulized SMILES.
     */
    @Test
    void testCustomSmilesGenerator() throws Exception {
        SmilesGenerator customSmilesGen = new SmilesGenerator(SmiFlavor.Unique); // No SmiFlavor.UseAromaticSymbols
        ExhaustiveFragmenter customFragmenter = new ExhaustiveFragmenter(
                customSmilesGen,
                6,
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS,
                ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS,
                false
        );
        IAtomContainer mol = smilesParser.parseSmiles("c1ccccc1Cc1ccccc1"); // Diphenylmethane
        customFragmenter.generateFragments(mol);
        String[] frags = customFragmenter.getFragments();

        Assertions.assertNotNull(frags);
        assertFragsEqual(
                new String[]{
                        "C=1C=CC=CC1",
                        "C=1C=CC(=CC1)C"
                }, frags
        );
    }

    /**
     * Tests that tree depths outside 1 to
     * {@link ExhaustiveFragmenter#MAX_SPLITTABLE_BONDS} are rejected, both by
     * the setter and by the constructor.
     */
    @Test
    void testInvalidInclusiveMaxTreeDepthIsRejected() {
        ExhaustiveFragmenter localFragmenter = new ExhaustiveFragmenter();
        localFragmenter.setInclusiveMaxTreeDepth(1);
        localFragmenter.setInclusiveMaxTreeDepth(ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS);
        for (int depth : new int[]{Integer.MIN_VALUE, -1, 0,
                ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS + 1, 32, Integer.MAX_VALUE}) {
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> localFragmenter.setInclusiveMaxTreeDepth(depth),
                    "depth " + depth);
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new ExhaustiveFragmenter(
                            new SmilesGenerator(SmiFlavor.Unique),
                            6,
                            ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS,
                            depth,
                            false),
                    "depth " + depth);
        }
    }

    /**
     * Tests that minimum fragment sizes below 1 are rejected, both by the
     * setter and by the constructors.
     */
    @Test
    void testInvalidMinimumFragmentSizeIsRejected() {
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter();
        fragmenter.setMinimumFragmentSize(1);
        for (int size : new int[]{Integer.MIN_VALUE, -1, 0}) {
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> fragmenter.setMinimumFragmentSize(size), "size " + size);
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new ExhaustiveFragmenter(size), "size " + size);
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new ExhaustiveFragmenter(size, ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS),
                    "size " + size);
        }
    }

    /**
     * Tests that a null saturation setting or SMILES generator is rejected,
     * both by the setter and by the constructors.
     */
    @Test
    void testNullSettingsAreRejected() {
        Assertions.assertThrows(NullPointerException.class,
                () -> new ExhaustiveFragmenter((ExhaustiveFragmenter.Saturation) null));
        Assertions.assertThrows(NullPointerException.class,
                () -> new ExhaustiveFragmenter(6, null));
        Assertions.assertThrows(NullPointerException.class,
                () -> new ExhaustiveFragmenter(null, 6,
                        ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS, 27, false));
        Assertions.assertThrows(NullPointerException.class,
                () -> new ExhaustiveFragmenter(new SmilesGenerator(SmiFlavor.Unique), 6, null, 27, false));
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter();
        Assertions.assertThrows(NullPointerException.class, () -> fragmenter.setSaturationSetting(null));
    }

    /**
     * Tests that {@link ExhaustiveFragmenter#setSaturationSetting} changes how
     * the fragments of the next fragmentation are saturated.
     */
    @Test
    void testSetSaturationSetting() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("C1CCCCC1CC");
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter();
        fragmenter.generateFragments(mol);
        Assertions.assertArrayEquals(new String[]{"[CH]1CCCCC1"}, fragmenter.getFragments());
        fragmenter.setSaturationSetting(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        fragmenter.generateFragments(mol);
        Assertions.assertArrayEquals(new String[]{"C1CCCCC1"}, fragmenter.getFragments());
        fragmenter.setSaturationSetting(ExhaustiveFragmenter.Saturation.R_SATURATED_FRAGMENTS);
        fragmenter.generateFragments(mol);
        Assertions.assertArrayEquals(new String[]{"*C1CCCCC1"}, fragmenter.getFragments());
    }

    /**
     * Tests that {@link ExhaustiveFragmenter#setPreserveStereo} switches the
     * copying of stereo elements to the fragments on and off.
     */
    @Test
    void testSetPreserveStereo() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("[C@@H](Cl)(O)CCCCCC");
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(
                new SmilesGenerator(SmiFlavor.Unique | SmiFlavor.Stereo),
                6,
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS,
                ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS,
                false
        );
        fragmenter.generateFragments(mol);
        String[] withoutStereo = fragmenter.getFragments();
        Assertions.assertEquals(3, withoutStereo.length);
        Assertions.assertTrue(Arrays.stream(withoutStereo).noneMatch(smi -> smi.contains("@")),
                Arrays.toString(withoutStereo));
        for (IAtomContainer fragment : fragmenter.getFragmentsAsContainers()) {
            Assertions.assertFalse(fragment.stereoElements().iterator().hasNext());
        }

        fragmenter.setPreserveStereo(true);
        fragmenter.generateFragments(mol);
        assertFragsEqual(new String[]{"CCCCCC", "CCC[C@H](Cl)O", "CCCC[C@H](Cl)O"},
                fragmenter.getFragments());

        fragmenter.setPreserveStereo(false);
        fragmenter.generateFragments(mol);
        assertFragsEqual(withoutStereo, fragmenter.getFragments());
    }

    /**
     * Tests the setInclusiveMaxTreeDepth method using 1,4-dibutylbenzene.
     * By varying `inclusiveMaxTreeDepth`, we can observe how the number of generated fragments changes.
     *
     * <pre>
     * Molecule: 1,4-dibutylbenzene (CCCCc1ccc(CCCC)cc1)
     * Splittable bonds: 6 (the three C-C bonds for each butyl chain, from the ring until the second last C-atom).
     * Fragmenter setup: minFragSize = 4 (to include butyl and benzene fragments), hydrogen-saturated fragments.
     *
     * Expected fragments for different inclusiveMaxTreeDepth settings:
     *
     * 1.  inclusiveMaxTreeDepth = 1 (allows 1 simultaneous cut):
     * - Expected fragments: 4: butane, butylbenzene, 1-butyl-4-methylbenzene,
     *   and 1-butyl-4-ethylbenzene
     *
     * 2.  inclusiveMaxTreeDepth = 2 (allows up to 2 simultaneous cut):
     * - Considers all subsets of splittable bonds of size 1 and 2
     * - Expected unique fragments: 10
     *
     * 3.  inclusiveMaxTreeDepth = 3 (allows up to 3 simultaneous cuts):
     * - Considers all subsets of splittable bonds of size 1, 2 and 3
     * - Includes fragments from 1-cut operations, plus fragments from 2-cut
     *   and 3-cut operations:
     * - Expected unique fragments: 10
     * </pre>
     */
    @Test
    void testSetInclusiveMaxTreeDepth() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles("CCCCc1ccc(CCCC)cc1");

        // Define a standard SmilesGenerator for fragmenter instantiation
        SmilesGenerator standardSmilesGen = new SmilesGenerator(
                SmiFlavor.Unique | SmiFlavor.UseAromaticSymbols
        );

        ExhaustiveFragmenter localFragmenter;

        localFragmenter = new ExhaustiveFragmenter(
                standardSmilesGen,
                4,
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS,
                ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS,
                false
        );
        localFragmenter.setInclusiveMaxTreeDepth(1);
        localFragmenter.generateFragments(mol);
        String[] fragsDepth1 = localFragmenter.getFragments();
        assertFragsEqual(
                new String[]{
                    "c1cc(ccc1C)CCCC",
                    "c1ccc(cc1)CCCC",
                    "c1cc(ccc1CC)CCCC",
                    "CCCC"
            }, fragsDepth1
        );

        localFragmenter = new ExhaustiveFragmenter(
                standardSmilesGen,
                4,
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS,
                ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS,
                false
        );
        localFragmenter.setInclusiveMaxTreeDepth(2);
        localFragmenter.generateFragments(mol);
        String[] fragsDepth2 = localFragmenter.getFragments();
        assertFragsEqual(
                new String[]{
                        "c1ccc(cc1)C",
                        "c1ccc(cc1)CC",
                        "c1ccc(cc1)CCCC",
                        "c1cc(ccc1C)C",
                        "c1cc(ccc1C)CC",
                        "c1cc(ccc1C)CCCC",
                        "c1cc(ccc1CC)CC",
                        "c1cc(ccc1CC)CCCC",
                        "c1ccccc1",
                        "CCCC"
                }, fragsDepth2
        );

        localFragmenter = new ExhaustiveFragmenter(
                standardSmilesGen,
                4,
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS,
                ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS,
                false
        );
        localFragmenter.setInclusiveMaxTreeDepth(3);
        localFragmenter.generateFragments(mol);
        String[] fragsDepth3 = localFragmenter.getFragments();
        assertFragsEqual(
                new String[]{
                        "c1ccc(cc1)C",
                        "c1ccc(cc1)CC",
                        "c1ccc(cc1)CCCC",
                        "c1cc(ccc1C)C",
                        "c1cc(ccc1C)CC",
                        "c1cc(ccc1C)CCCC",
                        "c1cc(ccc1CC)CC",
                        "c1cc(ccc1CC)CCCC",
                        "c1ccccc1",
                        "CCCC"
                }, fragsDepth3
        );
    }

    /**
     * Tests that double bonds will not be split.
     */
    @Test
    void testDoubleBondIssue() throws CDKException {
        IAtomContainer mol = smilesParser.parseSmiles("C1CCCCC1=CCC");
        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        saturatedFragmenter.generateFragments(mol);
        String[] frags = saturatedFragmenter.getFragments();
        // only the bond between the double bond and the ethyl group is split
        assertFragsEqual(
                new String[]{
                        "C=C1CCCCC1",
                }, frags
        );
    }

    // --- Complementary Molecule Tests ---

    /**
     * Tests exhaustive fragmentation on an example molecule with a disconnected
     * structure.
     */
    @Test
    void testDisconnectedMolecules() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles(
                "C(CN(CC(=O)[O-])CC(=O)[O-])N(CC(=O)[O-])CC(=O)[O-].[Na+].[Na+].[Na+].[Na+]"
        ); //Sodium edetate
        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        saturatedFragmenter.generateFragments(mol);
        String[] frags = saturatedFragmenter.getFragments();
        // the sodium ions are below the minimum fragment size
        Assertions.assertEquals(25, frags.length);
        assertFragsContain(
                new String[]{
                        "O=C([O-])CNCCNCC(=O)[O-]",
                        "O=C([O-])CNCC(=O)[O-]",
                        "O=C([O-])CN(C)CCN(C)C",
                        "O=C([O-])CNCCNC",
                        "O=C([O-])CN(CC(=O)[O-])CC"
                }, frags
        );
    }

    /**
     * Testing a bigger molecule
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    void testBigMolecule1() throws Exception {
        SmilesParser smiPar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smiPar.parseSmiles("CC1=C(C(=CC=C1)NC2=CC=CC=C2C" +
                "(=O)NC(CCS(=O)C)C(=O)NC(C)C3=CC=C(C=C3)F)C"); //PubChem CID 118705975

        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS
        );
        saturatedFragmenter.generateFragments(mol);
        String[] frags = saturatedFragmenter.getFragments();
        Assertions.assertEquals(118, frags.length);
        assertFragsContain(
                new String[]{
                        "O=C(NCC)CCC",
                        "NC=1C=CC=CC1",
                        "O=C(N)CCCS(=O)C",
                        "FC=1C=CC(=CC1)C(N)C"
                }, frags
        );
    }

    /**
     * Tests the fragmentation of a generic Aripiprazole scaffold given as
     * CXSMILES, with the substituents of the phenyl ring as labelled R groups
     * (R1 to R5) and the butoxy linker as a labelled pseudo atom (L1).
     * <p>
     * The R groups are terminal pseudo atoms, so their bonds are not split,
     * but the linker L1 is non-terminal, so both of its bonds are split. With
     * the bond between the phenyl ring and the piperazine, there are three
     * splittable bonds, which separate the phenyl ring, the piperazine, the
     * linker, and the dihydroquinolinone. The linker alone has no atoms that
     * count for the minimum fragment size and is not returned. The labels
     * are kept in the fragments and written by a CXSMILES generator; the R
     * atoms added by the R saturation are written as attachment points
     * ({@code _AP1}), and a split linker is left unsaturated with every
     * saturation setting.
     */
    @Test
    void testAripiprazoleCxSmiles() throws Exception {
        IAtomContainer mol = smilesParser.parseSmiles(
                "*C1=C(*)C(*)=C(N2CCN(CC2)*C3=CC=C4CCC(=O)NC4=C3)C(=C1*)*" +
                " |$R3;;;R4;;R5;;;;;;;;L1;;;;;;;;;;;;;;R2;R1$| Aripiprazole");
        Assertions.assertArrayEquals(new String[]{"6-7", "10-13", "13-14"}, splittableBondAtomIndices(mol));
        SmilesGenerator cxSmilesGenerator = new SmilesGenerator(
                SmiFlavor.Unique | SmiFlavor.UseAromaticSymbols | SmiFlavor.CxSmiles);

        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(
                cxSmilesGenerator,
                6,
                ExhaustiveFragmenter.Saturation.UNSATURATED_FRAGMENTS,
                27,
                false
        );
        fragmenter.generateFragments(mol);
        assertFragsEqual(
                new String[]{
                        "[C]=1C(=C(C(=C(C1*)*)*)*)* |$;;;;;;R5;R4;R3;R2;R1$|",
                        "C1C[N]CC[N]1",
                        "C1=[C]C=C2C(=C1)CCC(N2)=O",
                        "C1CN(CC[N]1)C=2C(=C(C(=C(C2*)*)*)*)* |$;;;;;;;;;;;;R5;R4;R3;R2;R1$|",
                        "C1CN(CC[N]1)* |$;;;;;;L1$|",
                        "C=1C=C(C=C2C1CCC(N2)=O)* |$;;;;;;;;;;;L1$|",
                        "C1CN(CCN1C=2C(=C(C(=C(C2*)*)*)*)*)* |$;;;;;;;;;;;;R5;R4;R3;R2;R1;L1$|",
                        "C=1C=C(C=C2C1CCC(N2)=O)*N3CC[N]CC3 |$;;;;;;;;;;;L1$|"
                }, fragmenter.getFragments()
        );

        fragmenter.setSaturationSetting(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        fragmenter.generateFragments(mol);
        assertFragsEqual(
                new String[]{
                        "C=1C(=C(C(=C(C1*)*)*)*)* |$;;;;;;R5;R4;R3;R2;R1$|",
                        "C1CNCCN1",
                        "C1=CC=C2C(=C1)CCC(N2)=O",
                        "C1CN(CCN1)C=2C(=C(C(=C(C2*)*)*)*)* |$;;;;;;;;;;;;R5;R4;R3;R2;R1$|",
                        "C1CN(CCN1)* |$;;;;;;L1$|",
                        "C=1C=C(C=C2C1CCC(N2)=O)* |$;;;;;;;;;;;L1$|",
                        "C1CN(CCN1C=2C(=C(C(=C(C2*)*)*)*)*)* |$;;;;;;;;;;;;R5;R4;R3;R2;R1;L1$|",
                        "C=1C=C(C=C2C1CCC(N2)=O)*N3CCNCC3 |$;;;;;;;;;;;L1$|"
                }, fragmenter.getFragments()
        );

        fragmenter.setSaturationSetting(ExhaustiveFragmenter.Saturation.R_SATURATED_FRAGMENTS);
        fragmenter.generateFragments(mol);
        assertFragsEqual(
                new String[]{
                        "C1(=C(C(=C(C(=C1*)*)*)*)*)* |$;;;;;;R2;R1;_AP1;R5;R4;R3$|",
                        "C1CN(CCN1*)* |$;;;;;;_AP1;_AP1$|",
                        "C=1C=C(C=C2C1CCC(N2)=O)* |$;;;;;;;;;;;_AP1$|",
                        "C1CN(CCN1C=2C(=C(C(=C(C2*)*)*)*)*)* |$;;;;;;;;;;;;R5;R4;R3;R2;R1;_AP1$|",
                        "C1CN(CCN1*)* |$;;;;;;_AP1;L1$|",
                        "C=1C=C(C=C2C1CCC(N2)=O)* |$;;;;;;;;;;;L1$|",
                        "C1CN(CCN1C=2C(=C(C(=C(C2*)*)*)*)*)* |$;;;;;;;;;;;;R5;R4;R3;R2;R1;L1$|",
                        "C=1C=C(C=C2C1CCC(N2)=O)*N3CCN(CC3)* |$;;;;;;;;;;;L1;;;;;;;_AP1$|"
                }, fragmenter.getFragments()
        );
    }

    /**
     * Tests that a natural product with 31 splittable bonds, one more than
     * {@link ExhaustiveFragmenter#MAX_SPLITTABLE_BONDS}, is rejected right
     * away instead of enumerating 2^31 - 1 bond combinations.
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    @Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void testMaxSplittableBonds() throws Exception {
        SmilesParser smiPar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smiPar.parseSmiles("C[C@]12CC[C@](CC1C3=CC(=O)C4[C@]5(CCC(C(C5CC[C@]4([C@@]3(CC2)C)C)(C)C)" +
                "OC6C(C(C(C(O6)C(=O)N[C@H](CCC(=O)OC)C(=O)OC)O)O)OC7C(C(C(C(O7)C(=O)N[C@H](CCC(=O)OC)C(=O)OC)O)O)O)C)(C)C" +
                "(=O)N[C@H](CCC(=O)OC)C(=O)OC"); // Pubchem CID 16396833
        Assertions.assertEquals(ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS + 1,
                ExhaustiveFragmenter.getSplittableBonds(mol).length);
        ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS);
        Assertions.assertThrows(CDKException.class, () -> saturatedFragmenter.generateFragments(mol));
        Assertions.assertEquals(0, saturatedFragmenter.getFragments().length);
    }

    /**
     * Testing the test molecule of the Java doc comment for the
     * {@link ExhaustiveFragmenter}
     *
     * @throws Exception if anything goes wrong
     */
    @Test
    void testExampleUsage() throws Exception {

        // test with default settings
        SmilesParser smiPar = new SmilesParser(SilentChemObjectBuilder.getInstance());
        IAtomContainer mol = smiPar.parseSmiles("C1CCCC1C1=CC=CC=C1");
        ExhaustiveFragmenter localDefaultFragmenter = new ExhaustiveFragmenter();
        localDefaultFragmenter.generateFragments(mol.clone());
        String[] fragsDefault = localDefaultFragmenter.getFragments();
        assertFragsEqual(
                new String[]{
                        "[C]1=CC=CC=C1"
                }, fragsDefault
        );

        // test with minimal fragment size of 5 and hydrogen saturation

        ExhaustiveFragmenter localCustomFragmenter = new ExhaustiveFragmenter(
                5,
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS
        );
        localCustomFragmenter.generateFragments(mol.clone());
        String[] fragsCustom = localCustomFragmenter.getFragments();
        assertFragsEqual(
                new String[]{
                        "C1CCCC1",
                        "C1=CC=CC=C1",
                },
                fragsCustom
        );
    }

    /**
     * Ensures that stereochemical information (double-bond E/Z markers '/' or
     * '\') is preserved when generating fragments. The molecule also has a
     * chiral centre, which is dropped from the fragment {@code C/C=C/CCF}
     * because the bond to its ethyl group was split.
     */
    @Test
    void testStereoChemistryCopied() throws Exception {
        SmilesGenerator smilesGenerator =
                new SmilesGenerator(
                        SmiFlavor.Unique | SmiFlavor.UseAromaticSymbols | SmiFlavor.Stereo
                );
        IAtomContainer mol = smilesParser.parseSmiles("CC[C@H](F)C/C=C/C");
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(
                smilesGenerator,
                6,
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS,
                ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS,
                true
        );
        fragmenter.generateFragments(mol);

        String[] smilesFrags = fragmenter.getFragments();
        IAtomContainer[] containerFrags = fragmenter.getFragmentsAsContainers();

        Assertions.assertNotNull(smilesFrags);
        Assertions.assertNotNull(containerFrags);
        Assertions.assertEquals(smilesFrags.length, containerFrags.length,
                "Number of SMILES fragments and container fragments must match");

        String[] containerSmiles = new String[smilesFrags.length];
        for (int i = 0; i < containerSmiles.length; i++) {
            containerSmiles[i] = smilesGenerator.create(containerFrags[i]);
        }

        // the only fragment with at least 6 atoms
        assertFragsEqual(
                new String[]{
                    "C/C=C/CCF"
                }, smilesFrags
        );

        assertFragsEqual(
                new String[]{
                    "C/C=C/CCF"
            }, containerSmiles
        );
    }

    /**
     * Ensures that stereochemical information (chiral centers '@') is
     * copied if the fragmentation yields a fragment with the same chiral center.
     */
    @Test
    void testTetrahedralStereoChemistryCopied() throws Exception {
        SmilesGenerator smilesGenerator =
                new SmilesGenerator(
                        SmiFlavor.Unique | SmiFlavor.UseAromaticSymbols | SmiFlavor.Stereo
                );
        IAtomContainer mol = smilesParser.parseSmiles("[C@@H](Cl)(O)CCCCCC");
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(
                smilesGenerator,
                6,
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS,
                ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS,
                true
        );
        fragmenter.generateFragments(mol);

        String[] smilesFrags = fragmenter.getFragments();
        assertFragsEqual(
                new String[]{
                        "CCC[C@H](Cl)O",
                        "CCCCCC",
                        "CCCC[C@H](Cl)O"
                }, smilesFrags
        );
    }

    /**
     * Tests a known bug where the stereo information for a chiral center is
     * incorrectly copied to fragments where the center is no longer chiral.
     * This occurs when the fragmentation results in two identical substituents,
     * which should, by definition, remove the chirality from the center.
     * <p>
     * The expected fragments document the current, incorrect behavior. If
     * the stereo copying is fixed to drop such centers, this test has to be
     * updated to expect {@code CCC(CC)Cl}.
     */
    @Test
    void testTetrahedralStereoChemistryFalselyCopied() throws Exception {
        SmilesGenerator smilesGenerator =
                new SmilesGenerator(
                        SmiFlavor.Unique | SmiFlavor.UseAromaticSymbols | SmiFlavor.Stereo
                );
        IAtomContainer mol = smilesParser.parseSmiles("CC[C@@H](Cl)CCCC");
        ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter(
                smilesGenerator,
                6,
                ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS,
                ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS,
                true
        );
        fragmenter.generateFragments(mol);

        String[] smilesFrags = fragmenter.getFragments();
        assertFragsEqual(
                new String[]{
                        "CCCCCCl",
                        // The chemically correct representation would be CCC(CC)Cl
                        // instead of:
                        "CC[C@H](CC)Cl"
                }, smilesFrags
        );
    }

    // --utility --

    /**
     * Asserts that an array of strings contains exactly the expected
     * elements, in any order.
     *
     * @param expected the elements that are expected in {@code actual}.
     * @param actual the elements to be tested.
     */
    private static void assertFragsEqual(
            String[] expected,
            String[] actual
    ) {
        Assertions.assertEquals(
                new HashSet<>(Arrays.asList(expected)),
                new HashSet<>(Arrays.asList(actual)));
        Assertions.assertEquals(expected.length, actual.length,
                "Duplicates in " + Arrays.toString(actual));
    }

    /**
     * Asserts that an array of strings contains all the expected elements,
     * allowing for additional, unexpected elements in the actual array.
     *
     * <p>
     * This assertion is useful for verifying that a collection contains a
     * specific subset of items. It fails only if an expected element is
     * missing from the actual array. The failure message will list both
     * missing elements and any extra, unexpected elements found.
     * </p>
     *
     * @param expected The {@code String} array containing the elements that are
     *                 expected to be present in the {@code actual} array.
     * @param actual The {@code String} array containing the elements to be
     *               tested against the {@code expected} array.
     */
    private static void assertFragsContain(
            String[] expected,
            String[] actual
    ) {

        Set<String> expectedSet = new HashSet<>(Arrays.asList(expected));
        Set<String> actualSet = new HashSet<>(Arrays.asList(actual));

        Set<String> missing = expectedSet.stream()
                .filter(item -> !actualSet.contains(item))
                .collect(Collectors.toSet());

        Set<String> extra = actualSet.stream()
                .filter(item -> !expectedSet.contains(item))
                .collect(Collectors.toSet());

        if (!missing.isEmpty()) {
            StringBuilder failureMessage = new StringBuilder();

            failureMessage.append("Expected but not found: ").append(missing).append("\n");
            if (!extra.isEmpty()) {
                failureMessage.append("Found but not expected: ").append(extra).append("\n");
            }

            fail(failureMessage.toString());
        }
    }
}
