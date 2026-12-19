/* Copyright (C) 2010  Egon Willighagen <egonw@users.sf.net>
 *               2012  John May <jwmay@users.sf.net>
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
package org.openscience.cdk.notify;

import org.openscience.cdk.impl.DynamicFactory;
import org.openscience.cdk.api.IAdductFormula;
import org.openscience.cdk.api.IAminoAcid;
import org.openscience.cdk.api.IAtom;
import org.openscience.cdk.api.IAtomContainer;
import org.openscience.cdk.api.IAtomContainerSet;
import org.openscience.cdk.api.IAtomType;
import org.openscience.cdk.api.IBioPolymer;
import org.openscience.cdk.api.IBond;
import org.openscience.cdk.api.ICDKObject;
import org.openscience.cdk.api.IChemFile;
import org.openscience.cdk.api.IChemModel;
import org.openscience.cdk.api.IChemObject;
import org.openscience.cdk.api.IChemObjectBuilder;
import org.openscience.cdk.api.IChemSequence;
import org.openscience.cdk.api.ICrystal;
import org.openscience.cdk.api.IDoubleBondStereochemistry;
import org.openscience.cdk.api.IElectronContainer;
import org.openscience.cdk.api.IElement;
import org.openscience.cdk.api.IFragmentAtom;
import org.openscience.cdk.api.IIsotope;
import org.openscience.cdk.api.ILonePair;
import org.openscience.cdk.api.IMapping;
import org.openscience.cdk.api.IMolecularFormula;
import org.openscience.cdk.api.IMolecularFormulaSet;
import org.openscience.cdk.api.IMonomer;
import org.openscience.cdk.api.IPDBAtom;
import org.openscience.cdk.api.IPDBMonomer;
import org.openscience.cdk.api.IPDBPolymer;
import org.openscience.cdk.api.IPDBStructure;
import org.openscience.cdk.api.IPolymer;
import org.openscience.cdk.api.IPseudoAtom;
import org.openscience.cdk.api.IReaction;
import org.openscience.cdk.api.IReactionScheme;
import org.openscience.cdk.api.IReactionSet;
import org.openscience.cdk.api.IRing;
import org.openscience.cdk.api.IRingSet;
import org.openscience.cdk.api.ISingleElectron;
import org.openscience.cdk.api.IStrand;
import org.openscience.cdk.api.ISubstance;
import org.openscience.cdk.api.ITetrahedralChirality;
import org.openscience.cdk.stereo.DoubleBondStereochemistry;
import org.openscience.cdk.stereo.TetrahedralChirality;

import java.util.Locale;

/**
 * A factory class to provide implementation independent {@link ICDKObject}s.
 * 
 * <pre>{@code
 *     IChemObjectBuilder builder = NotifyChemObjectBuilder.getInstance();
 *
 *     IAtom a = builder.newInstance(IAtom.class);
 *     IAtom c12 = builder.newInstance(IAtom.class, "C");
 *     IAtom c13 = builder.newInstance(IAtom.class,
 *                                     builder.newInstance(IIsotope.class,
 *                                                         "C", 13));
 * }</pre>
 *
 * @author        egonw
 * @author        john may
 */
public class NotifyChemObjectBuilder implements IChemObjectBuilder {

    // Improved over System.getBoolean(), if we don't recognize the value we throw
    // an error rather than return false. The default can also be specified.
    private static boolean getSystemProp(final String key, final boolean defaultValue) {
        String val = System.getProperty(key);
        if (val == null)
            val = System.getenv(key);
        if (val == null) {
            return defaultValue;
        } else if (val.isEmpty()) {
            return true;
        } else {
            switch (val.toLowerCase(Locale.ROOT)) {
                case "t":
                case "true":
                case "1":
                    return true;
                case "f":
                case "false":
                case "0":
                    return false;
                default:
                    throw new IllegalArgumentException("Invalid value, expected true/false: " + val);
            }
        }
    }

    private enum Holder implements IChemObjectBuilder {

        INSTANCE;

        private final DynamicFactory factory = new DynamicFactory(200);

        // self reference required for stereo-elements
        final IChemObjectBuilder self = this;

