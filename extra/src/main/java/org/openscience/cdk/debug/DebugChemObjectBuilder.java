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
package org.openscience.cdk.debug;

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

/**
 * A helper class to instantiate a {@link IChemObject} for the original CDK
 * implementation. The factory create debug objects which will log their
 * behaviour when used.
 *
 * <pre>{@code
 *     IChemObjectBuilder builder = DebugChemObjectBuilder.getInstance();
 *
 *     IAtom a = builder.newInstance(IAtom.class);
 *     IAtom c12 = builder.newInstance(IAtom.class, "C");
 *     IAtom c13 = builder.newInstance(IAtom.class,
 *                                     builder.newInstance(IIsotope.class,
 *                                                         "C", 13));
 * }</pre>
 *
 *
 * @author        egonw
 * @author        john may
 */
public class DebugChemObjectBuilder implements IChemObjectBuilder {

    private enum Holder implements IChemObjectBuilder {

        INSTANCE;

        private final DynamicFactory factory = new DynamicFactory(200);

        // self reference required for stereo-elements
        final IChemObjectBuilder self = this;

        Holder() {
            // elements
            factory.register(IAtom.class, DebugAtom.class);
            factory.register(IPseudoAtom.class, DebugPseudoAtom.class);
            factory.register(IElement.class, DebugElement.class);
            factory.register(IAtomType.class, DebugAtomType.class);
            factory.register(IFragmentAtom.class, DebugFragmentAtom.class);
            factory.register(IPDBAtom.class, DebugPDBAtom.class);
            factory.register(IIsotope.class, DebugIsotope.class);

            // electron containers
            factory.register(IBond.class, DebugBond.class);
            factory.register(IElectronContainer.class, DebugElectronContainer.class);
            factory.register(ISingleElectron.class, DebugSingleElectron.class);
            factory.register(ILonePair.class, DebugLonePair.class);

            // atom containers
            factory.register(IAtomContainer.class, DebugAtomContainer.class);
            factory.register(IRing.class, DebugRing.class);
            factory.register(ICrystal.class, DebugCrystal.class);
            factory.register(IPolymer.class, DebugPolymer.class);
            factory.register(IPDBPolymer.class, DebugPDBPolymer.class);
            factory.register(IMonomer.class, DebugMonomer.class);
            factory.register(IPDBMonomer.class, DebugPDBMonomer.class);
            factory.register(IBioPolymer.class, DebugBioPolymer.class);
            factory.register(IPDBStructure.class, DebugPDBStructure.class);
            factory.register(IAminoAcid.class, DebugAminoAcid.class);
            factory.register(IStrand.class, DebugStrand.class);

            // reactions
            factory.register(IReaction.class, DebugReaction.class);
            factory.register(IReactionScheme.class, DebugReactionScheme.class);

            // formula
            factory.register(IMolecularFormula.class, DebugMolecularFormula.class);
            factory.register(IAdductFormula.class, DebugAdductFormula.class);

            // chem object sets
            factory.register(IAtomContainerSet.class, DebugAtomContainerSet.class);
            factory.register(IMolecularFormulaSet.class, DebugMolecularFormulaSet.class);
            factory.register(IReactionSet.class, DebugReactionSet.class);
            factory.register(IRingSet.class, DebugRingSet.class);
            factory.register(IChemModel.class, DebugChemModel.class);
            factory.register(IChemFile.class, DebugChemFile.class);
            factory.register(IChemSequence.class, DebugChemSequence.class);
            factory.register(ISubstance.class, DebugSubstance.class);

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
            factory.register(IMapping.class, DebugMapping.class);
            factory.register(IChemObject.class, DebugChemObject.class);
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
            return new DebugAtom();
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public IBond newBond() {
            return new DebugBond();
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public IAtomContainer newAtomContainer() {
            return new DebugAtomContainer(0, 0, 0, 0);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public IReaction newReaction() {
            return new DebugReaction();
        }
    }

    /**
     * Access the singleton instance of this DebugChemObjectBuilder.
     * <pre>{@code
     *
     * // get the builder instance
     * IChemObjectBuilder builder = DebugChemObjectBuilder.getInstance();
     *
     * // using the builder...
     * // create an IAtom using the default constructor
     * IAtom atom = builder.newInstance(IAtom.class);
     *
     * // create a carbon atom
     * IAtom c1 = builder.newInstance(IAtom.class, "C");
     * }</pre>
     *
     * @return a DebugChemObjectBuilder instance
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
