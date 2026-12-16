/*  Copyright (C) 2014, 2026 John Mayfield
 *
 *  This program is free software; you can redistribute it and/or
 *  modify it under the terms of the GNU Lesser General Public License
 *  as published by the Free Software Foundation; either version 2.1
 *  of the License, or (at your option) any later version.
 *  All we ask is that proper credit is given for our work, which includes
 *  - but is not limited to - adding the above copyright notice to the beginning
 *  of your source code files, and to any copyright notice that you may distribute
 *  with programs based on this work.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU Lesser General Public License for more details.
 *
 *  You should have received a copy of the GNU Lesser General Public License
 *  along with this program; if not, write to the Free Software
 *  Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 */
package org.openscience.cdk.renderer.generators.standard;

import org.openscience.cdk.config.Elements;
import org.openscience.cdk.exception.Intractable;
import org.openscience.cdk.graph.Cycles;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IElement;
import org.openscience.cdk.interfaces.IRing;
import org.openscience.cdk.interfaces.IRingSet;

import javax.vecmath.Point2d;
import javax.vecmath.Vector2d;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static org.openscience.cdk.interfaces.IBond.Order.DOUBLE;
import static org.openscience.cdk.renderer.generators.standard.StandardBondGenerator.atWideEndOfWedge;
import static org.openscience.cdk.renderer.generators.standard.VecmathUtil.newPerpendicularVector;
import static org.openscience.cdk.renderer.generators.standard.VecmathUtil.newUnitVector;

/**
 * Internal: Algorithms for automatic alignment of double bonds in depiction.
 * <p/>
 * Used by the {@link StandardBondGenerator}, which presumes a double bond is
 * centered by default.
 *
 * @author John Mayfield
 */
final class DoubleBondAligner {

    private final BondComparator comparator;
    private final AtomSymbol[] symbols;

    // do not allow instance creation
    DoubleBondAligner(IAtomContainer container,
                      AtomSymbol[] symbols) {
        this.comparator =  new BondComparator(container);
        this.symbols = symbols;
    }

    /**
     * Determine the alignment of a double bond.
     *
     * @param bond the bond to determine
     * @return the alignment
     */
    DoubleBondAlign alignment(IBond bond) {

        IAtomContainer container = bond.getContainer();
        if (container == null)
            throw new IllegalArgumentException("Bond is not in a container!");

        if (bond.getOrder() != DOUBLE ||
            bond.getDisplay() == IBond.Display.Crossed ||
            bond.getDisplay() == IBond.Display.Wavy)
            return DoubleBondAlign.Center;

        // acyclic bonds with a symbol at both ends
        if (!bond.isInRing() &&
            symbols[bond.getBegin().getIndex()] != null &&
            symbols[bond.getEnd().getIndex()] != null)
            return DoubleBondAlign.Center;

        List<IBond> bonds1 = container.getConnectedBondsList(bond.getBegin());
        List<IBond> bonds2 = container.getConnectedBondsList(bond.getEnd());
        bonds1.remove(bond);
        bonds2.remove(bond);

        // terminal double bond, i.e. sticking out of a ring
        if (bonds1.isEmpty() && bonds2.size() != 1)
            return DoubleBondAlign.Center;
        if (bonds2.isEmpty() && bonds1.size() != 1)
            return DoubleBondAlign.Center;

        // acyclic and one end has only one other bond this determines which
        // side we go
        if (!bond.isInRing()) {
            List<IBond> unwedged1 = bonds1.stream()
                                          .filter(b -> !atWideEndOfWedge(bond.getBegin(), b))
                                          .collect(Collectors.toList());
            List<IBond> unwedged2 = bonds2.stream()
                                          .filter(b -> !atWideEndOfWedge(bond.getEnd(), b))
                                          .collect(Collectors.toList());
            if (unwedged1.size() == 1 && unwedged2.size() != 1) {
                return winding(bond, unwedged1.get(0)) <= 0 ? DoubleBondAlign.Right
                                                            : DoubleBondAlign.Left;
            } else if (unwedged2.size() == 1) {
                return winding(bond, unwedged2.get(0)) <= 0 ? DoubleBondAlign.Right
                                                            : DoubleBondAlign.Left;
            } else if (unwedged1.size() > 1 && unwedged2.size() > 1) {
                return DoubleBondAlign.Center;
            } else {
                // arbitrary choice, left vs right
                return DoubleBondAlign.Right;
            }
        }

        assert bond.isInRing();
        RingInfo smallRing = comparator.getSmallRingInfo(bond);

        // Macrocycle (no small ring info) ->
        // we place the bond inside the polygon of the ring
        if (smallRing == null) {
            Path2D path = comparator.getMacroPath(bond);
            Point2d p1 = bond.getBegin().getPoint2d();
            Point2d p2 = bond.getEnd().getPoint2d();
            final Vector2d unit = newUnitVector(p1, p2);
            Vector2d perp = newPerpendicularVector(unit);
            perp.scale(0.1);
            Point2d mid = VecmathUtil.midpoint(p1, p2);
            if (path.contains(new Point2D.Double(mid.x + perp.x,
                                                 mid.y + perp.y))) {
                return DoubleBondAlign.Left;
            } else {
                assert path.contains(new Point2D.Double(mid.x - perp.x,
                                                        mid.y - perp.y));
                return DoubleBondAlign.Right;
            }
        }

        // pick the best adjacent bond based on the ring preferences
        IBond best = null;

        // first we handle the trivial case, where one end only has another
        // ring bonds
        bonds1.removeIf(b -> !b.isInRing());
        bonds2.removeIf(b -> !b.isInRing());
        if (bonds1.size() == 1) {
            best = bonds1.get(0);
        } else if (bonds2.size() == 1) {
            best = bonds2.get(0);
        } else {
            // need to decide
            for (IBond b : bonds1)
                if (comparator.compare(b, best) < 0)
                    best = b;
            for (IBond b : bonds2)
                if (comparator.compare(b, best) < 0)
                    best = b;
        }

        assert best != null;

        return winding(bond, best) <= 0 ? DoubleBondAlign.Right
                                        : DoubleBondAlign.Left;
    }