        Holder() {
            // elements
            factory.register(IAtom.class, Atom.class);
            factory.register(IPseudoAtom.class, PseudoAtom.class);
            factory.register(IElement.class, Element.class);
            factory.register(IAtomType.class, AtomType.class);
            factory.register(IFragmentAtom.class, FragmentAtom.class);
            factory.register(IPDBAtom.class, PDBAtom.class);
            factory.register(IIsotope.class, Isotope.class);

            // electron containers
            factory.register(IBond.class, Bond.class);
            factory.register(IElectronContainer.class, ElectronContainer.class);
            factory.register(ISingleElectron.class, SingleElectron.class);
            factory.register(ILonePair.class, LonePair.class);

            // atom containers
            factory.register(IAtomContainer.class, AtomContainer.class);

            factory.register(IRing.class, Ring.class);
            factory.register(ICrystal.class, Crystal.class);
            factory.register(IPolymer.class, Polymer.class);
            factory.register(IPDBPolymer.class, PDBPolymer.class);
            factory.register(IMonomer.class, Monomer.class);
            factory.register(IPDBMonomer.class, PDBMonomer.class);
            factory.register(IBioPolymer.class, BioPolymer.class);
            factory.register(IPDBStructure.class, PDBStructure.class);
            factory.register(IAminoAcid.class, AminoAcid.class);
            factory.register(IStrand.class, Strand.class);

            // reactions
            factory.register(IReaction.class, Reaction.class);
            factory.register(IReactionScheme.class, ReactionScheme.class);

            // formula
            factory.register(IMolecularFormula.class, MolecularFormula.class);
            factory.register(IAdductFormula.class, AdductFormula.class);

            // chem object sets
            factory.register(IAtomContainerSet.class, AtomContainerSet.class);
            factory.register(IMolecularFormulaSet.class, MolecularFormulaSet.class);
            factory.register(IReactionSet.class, ReactionSet.class);
            factory.register(IRingSet.class, RingSet.class);
            factory.register(IChemModel.class, ChemModel.class);
            factory.register(IChemFile.class, ChemFile.class);
            factory.register(IChemSequence.class, ChemSequence.class);
            factory.register(ISubstance.class, Substance.class);

            // stereo components (requires some modification after instantiation)
            factory.register(ITetrahedralChirality.class, TetrahedralChirality.class,
                    new DynamicFactory.CreationModifier<TetrahedralChirality>() {

                        @Override
                        public void modify(TetrahedralChirality instance) {
                            instance.setBuilder(self);
                        }
                    });
            factory.register(IDoubleBondStereochemistry.class, DoubleBondStereochemistry.class,
                    new DynamicFactory.CreationModifier<DoubleBondStereochemistry>() {

                        @Override
                        public void modify(DoubleBondStereochemistry instance) {
                            instance.setBuilder(self);
                        }
                    });

            // miscellaneous
            factory.register(IMapping.class, Mapping.class);
            factory.register(IChemObject.class, ChemObject.class);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public <T extends ICDKObject> T newInstance(Class<T> clazz, Object... params) throws IllegalArgumentException {
            return factory.ofClass(clazz, params);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public IAtom newAtom() {
            return new Atom();
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public IBond newBond() {
            return new Bond();
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public IAtomContainer newAtomContainer() {
            return new AtomContainer(0, 0, 0, 0);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public IReaction newReaction() {
            return new Reaction();
        }
    }

    /**
     * Access the singleton instance of this NotifyChemObjectBuilder.
     * <pre>{@code
     *
     * // get the builder instance
     * IChemObjectBuilder builder = NotifyChemObjectBuilder.getInstance();
     *
     * // using the builder...
     * // create an IAtom using the default constructor
     * IAtom atom = builder.newInstance(IAtom.class);
     *
     * // create a carbon atom
     * IAtom c1 = builder.newInstance(IAtom.class, "C");
     * }</pre>
     *
     * @return a NotifyChemObjectBuilder instance
     */
    public static IChemObjectBuilder getInstance() {
        return Holder.INSTANCE;
    }

    /**
     *{@inheritDoc}
     */
    @Override
    public <T extends ICDKObject> T newInstance(Class<T> clazz, Object... params)
            throws IllegalArgumentException {
        return Holder.INSTANCE.newInstance(clazz, params);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IAtom newAtom() {
        return Holder.INSTANCE.newAtom();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IBond newBond() {
        return Holder.INSTANCE.newBond();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IAtomContainer newAtomContainer() {
        return Holder.INSTANCE.newAtomContainer();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IReaction newReaction() {
        return Holder.INSTANCE.newReaction();
    }
}
