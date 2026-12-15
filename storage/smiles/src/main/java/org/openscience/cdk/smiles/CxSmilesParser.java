/*
 * Copyright (c) 2016 John May <jwmay@users.sf.net>
 *
 * Contact: cdk-devel@lists.sourceforge.net
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation; either version 2.1 of the License, or (at
 * your option) any later version. All we ask is that proper credit is given
 * for our work, which includes - but is not limited to - adding the above
 * copyright notice to the beginning of your source code files, and to any
 * copyright notice that you may distribute with programs based on this work.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 U
 */

package org.openscience.cdk.smiles;

import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IStereoElement;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Parse CXSMILES (ChemAxon Extended SMILES) layers. The layers are suffixed after the SMILES but before the title
 * and encode a large number of the features. CXSMILES was not intended for outside consumption so has some quirks
 * but does provide some useful features. This parser handles a subset of the grammar:
 * <br>
 * <pre>
 * - Atom Labels
 * - Atom Values
 * - Atom Coordinates
 * - Positional Variations
 * - Polymer Sgroups
 * - Atom Radicals
 * - Fragment grouping
 * </pre>
 * The following properties are ignored
 * <pre>
 * - cis/trans specification
 * - relative stereochemistry
 * </pre>
 */
final class CxSmilesParser {

    private static final char COMMA_SEPARATOR = ',';
    private static final char DOT_SEPARATOR   = '.';

    private CxSmilesParser() {
    }

    /**
     * Process atom labels from extended SMILES in a char iter.
     *
     * @param iter char iteration
     * @param dest destination of labels (atomidx->label)
     * @return parse success/failure
     */
    private static boolean processAtomLabels(final CharIter iter, final Map<Integer, String> dest) {
        int atomIdx = 0;
        while (iter.hasNext()) {

            // fast forward through empty labels
            while (iter.nextIf(';'))
                atomIdx++;

            char c = iter.next();
            if (c == '$') {
                iter.nextIf(','); // optional
                // end of atom label
                return true;
            } else {
                iter.pos--; // push back
                int beg = iter.pos;
                int rollback;
                while (iter.hasNext()) {

                    // We ignore the '_' if '_R'
                    if (iter.pos == beg && iter.nextIf("_R")) {
                        ++beg;
                    }

                    // correct step over of escaped label
                    if (iter.curr() == '&') {
                        rollback = iter.pos;
                        if (iter.nextIf('&') && iter.nextIf('#') && iter.nextIfDigit()) {
                            while (iter.nextIfDigit()){} // more digits
                            if (iter.nextIf(';'))
                                continue; // consumed a complete &#NN; escape
                        }
                        // not an escape: keep '&' as a literal character and move on
                        iter.pos = rollback + 1;
                    }
                    else if (iter.curr() == ';')
                        break;
                    else if (iter.curr() == '$')
                        break;
                    else
                        iter.next();
                }
                dest.put(atomIdx, unescape(iter.substr(beg, iter.pos)));
                atomIdx++;
                if (iter.nextIf('$')) {
                    iter.nextIf(','); // optional
                    return true;
                }
                if (!iter.nextIf(';'))
                    return false;
            }
        }
        return false;
    }

    private static double readDouble(CharIter iter) {
        int sign = +1;
        if (iter.nextIf('-'))
            sign = -1;
        else if (iter.nextIf('+'))
            sign = +1;
        double intPart;
        double fracPart = 0;
        int divisor = 1;

        intPart = processUnsignedInt(iter);
        if (intPart < 0) intPart = 0;
        iter.nextIf('.');

        char c;
        while (iter.hasNext() && isDigit(c = iter.curr())) {
            fracPart *= 10;
            fracPart += c - '0';
            divisor *= 10;
            iter.next();
        }

        return sign * (intPart + (fracPart / divisor));
    }