    /**
     * This help class is used to sort rings by their priority to help decided
     * where a double bond is positioned.
     */
    private static final class RingInfo implements Comparable<RingInfo> {

        private final int size;
        private int numDouble;
        private int numMetals;
        private int numHetero;
        private final IRing ring;

        public RingInfo(IRing ring) {
            this.ring = ring;
            this.size = ring.getBondCount();
            init(ring);
        }

        /**
         * Initialize
         *
         * @param ring the ring
         */
        void init(IRing ring) {
            for (IBond bond : ring.bonds()) {
                if (bond.getOrder() == DOUBLE)
                    numDouble++;
            }
            for (IAtom atom : ring.atoms()) {
                if (Elements.isMetal(atom))
                    numMetals++;
                if (atom.getAtomicNumber() != IElement.C)
                    numHetero++;
            }
        }

        int getSizeRank() {
            // 6 < 5 < 7 < 4 < 3 < rest
            switch (size) {
                case 6:
                    return 0;
                case 5:
                    return 1;
                case 7:
                    return 2;
                case 4:
                    return 3;
                case 3:
                    return 4;
                default:
                    return size;
            }
        }

        @Override
        public boolean equals(Object o) {
            if (o == null || getClass() != o.getClass()) return false;
            RingInfo ringInfo = (RingInfo) o;
            return size == ringInfo.size && numDouble == ringInfo.numDouble && numMetals == ringInfo.numMetals && numHetero == ringInfo.numHetero && Objects.equals(ring, ringInfo.ring);
        }

        @Override
        public int hashCode() {
            return Objects.hash(size, numDouble, numMetals, numHetero, ring);
        }

        @Override
        public int compareTo(RingInfo o) {
            // 1. fewer metals
            int cmp = Integer.compare(numMetals, o.numMetals);
            if (cmp != 0)
                return cmp;
            // 2. size preference
            cmp = Integer.compare(getSizeRank(), o.getSizeRank());
            if (cmp != 0)
                return cmp;
            // 3. more double bonds
            cmp = -Integer.compare(numDouble, o.numDouble);
            if (cmp != 0)
                return cmp;
            // 4. less hetero
            return Integer.compare(numHetero, o.numHetero);
        }

        public Iterable<IBond> bonds() {
            return ring.bonds();
        }

        @Override
        public String toString() {
            return "RingInfo{" +
                   "size=" + size +
                   ", num_double=" + numDouble +
                   ", num_metal=" + numMetals +
                   ", num_hetero=" + numHetero +
                   '}';
        }
    }

    /**
     * A comparator sorts bonds to determine how we place the second line of
     * a double bond (DoubleBondAlign). Ring bonds are preferred over chain
     * bonds and then the {@link RingInfo} is used to split ties.
     */
    static final class BondComparator implements Comparator<IBond> {

        public static final int SMALL_RING_SIZE = 8;
        private final IAtomContainer mol;
        private Map<IBond, RingInfo> ringInfo;
        private final Map<IBond, Path2D> macroPaths = new HashMap<>();

