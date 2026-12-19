/* Copyright (C) 2003-2007  The Chemistry Development Kit (CDK) project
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
 *
 */
package org.openscience.cdk.validate;

import org.openscience.cdk.api.IAtom;
import org.openscience.cdk.api.IAtomContainer;
import org.openscience.cdk.api.IAtomContainerSet;
import org.openscience.cdk.api.IAtomType;
import org.openscience.cdk.api.IBond;
import org.openscience.cdk.api.IChemFile;
import org.openscience.cdk.api.IChemModel;
import org.openscience.cdk.api.IChemObject;
import org.openscience.cdk.api.IChemSequence;
import org.openscience.cdk.api.ICrystal;
import org.openscience.cdk.api.IElectronContainer;
import org.openscience.cdk.api.IElement;
import org.openscience.cdk.api.IIsotope;
import org.openscience.cdk.api.IReaction;
import org.openscience.cdk.api.IReactionSet;

/**
 * Interface that Validators need to implement to be used in validation.
 *
 * @author   Egon Willighagen
 * @cdk.created  2003-03-28
 */
public interface IValidator {

    ValidationReport validateAtom(IAtom subject);

    ValidationReport validateAtomContainer(IAtomContainer subject);

    ValidationReport validateAtomType(IAtomType subject);

    ValidationReport validateBond(IBond subject);

    ValidationReport validateChemFile(IChemFile subject);

    ValidationReport validateChemModel(IChemModel subject);

    ValidationReport validateChemObject(IChemObject object);

    ValidationReport validateChemSequence(IChemSequence subject);

    ValidationReport validateCrystal(ICrystal subject);

    ValidationReport validateElectronContainer(IElectronContainer subject);

    ValidationReport validateElement(IElement subject);

    ValidationReport validateIsotope(IIsotope subject);

    ValidationReport validateMolecule(IAtomContainer subject);

    ValidationReport validateReaction(IReaction subject);

    ValidationReport validateMoleculeSet(IAtomContainerSet subject);

    ValidationReport validateReactionSet(IReactionSet subject);

}