    /**
     * Coordinates are written between parenthesis. The z-coord may be omitted '(0,1,),(2,3,)'.
     * @param iter input characters, iterator is progressed by this method
     * @param state output CXSMILES state
     * @return parse was a success (or not)
     */
    private static boolean processCoords(CharIter iter, CxSmilesState state) {
        if (state.atomCoords == null)
            state.atomCoords = new ArrayList<>();
        while (iter.hasNext()) {

            // end of coordinate list
            if (iter.curr() == ')') {
                iter.next();
                iter.nextIf(','); // optional
                return true;
            }

            if (iter.nextIf(';')) {
                state.atomCoords.add(null);
            } else {
                double x = readDouble(iter);
                if (!iter.nextIf(','))
                    return false;
                double y = readDouble(iter);
                if (!iter.nextIf(','))
                    return false;
                double z = readDouble(iter);
                iter.nextIf(';');

                state.coordFlag = state.coordFlag || z != 0;
                state.atomCoords.add(new double[]{x, y, z});
            }
        }
        return false;
    }

    /**
     * Fragment grouping defines disconnected components that should be considered part of a single molecule (i.e.
     * Salts). Examples include NaH, AlCl3, Cs2CO3, HATU, etc.
     *
     * @param iter input characters, iterator is progressed by this method
     * @param state output CXSMILES state
     * @return parse was a success (or not)
     */
    private static boolean processFragmentGrouping(final CharIter iter, final CxSmilesState state) {
        if (state.fragGroups == null)
            state.fragGroups = new ArrayList<>();
        List<Integer> dest = new ArrayList<>();
        while (iter.hasNext()) {
            dest.clear();
            if (!processIntList(iter, DOT_SEPARATOR, dest))
                return false;
            iter.nextIf(COMMA_SEPARATOR);
            if (dest.isEmpty())
                return true;
            state.fragGroups.add(new ArrayList<>(dest));
        }
        return false;
    }

    /**
     * Sgroup polymers in CXSMILES can be variable length so may be terminated either with the next group
     * or the end of the CXSMILES.
     *
     * @param c character
     * @return character an delimit an Sgroup
     */
    private static boolean isSgroupDelim(char c) {
        return c == ':' || c == ',' || c == '|';
    }

    private static boolean processDataSgroups(CharIter iter, CxSmilesState state) {

        if (state.mysgroups == null)
            state.mysgroups = new ArrayList<>(4);

        final List<Integer> atomset = new ArrayList<>();
        if (!processIntList(iter, COMMA_SEPARATOR, atomset))
            return false;

        if (!iter.nextIf(':'))
            return false;
        int beg = iter.pos;
        while (iter.hasNext() && !isSgroupDelim(iter.curr()))
            iter.next();
        String field = unescape(iter.substr(beg, iter.pos));

        // cdk.Arrow => cdk:Arrow to align with CDKConstants, ':' needs encoding
        // in CXSMILES
        if (field.startsWith("cdk."))
            field = field.replace("cdk.", "cdk:");

        if (!iter.nextIf(':'))
            return false;
        beg = iter.pos;
        while (iter.hasNext() && !isSgroupDelim(iter.curr()))
            iter.next();
        final String value = unescape(iter.substr(beg, iter.pos));

        if (!iter.nextIf(':')) {
            state.mysgroups.add(new CxSmilesState.CxDataSgroup(atomset, field, value, "", "", ""));
            return true;
        }

        beg = iter.pos;
        while (iter.hasNext() && !isSgroupDelim(iter.curr()))
            iter.next();
        final String operator = unescape(iter.substr(beg, iter.pos));

        if (!iter.nextIf(':')) {
            state.mysgroups.add(new CxSmilesState.CxDataSgroup(atomset, field, value, operator, "", ""));
            return true;
        }

        beg = iter.pos;
        while (iter.hasNext() && !isSgroupDelim(iter.curr()))
            iter.next();
        final String unit = unescape(iter.substr(beg, iter.pos));

        if (!iter.nextIf(':')) {
            state.mysgroups.add(new CxSmilesState.CxDataSgroup(atomset, field, value, operator, unit, ""));
            return true;
        }

        beg = iter.pos;
        while (iter.hasNext() && !isSgroupDelim(iter.curr()))
            iter.next();
        final String tag = unescape(iter.substr(beg, iter.pos));

        // Skip the optional data Sgroup coordinates.
        if (iter.nextIf(':') && iter.nextIf('(')) {
            while (iter.hasNext() && iter.curr() != ')' && iter.curr() != '|')
                iter.next();
            if (!iter.nextIf(')'))
                return false;
        }
        if (!iter.hasNext() || (iter.curr() != ',' && iter.curr() != '|'))
            return false;

        state.mysgroups.add(new CxSmilesState.CxDataSgroup(atomset, field, value, operator, unit, tag));

        return true;
    }

