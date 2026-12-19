/*
 * Copyright (C) 2026 John Mayfield
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public License
 * as published by the Free Software Foundation; either version 2.1
 * of the License, or (at your option) any later version.
 * All I ask is that proper credit is given for my work, which includes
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
package org.openscience.cdk.renderer.selection;

import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IChemModel;
import org.openscience.cdk.interfaces.IChemObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A general purpose {@link IChemObjectSelection} which stores any
 * {@link IChemObject}.
 */
public class ChemObjSelection implements IChemObjectSelection {

    private final Set<IChemObject> selected = new LinkedHashSet<>();

    /**
     * Select the provided chem object.
     *
     * @param obj the chem object
     */
    public void select(IChemObject obj) {
        selected.add(obj);
    }

    /**
     * Deselect the chem object in this selection.
     *
     * @param obj the chem object
     */
    public void remove(IChemObject obj) {
        selected.remove(obj);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void select(IChemModel chemModel) {
        for (IAtomContainer mol : chemModel.getMoleculeSet()) {
            for (IAtom atom : mol.atoms())
                this.selected.add(atom);
            for (IBond bond : mol.bonds())
                this.selected.add(bond);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isFilled() {
        return !selected.isEmpty();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean contains(IChemObject obj) {
        return selected.contains(obj);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <E extends IChemObject> Collection<E> elements(Class<E> cls) {
        if (IChemObject.class == cls) {
            return (Collection<E>) Collections.unmodifiableSet(selected);
        } else {
            Collection<E> result = new ArrayList<>();
            for (IChemObject chemObj : selected) {
                if (cls.isAssignableFrom(chemObj.getClass()))
                	result.add((E) chemObj);
            }
            return result;
        }
    }
}