        BondComparator(IAtomContainer mol) {
            this.mol = mol;
        }

        /**
         * Lazily get the ring info for a given. This is the highest priority
         * ring (based on the internal ordering of RingInfo).
         *
         * @param b the bond
         * @return the ring info
         */
        RingInfo getSmallRingInfo(IBond b) {
            if (ringInfo == null) {
                ringInfo = new HashMap<>();
                List<RingInfo> tmp = new ArrayList<>();
                IRingSet ringSet;
                try {
                    ringSet = Cycles.edgeShort().find(mol, SMALL_RING_SIZE)
                                    .toRingSet();
                } catch (Intractable ignored) {
                    return null;
                }
                for (IAtomContainer ring : ringSet)
                    tmp.add(new RingInfo((IRing) ring));
                Collections.sort(tmp);
                for (RingInfo ringPref : tmp) {
                    for (IBond bond : ringPref.bonds())
                        ringInfo.putIfAbsent(bond, ringPref);
                }
            }
            return ringInfo.get(b);
        }

        /**
         * Lazily the Path2D of a ring which contains the given bond. This is
         * intended for macrocycles. Once a macrocycle is computed the path
         * is cached for all bonds in that cycle.
         *
         * @param macroBond the macro bond
         * @return the Path2D
         */
        public Path2D getMacroPath(IBond macroBond) {
            Path2D path = macroPaths.get(macroBond);
            if (path != null)
                return path;
            if (!macroBond.isInRing())
                throw new IllegalArgumentException("Bond should be in a ring");
            
            List<IBond> bonds = Cycles.smallRing(macroBond);
            if (!macroBond.isInRing())
                throw new IllegalArgumentException("Bond should be in a ring");

            // convert the bond path to an atom path
            List<IAtom> atoms = new ArrayList<>();
            IAtom atom = bonds.get(0).getConnectedAtom(bonds.get(1));
            atoms.add(atom);
            for (int i = 1; i < bonds.size(); i++) {
                atom = bonds.get(i).getOther(atom);
                atoms.add(atom);
            }
            assert bonds.get(0).contains(atoms.get(atoms.size()-1));
            assert atoms.size() == bonds.size();

            path = new Path2D.Double();
            path.moveTo(atoms.get(0).getPoint2d().x,
                        atoms.get(0).getPoint2d().y);
            for (int i = 1; i < atoms.size(); i++) {
                Point2d p = atoms.get(i).getPoint2d();
                path.lineTo(p.x, p.y);
            }
            path.closePath();

            // cache for calls from other bonds
            for (IBond bond : bonds)
                macroPaths.putIfAbsent(bond, path);

            return path;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public int compare(IBond a, IBond b) {
            // non-null is preferred to null (obviously)
            if (a != null && b == null)
                return -1;
            else if (a == null && b != null)
                return +1;
            else if (a == null) // b == null as well!
                return 0;
            // ring bonds preferred to chain bonds
            if (a.isInRing() && !b.isInRing())
                return -1;
            else if (!a.isInRing() && b.isInRing())
                return +1;
            else if (!a.isInRing() && !b.isInRing())
                return 0;
            // we need to actually check some stats
            RingInfo ringA = getSmallRingInfo(a);
            RingInfo ringB = getSmallRingInfo(b);
            if (ringA == null && ringB == null)
                return 0;
            else if (ringA != null && ringB == null)
                return -1;
            else if (ringA == null)
                return +1;
            return ringA.compareTo(ringB);
        }
    }

    /**
     * Determine the winding of two bonds. The winding is > 0 for
     * anti-clockwise and < 0 for clockwise and is relative to bond 1.
     *
     * @param bond first bond
     * @param ref second bond
     * @return winding relative to bond
     * @throws IllegalArgumentException bonds share no atoms
     */
    private static int winding(IBond bond, IBond ref) {
        IAtom common = bond.getConnectedAtom(ref);
        if (common == null)
            throw new IllegalArgumentException("Bonds do not share any atoms");
        final IAtom a = bond.getBegin();
        final IAtom b = bond.getEnd();
        final IAtom c = ref.getOther(common);
        return winding(a.getPoint2d(),
                       b.getPoint2d(),
                       c.getPoint2d());
    }

    /**
     * Determine the winding of three points using the determinant.
     *
     * @param a first point
     * @param b second point
     * @param c third point
     * @return < 0 = clockwise, 0 = linear, > 0 anti-clockwise
     */
    private static int winding(Point2d a, Point2d b, Point2d c) {
        return (int) Math.signum((b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x));
    }
}