    /**
     * Polymer Sgroups describe variations of repeating units. Only the atoms and not crossing bonds are written.
     *
     * @param iter input characters, iterator is progressed by this method
     * @param state output CXSMILES state
     * @return parse was a success (or not)
     */
    private static boolean processPolymerSgroups(CharIter iter, CxSmilesState state) {
        if (state.mysgroups == null)
            state.mysgroups = new ArrayList<>();
        int beg = iter.pos;
        while (iter.hasNext() && !isSgroupDelim(iter.curr()))
            iter.next();
        final String keyword = iter.substr(beg, iter.pos);
        if (!iter.nextIf(':'))
            return false;
        final List<Integer> atomset = new ArrayList<>();
        if (!processIntList(iter, COMMA_SEPARATOR, atomset))
            return false;


        String subscript = "n";
        String supscript = "";

        if (!iter.nextIf(':')) {
            state.mysgroups.add(new CxSmilesState.CxPolymerSgroup(keyword, atomset, subscript, supscript));
            return true;
        }

        // "If the subscript equals the keyword of the Sgroup this field can be empty", ergo
        // if omitted it equals the keyword
        beg = iter.pos;
        while (iter.hasNext() && !isSgroupDelim(iter.curr()))
            iter.next();

        subscript = unescape(iter.substr(beg, iter.pos));
        if (subscript.isEmpty())
            subscript = keyword;

        // "In the superscript only connectivity and flip information is allowed.", default
        // appears to be "eu" either/unspecified for SRU
        if (!iter.nextIf(':')) {
            state.mysgroups.add(new CxSmilesState.CxPolymerSgroup(keyword, atomset, subscript, supscript));
            return true;
        }

        beg = iter.pos;
        while (iter.hasNext() && !isSgroupDelim(iter.curr()))
            iter.next();
        supscript = unescape(iter.substr(beg, iter.pos));
        while (iter.nextIf(':')) {
            // Skip empty optional crossing bond and bracket fields.
        }
        if (iter.hasNext() && (iter.nextIf(',') || iter.curr() == '|')) {
            state.mysgroups.add(new CxSmilesState.CxPolymerSgroup(keyword, atomset, subscript, supscript));
            return true;
        }
        // not supported: crossing bond info (difficult to work out from doc) and bracket orientation

        return false;
    }

    private static boolean processIntListMap(Map<Integer,List<Integer>> map, CharIter iter) {
        while (iter.hasNext()) {
            if (isDigit(iter.curr())) {
                final int beg = processUnsignedInt(iter);
                if (!iter.nextIf(':'))
                    return false;
                List<Integer> endpoints = new ArrayList<>(6);
                if (!processIntList(iter, DOT_SEPARATOR, endpoints))
                    return false;
                iter.nextIf(',');
                map.put(beg, endpoints);
            } else {
                return true;
            }
        }
        return false;
    }

    /**
     * Positional variation/multi centre bonding. Describe as a begin atom and one or more end points.
     *
     * @param iter input characters, iterator is progressed by this method
     * @param state output CXSMILES state
     * @return parse was a success (or not)
     */
    private static boolean processPositionalVariation(CharIter iter, CxSmilesState state) {
        if (state.positionVar == null)
            state.positionVar = new TreeMap<>();
        return processIntListMap(state.positionVar, iter);
    }


    /**
     * Ligand ordering indicate attachments around R groups.
     * @param iter the character iterator
     * @param state the CX state
     * @return parse was a success (or not)
     */
    private static boolean processLigandOrdering(CharIter iter, CxSmilesState state) {
        if (state.ligandOrdering == null)
            state.ligandOrdering = new TreeMap<>();
        return processIntListMap(state.ligandOrdering, iter);
    }

