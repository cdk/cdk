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
package org.openscience.cdk.fragment;

import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IChemObject;
import org.openscience.cdk.interfaces.IElement;
import org.openscience.cdk.interfaces.IPseudoAtom;
import org.openscience.cdk.interfaces.IStereoElement;
import org.openscience.cdk.ringsearch.RingSearch;
import org.openscience.cdk.smiles.SmiFlavor;
import org.openscience.cdk.smiles.SmilesGenerator;
import org.openscience.cdk.tools.ILoggingTool;
import org.openscience.cdk.tools.LoggingToolFactory;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Performs exhaustive fragmentation of molecules by breaking all single, non-ring,
 * non-terminal bonds in all possible combinations.
 * <p>
 * <strong>Splittable bonds:</strong> A bond is split only if it is (1) a single
 * bond, (2) is not part of a ring, and (3) each of its two atoms is not a hydrogen
 * atom and is bonded to at least one further atom besides the other atom of
 * that bond that is neither a hydrogen atom nor a terminal pseudo atom (see
 * {@link #getSplittableBonds(IAtomContainer)}), i.e. the bond is non-terminal
 * with regard to the heavy atoms (non-pseudo, non-hydrogen atoms) in the molecule.
 * More details are given below.
 * <p>
 * If it is not possible to generate
 * fragments, {@link #getFragments()} and {@link #getFragmentsAsContainers()}
 * return empty arrays.
 * <p>
 * <strong>Limit on splittable bonds:</strong> All 2^n - 1 combinations of
 * the n splittable bonds of a molecule are enumerated. Therefore, molecules
 * with more than {@link #MAX_SPLITTABLE_BONDS} (30) splittable bonds cannot
 * be fragmented and {@link #generateFragments(IAtomContainer)} throws a
 * {@link CDKException} for them. Use {@link #getSplittableBonds(IAtomContainer)}
 * to check a molecule beforehand. Note that molecules well below this limit
 * can already take very long to fragment.
 * <p>
 * By default:
 * <ul>
 * <li>Fragments smaller than 6 atoms (excluding hydrogen atoms and
 *     pseudo atoms) are not returned.</li>
 * <li>Fragments are returned with open valences, where a bond has been split.</li>
 * <li>The fragmentation splits at a maximum tree depth of 27, meaning that
 *     maximum 27 bonds are split in one run. I.e. a molecule with 28 or more splittable
 *     bonds will not generate those fragments that require all its bonds being split
 *     simultaneously.</li>
 * <li>The SMILES codes of the fragments, which are used for internal deduplication and
 *     as a possible return value format, are generated with {@link SmiFlavor#Unique}
 *     and {@link SmiFlavor#UseAromaticSymbols}. These SMILES codes contain <strong>no</strong>
 *     mass numbers, so fragments that differ only in isotopes are
 *     deduplicated. Note that this also means that aromaticity detection done prior to
 *     the fragmentation influences the results.</li>
 * <li>Stereo information is disregarded.</li>
 * </ul>
 * However, users can modify these settings, with the exception that the
 * maximum tree depth must be between 1 and {@link #MAX_SPLITTABLE_BONDS} (30).
 * <p>
 * <strong>Hydrogen atoms:</strong> Hydrogen atoms, i.e. atoms with atomic
 * number 1 including deuterium and
 * tritium, are ignored in the check for splittable bonds, so the same bonds are selected whether
 * hydrogen atoms are implicit or explicit. Consequently, bonds to hydrogen
 * atoms are never split, not even bonds to bridging hydrogen atoms like in
 * diborane.
 * <p>
 * <strong>Explicit hydrogen atoms:</strong> Apart from the selection of
 * splittable bonds, <strong>the fragmentation expects implicit hydrogen atoms</strong>.
 * Explicit hydrogen atoms are kept in the fragments and appear in their SMILES
 * codes, so they change the results. Like implicit hydrogen atoms, they do
 * not count towards the minimum fragment size, so the same fragments pass the
 * size filter either way.
 * Suppress them beforehand where possible, e.g. with
 * {@code AtomContainerManipulator.normalizeHydrogens(mol, HydrogenState.Minimal)}
 * (see
 * {@link org.openscience.cdk.tools.manipulator.AtomContainerManipulator#normalizeHydrogens(IAtomContainer, org.openscience.cdk.tools.manipulator.HydrogenState)}),
 * which keeps only hydrogen atoms that cannot safely be made implicit, e.g.
 * isotopes or bridging hydrogen atoms.
 * <p>
 * <strong>Implicit hydrogen counts:</strong> All atoms except pseudo atoms
 * must have an implicit hydrogen count, otherwise
 * {@link #generateFragments(IAtomContainer)} throws a
 * {@link NullPointerException}. Some readers and constructors, e.g.
 * {@code new Atom("C")}, leave it unset. Set it beforehand, e.g. with
 * {@code CDKHydrogenAdder.addImplicitHydrogens(IAtomContainer)} after atom
 * type perception, or set it to 0 if all hydrogen atoms are explicit.
 * {@link #getSplittableBonds(IAtomContainer)} does not need implicit
 * hydrogen counts.
 * <p>
 * <strong>Pseudo atoms:</strong> Pseudo atoms are instances of
 * {@link IPseudoAtom} and atoms with atomic number 0. All other atoms must
 * have an atomic number, otherwise a {@link NullPointerException} is thrown.
 * A pseudo atom with at most one neighbor that is not a hydrogen atom, e.g.
 * an R group or attachment point like in {@code CCCC*}, is terminal and
 * treated like a hydrogen atom, i.e. its bond is never split, and it does not
 * make its neighbor non-terminal. A pseudo atom with more neighbors, e.g. a
 * linker like in {@code CCC*CCC}, is treated like any other atom, i.e. it
 * makes its neighbors non-terminal and its own bonds can be split.
 * Note that this check is not recursive, so, e.g., in {@code CCCC[L1][R1]},
 * the bond between carbons 3 and 4 is splittable, while it is not splittable
 * in {@code CCCC[L1]}.
 * The R atoms added by {@link Saturation#R_SATURATED_FRAGMENTS} behave like
 * hydrogen atoms if a fragment is fragmented again. If a bond of a
 * non-terminal pseudo atom is split, the pseudo atom is left unsaturated
 * with every {@link Saturation} setting, i.e. it gets neither an implicit
 * hydrogen atom nor an R atom, because a pseudo atom has no defined valence;
 * only the other atom of the split bond is saturated.
 * Pseudo atoms are not counted for the minimum
 * fragment size and are returned as {@link IPseudoAtom} instances with their
 * label and attachment point number; other atoms with atomic number 0 are
 * returned as pseudo atoms labeled with their symbol, which is "R" for the
 * CDK atom implementations. Note that SMILES codes write
 * all pseudo atoms as {@code *}, so the deduplication does not distinguish
 * pseudo atoms of the input from R atoms added by the saturation or pseudo
 * atoms with different labels. A {@link SmilesGenerator} with
 * {@link SmiFlavor#CxSmiles} also writes labels and attachment points.
 * <p>
 * <strong>Warning on preservation of stereo information:</strong> This process
 * is not reliable and can lead to incorrect stereochemistry in the resulting
 * fragments. When a chiral center is broken during fragmentation, the new
 * fragment may be incorrectly assigned as chiral even if it is not
 * anymore because some of its substituents are now equal.
 * <p>
 * <strong>Example:</strong> the chiral molecule {@code CC[C@@H](Cl)CCCC} will, i.a.,
 * produce the fragment {@code CC[C@@H](Cl)CC} where the stereo configuration is
 * preserved but the structure is actually not chiral anymore.
 * </p>
 * <p>
 * <strong>Note on Stereochemistry and SMILES:</strong>
 * For stereochemical information to be included in the SMILES strings
 * returned by {@link #getFragments()}, the {@link SmilesGenerator} used by this
 * fragmenter must be configured with the {@link SmiFlavor#Stereo} flag.
 * If the flag is not set, the SMILES will not contain stereochemistry,
 * even if the preserve stereo setting is enabled and the underlying {@code IAtomContainer}
 * objects have stereo elements.
 * </p>
 * <p>
 * <strong>Fragment Deduplication:</strong>
 * The {@code ExhaustiveFragmenter} uses unique SMILES strings for internal
 * deduplication of generated fragments. This means that after a fragment is
 * generated, its unique SMILES representation is computed (using the default or
 * user specified {@link SmilesGenerator}). If a fragment with the same
 * canonical SMILES has already been generated and stored, the new fragment is
 * considered a duplicate and is not added to the results. Be aware that stereo
 * elements are copied to the fragments only if
 * {@link ExhaustiveFragmenter#setPreserveStereo} is set to true, independent of
 * the {@link SmilesGenerator}. They are written to the SMILES codes, and are
 * thereby considered in the deduplication, only if, in addition, the
 * {@link SmilesGenerator} given to the constructor has {@link SmiFlavor#Stereo}.
 * Otherwise, fragments that differ only in their stereo configuration are
 * deduplicated.
 * <p>
 * This deduplication strategy is particularly important when considering the
 * {@link Saturation} setting:
 * <ul>
 * <li>Unsaturated fragments that have the same atoms but were cut at
 * different bonds have open valences at different atoms, so they get
 * different SMILES codes and are all returned. With
 * {@link Saturation#HYDROGEN_SATURATED_FRAGMENTS}, the open valences are
 * filled with hydrogen atoms, so such fragments can become the same molecule
 * and are returned only once.</li>
 * <li>For example, the unsaturated fragments {@code [C]1CCC([CH2])C1} and
 * {@code [CH2][C]1C[CH]CC1}, cut from different bonds of the same molecule,
 * both become methylcyclopentane ({@code CC1CCCC1}) when saturated with
 * hydrogen atoms.</li>
 * <li>It is crucial to understand that the uniqueness is based solely on the
 * canonical SMILES string, not on the exact atom-by-atom identity or origin
 * within the original molecule.</li>
 * <li>Mass numbers (isotopes) are kept in the fragments, but the default
 * {@link SmilesGenerator} does not write them, so fragments that differ only
 * in isotopes are deduplicated. Use a {@link SmilesGenerator} with
 * {@link SmiFlavor#AtomicMass} to distinguish them.</li>
 * </ul>
 * <p>
 * The returned fragments are built from copies of atoms and bonds of the given atom containers.
 * Many properties are copied, but 2D/3D coordinates, hybridization, and property maps are not copied.
 * <p>
 * <strong>Example Usage:</strong>
 * <pre>{@code
 * // By default, returns unsaturated fragments with a minimum size of 6 atoms
 * ExhaustiveFragmenter fragmenter = new ExhaustiveFragmenter();
 * SmilesParser smiParser = new SmilesParser(SilentChemObjectBuilder.getInstance());
 * // Cyclopentylbenzene
 * IAtomContainer mol = smiParser.parseSmiles("C1CCCC1C1=CC=CC=C1");
 * fragmenter.generateFragments(mol);
 *
 * // Retrieve SMILES representations of fragments
 * String[] smilesFragments = fragmenter.getFragments();
 * // Example Result (depending on exact fragmentation points and min size):
 * // "[C]1=CC=CC=C1"
 *
 * // Retrieve AtomContainer representations of fragments
 * IAtomContainer[] atomContainerFragments = fragmenter.getFragmentsAsContainers();
 *
 * // Example: Configuring for hydrogen-saturated fragments with a minimum size of 5
 * ExhaustiveFragmenter saturatedFragmenter = new ExhaustiveFragmenter(
 *      5,
 *      ExhaustiveFragmenter.Saturation.HYDROGEN_SATURATED_FRAGMENTS
 * );
 * saturatedFragmenter.generateFragments(mol);
 * String[] saturatedSmilesFragments = saturatedFragmenter.getFragments();
 * // "C1CCCC1", "C1=CC=CC=C1"
 * }</pre>
 *
 * @author Rajarshi Guha
 * @author Tom Weiß
 * @author Jonas Schaub
 * @cdk.module  fragment
 * @cdk.keyword fragment
 */
public class ExhaustiveFragmenter implements IFragmenter {

    /**
     * Specifies whether generated fragments should be saturated (hydrogens or pseudo atoms added)
     * or unsaturated.
     */
    public enum Saturation {
        /**
         * Fragments will be returned in their saturated form
         * (implicit hydrogen atoms added). Pseudo atoms of split bonds are
         * left unsaturated.
         */
        HYDROGEN_SATURATED_FRAGMENTS,

        /**
         * Fragments will be saturated with R atoms, i.e. {@link IPseudoAtom}
         * instances labeled "R" with attachment point number 1. They are
         * terminal pseudo atoms and do not count for the minimum fragment size.
         * Pseudo atoms of split bonds are left unsaturated.
         */
        R_SATURATED_FRAGMENTS,

        /**
         * Fragments will be returned in their unsaturated form
         * (no additional hydrogen atoms). The unsaturated atoms are the atoms
         * of the split bonds.
         */
        UNSATURATED_FRAGMENTS
    }

    /**
     * The maximum number of splittable bonds a molecule may have to be
     * fragmented. All 2^n - 1 combinations of the n splittable bonds are
     * enumerated with an {@code int} counter, which overflows for n &gt; 30.
     * Molecules with more splittable bonds are rejected by
     * {@link #generateFragments(IAtomContainer)}.
     */
    public static final int MAX_SPLITTABLE_BONDS = 30;

    private static final int DEFAULT_MIN_FRAG_SIZE = 6;
    private static final Saturation DEFAULT_SATURATION =
            Saturation.UNSATURATED_FRAGMENTS;
    // excludes stereo information
    private static final SmilesGenerator DEFAULT_SMILES_GENERATOR =
            new SmilesGenerator(
                    SmiFlavor.Unique | SmiFlavor.UseAromaticSymbols
            );
    // the tree depth limits how many bonds are split at once, not how many
    // bond combinations are enumerated (see MAX_SPLITTABLE_BONDS)
    private static final int DEFAULT_INCLUSIVE_MAX_TREE_DEPTH = 27;
    private static final boolean DEFAULT_COPY_STEREO_INFO = false;
    private static final ILoggingTool logger =
            LoggingToolFactory.createLoggingTool(ExhaustiveFragmenter.class);

    private final SmilesGenerator smilesGenerator;

    private Map<String, IAtomContainer> fragMap;
    private int inclusiveMaxTreeDepth;
    private int minFragSize;
    private Saturation saturationSetting;
    private boolean preserveStereo;

    /**
     * Constructs an ExhaustiveFragmenter with the default settings:
     * <ul>
     * <li>Minimum fragment size: 6 atoms (excluding hydrogen atoms
     *     and pseudo atoms)</li>
     * <li>{@link Saturation#UNSATURATED_FRAGMENTS}</li>
     * <li>Default {@link SmilesGenerator}
     *     ({@link SmiFlavor#Unique} | {@link SmiFlavor#UseAromaticSymbols})</li>
     * <li>inclusive maximum tree depth of 27</li>
     * <li>stereo information is not preserved</li>
     * </ul>
     */
    public ExhaustiveFragmenter() {
        this(
                DEFAULT_SMILES_GENERATOR,
                DEFAULT_MIN_FRAG_SIZE,
                DEFAULT_SATURATION,
                DEFAULT_INCLUSIVE_MAX_TREE_DEPTH,
                DEFAULT_COPY_STEREO_INFO
        );
    }

    /**
     * Constructs an ExhaustiveFragmenter with a user-defined minimum fragment
     * size and saturation setting. Uses the default {@link SmilesGenerator} and
     * default inclusive maximum tree depth of 27. Stereo information is not
     * preserved.
     *
     * @param minFragSize minimum number of atoms in a valid fragment
     *                    (excluding hydrogen atoms and pseudo
     *                    atoms).
     * @param saturationSetting determines whether fragments should be saturated
     *                          (with hydrogens or R-atoms) or unsaturated.
     */
    public ExhaustiveFragmenter(int minFragSize, Saturation saturationSetting) {
        this(
                DEFAULT_SMILES_GENERATOR,
                minFragSize,
                saturationSetting,
                DEFAULT_INCLUSIVE_MAX_TREE_DEPTH,
                DEFAULT_COPY_STEREO_INFO
        );
    }

    /**
     * Constructs an ExhaustiveFragmenter with a user-defined minimum fragment
     * size. Saturation defaults to {@link Saturation#UNSATURATED_FRAGMENTS}.
     * Uses the default {@link SmilesGenerator} and the default
     * inclusive maximum tree depth of 27. Stereo information is not
     * preserved.
     *
     * @param minFragSize minimum number of atoms in a valid fragment
     *                    (excluding hydrogen atoms and pseudo
     *                    atoms).
     */
    public ExhaustiveFragmenter(int minFragSize) {
        this(
                DEFAULT_SMILES_GENERATOR,
                minFragSize,
                DEFAULT_SATURATION,
                DEFAULT_INCLUSIVE_MAX_TREE_DEPTH,
                DEFAULT_COPY_STEREO_INFO
        );
    }

    /**
     * Constructs an ExhaustiveFragmenter with a user-defined saturation setting.
     * Minimum fragment size defaults to 6. Uses the default {@link SmilesGenerator}
     * and the default inclusive maximum tree depth of 27. Stereo information is
     * not preserved.
     *
     * @param saturation how open valences should be treated after the
     *                   fragmentation.
     */
    public ExhaustiveFragmenter(Saturation saturation) {
        this(
                DEFAULT_SMILES_GENERATOR,
                DEFAULT_MIN_FRAG_SIZE,
                saturation,
                DEFAULT_INCLUSIVE_MAX_TREE_DEPTH,
                DEFAULT_COPY_STEREO_INFO
        );
    }

    /**
     * Constructs an ExhaustiveFragmenter with a user-provided
     * {@link SmilesGenerator} and user defined:
     * <ul>
     * <li>minimum fragment size</li>
     * <li>inclusive max tree depth</li>
     * <li>saturation setting</li>
     * <li>preservation of stereochemistry information</li>
     * </ul>
     *
     * @param smilesGenerator the {@link SmilesGenerator} instance to use for
     *                        creating SMILES strings
     *                        for fragment deduplication and retrieval.
     *                        Fragments that get the same SMILES string are
     *                        deduplicated, so e.g. isotopes are only
     *                        distinguished if the generator has
     *                        {@link SmiFlavor#AtomicMass}. Use
     *                        <code>new SmilesGenerator(SmiFlavor.Unique | SmiFlavor.UseAromaticSymbols)</code>
     *                        to match the default behavior.
     * @param minFragSize minimum number of atoms in a valid fragment
     *                    (excluding hydrogen atoms and pseudo
     *                    atoms). Must be at least 1. Use <code>6</code> to match the default behavior.
     * @param saturationSetting determines whether fragments should be saturated
     *                          (with hydrogens or R-atoms) or unsaturated. Use
     *                          <code>Saturation.UNSATURATED_FRAGMENTS</code>
     *                          to match the default behavior.
     * @param inclusiveMaxTreeDepth represents the maximum number of bonds that
     *                              will be split for a fragmentation; must be
     *                              between 1 and {@link #MAX_SPLITTABLE_BONDS}. Use
     *                              <code>27</code> to match the default behavior.
     * @param preserveStereo signals whether to attempt to copy stereochemical
     *                       information from the original molecule to the
     *                       generated fragments. <strong>Warning:</strong> This
     *                       process is not reliable and can lead to incorrect
     *                       stereochemistry in the resulting fragments. Use
     *                       <code>false</code> to match the default behavior.
     */
    public ExhaustiveFragmenter(
            SmilesGenerator smilesGenerator,
            int minFragSize,
            Saturation saturationSetting,
            int inclusiveMaxTreeDepth,
            boolean preserveStereo
    ) {
        if (saturationSetting == null) {
            throw new NullPointerException(
                    "The given SaturationSetting can not be null"
            );
        }
        this.saturationSetting = saturationSetting;
        if (smilesGenerator == null) {
            throw new NullPointerException(
                    "The given SmilesGenerator can not be null"
            );
        }
        this.smilesGenerator = smilesGenerator;
        this.preserveStereo = preserveStereo;
        this.setInclusiveMaxTreeDepth(inclusiveMaxTreeDepth);
        this.setMinimumFragmentSize(minFragSize);
        this.fragMap = null;
    }

    /**
     * Sets the minimum allowed fragment size. This has to be greater than zero.
     * Hydrogen atoms, implicit or explicit, and pseudo atoms are not counted.
     *
     * @param minFragSize minimum number of atoms in a valid fragment.
     */
    public void setMinimumFragmentSize(int minFragSize) {
        if (minFragSize <= 0) {
            throw new IllegalArgumentException(
                    "Minimum fragment size must be a positive integer (>= 1)." +
                    " Provided: " + minFragSize
            );
        }
        this.minFragSize = minFragSize;
    }

    /**
     * Sets whether fragments should be saturated or unsaturated.
     *
     * @param saturationSetting the saturation mode for generated fragments.
     */
    public void setSaturationSetting(Saturation saturationSetting) {
        if (saturationSetting == null) {
            throw new NullPointerException(
                    "The given SaturationSetting can not be null"
            );
        }
        this.saturationSetting = saturationSetting;
    }

    /**
     * Sets the maximum number of bonds that can be simultaneously split in a
     * single fragmentation event.
     * <p>
     * Must be within the range
     * {@code 0 < inclusiveMaxTreeDepth <= MAX_SPLITTABLE_BONDS}, because
     * molecules with more than {@link #MAX_SPLITTABLE_BONDS} splittable bonds
     * are rejected anyway. A lower depth reduces the number of fragmentations
     * and fragments, but all 2^n - 1 combinations of the n splittable bonds
     * are still enumerated, so it does not make molecules with many
     * splittable bonds feasible.
     * </p>
     *
     * @param inclusiveMaxTreeDepth the inclusive maximum number of bonds that
     *                              can be split in one fragmentation.
     * @throws IllegalArgumentException if the depth is not between 1 and
     *                                  {@link #MAX_SPLITTABLE_BONDS}
     */
    public void setInclusiveMaxTreeDepth(int inclusiveMaxTreeDepth) {
        if (inclusiveMaxTreeDepth <= 0 || inclusiveMaxTreeDepth > MAX_SPLITTABLE_BONDS) {
            throw new IllegalArgumentException(
                    "Inclusive max tree depth must be greater than zero and " +
                    "at most " + MAX_SPLITTABLE_BONDS + ". Provided: " +
                    inclusiveMaxTreeDepth
            );
        }
        this.inclusiveMaxTreeDepth = inclusiveMaxTreeDepth;
    }

    /**
     * Sets whether stereochemical information from the original molecule should
     * be copied to the generated fragments.
     *
     * <p>
     * <strong>Warning:</strong> The copying process is not reliable and can
     * result in fragments with incorrect stereochemistry. This method copies
     * elements based on the presence of atoms and bonds, but it does not perform
     * a chemical validation check on the resulting fragment.
     * For example, a chiral center might be copied even if the new fragment does
     * not contain the minimum four different substituents required for chirality.
     * Use caution and consider a separate validation step.
     * </p>
     * <p>
     * <strong>Note on Stereochemistry and SMILES:</strong>
     * For stereochemical information to be included in the SMILES strings
     * returned by {@link #getFragments()}, the {@link SmilesGenerator} used by this
     * fragmenter must be configured with the {@link SmiFlavor#Stereo} flag.
     * If the flag is not set, the SMILES will not contain stereochemistry,
     * even if this setting is enabled and the underlying {@link IAtomContainer} objects
     * have stereo elements.
     * </p>
     *
     * @param preserve {@code true} to enable attempting to copy
     *                 stereo information; {@code false} otherwise.
     */
    public void setPreserveStereo(boolean preserve) {
        this.preserveStereo = preserve;
    }

    /**
     * Generates fragments for the given molecule.
     * The generated fragments are stored internally and can be retrieved via:
     * <ul>
     * <li>{@link #getFragments()} (SMILES representation)</li>
     * <li>{@link #getFragmentsAsContainers()} (IAtomContainer representation)</li>
     * </ul>
     * The fragments of an earlier call are discarded first, so if this method
     * throws an exception, the getters return empty arrays.
     * Fragments whose SMILES code cannot be generated by the
     * {@link SmilesGenerator} are skipped with a logged warning.
     *
     * @param atomContainer the input molecule.
     * @throws CDKException if the molecule has more than
     *                      {@link #MAX_SPLITTABLE_BONDS} splittable bonds.
     * @throws NullPointerException if the molecule or one of its atoms is null, an atom that is
     *                              not an {@link IPseudoAtom} has no atomic
     *                              number, or an atom that is not a pseudo
     *                              atom has no implicit hydrogen count.
     */
    @Override
    public void generateFragments(IAtomContainer atomContainer) throws CDKException {
        // discard the fragments of an earlier call before anything can fail;
        // the new fragments are only stored once the fragmentation succeeded
        this.fragMap = new HashMap<>(0);
        this.fragMap = run(atomContainer);
    }

    /**
     * Splits the molecule at all possible combinations of splittable bonds and
     * saturates the open valences of the resulting fragments according to the
     * {@link ExhaustiveFragmenter#saturationSetting}. Only non-ring and
     * non-terminal single bonds are considered for splitting.
     *
     * @param atomContainer the molecule to be split.
     * @return the unique fragments mapped by their SMILES codes.
     * @throws CDKException if the molecule has more than
     *                      {@link #MAX_SPLITTABLE_BONDS} splittable bonds.
     * @throws NullPointerException if the molecule or one of its atoms is null, an atom that is
     *                              not an {@link IPseudoAtom} has no atomic
     *                              number, or an atom that is not a pseudo
     *                              atom has no implicit hydrogen count.
     */
    private Map<String, IAtomContainer> run(IAtomContainer atomContainer) throws CDKException {
        if (atomContainer == null) {
            throw new NullPointerException("Null molecule provided");
        }
        for (IAtom atom : atomContainer.atoms()) {
            if (atom == null) {
                throw new NullPointerException(
                        "At least one atom in the provided molecule is null."
                );
            }
        }
        checkAtomicNumbers(atomContainer);
        checkImplicitHydrogenCounts(atomContainer);

        // Return early if the molecule has fewer than 3 bonds
        // (no meaningful splits possible); this includes empty molecules
        if (atomContainer.getBondCount() < 3) {
            return new HashMap<>(0);
        }

        // Retrieve bonds that are eligible for splitting
        IBond[] splittableBonds = getSplittableBonds(atomContainer);

        // If no splittable bonds are found, return early
        if (splittableBonds.length == 0) {
            logger.debug("no splittable bonds found");
            return new HashMap<>(0);
        }
        // Larger numbers of bond combinations overflow the int counter below
        if (splittableBonds.length > MAX_SPLITTABLE_BONDS) {
            throw new CDKException(
                    "The molecule has " + splittableBonds.length +
                    " splittable bonds, but at most " + MAX_SPLITTABLE_BONDS +
                    " are supported because all combinations of them are" +
                    " enumerated"
            );
        }
        // Return early if no fragment can reach the minimum size; this is
        // checked after the limit, so that every molecule with too many
        // splittable bonds is rejected
        if (countHeavyAtoms(atomContainer) < this.minFragSize) {
            return new HashMap<>(0);
        }
        if (splittableBonds.length > this.inclusiveMaxTreeDepth) {
            logger.debug(
                    "Got " + splittableBonds.length + " splittable bonds" +
                    " but only " + this.inclusiveMaxTreeDepth + " tree depth. " +
                    "This means only a maximum of " + this.inclusiveMaxTreeDepth +
                    " bonds can be split at once during a fragmentation step"
            );
        }
        logger.debug("Got " + splittableBonds.length + " splittable bonds");

        // Compute the number of possible bond subsets (excluding the empty set):
        // 2^n - 1
        int numberOfIterations = (1 << splittableBonds.length) - 1;

        // Store indices of splittable bonds for subset generation
        int[] splittableBondIndices = new int[splittableBonds.length];
        for (int i = 0; i < splittableBonds.length; i++) {
            splittableBondIndices[i] = splittableBonds[i].getIndex();
        }

        // the number of unique fragments is usually far below the number of
        // bond combinations, so the map is not presized to the latter
        Map<String, IAtomContainer> fragments = new HashMap<>();

        // Iterate over all non-empty subsets of splittable bonds
        for (int i = 1; i <= numberOfIterations; i++) {
            // Skip subsets exceeding the allowed depth before building them;
            // the number of set bits is the number of bonds in the subset
            if (Integer.bitCount(i) > this.inclusiveMaxTreeDepth) {
                continue;
            }
            int[] subset = generateSubset(i, splittableBondIndices);
            int subsetSize = subset.length;

            // Convert subset indices back to bond objects
            IBond[] bondsToSplit = new IBond[subsetSize];
            for (int j = 0; j < subsetSize; j++) {
                bondsToSplit[j] = atomContainer.getBond(subset[j]);
            }

            // Split the molecule and retrieve the resulting fragments
            IAtomContainer[] parts = splitBondsWithCopy(
                    atomContainer, bondsToSplit
            );

            // Process each fragment
            for (IAtomContainer partContainer : parts) {

                // Skip fragments below the size requirement before their
                // SMILES code is generated
                if (countHeavyAtoms(partContainer) < minFragSize) {
                    continue;
                }

                // Generate a unique SMILES representation of the fragment;
                // a fragment without one is skipped, not the whole molecule
                String tmpSmiles;
                try {
                    tmpSmiles = this.smilesGenerator.create(partContainer);
                } catch (CDKException e) {
                    logger.warn("Skipping a fragment whose SMILES code cannot be generated: " +
                            e.getMessage());
                    logger.debug(e);
                    continue;
                }

                // Store the fragment if it is unique
                fragments.putIfAbsent(tmpSmiles, partContainer);
            }
        }
        return fragments;
    }

    /**
     * Detects and returns the bonds which will be split by an exhaustive
     * fragmentation. A bond is splittable if it is a single bond, is not part
     * of a ring, and each of its two atoms is not a hydrogen atom and is
     * bonded to at least one further atom besides the other atom of that bond
     * that is neither a hydrogen atom nor a terminal pseudo atom. Hydrogen
     * atoms (atomic number 1, including deuterium and tritium) are ignored,
     * so the result does not depend on whether hydrogen atoms are implicit or
     * explicit. Pseudo atoms are instances of {@link IPseudoAtom} and atoms
     * with atomic number 0; they are terminal if they have at most one
     * neighbor that is not a hydrogen atom. Terminal pseudo atoms are thereby
     * treated like hydrogen atoms, while the bonds of non-terminal pseudo
     * atoms can be split like those of any other atom (see the class
     * documentation).
     * <p>
     * An exhaustive fragmentation enumerates all 2^n - 1 combinations of the
     * n splittable bonds, so this method is useful to check beforehand whether
     * a molecule can be fragmented in reasonable time. Molecules with more
     * than {@link #MAX_SPLITTABLE_BONDS} splittable bonds are rejected by
     * {@link #generateFragments(IAtomContainer)}. Such a check can look
     * like this:
     * <pre>{@code
     * IBond[] splittableBonds = ExhaustiveFragmenter.getSplittableBonds(mol);
     * if (splittableBonds.length > ExhaustiveFragmenter.MAX_SPLITTABLE_BONDS) {
     *     // handle molecules that cannot be fragmented exhaustively
     * }
     * }</pre>
     *
     * @param atomContainer the container which contains the molecule in question.
     * @return the bonds which would be split by the exhaustive fragmentation;
     *         an empty array if the container is empty.
     * @throws NullPointerException if the container or one of its atoms is null or an atom that
     *                              is not an {@link IPseudoAtom} has no atomic
     *                              number.
     */
    public static IBond[] getSplittableBonds(IAtomContainer atomContainer) {
        if (atomContainer == null) {
            throw new NullPointerException("The atom container must not be null");
        }
        for (IAtom atom : atomContainer.atoms()) {
            if (atom == null) {
                throw new NullPointerException(
                        "At least one atom in the provided molecule is null."
                );
            }
        }
        checkAtomicNumbers(atomContainer);

        // do ring detection
        RingSearch ringSearch = new RingSearch(atomContainer);

        // find the splittable bonds
        ArrayList<IBond> splittableBondSet = new ArrayList<>(
                atomContainer.getBondCount() / 3
        );

        for (IBond bond : atomContainer.bonds()) {

            // only single bonds are candidates for splitting
            if (bond.getOrder() == IBond.Order.SINGLE) {
                boolean isInRing = false;
                boolean isTerminal = false;

                // let's see if it's in a ring; this is the same test that
                // RingSearch.ringFragments() uses, without a linear search
                if (ringSearch.cyclic(atomContainer.indexOf(bond.getBegin()),
                        atomContainer.indexOf(bond.getEnd()))) isInRing = true;

                // let's see if it is a terminal bond
                for (IAtom atom : bond.atoms()) {
                    if (!isSplittableEndpoint(atomContainer, bond, atom)) {
                        isTerminal = true;
                        break;
                    }
                }

                if (!(isInRing || isTerminal)) splittableBondSet.add(bond);
            }
        }
        return splittableBondSet.toArray(new IBond[0]);
    }

    /**
     * Checks whether the given atom of the given bond allows the bond to be
     * split. This is the case if the atom is not a hydrogen atom and has at
     * least one further neighbor outside the bond that is neither a hydrogen
     * atom nor a terminal pseudo atom. A terminal pseudo atom has no such
     * neighbor, so only non-terminal pseudo atoms allow their bonds to be
     * split.
     *
     * @param atomContainer the molecule.
     * @param bond the candidate bond.
     * @param atom one of the atoms of the candidate bond.
     * @return whether this atom allows the bond to be split.
     */
    private static boolean isSplittableEndpoint(IAtomContainer atomContainer, IBond bond, IAtom atom) {
        if (isHydrogen(atom)) return false;

        for (IBond connected : atomContainer.getConnectedBondsList(atom)) {
            for (IAtom neighbor : connected.atoms()) {
                if (bond.contains(neighbor) || isHydrogen(neighbor)) continue;
                // terminal pseudo atoms are treated like hydrogen atoms
                if (isPseudoAtom(neighbor) && isTerminal(atomContainer, neighbor)) continue;
                return true;
            }
        }
        return false;
    }

    /**
     * Checks that all atoms of the given molecule except pseudo atoms
     * ({@link IPseudoAtom} instances) have an atomic number.
     *
     * @param atomContainer the molecule.
     * @throws NullPointerException if an atom that is not an
     *                              {@link IPseudoAtom} has no atomic number.
     */
    private static void checkAtomicNumbers(IAtomContainer atomContainer) {
        for (IAtom atom : atomContainer.atoms()) {
            if (!(atom instanceof IPseudoAtom) && atom.getAtomicNumber() == null) {
                throw new NullPointerException("The atom at index " +
                        atomContainer.indexOf(atom) + " has no atomic number");
            }
        }
    }

    /**
     * Checks that all atoms of the given molecule except pseudo atoms (see
     * {@link #isPseudoAtom(IAtom)}) have an implicit hydrogen count. The
     * atomic numbers must have been checked before with
     * {@link #checkAtomicNumbers(IAtomContainer)}.
     *
     * @param atomContainer the molecule.
     * @throws NullPointerException if an atom that is not a pseudo atom has no
     *                              implicit hydrogen count.
     */
    private static void checkImplicitHydrogenCounts(IAtomContainer atomContainer) {
        for (IAtom atom : atomContainer.atoms()) {
            if (!isPseudoAtom(atom) && atom.getImplicitHydrogenCount() == null) {
                throw new NullPointerException("The atom at index " +
                        atomContainer.indexOf(atom) + " has no implicit hydrogen count; " +
                        "set it, e.g. with CDKHydrogenAdder, or set it to 0 if all " +
                        "hydrogen atoms are explicit");
            }
        }
    }

    /**
     * Checks whether the given atom is a pseudo atom. Pseudo atoms are instances
     * of {@link IPseudoAtom} and atoms with atomic number 0. All other atoms
     * must have an atomic number (see
     * {@link #checkAtomicNumbers(IAtomContainer)}).
     *
     * @param atom the atom to check.
     * @return whether the atom is a pseudo atom.
     */
    private static boolean isPseudoAtom(IAtom atom) {
        return atom instanceof IPseudoAtom || atom.getAtomicNumber() == 0;
    }

    /**
     * Checks whether the given atom is a hydrogen atom, i.e. a non-pseudo atom
     * with atomic number 1, including deuterium and tritium.
     *
     * @param atom the atom to check.
     * @return whether the atom is a hydrogen atom.
     */
    private static boolean isHydrogen(IAtom atom) {
        return !isPseudoAtom(atom) && atom.getAtomicNumber() == IElement.H;
    }

    /**
     * Checks whether the given atom has at most one neighbor that is not a
     * hydrogen atom.
     *
     * @param atomContainer the molecule.
     * @param atom the atom to check.
     * @return whether the atom is terminal, ignoring hydrogen atoms.
     */
    private static boolean isTerminal(IAtomContainer atomContainer, IAtom atom) {
        IAtom firstNeighbor = null;
        for (IBond connected : atomContainer.getConnectedBondsList(atom)) {
            for (IAtom neighbor : connected.atoms()) {
                if (neighbor.equals(atom) || isHydrogen(neighbor)) continue;
                if (firstNeighbor == null) {
                    firstNeighbor = neighbor;
                } else if (!firstNeighbor.equals(neighbor)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Counts the heavy atoms of the given molecule, i.e. the atoms that are
     * neither pseudo atoms nor hydrogen atoms (see {@link #isHydrogen(IAtom)}).
     *
     * @param atomContainer the molecule.
     * @return the number of heavy atoms.
     */
    private static int countHeavyAtoms(IAtomContainer atomContainer) {
        int count = 0;
        for (IAtom atom : atomContainer.atoms()) {
            if (!isPseudoAtom(atom) && !isHydrogen(atom)) count++;
        }
        return count;
    }

    /**
     * Generates a subset from the given array {@code nums}, determined by the binary
     * representation of {@code index}. Each bit in {@code index} indicates whether the
     * corresponding element in {@code nums} is included in the subset. The order of
     * elements does not matter (i.e., {@code [1, 2]} and {@code [2, 1]} are equivalent).
     *
     * <p>The total number of possible subsets is (2^n) - 1, where {@code n} is the
     * length of {@code nums}. Subsets are generated using bitwise operations, where
     * each {@code 1} bit in {@code index} selects the corresponding element from {@code nums}.</p>
     *
     * <p>Example output for {@code nums = [1, 2, 3]}:</p>
     * <pre>
     *   index = 1  → [1]
     *   index = 2  → [2]
     *   index = 3  → [1, 2]
     *   index = 4  → [3]
     *   index = 5  → [1, 3]
     *   index = 6  → [2, 3]
     *   index = 7  → [1, 2, 3]
     * </pre>
     *
     * <p>Example bitwise selection for {@code index = 5} ({@code 101} in binary):</p>
     * <pre>
     * index (binary)   nums    result
     *      1        →   1   →  [1]
     *      0        →   2
     *      1        →   3   →  [1, 3]
     * </pre>
     *
     * @param index an integer whose binary representation determines the subset
     *              elements. A {@code 1} bit at position {@code j} means {@code nums[j]} is
     *              included.
     * @param nums the array from which to generate subsets. Duplicate values
     *             in {@code nums} may result in duplicate subset entries.
     * @return An array containing the subset corresponding to {@code index}.
     * @throws IllegalArgumentException if {@code index} has a {@code 1} bit at
     *                                  a position {@code j >= nums.length}.
     */
    protected static int[] generateSubset(int index, int[] nums) {
        // a shift by 32 or more bits would wrap around, but then every bit of
        // the index is within the bounds of nums anyway
        if (nums.length < Integer.SIZE && (index >>> nums.length) != 0) {
            throw new IllegalArgumentException("The index " + index + " selects" +
                    " elements beyond the " + nums.length + " elements of nums");
        }
        // allocate subset array based on the number of 1-bits in index.
        int[] subset = new int[Integer.bitCount(index)];
        int subsetIndex = 0;

        // process using bit manipulation - only iterate through set bits
        while (index != 0) {
            // find position of lowest set bit
            int lowestBitPos = Integer.numberOfTrailingZeros(index);

            // add the corresponding element from nums
            subset[subsetIndex] = nums[lowestBitPos];
            subsetIndex++;

            // Clear the lowest set bit and continue
            index = index & (index - 1);
        }

        return subset;
    }

    /**
     * Add pseudo ("R") atoms to an atom in a molecule.
     *
     * @param atom   the atom to add the pseudo atoms to
     * @param rcount the number of pseudo atoms to add
     * @param mol    the molecule the atom belongs to
     */
    private void addRAtoms(IAtom atom, int rcount, IAtomContainer mol) {
        for (int i = 0; i < rcount; i++) {
            IPseudoAtom tmpRAtom = atom.getBuilder().newInstance(
                    IPseudoAtom.class, "R"
            );
            tmpRAtom.setAttachPointNum(1);
            tmpRAtom.setImplicitHydrogenCount(0);
            mol.addAtom(tmpRAtom);
            // the container may wrap the added atom, so use the instance it holds
            IAtom rAtom = mol.getAtom(mol.getAtomCount() - 1);
            mol.newBond(atom, rAtom, IBond.Order.SINGLE);
        }
    }

    /**
     * Creates a copy of an atom and adds it to the specified atom container.
     * The atomic number, mass number, implicit hydrogen count, formal charge,
     * aromaticity, valency, atom type name, and single electrons (radicals) of
     * the atom are copied. Pseudo atoms (see {@link #isPseudoAtom(IAtom)}) are copied as
     * {@link IPseudoAtom} instances with atomic number 0, keeping the label and
     * attachment point number of an {@link IPseudoAtom}. Other atoms with
     * atomic number 0 become pseudo atoms labeled with their symbol, which
     * is "R" for the CDK atom implementations. If the label or symbol is
     * null, the copy keeps the default label of a new pseudo atom, which is
     * "*" for the CDK implementations.
     *
     * @param originalAtom the atom to be copied.
     * @param originalMol the molecule containing {@code originalAtom}.
     * @param atomContainer the destination container where the copied atom will
     *                      be added.
     * @return A new atom with the same properties as {@code originalAtom},
     *         added to {@code atomContainer}.
     */
    private static IAtom copyAtom(
            IAtom originalAtom,
            IAtomContainer originalMol,
            IAtomContainer atomContainer
    ) {
        IAtom newAtom;
        if (isPseudoAtom(originalAtom)) {
            // the builder rejects null constructor arguments, so the label is
            // set afterward and only if there is one
            IPseudoAtom newPseudoAtom = atomContainer.getBuilder().newInstance(IPseudoAtom.class);
            String label;
            if (originalAtom instanceof IPseudoAtom) {
                IPseudoAtom originalPseudoAtom = (IPseudoAtom) originalAtom;
                label = originalPseudoAtom.getLabel();
                newPseudoAtom.setAttachPointNum(originalPseudoAtom.getAttachPointNum());
            } else {
                label = originalAtom.getSymbol();
            }
            if (label != null) {
                newPseudoAtom.setLabel(label);
            }
            newPseudoAtom.setAtomicNumber(0);
            newAtom = newPseudoAtom;
        } else {
            newAtom = atomContainer.getBuilder().newAtom();
            newAtom.setAtomicNumber(originalAtom.getAtomicNumber());
        }
        newAtom.setImplicitHydrogenCount(originalAtom.getImplicitHydrogenCount());
        atomContainer.addAtom(newAtom);
        // the container may wrap the added atom, so use the instance it holds
        IAtom copiedAtom = atomContainer.getAtom(atomContainer.getAtomCount() - 1);
        copiedAtom.setIsAromatic(originalAtom.isAromatic());
        copiedAtom.setValency(originalAtom.getValency());
        copiedAtom.setAtomTypeName(originalAtom.getAtomTypeName());
        copiedAtom.setFormalCharge(originalAtom.getFormalCharge());
        copiedAtom.setMassNumber(originalAtom.getMassNumber());
        int copiedAtomIndex = atomContainer.getAtomCount() - 1;
        for (int i = 0; i < originalMol.getConnectedSingleElectronsCount(originalAtom); i++) {
            atomContainer.addSingleElectron(copiedAtomIndex);
        }
        return copiedAtom;
    }

    /**
     * Creates a copy of a bond and adds it to the specified atom container.
     *
     * @param cpyCurrentAtom atom in the new atom container that is connected by
     *                       the bond to be copied.
     * @param cpyNbor the neighbor of {@code cpyCurrentAtom} that is connected by the
     *                bond one wants to copy.
     * @param origBond the bond in the original molecule.
     * @param atomContainer the new atom container to which the bond is to
     *                      be copied.
     * @return The bond in the new atom container.
     */
    private static IBond copyBond(
            IAtom cpyCurrentAtom,
            IAtom cpyNbor,
            IBond origBond,
            IAtomContainer atomContainer
    ) {
        IBond cpyBond = atomContainer.newBond(
                cpyCurrentAtom,
                cpyNbor,
                origBond.getOrder());
        cpyBond.setDisplay(origBond.getDisplay());
        cpyBond.setIsAromatic(origBond.isAromatic());
        // the ring search for the splittable bonds does not set ring flags,
        // so this copies whatever flag the input has; it stays valid because
        // ring bonds are never split and splitting creates no rings
        cpyBond.setIsInRing(origBond.isInRing());
        return cpyBond;
    }

    /**
     * Copies a subset of stereochemical information from a source molecule
     * to a new fragment.
     *
     * <p>
     * This method iterates through the stereochemical elements of the original
     * molecule (e.g., chiral centers, cis/trans bonds) and copies only those
     * whose focus and carriers are fully contained within the new fragment. A stereochemical element
     * is considered fully contained if all of its defining atoms and bonds
     * are present in the fragment, based on the provided atom and bond maps.
     * </p>
     * <p>
     * <strong>Warning:</strong> This process is not reliable and can lead to
     * incorrect stereochemistry in the fragment. When a chiral
     * center is broken during fragmentation, the new fragment may be
     * incorrectly assigned as chiral even if it is not anymore because some of
     * its substituents are now equal.
     * <p>
     * <strong>Example:</strong> the chiral molecule {@code CC[C@@H](Cl)CCCC} will i.a.
     * produce the fragment {@code CC[C@@H](Cl)CC} where the stereo configuration is
     * preserved but the structure is actually not chiral anymore.
     * </p>
     *
     * @param origMol the original molecule containing the stereochemical
     *                information.
     * @param fragmentContainer the new fragment where the stereochemical
     *                          information will be added.
     * @param origToCpyAtomMap a mapping of atoms from the original molecule to
     *                         their corresponding atoms in the new fragment.
     * @param origToCpyBondMap a mapping of bonds from the original molecule to
     *                         their corresponding bonds in the new fragment.
     */
    private void copyStereoInformation(
            IAtomContainer origMol,
            IAtomContainer fragmentContainer,
            Map<IAtom, IAtom> origToCpyAtomMap,
            Map<IBond, IBond> origToCpyBondMap
    ) {
        // adding stereo information if all elements are present in the
        // new fragment
        for (IStereoElement<?, ?> elem : origMol.stereoElements()) {
            boolean focusIsPresent = true;
            boolean carriersArePresent = true;
            final IChemObject origFocus = elem.getFocus();
            if (origFocus instanceof IAtom) {
                if (!origToCpyAtomMap.containsKey(origFocus)) {
                    focusIsPresent = false;
                }
            } else if (origFocus instanceof IBond && !origToCpyBondMap.containsKey(origFocus)) {
                focusIsPresent = false;
            }

            for (IChemObject iChemObject : elem.getCarriers()) {
                if (iChemObject instanceof IAtom) {
                    if (!origToCpyAtomMap.containsKey(iChemObject)) {
                        carriersArePresent = false;
                        break;
                    }
                } else if (iChemObject instanceof IBond && !origToCpyBondMap.containsKey(iChemObject)) {
                    carriersArePresent = false;
                    break;
                }
            }

            if (focusIsPresent && carriersArePresent) {
                fragmentContainer.addStereoElement(elem.map(origToCpyAtomMap, origToCpyBondMap));
            }
        }
    }

    /**
     * Splits and saturates (if specified via {@link #saturationSetting}) a
     * molecule into multiple fragments by removing the specified bonds and
     * making copies of the resulting fragments.
     *
     * @param origMol the molecule to be split.
     * @param bondsToSplit the bonds that should be removed to create
     *                     separate fragments.
     * @return An array of copied molecular fragments resulting from the split.
     */
    private IAtomContainer[] splitBondsWithCopy(
            IAtomContainer origMol,
            IBond[] bondsToSplit
    ) {
        Set<IBond> bondsToSplitSet = new HashSet<>(
                (int) Math.ceil(bondsToSplit.length / 0.75)
        );
        // for a faster lookup the hashset is used here.
        bondsToSplitSet.addAll(Arrays.asList(bondsToSplit));
        boolean[] visitedOriginalAtoms = new boolean[origMol.getAtomCount()];
        List<IAtomContainer> fragmentList = new ArrayList<>(bondsToSplit.length + 1);

        for (int i = 0; i < origMol.getAtomCount(); i++) {
            IAtom currPotentialStartAtom = origMol.getAtom(i);
            if (!visitedOriginalAtoms[i]) {
                IAtomContainer fragmentContainer =
                        origMol.getBuilder().newInstance(IAtomContainer.class);
                Map<IAtom, IAtom> origToCpyAtomMap = new HashMap<>(
                        (int) Math.ceil(origMol.getAtomCount() / 0.75)
                );
                Map<IBond, IBond> origToCpyBondMap = new HashMap<>(
                        (int) Math.ceil(origMol.getBondCount() / 0.75)
                );
                Deque<IAtom> dfsStack = new ArrayDeque<>();
                // Store split counts specific to the atoms in the fragment being built
                Map<IAtom, Integer> splitCountsCpyAtoms = new HashMap<>();

                dfsStack.push(currPotentialStartAtom);
                visitedOriginalAtoms[i] = true;
                IAtom cpyStartAtom = copyAtom(currPotentialStartAtom, origMol, fragmentContainer);
                origToCpyAtomMap.put(currPotentialStartAtom, cpyStartAtom);

                while (!dfsStack.isEmpty()) {
                    IAtom origCurrAtom = dfsStack.pop();
                    IAtom cpyCurrentAtom = origToCpyAtomMap.get(origCurrAtom);

                    for (IBond origBond : origMol.getConnectedBondsList(origCurrAtom)) {
                        IAtom origNbor = origBond.getOther(origCurrAtom);
                        boolean isThisABondToSplit = bondsToSplitSet.contains(origBond);

                        if (!isThisABondToSplit) {
                            if (!origToCpyAtomMap.containsKey(origNbor)) {
                                visitedOriginalAtoms[origMol.indexOf(origNbor)] = true;
                                IAtom cpyNbor = copyAtom(origNbor, origMol, fragmentContainer);
                                origToCpyAtomMap.put(origNbor, cpyNbor);
                                IBond cpyBond = copyBond(
                                        cpyCurrentAtom,
                                        cpyNbor,
                                        origBond,
                                        fragmentContainer
                                );
                                origToCpyBondMap.put(origBond, cpyBond);
                                dfsStack.push(origNbor);
                            } else {
                                IAtom cpyNbor = origToCpyAtomMap.get(origNbor);
                                // Add bond only if not already copied
                                if (!origToCpyBondMap.containsKey(origBond)) {
                                    IBond cpyBond = copyBond(
                                            cpyCurrentAtom,
                                            cpyNbor,
                                            origBond,
                                            fragmentContainer
                                    );
                                    origToCpyBondMap.put(origBond, cpyBond);
                                }
                            }
                        } else {
                            // This bond is being cut. The origCurrAtom is part of the fragment being built.
                            // Increment the cleavage count for its corresponding copied atom.
                            splitCountsCpyAtoms.put(cpyCurrentAtom,
                                    splitCountsCpyAtoms.getOrDefault(cpyCurrentAtom, 0) + 1);
                        }
                    }
                }

                // Apply saturation logic based on the number of splitting counts for this fragment
                if (this.saturationSetting != Saturation.UNSATURATED_FRAGMENTS) {
                    for (Map.Entry<IAtom, Integer> entry : splitCountsCpyAtoms.entrySet()) {
                        IAtom atom = entry.getKey();
                        int bondsCutCount = entry.getValue();

                        // pseudo atoms have no defined valence, so cut
                        // pseudo atoms are left unsaturated
                        if (isPseudoAtom(atom)) continue;

                        switch (this.saturationSetting) {
                            case HYDROGEN_SATURATED_FRAGMENTS:
                                // the implicit hydrogen counts of all atoms
                                // except pseudo atoms were checked in run()
                                atom.setImplicitHydrogenCount(
                                        atom.getImplicitHydrogenCount() + bondsCutCount);
                                break;
                            case R_SATURATED_FRAGMENTS:
                                addRAtoms(atom, bondsCutCount, fragmentContainer);
                                break;
                            default:
                                throw new UnsupportedOperationException(
                                        "no treatment defined yet for this new enum constant"
                                );
                        }
                    }
                }
                if (this.preserveStereo) {
                    copyStereoInformation(
                            origMol,
                            fragmentContainer,
                            origToCpyAtomMap,
                            origToCpyBondMap
                    );
                }
                fragmentList.add(fragmentContainer);
            }
        }
        return fragmentList.toArray(new IAtomContainer[0]);
    }

    /**
     * Get the fragments generated as SMILES strings.
     * <p>
     * <strong>Note on Stereochemistry:</strong>
     * Stereochemistry information will only be included in the returned SMILES
     * strings if the {@link SmilesGenerator} used by this fragmenter was configured
     * with the {@link SmiFlavor#Stereo} flag.
     * </p>
     * <p>
     * The SMILES codes are in the same order as the fragments returned by
     * {@link #getFragmentsAsContainers()}, i.e. the SMILES code at an index
     * is the one of the fragment at that index.
     *
     * @return a String[] of the fragments of the molecule given to the last
     *         call of {@link #generateFragments(IAtomContainer)}.
     * @throws NullPointerException if {@link #generateFragments(IAtomContainer)}
     *                              has not been called yet.
     */
    @Override
    public String[] getFragments() {
        if (fragMap == null) {
            throw new NullPointerException("It is mandatory to generate " +
                    "fragments before getting them");
        }
        // keySet() and values() of the same unmodified HashMap iterate in the
        // same order, so the two getters return matching arrays
        return fragMap.keySet().toArray(new String[0]);
    }

    /**
     * Get the fragments generated as {@link IAtomContainer} objects. They
     * are in the same order as the SMILES codes returned by
     * {@link #getFragments()}.
     *
     * @return an IAtomContainer[] of the fragments of the molecule given to the
     *         last call of {@link #generateFragments(IAtomContainer)}.
     * @throws NullPointerException if {@link #generateFragments(IAtomContainer)}
     *                              has not been called yet.
     */
    @Override
    public IAtomContainer[] getFragmentsAsContainers() {
        if (fragMap == null) {
            throw new NullPointerException("It is mandatory to generate " +
                    "fragments before getting them");
        }
        return fragMap.values().toArray(new IAtomContainer[0]);
    }

}
