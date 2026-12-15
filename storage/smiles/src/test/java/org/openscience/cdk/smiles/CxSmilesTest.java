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

import org.hamcrest.CoreMatchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.openscience.cdk.CDKConstants;
import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.exception.InvalidSmilesException;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IChemObjectBuilder;
import org.openscience.cdk.interfaces.IPseudoAtom;
import org.openscience.cdk.interfaces.IReaction;
import org.openscience.cdk.interfaces.IStereoElement;
import org.openscience.cdk.io.IChemObjectReader;
import org.openscience.cdk.isomorphism.matchers.RGroupQueryManipulator;
import org.openscience.cdk.renderer.selection.IChemObjectSelection;
import org.openscience.cdk.sgroup.Sgroup;
import org.openscience.cdk.sgroup.SgroupKey;
import org.openscience.cdk.sgroup.SgroupType;
import org.openscience.cdk.silent.Atom;
import org.openscience.cdk.silent.PseudoAtom;
import org.openscience.cdk.silent.SilentChemObjectBuilder;
import org.openscience.cdk.stereo.Atropisomeric;

import javax.vecmath.Point2d;
import javax.vecmath.Point3d;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CxSmilesTest {

    private final SmilesParser smipar = new SmilesParser(SilentChemObjectBuilder.getInstance());

    @Test
    void fragmentGroupingReactants() throws InvalidSmilesException {
        IReaction reaction = smipar.parseReactionSmiles("CC1=NC2=C(O)C=CC=C2C=C1.CC(Cl)=O.[Al+3].[Cl-].[Cl-].[Cl-]>[O-][N+](=O)C1=CC=CC=C1>CC(=O)C1=C2C=CC(C)=NC2=C(O)C=C1 |f:2.3.4.5|");
        assertThat(reaction.getReactantCount(), is(3));
        assertThat(reaction.getAgents().getAtomContainerCount(), is(1));
        assertThat(reaction.getProductCount(), is(1));
        assertThat(reaction.getProperty(CDKConstants.TITLE, String.class), is(""));
    }

    // grouping is invalid as we group 4 in two separate fragments
    @Test
    void fragmentGroupingInvalid() throws InvalidSmilesException {
        IReaction reaction = smipar.parseReactionSmiles("CC1=NC2=C(O)C=CC=C2C=C1.CC(Cl)=O.[Al+3].[Cl-].[Cl-].[Cl-]>[O-][N+](=O)C1=CC=CC=C1>CC(=O)C1=C2C=CC(C)=NC2=C(O)C=C1 |f:2.3.4.5,4.6|");
        assertThat(reaction.getReactantCount(), is(6));
        assertThat(reaction.getAgents().getAtomContainerCount(), is(1));
        assertThat(reaction.getProductCount(), is(1));
        assertThat(reaction.getProperty(CDKConstants.TITLE, String.class), is(""));
    }

    @Test
    void fragmentGroupingAgents() throws InvalidSmilesException {
        IReaction reaction = smipar.parseReactionSmiles("CC1=NC2=C(O)C=CC=C2C=C1.CC(Cl)=O>[Al+3].[Cl-].[Cl-].[Cl-].[O-][N+](=O)C1=CC=CC=C1>CC(=O)C1=C2C=CC(C)=NC2=C(O)C=C1 |f:2.3.4.5|");
        assertThat(reaction.getReactantCount(), is(2));
        assertThat(reaction.getAgents().getAtomContainerCount(), is(2));
        assertThat(reaction.getProductCount(), is(1));
        assertThat(reaction.getProperty(CDKConstants.TITLE, String.class), is(""));
    }

    @Test
    void emptyCXSMILES() throws InvalidSmilesException {
        IReaction reaction = smipar.parseReactionSmiles("CC1=NC2=C(O)C=CC=C2C=C1.CC(Cl)=O>[Al+3].[Cl-].[Cl-].[Cl-].[O-][N+](=O)C1=CC=CC=C1>CC(=O)C1=C2C=CC(C)=NC2=C(O)C=C1 ||");
        assertThat(reaction.getProperty(CDKConstants.TITLE, String.class), is(""));
    }

    @Test
    void fragmentGroupingProducts() throws InvalidSmilesException {
        IReaction reaction = smipar.parseReactionSmiles("CC1=NC2=C(O)C=CC=C2C=C1.CC(Cl)=O>[O-][N+](=O)C1=CC=CC=C1>CC(=O)C1=C2C=CC(C)=NC2=C(O)C=C1.[Al+3].[Cl-].[Cl-].[Cl-] |f:3.4.5.6|");
        assertThat(reaction.getReactantCount(), is(2));
        assertThat(reaction.getAgents().getAtomContainerCount(), is(1));
        assertThat(reaction.getProductCount(), is(2));
        assertThat(reaction.getProperty(CDKConstants.TITLE, String.class), is(""));
    }

    @Test
    void nonCXSMILESLayer() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("c1ccccc1 |<benzene>|");
        assertNotNull(mol);
        assertThat(mol.getTitle(), is("|<benzene>|"));
    }

    @Test
    void truncatedCXSMILES() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("c1ccccc1 |");
        assertNotNull(mol);
        assertThat(mol.getTitle(), is("|"));
    }

    @Test
    void correctTitle() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("c1ccccc1 |c:1,3,4| benzene");
        assertNotNull(mol);
        assertThat(mol.getTitle(), is("benzene"));
    }

    @Test
    void atomLabels() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("**.c1ccccc1CC |$R'$|");
        assertThat(mol.getAtom(0), is(instanceOf(IPseudoAtom.class)));
        assertThat(((IPseudoAtom) mol.getAtom(0)).getLabel(), is("R'"));
    }

    @Test
    void attachPoints() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("**.c1ccccc1CC |$;;;;;;;;;_AP1$|");
        assertThat(mol.getAtom(9), is(instanceOf(IPseudoAtom.class)));
        assertThat(((IPseudoAtom) mol.getAtom(9)).getAttachPointNum(), is(1));
    }

    @Test
    void positionalVariation() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("**.c1ccccc1CC |m:1:2.3.4.5.6.7|");
        List<Sgroup> sgroups = Sgroup.get(mol);
        assertThat(sgroups.size(), is(1));
        assertThat(sgroups.get(0).getType(), is(SgroupType.ExtMulticenter));
        assertThat(sgroups.get(0).getAtoms().size(), is(7));
        assertThat(sgroups.get(0).getBonds().size(), is(1));
    }

    @Test
    void structuralRepeatUnit() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("**.c1ccccc1CC |Sg:n:8:m:ht|");
        List<Sgroup> sgroups = Sgroup.get(mol);
        assertThat(sgroups.size(), is(1));
        assertThat(sgroups.get(0).getType(), is(SgroupType.CtabStructureRepeatUnit));
        assertThat(sgroups.get(0).getSubscript(), is("m"));
        assertThat(sgroups.get(0).getValue(SgroupKey.CtabConnectivity), CoreMatchers.<Object>is("ht"));
        assertThat(sgroups.get(0).getAtoms().size(), is(1));
        assertThat(sgroups.get(0).getBonds().size(), is(2));
    }

    @Test
    void polymerSgroupWithEmptyTrailingFields() throws InvalidSmilesException {
        for (String smiles : new String[]{"*CC* |Sg:n:1:n:ht|", "*CC* |Sg:n:1:n:ht:::|"}) {
            IAtomContainer mol = smipar.parseSmiles(smiles);
            List<Sgroup> sgroups = Sgroup.get(mol);
            assertEquals(1, sgroups.size(), smiles);
            Sgroup sgroup = sgroups.get(0);
            assertEquals(SgroupType.CtabStructureRepeatUnit, sgroup.getType());
            assertThat(sgroup.getAtoms(), containsInAnyOrder(mol.getAtom(1)));
            assertEquals("n", sgroup.getSubscript());
            assertEquals("ht", sgroup.getValue(SgroupKey.CtabConnectivity));
        }
    }

    @Test
    void polymerSgroupWithEmptyTrailingFieldsFollowedByAtomLabel() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("*CC* |Sg:n:1:n:ht:::,$R1$|");
        assertEquals("", mol.getTitle());
        assertEquals(1, Sgroup.get(mol).size());
        assertThat(mol.getAtom(0), is(instanceOf(IPseudoAtom.class)));
        assertEquals("R1", ((IPseudoAtom) mol.getAtom(0)).getLabel());
    }

    @Test
    void markushFragment() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("**.c1ccccc1CC |m:1:2.3.4.5.6.7,Sg:n:8:m:ht,$R';;;;;;;;;_AP1$|");
        List<Sgroup> sgroups = Sgroup.get(mol);
        // P-var and F-var
        assertThat(sgroups.size(), is(2));
        // atom-labels
        assertThat(mol.getAtom(0), is(instanceOf(IPseudoAtom.class)));
        assertThat(((IPseudoAtom) mol.getAtom(0)).getLabel(), is("R'"));
        // attach-points
        assertThat(mol.getAtom(9), is(instanceOf(IPseudoAtom.class)));
        assertThat(((IPseudoAtom) mol.getAtom(9)).getAttachPointNum(), is(1));
        assertThat(mol.getTitle(), is(""));
    }

    @Test
    void atomCoordinates2D() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("CCC |(0,1,;0,2,;0,3,)|");
        assertThat(mol.getAtom(0).getPoint2d(), is(new Point2d(0, 1)));
        assertThat(mol.getAtom(1).getPoint2d(), is(new Point2d(0, 2)));
        assertThat(mol.getAtom(2).getPoint2d(), is(new Point2d(0, 3)));
    }

    @Test
    void atomCoordinates3D() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("CCC |(0,1,1;0,2,1;0,3,1)|");
        assertThat(mol.getAtom(0).getPoint3d(), is(new Point3d(0, 1, 1)));
        assertThat(mol.getAtom(1).getPoint3d(), is(new Point3d(0, 2, 1)));
        assertThat(mol.getAtom(2).getPoint3d(), is(new Point3d(0, 3, 1)));
    }

    @Test
    void cxWedgedBondsPreserveDirectionAtTheNamedAtom() throws InvalidSmilesException {
        String coords = "(1.5,1.29904,;0.75,0,;1.5,-1.29904,;"
                      + "-0.75,0,;-1.5,1.29904,;-1.5,-1.29904,)";
        IAtomContainer up = smipar.parseSmiles("C[C@@H](N)C(=O)O |" + coords + ",wU:1.0|");
        IAtomContainer down = smipar.parseSmiles("C[C@H](N)C(=O)O |" + coords + ",wD:1.0|");
        assertThat(up.getBond(0).getDisplay(), is(IBond.Display.WedgeEnd));
        assertThat(down.getBond(0).getDisplay(), is(IBond.Display.WedgedHashEnd));
    }

    @Test
    void atomValues() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("N1CN=CC1 |$_AV:HydDonor;;HydAcceptor$|");
        assertThat(mol.getAtom(0).getProperty(CDKConstants.COMMENT, String.class), is("HydDonor"));
        assertThat(mol.getAtom(2).getProperty(CDKConstants.COMMENT, String.class), is("HydAcceptor"));
    }

    @Test
    void monovalentRadical() throws Exception {
        IAtomContainer mol = smipar.parseSmiles("[N]1C=CC=C1 |c:1,3,^1:0|");
        assertThat(mol.getConnectedSingleElectronsCount(mol.getAtom(0)), is(1));
    }

    @Test
    void divalentRadical() throws Exception {
        IAtomContainer mol = smipar.parseSmiles("[C]1C2=CC=CC=C2C2=CC=CC=C12 |c:3,5,10,t:1,8,12,^3:0|");
        assertThat(mol.getConnectedSingleElectronsCount(mol.getAtom(0)), is(2));
    }

    @Test
    void genericReaction() throws Exception {
        IReaction rxn = smipar.parseReactionSmiles("C1=CC(=CC=C1)C(CC(N)=O)=O.*C>C1(=CC=CC=C1)N.C*.C1=CC(=CC=C1)C=2C=C(C3=C(N2)C=CC=C3)O.C*.C*> |$;;;;;;;;;;;;R22;;;;;;;;;;;;;;;;;;;;;;;;;;;;;R22$,f:0.1,2.3,4.5.6,m:13:0.1.2.3.4.5,21:14.15.16.17.18.19,40:23.24.25.26.27.28,42:29.30.31.32.33.34.35.36.37.38|");
    }

    @Test
    void trailingAtomLabelSemiColonAndAtomValues() throws Exception {
        IAtomContainer mol = smipar.parseSmiles("[H]C1=C([H])N2C(=O)C(=C([O-])[N+](CC3=CN=C(Cl)S3)=C2C(C)=C1[H])C1=CC(*)=CC=C1.** |$;;;;;;;;;;;;;;;;;;;;;;;;;;R;;;;RA;$,$_AV:;;;;;;;;;;;;;;;;;;;;;;;;2;;;4;5;6;;$,c:1,18,22,29,31,t:7,12,14,26,m:31:29.28.27.25.24.23|");
        List<Sgroup> sgroups = Sgroup.get(mol);
        assertThat(mol.getAtom(26), is(instanceOf(IPseudoAtom.class)));
        assertThat(mol.getAtom(30), is(instanceOf(IPseudoAtom.class)));
        assertThat(((IPseudoAtom)mol.getAtom(26)).getLabel(), is("R"));
        assertThat(((IPseudoAtom)mol.getAtom(30)).getLabel(), is("RA"));
        assertThat(mol.getAtom(24).getProperty(CDKConstants.COMMENT), CoreMatchers.<Object>is("2"));
        assertThat(mol.getAtom(27).getProperty(CDKConstants.COMMENT), CoreMatchers.<Object>is("4"));
        assertThat(mol.getAtom(28).getProperty(CDKConstants.COMMENT), CoreMatchers.<Object>is("5"));
        assertThat(mol.getAtom(29).getProperty(CDKConstants.COMMENT), CoreMatchers.<Object>is("6"));
        assertThat(sgroups.size(), is(1));
    }

    @Test
    void generateLabelledSmiles() throws CDKException {
        IAtomContainer mol = SilentChemObjectBuilder.getInstance().newAtomContainer();
        mol.addAtom(new Atom("C"));
        mol.getAtom(0).setImplicitHydrogenCount(3);
        mol.addAtom(new Atom("C"));
        mol.getAtom(1).setImplicitHydrogenCount(2);
        mol.addAtom(new PseudoAtom("R1"));
        mol.getAtom(2).setImplicitHydrogenCount(0);
        mol.addBond(0, 1, IBond.Order.SINGLE);
        mol.addBond(1, 2, IBond.Order.SINGLE);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.CxAtomLabel);
        String smi = smigen.create(mol);
        assertThat(smi, is("CC* |$;;R1$|"));
    }

    @Test
    void generateCanonLabelledSmiles() throws CDKException {
        IAtomContainer mol = SilentChemObjectBuilder.getInstance().newAtomContainer();
        mol.addAtom(new Atom("C"));
        mol.getAtom(0).setImplicitHydrogenCount(3);
        mol.addAtom(new Atom("C"));
        mol.getAtom(1).setImplicitHydrogenCount(2);
        mol.addAtom(new PseudoAtom("R1"));
        mol.getAtom(2).setImplicitHydrogenCount(0);
        mol.addBond(0, 1, IBond.Order.SINGLE);
        mol.addBond(1, 2, IBond.Order.SINGLE);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Canonical |
                                                     SmiFlavor.CxAtomLabel);
        String smi = smigen.create(mol);
        assertThat(smi, is("*CC |$R1$|"));
    }

    @Test
    void roundTripMulticenter() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("c1ccccc1.*Cl |m:6:0.1.2.3.4.5|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.UseAromaticSymbols |
                                                     SmiFlavor.CxMulticenter);
        String smi = smigen.create(mol);
        assertThat(smi, is("c1ccccc1.*Cl |m:6:0.1.2.3.4.5|"));
    }

    @Test
    void canonMulticenter() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("c1ccccc1.*Cl |m:6:0.1.2.3.4.5|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.UseAromaticSymbols |
                                                     SmiFlavor.CxMulticenter |
                                                     SmiFlavor.Canonical);
        String smi = smigen.create(mol);
        assertThat(smi, is("*Cl.c1ccccc1 |m:0:2.3.4.5.6.7|"));
    }


    @Test
    void roundTripPEGn() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("CCCOCCO |Sg:n:1,2,3::ht|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.CxPolymer);
        String smi = smigen.create(mol);
        assertThat(smi, is("CCCOCCO |Sg:n:1,2,3:n:ht|"));
    }

    @Test
    void canonPEGn() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("CCCOCCO |Sg:n:1,2,3::ht|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Canonical |
                                                     SmiFlavor.CxPolymer);
        String smi = smigen.create(mol);
        assertThat(smi, is("OCCOCCC |Sg:n:3,4,5:n:ht|"));
    }

    @Test
    void coordsEtOH() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("CCO |(,,;1,1,;2,2,)|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.CxCoordinates);
        String smi = smigen.create(mol);
        assertThat(smi, is("CCO |(,,;1,1,;2,2,)|"));
    }

    @Test
    void canonCoordsEtOH() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("CCO |(,,;1,1,;2,2,)|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Canonical |
                                                     SmiFlavor.CxCoordinates);
        String smi = smigen.create(mol);
        assertThat(smi, is("OCC |(2,2,;1,1,;,,)|"));
    }

    @Test
    void noCoordsOptEtOH() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("CCO |(,,;1,1,;2,2,)|");
        SmilesGenerator smigen = new SmilesGenerator(0);
        String smi = smigen.create(mol);
        assertThat(smi, is("CCO"));
    }

    @Test
    void noCoordsInEtOH() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("CCO");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.CxCoordinates);
        String smi = smigen.create(mol);
        assertThat(smi, is("CCO"));
    }

    @Test
    void roundTripRadicals() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("[C]1C[CH][CH]OC1 |^1:2,3,^2:0|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.CxRadical);
        String smi = smigen.create(mol);
        assertThat(smi, is("[C]1C[CH][CH]OC1 |^1:2,3,^2:0|"));
    }

    @Test
    void canonRadicals() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("[C]1C[CH][CH]OC1 |^1:2,3,^2:0|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.CxRadical |
                                                     SmiFlavor.Canonical);
        String smi = smigen.create(mol);
        assertThat(smi, is("[C]1CO[CH][CH]C1 |^1:3,4,^2:0|"));
    }

    @Test
    void roundTripReactionAtomLabelsAndFragmentGroups() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IReaction rxn = smipar.parseReactionSmiles("CC(C)c1ccccc1.ClC([*])=O>ClCCl.[Al+3].[Cl-].[Cl-].[Cl-]>CC(C)c1ccc(cc1)C([*])=O |$;;;;;;;;;;;R1;;;;;;;;;;;;;;;;;;;R1;$,f:3.4.5.6|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.CxAtomLabel |
                                                     SmiFlavor.CxFragmentGroup);
        assertThat(smigen.create(rxn),
                   is("CC(C)C1=CC=CC=C1.ClC(*)=O>ClCCl.[Al+3].[Cl-].[Cl-].[Cl-]>CC(C)C1=CC=C(C=C1)C(*)=O |f:3.4.5.6,$;;;;;;;;;;;R1;;;;;;;;;;;;;;;;;;;R1$|"));
    }

    @Test
    void canonicalReactionAtomLabelsAndFragmentGroups() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IReaction rxn1 = smipar.parseReactionSmiles("CC(C)c1ccccc1.ClC([*])=O>[Al+3].[Cl-].[Cl-].[Cl-].ClCCl>CC(C)c1ccc(cc1)C([*])=O |$;;;;;;;;;;;R1;;;;;;;;;;;;;;;;;;;R1;$,f:2.3.4.5|");
        IReaction rxn2 = smipar.parseReactionSmiles("ClC([*])=O.CC(C)c1ccccc1>[Al+3].[Cl-].[Cl-].[Cl-].ClCCl>CC(C)c1ccc(cc1)C([*])=O |$;;R1;;;;;;;;;;;;;;;;;;;;;;;;;;;;R1;$,f:2.3.5.4|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.CxAtomLabel |
                                                     SmiFlavor.CxFragmentGroup |
                                                     SmiFlavor.Canonical);
        assertThat(smigen.create(rxn1),
                   is(smigen.create(rxn2)));
    }

    @Test
    void canonAtomLabels() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("c1ccccc1O |$_AV:0;1;2;3;4;5;6$|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Canonical | SmiFlavor.CxAtomValue);
        assertThat(smigen.create(mol), is("OC=1C=CC=CC1 |$_AV:6;5;0;1;2;3;4$|"));
    }


    @Test
    void roundTripLigandOrdering() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("Cl[*](Br)I |$;_R1;;$,LO:1:0.2.3|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.CxSmiles);
        assertThat(smigen.create(mol), is("Cl*(Br)I |$;R1$,LO:1:0.2.3|"));
    }

    @Test
    void canonLigandOrdering() throws CDKException {
        IChemObjectBuilder bldr   = SilentChemObjectBuilder.getInstance();
        SmilesParser       smipar = new SmilesParser(bldr);
        IAtomContainer     mol    = smipar.parseSmiles("Cl[*](I)Br |$;_R1;;$,LO:1:0.2.3|");
        SmilesGenerator    smigen = new SmilesGenerator(SmiFlavor.Canonical | SmiFlavor.CxLigandOrder | SmiFlavor.CxAtomLabel);
        assertThat(smigen.create(mol), is("Cl*(Br)I |$;R1$,LO:1:0.3.2|"));
    }

    @Test
    void roundTripSgroupParents() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("CN1CCCCC1.CO.O |Sg:c:0,1,2,3,4,5,6::,Sg:c:7,8::,Sg:c:9::,Sg:mix:0,1,2,3,4,5,6,7,8,9::,Sg:mix:7,8,9::,SgH:3:4.0,4:2.1|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.CxSmiles);
        assertThat(smigen.create(mol), is("CN1CCCCC1.CO.O |Sg:c:0,1,2,3,4,5,6:c:,Sg:c:7,8:c:,Sg:c:9:c:,Sg:mix:0,1,2,3,4,5,6,7,8,9:mix:,Sg:mix:7,8,9:mix:,SgH:3:0.4,4:1.2|"));
    }

    @Test
    void roundTripDataSgroupValuesWithDelimiters() {
        Assertions.assertAll(() -> assertDataSgroupValueRoundTrip("a&#58;b", "a:b"),
                             () -> assertDataSgroupValueRoundTrip("a&#44;b", "a,b"));
    }

    private void assertDataSgroupValueRoundTrip(String escaped, String value) throws CDKException {
        IAtomContainer mol = smipar.parseSmiles("CCO |SgD:0:NAME:" + escaped + "|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default | SmiFlavor.CxDataSgroups);
        String smi = smigen.create(mol);
        assertThat(smi, containsString(escaped));
        IAtomContainer roundTrip = smipar.parseSmiles(smi);
        assertThat(roundTrip.getTitle(), is(""));
        List<Sgroup> sgroups = Sgroup.get(roundTrip);
        assertThat(sgroups.size(), is(1));
        assertEquals(value, sgroups.get(0).getValue(SgroupKey.Data));
    }

    @Test
    void roundTripPolymerSubscriptWithComma() throws CDKException {
        IAtomContainer mol = smipar.parseSmiles("*CC* |Sg:n:1:a&#44;b:ht|");
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default);
        String smi = smigen.create(mol);
        assertThat(smi, containsString("a&#44;b"));
        IAtomContainer roundTrip = smipar.parseSmiles(smi);
        assertThat(roundTrip.getTitle(), is(""));
        List<Sgroup> sgroups = Sgroup.get(roundTrip);
        assertThat(sgroups.size(), is(1));
        assertThat(sgroups.get(0).getSubscript(), is("a,b"));
    }

    static List<Atropisomeric> findAtropisomerStereos(IAtomContainer mol) {
        List<Atropisomeric> stereos = new ArrayList<>();
        for (IStereoElement<?,?> se : mol.stereoElements()) {
            if (se.getConfigClass() == IStereoElement.Atropisomeric)
                stereos.add((Atropisomeric)se);
        }
        return stereos;
    }


    static Atropisomeric assertSingleAtropisomer(IAtomContainer mol) {
        List<Atropisomeric> stereos = findAtropisomerStereos(mol);
        Assertions.assertEquals(1, stereos.size(), "Expected a single atropisomeric config!");
        return stereos.get(0);
    }

    @Test
    void testRdkitAtropisomers_S_Binol() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("Oc1ccc2ccccc2c1-c1c(O)ccc2ccccc12 |wU:10.10|    (S)-(−)-1,1′-Bi(2-napthol)");
        Atropisomeric at = assertSingleAtropisomer(mol);
        assertNotNull(at);
        assertEquals(IStereoElement.LEFT, at.getConfigOrder());
    }

    @Test
    void testRdkitAtropisomers_R_Binol() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("Oc1ccc2ccccc2c1-c1c(O)ccc2ccccc12 |wU:10.11|    (R)-(−)-1,1′-Bi(2-napthol)");
        Atropisomeric at = assertSingleAtropisomer(mol);
        assertNotNull(at);
        assertEquals(IStereoElement.RIGHT, at.getConfigOrder());
    }

    @Test
    void testRdkitAtropisomers_R_Binol_okay() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("Oc1ccc2ccccc2c1-c1c(O)ccc2ccccc12 |wU:10.11,wD:10.13|");
        Atropisomeric at = assertSingleAtropisomer(mol);
        assertNotNull(at);
        assertEquals(IStereoElement.RIGHT, at.getConfigOrder());
    }

    @Test
    void testRdkitAtropisomers_R_Binol_invalid() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        smipar.setMode(IChemObjectReader.Mode.DEFAULT);
        Assertions.assertThrows(InvalidSmilesException.class,
                                () -> {smipar.parseSmiles("Oc1ccc2ccccc2c1-c1c(O)ccc2ccccc12 |wU:10.11,wU:10.13|");});
        smipar.setMode(IChemObjectReader.Mode.RELAXED);
        assertSingleAtropisomer(smipar.parseSmiles("Oc1ccc2ccccc2c1-c1c(O)ccc2ccccc12 |wU:10.11,wU:10.13|"));
    }

    @Test
    void testRdkitAtropisomers_R_Binol_Alt() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("Oc1ccc2ccccc2c1-c1c(O)ccc2ccccc12 |wD:10.10|    (R)-(−)-1,1′-Bi(2-napthol)");
        Atropisomeric at = assertSingleAtropisomer(mol);
        assertNotNull(at);
        assertEquals(IStereoElement.RIGHT, at.getConfigOrder());
    }

    @Test
    void testRdkitAtropisomers_m_sotorasib() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("C=CC(=O)N1CCN(c2nc(=O)n(-c3c(C)ccnc3C(C)C)c3nc(-c4c(O)cccc4F)c(F)cc23)[C@@H](C)C1 |wU:12.23|    (m)-sotorasib");
        Atropisomeric at = assertSingleAtropisomer(mol);
        assertNotNull(at);
        assertEquals(IStereoElement.LEFT, at.getConfigOrder());
    }

    @Test
    void testRdkitAtropisomers_p_sotorasib() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("C=CC(=O)N1CCN(c2nc(=O)n(-c3c(C)ccnc3C(C)C)c3nc(-c4c(O)cccc4F)c(F)cc23)[C@@H](C)C1 |wU:12.11|    (p)-sotorasib");
        Atropisomeric at = assertSingleAtropisomer(mol);
        assertNotNull(at);
        assertEquals(IStereoElement.RIGHT, at.getConfigOrder());
    }

    @Test
    void testSimpleLinkNode() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("C1NCNC1 |LN:2:1.3|");
        SmilesGenerator sg = new SmilesGenerator(SmiFlavor.Default);
        Assertions.assertEquals("C1NCNC1 |Sg:n:2:1-3:ht|", sg.create(mol));
    }

    @Test
    void testMultipleLinkNode() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("C1NCNC1 |LN:2:1.3,3:1.4|");
        SmilesGenerator sg = new SmilesGenerator(SmiFlavor.Default);
        Assertions.assertEquals("C1NCNC1 |Sg:n:2:1-3:ht,Sg:n:3:1-4:ht|", sg.create(mol));
    }

    @Test
    void testLinkNodeAndMore() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("C1NCNC1 |LN:2:1.3,$R1$|");
        SmilesGenerator sg = new SmilesGenerator(SmiFlavor.Default);
        Assertions.assertEquals("*1NCNC1 |$R1$,Sg:n:2:1-3:ht|", sg.create(mol));
    }

    @Test
    void testLinkNodeWithAttachedAtoms() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);

        // xbonds are implied due to the ring bonds
        IAtomContainer mol = smipar.parseSmiles("C1NC(O)NC1 |LN:2:1.3|");
        SmilesGenerator sg = new SmilesGenerator(SmiFlavor.Default);
        Assertions.assertEquals("C1NC(O)NC1 |Sg:n:2,3:1-3:ht|", sg.create(mol));

        mol = smipar.parseSmiles("C1NC(O)NC1 |LN:2:1.3.1.4|");
        Assertions.assertEquals("C1NC(O)NC1 |Sg:n:2,3:1-3:ht|", sg.create(mol));
        assertThat(Sgroup.get(mol).get(0).getBonds(),
                   containsInAnyOrder(mol.getBond(mol.getAtom(2), mol.getAtom(1)),
                                      mol.getBond(mol.getAtom(2), mol.getAtom(4))));
    }

    @Test
    void linkNodeInChainWithExplicitOuterAtoms() throws CDKException {
        IAtomContainer mol = smipar.parseSmiles("CCCCC |LN:3:1.3.2.4|");
        List<Sgroup> sgroups = Sgroup.get(mol, SgroupType.CtabStructureRepeatUnit);
        assertThat(sgroups.size(), is(1));
        assertThat(sgroups.get(0).getAtoms(), containsInAnyOrder(mol.getAtom(3)));
    }

    @Test
    void testTerseSgroup() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("C1NCNC1 |Sg:n:2|");
        SmilesGenerator sg = new SmilesGenerator(SmiFlavor.Default);
        Assertions.assertEquals("C1NCNC1 |Sg:n:2:n:|", sg.create(mol));
    }


    @Test
    void testTerseSgroupDataParsingOnReactions() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IReaction rxn = smipar.parseReactionSmiles("C1=CC=CC=C1C(Br)C(=O)Cl>O=C(O)c1ccccc1O>C=1C=CC=C(C1)C(C(=O)OC=2C(=CC=CC2)C(O)=O)Br |SgD::solvent:DIPEA|");
        List<Sgroup> sgroups = Sgroup.get(rxn);
        Assertions.assertEquals(1, sgroups.size());
        Assertions.assertEquals("DIPEA", sgroups.get(0).getValue(SgroupKey.Data));
        SmilesGenerator sg = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols + SmiFlavor.CxDataSgroups);
        Assertions.assertEquals("C1=CC=CC=C1C(Br)C(=O)Cl>O=C(O)c1ccccc1O>C=1C=CC=C(C1)C(C(=O)OC=2C(=CC=CC2)C(O)=O)Br |SgD::solvent:DIPEA::|",
                                sg.create(rxn));
    }

    @Test
    void dataSgroupWithEmptyCoordinateField() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("CCO |SgD:0,1,2:MW:46.07::::|");
        assertDataSgroup(mol, "MW", "46.07");
    }

    @Test
    void dataSgroupFollowedByAtomCoordinates() throws InvalidSmilesException {
        IAtomContainer mol = smipar.parseSmiles("CCCC |SgD:3,2,1,0:name:data:like:unit:t:(-1),(0,0,;1,0,;2,0,;3,0,)|");
        assertThat(mol.getAtom(1).getPoint2d(), is(new Point2d(1, 0)));
        assertDataSgroup(mol, "name", "data");
    }

    private static void assertDataSgroup(IAtomContainer mol, String field, String value) {
        assertEquals("", mol.getTitle());
        List<Sgroup> sgroups = Sgroup.get(mol);
        assertEquals(1, sgroups.size());
        Sgroup sgroup = sgroups.get(0);
        assertEquals(SgroupType.CtabData, sgroup.getType());
        assertEquals(field, sgroup.getValue(SgroupKey.DataFieldName));
        assertEquals(value, sgroup.getValue(SgroupKey.Data));
    }


    @Test
    void testEpamHighlight() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("C1NCNC1 |ha:0,1,3,hb:2,4|");
        Assertions.assertNotNull(mol.getProperty(CDKConstants.SELECTION));
        IChemObjectSelection selection = mol.getProperty(CDKConstants.SELECTION);
        Assertions.assertEquals(3, selection.elements(IAtom.class).size());
        Assertions.assertEquals(2, selection.elements(IBond.class).size());
    }

    @Test
    void testRgroupParsingExplAttach() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IAtomContainer mol = smipar.parseSmiles("*c1ncc(*)cc1 |$R1;;;;;R2$,RG:_R1={Cl* |$;_AP1$|},{Br* |$;_AP1$|},{C(=O)(O)* |$;;;_AP1$|},_R2={O(C)* |$;;_AP1$|},{[N](#C)* |$;;_AP1$|}|");

        String actual = smigen.create(RGroupQueryManipulator.toRgroupQuery(mol));
        Assertions.assertEquals("*c1ncc(*)cc1 |$R1;;;;;R2$,RG:_R1={Cl* |$;_AP1$|},{Br* |$;_AP1$|},{C(=O)(O)* |$;;;_AP1$|},_R2={O(C)* |$;;_AP1$|},{[N](#C)* |$;;_AP1$|}|",
                                actual);
    }

    // attachment points in Rgroups can be implied, when load the structure
    // we make these explicit
    @Test
    void testRgroupParsingImplAttach() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IAtomContainer mol = smipar.parseSmiles("*c1ncc(*)cc1 |$R1;;;;;R2$,RG:_R1={Cl},{Br},{C(=O)O},_R2={OC},{N#C}|");

        String actual = smigen.create(RGroupQueryManipulator.toRgroupQuery(mol));
        Assertions.assertEquals("*c1ncc(*)cc1 |$R1;;;;;R2$,RG:_R1={Cl* |$;_AP1$|},{Br* |$;_AP1$|},{C(=O)(O)* |$;;;_AP1$|},_R2={O(C)* |$;;_AP1$|},{[N](#C)* |$;;_AP1$|}|",
                                actual);
    }

    @Test
    void testRgroupParsingImplAttachLinker() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IAtomContainer mol = smipar.parseSmiles("N*C=O |$;R1$,RG:_R1={O},{CCO}|");
        // explicit attachment as added as well as 'ligand order' (LO) annotations
        String actual = smigen.create(RGroupQueryManipulator.toRgroupQuery(mol));
        Assertions.assertEquals("N*C=O |$;R1$,LO:1:0.2,RG:_R1={O(*)* |$;_AP1;_AP2$|},{C(CO)(*)* |$;;;_AP1;_AP2$|}|",
                                actual);
    }

    @Test
    void testRgroupParsingExplAttachLinker() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IAtomContainer mol = smipar.parseSmiles("N*C=O |$;R1$,LO:1:0.2,RG:_R1={O(*)* |$;_AP1;_AP2$|},{C(CO)(*)* |$;;;_AP1;_AP2$|}|");
        // explicit attachment as added as well as 'ligand order' (LO) annotations
        String actual = smigen.create(RGroupQueryManipulator.toRgroupQuery(mol));
        Assertions.assertEquals("N*C=O |$;R1$,LO:1:0.2,RG:_R1={O(*)* |$;_AP1;_AP2$|},{C(CO)(*)* |$;;;_AP1;_AP2$|}|",
                                actual);
    }

    @Test
    void testRgroupParsingExplAttachLinker2() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IAtomContainer mol = smipar.parseSmiles("N*C=O |$;R1$,LO:1:2.0,RG:_R1={O(*)* |$;_AP1;_AP2$|},{C(CO)(*)* |$;;;_AP1;_AP2$|}|");
        // explicit attachment as added as well as 'ligand order' (LO) annotations
        String actual = smigen.create(RGroupQueryManipulator.toRgroupQuery(mol));
        Assertions.assertEquals("N*C=O |$;R1$,LO:1:2.0,RG:_R1={O(*)* |$;_AP1;_AP2$|},{C(CO)(*)* |$;;;_AP1;_AP2$|}|",
                                actual);
    }

    @Test
    void testRgroupComponentGrouping() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IAtomContainer mol = smipar.parseSmiles("*c1ncccc1 |$R1$,RG:_R1={Cl},{Br},{C(=O)*.Cl |$;;R2$,RG:_R2={OC},{N}|}|");
        // explicit attachment as added as well as 'ligand order' (LO) annotations
        String actual = smigen.create(RGroupQueryManipulator.toRgroupQuery(mol));
        Assertions.assertEquals("*c1ncccc1 |$R1$,RG:_R1={Cl* |$;_AP1$|},{Br* |$;_AP1$|},{C(=O)(*)*.Cl |$;;R2;_AP1$|},_R2={O(C)* |$;;_AP1$|},{N* |$;_AP1$|}|",
                                actual);
    }

    @Test
    void testRgroupNesting() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IAtomContainer mol = smipar.parseSmiles("*c1ncccc1 |$R1$,RG:_R1={Cl},{Br},{C(=O)* |$;;R2$,RG:_R2={OC},{N}|}|");
        // explicit attachment as added as well as 'ligand order' (LO) annotations
        String actual = smigen.create(RGroupQueryManipulator.toRgroupQuery(mol));
        Assertions.assertEquals("*c1ncccc1 |$R1$,RG:_R1={Cl* |$;_AP1$|},{Br* |$;_AP1$|},{C(=O)(*)* |$;;R2;_AP1$|},_R2={O(C)* |$;;_AP1$|},{N* |$;_AP1$|}|",
                                actual);
    }

    // in this case R2 is defined twice with different definitions, we
    // rename one of them to R3 as it is loaded
    @Test
    void testRgroupNesting2() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IAtomContainer mol = smipar.parseSmiles("*c1ncccc1 |$R1$,RG:_R1={C(=O)* |$;;R2$,RG:_R2={OC},{N}|},{C(=N)* |$;;R2$,RG:_R2={OCC},{C(F)(F)F}|}|");
        // explicit attachment as added as well as 'ligand order' (LO) annotations
        String actual = smigen.create(RGroupQueryManipulator.toRgroupQuery(mol));
        Assertions.assertEquals("*c1ncccc1 |$R1$,RG:_R1={C(=O)(*)* |$;;R2;_AP1$|},{C(=N)(*)* |$;;R3;_AP1$|},_R2={O(C)* |$;;_AP1$|},{N* |$;_AP1$|},_R3={O(CC)* |$;;;_AP1$|},{C(F)(F)(F)* |$;;;;_AP1$|}|",
                                actual);
    }

    // in this case R2 is defined twice with different definitions, we
    // rename one of them to R3 as it is loaded, and then another R3 is renamed
    // to R4
    @Test
    void testRgroupNesting3() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IAtomContainer mol = smipar.parseSmiles("*c1ncccc1 |$R1$,RG:_R1={C(=O)* |$;;R2$,RG:_R2={OC},{N}|},{C(=N)* |$;;R2$,RG:_R2={OCC},{C(F)(F)F}|},{C(=CC)* |$;;;R3$,RG:_R3={NCC},{C(F)F}|}|");
        // explicit attachment as added as well as 'ligand order' (LO) annotations
        String actual = smigen.create(RGroupQueryManipulator.toRgroupQuery(mol));
        Assertions.assertEquals("*c1ncccc1 |$R1$,RG:_R1={C(=O)(*)* |$;;R2;_AP1$|},{C(=N)(*)* |$;;R3;_AP1$|},{C(=CC)(*)* |$;;;R4;_AP1$|},_R2={O(C)* |$;;_AP1$|},{N* |$;_AP1$|},_R3={O(CC)* |$;;;_AP1$|},{C(F)(F)(F)* |$;;;;_AP1$|},_R4={N(CC)* |$;;;_AP1$|},{C(F)(F)* |$;;;_AP1$|}|",
                                actual);
    }

    @Test
    void testDativeBonds() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        Assertions.assertEquals("N[Pt][PH3]", smigen.create(smipar.parseSmiles("N[Pt]P |C:1.1|")));
        Assertions.assertEquals("[NH3][Pt]P", smigen.create(smipar.parseSmiles("N[Pt]P |C:1.0|")));
        Assertions.assertEquals("[NH3][Pt][PH3]", smigen.create(smipar.parseSmiles("N[Pt]P |C:1.0,1.1|")));
        // the semantics here don't quite match ChemAxon, they seem to ignore/overwrite the labelled hydrogen count
        Assertions.assertEquals("[NH3][Pt][PH3]", smigen.create(smipar.parseSmiles("[NH3][Pt][PH3] |C:1.0|")));
        Assertions.assertEquals("[NH3][Pt][PH3]", smigen.create(smipar.parseSmiles("[NH3][Pt][PH3] |C:1.0,1.1|")));
    }

    @Test
    void testRacemicReactionFlag() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IReaction reaction = smipar.parseReactionSmiles("C[C@H](O)CN>>C[C@H](O)CN(=O)=O |r|");
        Assertions.assertEquals("C[C@H](O)CN>>C[C@H](O)CN(=O)=O |r|",
                                smigen.create(reaction));
    }

    @Test
    void testRacAtomReactionFlags() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IReaction reaction = smipar.parseReactionSmiles("C[C@H](O)CN>>C[C@H](O)CN(=O)=O |&1:1,6|");
        Assertions.assertEquals("C[C@H](O)CN>>C[C@H](O)CN(=O)=O |r|",
                                smigen.create(reaction));
    }

    @Test
    void testRacemicReactionFlags() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        SmilesGenerator smigen = new SmilesGenerator(SmiFlavor.Default + SmiFlavor.UseAromaticSymbols);
        IReaction reaction = smipar.parseReactionSmiles("C[C@H](O)CN>>C[C@H](O)CN(=O)=O |r:0|");
        // the 'a' (absolute) is redundant because SMILES is asbolute by default, but not an issue to emit it
        Assertions.assertEquals("C[C@H](O)CN>>C[C@H](O)CN(=O)=O |&1:1,a:6|",
                                smigen.create(reaction));
    }

    // allow ';;' to define a null coordinate in CXSMILES
    @Test
    void testPartialCoordinates() throws CDKException {
        IChemObjectBuilder bldr = SilentChemObjectBuilder.getInstance();
        SmilesParser smipar = new SmilesParser(bldr);
        IAtomContainer mol = smipar.parseSmiles("C1=CC=CC=C1C(=O)O |(7.374,-7.546,;;8.708,-9.856,;10.041,-9.086,;10.041,-7.546,;8.708,-6.776,;;;)|");
        Assertions.assertEquals(9, mol.getAtomCount());
        Assertions.assertNotNull(mol.getAtom(0).getPoint2d());
        Assertions.assertNull(mol.getAtom(1).getPoint2d());
        Assertions.assertNotNull(mol.getAtom(2).getPoint2d());
        Assertions.assertNotNull(mol.getAtom(3).getPoint2d());
        Assertions.assertNull(mol.getAtom(7).getPoint2d());
        Assertions.assertNull(mol.getAtom(8).getPoint2d());
    }
}