    /**
     * Link Nodes are used for repeats in query structures.
     * @param iter the character iterator
     * @param state the state
     * @return the link node is valid or not
     */
    private static boolean processLinkNode(CharIter iter, CxSmilesState state) {
        if (state.mysgroups == null)
            state.mysgroups = new ArrayList<>();
        boolean result = false;
        while (iter.hasNext()) {
            final int aidx = processUnsignedInt(iter);
            if (aidx < 0)
                return result;
            if (!iter.nextIf(':'))
                return false;
            List<Integer> vals = new ArrayList<>(4);
            if (!processIntList(iter, DOT_SEPARATOR, vals))
                return false;
            if (vals.size() < 2)
                return false;
            int lowerBound = vals.get(0);
            int upperBound = vals.get(1);
            CxSmilesState.CxPolymerSgroup sgroup = new CxSmilesState.CxPolymerSgroup("n",
                                                                                     Collections.singletonList(aidx),
                                                                                     lowerBound + "-" + upperBound,
                                                                                     "ht");
            if (vals.size() > 2)
                sgroup.outerAtoms = vals.subList(2, vals.size());
            state.mysgroups.add(sgroup);
            result = true;

            iter.nextIf(',');
        }
        return result;
    }

    private static boolean processWedges(CharIter iter, CxSmilesState state, IBond.Display display) {
        boolean ok = false;
        while (iter.hasNext()) {
            if (isDigit(iter.curr())) {
                final int atmIdx = processUnsignedInt(iter);
                if (!iter.nextIf('.'))
                    return false;
                final int bndIdx = processUnsignedInt(iter);
                if (state.bondDisplay == null)
                    state.bondDisplay = new ArrayList<>();
                state.bondDisplay.add(new AbstractMap.SimpleImmutableEntry<>(new AbstractMap.SimpleImmutableEntry<>(atmIdx, bndIdx),
                                                                             display));
                ok = true;
                iter.nextIf(',');
            } else {
                return true;
            }
        }
        return ok;
    }

    /**
     * CXSMILES radicals.
     *
     * @param iter input characters, iterator is progressed by this method
     * @param state output CXSMILES state
     * @return parse was a success (or not)
     */
    private static boolean processRadicals(CharIter iter, CxSmilesState state) {
        if (state.atomRads == null)
            state.atomRads = new TreeMap<>();
        CxSmilesState.Radical rad;
        switch (iter.next()) {
            case '1':
                rad = CxSmilesState.Radical.Monovalent;
                break;
            case '2':
                rad = CxSmilesState.Radical.Divalent;
                break;
            case '3':
                rad = CxSmilesState.Radical.DivalentSinglet;
                break;
            case '4':
                rad = CxSmilesState.Radical.DivalentTriplet;
                break;
            case '5':
                rad = CxSmilesState.Radical.Trivalent;
                break;
            case '6':
                rad = CxSmilesState.Radical.TrivalentDoublet;
                break;
            case '7':
                rad = CxSmilesState.Radical.TrivalentQuartet;
                break;
            default:
                return false;
        }
        if (!iter.nextIf(':'))
            return false;
        List<Integer> dest = new ArrayList<>(4);
        if (!processIntList(iter, COMMA_SEPARATOR, dest))
            return false;
        for (Integer atomidx : dest)
            state.atomRads.put(atomidx, rad);
        return true;
    }

    private static boolean processCoordinateBonds(CharIter iter, Map<Integer,List<Integer>> map) {
        boolean ok = false;
        while (iter.hasNext()) {
            if (isDigit(iter.curr())) {
                final int atmIdx = processUnsignedInt(iter);
                if (!iter.nextIf('.'))
                    return false;
                final int bndIdx = processUnsignedInt(iter);
                map.computeIfAbsent(atmIdx, k -> new ArrayList<>(2)).add(bndIdx);
                ok = true;
                iter.nextIf(',');
            } else {
                return true;
            }
        }
        return ok;
    }

    /**
     * Parse an string possibly containing CXSMILES into an intermediate state
     * ({@link CxSmilesState}) representation.
     *
     * @param str input character string (SMILES title field)
     * @param state output CXSMILES state
     * @return position where CXSMILES ends (below 0 means no CXSMILES)
     */
    static int processCx(final String str, final CxSmilesState state) {

        final CharIter iter = new CharIter(str);

        if (!iter.nextIf('|'))
            return -1;

        while (iter.hasNext()) {
            switch (iter.next()) {
              case '|': // end of CX
                // consume optional separators
                if (!iter.nextIf(' ')) iter.nextIf('\t');
                return iter.pos;
              case '$': // atom labels and values
                    // dest is atom labels by default
                    Map<Integer, String> dest;

                    // check for atom values
                    if (iter.nextIf("_AV:"))
                        dest = state.atomValues = new TreeMap<>();
                    else
                        dest = state.atomLabels = new TreeMap<>();

                    if (!processAtomLabels(iter, dest))
                        return -1;
                    break;
                case '(': // coordinates
                    if (!processCoords(iter, state))
                        return -1;
                    break;
                case 'c': // cis/trans/unspec ignored
                case 't':
                    // c/t:
                    if (iter.nextIf(':')) {
                        if (!skipIntList(iter, COMMA_SEPARATOR))
                            return -1;
                    }
                    // ctu:
                    else if (iter.nextIf("tu:")) {
                        if (!skipIntList(iter, COMMA_SEPARATOR))
                            return -1;
                    }
                    break;
                case '&': // &1, &2 etc
                    if (!processStereoGrps(state, iter, IStereoElement.GRP_RAC))
                        return -1;
                    break;
                case 'o': // o1, o2 etc
                    if (!processStereoGrps(state, iter, IStereoElement.GRP_REL))
                        return -1;
                    break;
                case 'a': // abs etc
                    if (!processStereoGrps(state, iter, IStereoElement.GRP_ABS))
                        return -1;
                    break;
                case 'h': // EPAM extensions, ha: and hb: for highlighting atoms/bonds
                    if (iter.nextIf('a')) {
                      if (!processEpamIndigoHighlight(state, iter,
                                                      state.atomHighlight = new ArrayList<>()))
                        return -1;
                    } else if (iter.nextIf('b')) {
                      if (!processEpamIndigoHighlight(state, iter,
                                                      state.bongHighlight = new ArrayList<>()))
                        return -1;
                    } else
                      return -1;
                    break;

                case 'r': // relative (actually racemic) stereochemistry ignored
                    if (iter.nextIf(':')) {
                        state.racemicFrags = new ArrayList<>();
                        if (!processIntList(iter, ',', state.racemicFrags))
                            return -1;
                    } else {
                        state.racemic = true;
                        if (!iter.nextIf(',') && iter.curr() != '|')
                            return -1;
                    }
                    break;
                case 'l': // lone pairs ignored
                    if (!iter.nextIf("p:"))
                        return -1;
                    if (!skipIntMap(iter))
                        return -1;
                    break;
                case 'f': // fragment grouping
                    if (!iter.nextIf(':'))
                        return -1;
                    if (!processFragmentGrouping(iter, state))
                        return -1;
                    break;
                case 'S': // Sgroup polymers
                    if (iter.nextIf("g:")) {
                        if (!processPolymerSgroups(iter, state))
                            return -1;
                    }
                    else if (iter.nextIf("gD:")) {
                        if (!processDataSgroups(iter, state))
                            return -1;
                        if (iter.nextIf(','))
                            break;
                    }
                    else if (iter.nextIf("gH:")) {
                        if (!processSgroupsHierarchy(iter, state))
                            return -1;
                    }
                    else {
                        return -1;
                    }
                    break;
                case 'm': // positional variation
                    if (!iter.nextIf(':'))
                        return -1;
                    if (!processPositionalVariation(iter, state))
                        return -1;
                    break;
                case '^': // Radicals
                    if (!processRadicals(iter, state))
                        return -1;
                    break;
                case 'C':
                    if (!iter.nextIf(':'))
                        return -1;
                    if (!processCoordinateBonds(iter,
                                                state.coordBonds = new HashMap<>()))
                        return -1;
                    break;
                case 'H': // coordination and hydrogen bonding ignored
                    if (!iter.nextIf(':'))
                        return -1;
                    while (iter.hasNext() && isDigit(iter.curr())) {
                        if (!skipIntList(iter, DOT_SEPARATOR))
                            return -1;
                        iter.nextIf(',');
                    }
                    break;
                case 'L':
                    // LO, Ligand Ordering
                    if (iter.nextIf('O')) {
                        if (!iter.nextIf(':'))
                            return -1;
                        if (!processLigandOrdering(iter, state))
                            return -1;
                    }
                    // LN, Link Node
                    else if (iter.nextIf('N')) {
                        if (!iter.nextIf(':'))
                            return -1;
                        if (!processLinkNode(iter, state))
                            return -1;
                    } else {
                        // LP, bond connected lone pair?
                        return -1;
                    }
                    break;
                case 'w': // wedges, wD and wU
                    if (iter.nextIf('D')) {
                        if (!iter.nextIf(':'))
                            return -1;
                        if (!processWedges(iter, state, IBond.Display.WedgedHashBegin))
                            return -1;
                    }
                    else if (iter.nextIf('U')) {
                        if (!iter.nextIf(':'))
                            return -1;
                        if (!processWedges(iter, state, IBond.Display.WedgeBegin))
                            return -1;
                    }
                    break;
                case 'R': // RG R-groups
                    if (!iter.nextIf("G:"))
                        return -1;
                    if (state.rgrps == null)
                        state.rgrps = new HashMap<>();
                    if (!processRGroups(iter, state.rgrps))
                        return -1;
                    break;
                default:
                    return -1;
            }
        }

        return -1;
    }

    private static boolean processRGroups(CharIter iter, Map<String,List<String>> rgrps) {

        String lab = null;
        StringBuilder sb = new StringBuilder();

        while (iter.hasNext()) {
            if (iter.nextIf('_')) {
                sb.setLength(0);
                while (iter.hasNext() && isAlphaNum(iter.curr()))
                    sb.append(iter.next());
                lab = sb.toString();
                if (!iter.nextIf("="))
                    return false;
            } else if (iter.nextIf('{')) {
                if (lab == null)
                    return false;
                sb.setLength(0);
                int depth = 1;
                while (iter.hasNext()) {
                    char ch = iter.next();
                    if (ch == '{')  depth++;
                    else if (ch == '}') depth--;
                    if (depth == 0)
                        break;
                    sb.append(ch);
                }
                if (depth != 0)
                    return false;
                iter.nextIf(',');
                rgrps.computeIfAbsent(lab, k -> new ArrayList<>())
                     .add(sb.toString());
            } else {
                break;
            }
        }

        return !rgrps.isEmpty();
    }

    private static boolean processStereoGrps(CxSmilesState state, CharIter iter, int grp) {
        if (grp != IStereoElement.GRP_ABS) {
            int num = processUnsignedInt(iter);
            if (num < 0)
                return false; // no number found of &1, o1
            grp |= num << IStereoElement.GRP_NUM_SHIFT;
        }
        if (!iter.nextIf(':'))
            return false;
        List<Integer> idxs = new ArrayList<>();
        if (!processIntList(iter, ',', idxs))
            return false;
        if (state.stereoGrps == null)
            state.stereoGrps = new HashMap<>();
        for (Integer idx : idxs) {
            state.stereoGrps.put(idx, grp);
        }
        return true;
    }


    // An EPAM Indigo extension, ha: / hb: for atom/bond highlights
    private static boolean processEpamIndigoHighlight(CxSmilesState state, CharIter iter, List<Integer> dest) {
      if (!iter.nextIf(':'))
        return false;
      return processIntList(iter, ',',dest);
    }



    private static boolean processSgroupsHierarchy(CharIter iter, CxSmilesState state) {
        int nsgroups = 0;
        if (state.mysgroups != null)
            nsgroups += state.mysgroups.size();
        if (nsgroups == 0)
            return false; // may not be written yet
        for (;;) {
            int parent = processUnsignedInt(iter);
            if (parent < 0)
                return false;
            if (!iter.nextIf(':'))
                return false;
            List<Integer> children = new ArrayList<>();
            processIntList(iter, '.', children);
            if (parent < state.mysgroups.size()) {
                for (Integer child : children) {
                    if (child < nsgroups) {
                        state.mysgroups.get(parent).children
                            .add(state.mysgroups.get(child));
                    } else
                        return false; // missing Sgroup
                }
            } else {
                return false; // missing Sgroup
            }
            if (iter.curr() == '|')
                return true;
            if (!iter.nextIf(','))
                return false;
            if (!isDigit(iter.curr()))
                return true;
        }
    }

    private static boolean isAlphaNum(char c) {
        return ((c >= 'A') && (c <= 'Z')) ||
               ((c >= 'a') && (c <= 'z')) ||
               isDigit(c);
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static boolean skipIntList(CharIter iter, char sep) {
        while (iter.hasNext()) {
            char c = iter.curr();
            if (isDigit(c) || c == sep)
                iter.next();
            else
                return true;
        }
        // ran of end
        return false;
    }

    private static boolean skipIntMap(CharIter iter) {
        while (iter.hasNext()) {
            char c = iter.curr();
            if (isDigit(c) || c == ',' || c == ':')
                iter.next();
            else
                return true;
        }
        // ran of end
        return false;
    }

    private static int processUnsignedInt(CharIter iter) {
        if (!iter.hasNext())
            return -1;
        char c = iter.curr();
        if (!isDigit(c))
            return -1;
        int res = c - '0';
        iter.next();
        while (iter.hasNext() && isDigit(c = iter.curr())) {
            res = res * 10 + c - '0';
            iter.next();
        }
        return res;
    }

    /**
     * Process a list of unsigned integers.
     *
     * @param iter char iter
     * @param sep the separator
     * @param dest output
     * @return int-list was successfully processed
     */
    private static boolean processIntList(CharIter iter, char sep, List<Integer> dest) {
        while (iter.hasNext()) {
            char c = iter.curr();
            if (isDigit(c)) {
                int r = processUnsignedInt(iter);
                if (r < 0) return false;
                iter.nextIf(sep);
                dest.add(r);
            } else {
                return true;
            }
        }
        // ran off end
        return false;
    }

    static String unescape(String str) {
        int dst = 0;
        int src = 0;
        char[] chars = str.toCharArray();
        int len = chars.length;
        while (src < chars.length) {
            // match the pattern &#[0-9][0-9]*;
            if (src + 3 < len && chars[src] == '&' && chars[src+1] == '#' && isDigit(chars[src+2])) {
                int tmp  = src+2;
                int code = 0;
                while (tmp < len && isDigit(chars[tmp])) {
                    code *= 10;
                    code += chars[tmp] - '0';
                    tmp++;
                }
                if (tmp < len && chars[tmp] == ';') {
                    src = tmp+1;
                    chars[dst++] = (char) code;
                    continue;
                }
            }
            chars[dst++] = chars[src++];
        }
        return new String(chars, 0, dst);
    }

    /**
     * Utility for parsing a sequence of characters. The char iter allows us to pull
     * of one or more characters at a time and track where we are in the string.
     */
    private static final class CharIter {

        private final String str;
        private final int    len;
        private int pos = 0;

        CharIter(String str) {
            this.str = str;
            this.len = str.length();
        }

        /**
         * If the next character matches the provided query the iterator is progressed.
         *
         * @param c query character
         * @return iterator was moved forwards
         */
        boolean nextIf(char c) {
            if (!hasNext() || str.charAt(pos) != c)
                return false;
            pos++;
            return true;
        }

        boolean nextIfDigit() {
            if (!hasNext() || !isDigit(str.charAt(pos)))
                return false;
            pos++;
            return true;
        }

        /**
         * If the next sequence of characters matches the prefix the iterator
         * is progressed to character following the prefix.
         *
         * @param prefix prefix string
         * @return iterator was moved forwards
         */
        boolean nextIf(final String prefix) {
            boolean res;
            if (res = this.str.startsWith(prefix, pos))
                pos += prefix.length();
            return res;
        }

        /**
         * Is there more chracters to read?
         *
         * @return whether more characters are available
         */
        boolean hasNext() {
            return pos < len;
        }

        /**
         * Access the current character of the iterator.
         *
         * @return charactor
         */
        char curr() {
            return str.charAt(pos);
        }

        /**
         * Access the current character of the iterator and move
         * to the next position.
         *
         * @return charactor
         */
        char next() {
            return str.charAt(pos++);
        }

        /**
         * Access a substring from the iterator.
         *
         * @param beg begin position (inclusive)
         * @param end end position (exclusive)
         * @return substring
         */
        String substr(int beg, int end) {
            return str.substring(beg, end);
        }
    }
}
