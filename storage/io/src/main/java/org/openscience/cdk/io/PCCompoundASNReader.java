/* Copyright (C) 2006-2007  Egon Willighagen <egonw@users.sf.net>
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
package org.openscience.cdk.io;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.util.HashMap;
import java.util.Map;

import org.openscience.cdk.CDKConstants;
import org.openscience.cdk.exception.CDKException;
import org.openscience.cdk.interfaces.IAtom;
import org.openscience.cdk.interfaces.IAtomContainer;
import org.openscience.cdk.interfaces.IAtomContainerSet;
import org.openscience.cdk.interfaces.IBond;
import org.openscience.cdk.interfaces.IChemFile;
import org.openscience.cdk.interfaces.IChemModel;
import org.openscience.cdk.interfaces.IChemObject;
import org.openscience.cdk.interfaces.IChemObjectBuilder;
import org.openscience.cdk.interfaces.IChemSequence;
import org.openscience.cdk.io.formats.IResourceFormat;
import org.openscience.cdk.io.formats.PubChemASNFormat;
import org.openscience.cdk.tools.ILoggingTool;
import org.openscience.cdk.tools.LoggingToolFactory;

/**
 * Reads an object from ASN formated input for PubChem Compound entries. The following
 * bits are supported: atoms.aid, atoms.element, bonds.aid1, bonds.aid2. Additionally,
 * it extracts the InChI and canonical SMILES properties.
 * Each member of a {@code PC-Compounds} sequence is read as a separate molecule.
 *
 * @cdk.iooptions
 *
 * @cdk.keyword file format, PubChem Compound ASN
 */
public class PCCompoundASNReader extends DefaultChemObjectReader {

    private BufferedReader      input;
    private static final ILoggingTool logger   = LoggingToolFactory.createLoggingTool(PCCompoundASNReader.class);

    IAtomContainer              molecule = null;
    Map<String, IAtom>          atomIDs  = null;

    /**
     * Construct a new reader from a Reader type object.
     *
     * @param input reader from which input is read
     */
    public PCCompoundASNReader(Reader input) {
        this.input = new BufferedReader(input);
    }

    public PCCompoundASNReader(InputStream input) {
        this(new InputStreamReader(input));
    }

    public PCCompoundASNReader() {
        this(new StringReader(""));
    }

    @Override
    public IResourceFormat getFormat() {
        return PubChemASNFormat.getInstance();
    }

    @Override
    public void setReader(Reader input) throws CDKException {
        if (input instanceof BufferedReader) {
            this.input = (BufferedReader) input;
        } else {
            this.input = new BufferedReader(input);
        }
    }

    @Override
    public void setReader(InputStream input) throws CDKException {
        setReader(new InputStreamReader(input));
    }

    @Override
    public boolean accepts(Class<? extends IChemObject> classObject) {
        if (IChemFile.class.equals(classObject)) return true;
        Class<?>[] interfaces = classObject.getInterfaces();
        for (Class<?> anInterface : interfaces) {
            if (IChemFile.class.equals(anInterface)) return true;
        }
        Class superClass = classObject.getSuperclass();
        if (superClass != null) return this.accepts(superClass);
        return false;
    }

    @Override
    public <T extends IChemObject> T read(T object) throws CDKException {
        if (object instanceof IChemFile) {
            try {
                return (T) readChemFile((IChemFile) object);
            } catch (IOException e) {
                throw new CDKException("An IO Exception occurred while reading the file.", e);
            } catch (CDKException e) {
                throw e;
            } catch (Exception e) {
                throw new CDKException("An error occurred.", e);
            }
        } else {
            throw new CDKException("Only supported is reading of ChemFile objects.");
        }
    }

    @Override
    public void close() throws IOException {
        input.close();
    }

    // private procedures

    private IChemFile readChemFile(IChemFile file) throws Exception {
        IChemObjectBuilder builder = file.getBuilder();
        IChemSequence chemSequence = builder.newInstance(IChemSequence.class);
        IChemModel chemModel = builder.newInstance(IChemModel.class);
        IAtomContainerSet moleculeSet = builder.newInstance(IAtomContainerSet.class);

        String line = input.readLine();
        boolean ready = input.ready();
        while (ready && line != null && line.indexOf('{') == -1) {
            logger.warn("Skipping non-block: " + line);
            line = input.readLine();
            ready = input.ready();
        }
        if (line != null && "PC-Compounds ::=".equals(getCommand(line))) {
            processCompounds(line.substring(line.indexOf('{') + 1), builder, moleculeSet);
        } else {
            moleculeSet.addAtomContainer(processCompound(builder, ready ? line : null));
        }
        chemModel.setMoleculeSet(moleculeSet);
        chemSequence.addChemModel(chemModel);
        file.addChemSequence(chemSequence);
        return file;
    }

    private IAtomContainer processCompound(IChemObjectBuilder builder, String line) throws Exception {
        molecule = builder.newInstance(IAtomContainer.class);
        atomIDs = new HashMap<>();
        while (line != null) {
            if (line.indexOf('{') != -1) {
                processBlock(line);
            } else {
                logger.warn("Skipping non-block: " + line);
            }
            line = input.readLine();
            if (!input.ready())
                break;
        }
        return molecule;
    }

    private void processCompounds(String line, IChemObjectBuilder builder, IAtomContainerSet moleculeSet) throws Exception {
        while (line != null) {
            line = line.trim();
            if (line.startsWith(",")) {
                line = line.substring(1).trim();
            }
            if (line.startsWith("}")) {
                return;
            }
            if (!line.startsWith("{")) {
                line = input.readLine();
                continue;
            }

            // A field parser may stop inside an unsupported field. Bound it to this member.
            StringBuilder body = new StringBuilder();
            line = readMemberBody(line.substring(1), body);
            try (PCCompoundASNReader member = new PCCompoundASNReader(new StringReader(body.toString().trim()))) {
                moleculeSet.addAtomContainer(member.processCompound(builder, member.input.readLine()));
            }
        }
    }

    private String readMemberBody(String line, StringBuilder body) throws IOException {
        int depth = 1;
        boolean quoted = false;
        while (line != null) {
            for (int i = 0; i < line.length(); i++) {
                char ch = line.charAt(i);
                if (ch == '"') {
                    quoted = !quoted;
                } else if (!quoted && ch == '{') {
                    depth++;
                } else if (!quoted && ch == '}') {
                    depth--;
                    if (depth == 0) {
                        body.append(line, 0, i);
                        return line.substring(i + 1);
                    }
                }
            }
            body.append(line).append('\n');
            line = input.readLine();
        }
        return null;
    }

    private void processBlock(String line) throws Exception {
        String command = getCommand(line);
        if (command == null)
            return;
        if (command.equals("atoms")) {
            // parse frame by frame
            logger.debug("ASN atoms found");
            processAtomBlock();
        } else if (command.equals("bonds")) {
            // ok, that fine
            logger.debug("ASN bonds found");
            processBondBlock();
        } else if (command.equals("props")) {
            // ok, that fine
            logger.debug("ASN props found");
            processPropsBlock();
        } else if (command.equals("PC-Compound ::=")) {
            // ok, that fine
            logger.debug("ASN PC-Compound found");
        } else {
            logger.warn("Skipping block: " + command);
            skipBlock();
        }
    }

    private void processPropsBlock() throws Exception {
        String line = input.readLine();
        while (input.ready() && line != null) {
            if (line.indexOf('{') != -1) {
                processPropsBlockBlock();
            } else if (line.indexOf('}') != -1) {
                return;
            } else {
                logger.warn("Skipping non-block: " + line);
            }
            line = input.readLine();
        }
    }

    private void processPropsBlockBlock() throws Exception {
        String line = input.readLine();
        URN urn = null;
        while (input.ready() && line != null) {
            if (line.contains("urn")) {
                urn = extractURN();
            } else if (line.contains("value")) {
                logger.debug("Found a prop value line: " + line);
                if (line.contains(" sval") && urn != null) {
                    logger.debug("Label: " + urn.label);
                    logger.debug("Name: " + urn.name);
                    if ("InChI".equals(urn.label)) {
                        String value = getQuotedValue(line.substring(line.indexOf("value sval") + 10));
                        molecule.setProperty(CDKConstants.INCHI, value);
                    } else if ("SMILES".equals(urn.label) && "Canonical".equals(urn.name)) {
                        String value = getQuotedValue(line.substring(line.indexOf("value sval") + 10));
                        molecule.setProperty(CDKConstants.SMILES, value);
                    }
                }
            } else if (line.indexOf('}') != -1) {
                return;
            } else {
                logger.warn("Skipping non-block: " + line);
            }
            line = input.readLine();
        }
    }

    private URN extractURN() throws Exception {
        URN urn = new URN();
        String line = input.readLine();
        while (input.ready() && line != null) {
            if (line.contains("name")) {
                urn.name = getQuotedValue(line.substring(line.indexOf("name") + 4));
            } else if (line.contains("label")) {
                urn.label = getQuotedValue(line.substring(line.indexOf("label") + 4));
            } else if (line.indexOf('}') != -1 && line.indexOf('\"') == -1) {
                // ok, don't return if it also has a "
                return urn;
            } else {
                logger.warn("Ignoring URN statement: " + line);
            }
            line = input.readLine();
        }
        return urn;
    }

    private void processAtomBlock() throws Exception {
        String line = input.readLine();
        while (input.ready() && line != null) {
            if (line.indexOf('{') != -1) {
                processAtomBlockBlock(line);
            } else if (line.indexOf('}') != -1) {
                return;
            } else {
                logger.warn("Skipping non-block: " + line);
            }
            line = input.readLine();
        }
    }

    private void processBondBlock() throws Exception {
        String line = input.readLine();
        while (input.ready() && line != null) {
            if (line.indexOf('{') != -1) {
                processBondBlockBlock(line);
            } else if (line.indexOf('}') != -1) {
                return;
            } else {
                logger.warn("Skipping non-block: " + line);
            }
            line = input.readLine();
        }
    }

    private IAtom getAtom(int i) {
        if (molecule.getAtomCount() <= i) {
            molecule.addAtom(molecule.getBuilder().newInstance(IAtom.class));
        }
        return molecule.getAtom(i);
    }

    private IBond getBond(int i) {
        if (molecule.getBondCount() <= i) {
            molecule.addBond(molecule.getBuilder().newInstance(IBond.class));
        }
        return molecule.getBond(i);
    }

    private void processAtomBlockBlock(String line) throws Exception {
        String command = getCommand(line);
        if (command == null)
            return;
        if (command.equals("aid")) {
            // assume this is the first block in the atom block
            logger.debug("ASN atoms aid found");
            processAtomAIDs();
        } else if (command.equals("element")) {
            // assume this is the first block in the atom block
            logger.debug("ASN atoms element found");
            processAtomElements();
        } else if (command.equals("charge")) {
            // assume this is the first block in the atom block
            logger.debug("ASN atoms element found");
            processCharges();
        } else {
            logger.warn("Skipping atom block block: " + command);
            skipBlock();
        }
    }

    private void processBondBlockBlock(String line) throws Exception {
        String command = getCommand(line);
        if (command == null)
            return;
        if (command.equals("aid1")) {
            // assume this is the first block in the atom block
            logger.debug("ASN bonds aid1 found");
            processBondAtomIDs(0);
        } else if (command.equals("aid2")) {
            // assume this is the first block in the atom block
            logger.debug("ASN bonds aid2 found");
            processBondAtomIDs(1);
        } else if (command.equals("order")) {
            // assume this is the first block in the atom block
            logger.debug("ASN bonds aid2 found");
            processBondOrders();
        } else {
            logger.warn("Skipping atom block block: " + command);
            skipBlock();
        }
    }

    private void processAtomAIDs() throws Exception {
        String line = input.readLine();
        int atomIndex = 0;
        while (input.ready() && line != null) {
            if (line.indexOf('}') != -1) {
                // done
                return;
            } else {
                //        		logger.debug("Found an atom ID: " + line);
                //        		logger.debug("  index: " + atomIndex);
                IAtom atom = getAtom(atomIndex);
                String id = getValue(line);
                atom.setID(id);
                atomIDs.put(id, atom);
                atomIndex++;
            }
            line = input.readLine();
        }
    }

    private void processBondAtomIDs(int pos) throws Exception {
        String line = input.readLine();
        int bondIndex = 0;
        while (input.ready() && line != null) {
            if (line.indexOf('}') != -1) {
                // done
                return;
            } else {
                //        		logger.debug("Found an atom ID: " + line);
                //        		logger.debug("  index: " + atomIndex);
                IBond bond = getBond(bondIndex);
                String id = getValue(line);
                IAtom atom = atomIDs.get(id);
                if (atom == null) {
                    throw new CDKException("File is corrupt: atom ID does not exist " + id);
                }
                bond.setAtom(atom, pos);
                bondIndex++;
            }
            line = input.readLine();
        }
    }

    private void processBondOrders() throws Exception {

        Map<String,IBond.Order> map = new HashMap<>();
        map.put("single", IBond.Order.SINGLE);
        map.put("double", IBond.Order.DOUBLE);
        map.put("triple", IBond.Order.TRIPLE);

        String line = input.readLine();
        int bondIndex = 0;
        while (input.ready() && line != null) {
            if (line.indexOf('}') != -1) {
                break;
            } else {
                IBond bond = getBond(bondIndex);
                String order = getValue(line);
                bond.setOrder(map.get(order));
                bondIndex++;
            }
            line = input.readLine();
        }
    }

    private void processAtomElements() throws Exception {
        String line = input.readLine();
        int atomIndex = 0;
        while (input.ready() && line != null) {
            if (line.indexOf('}') != -1) {
                // done
                return;
            } else {
                //        		logger.debug("Found symbol: " + toSymbol(getValue(line)));
                //        		logger.debug("  index: " + atomIndex);
                IAtom atom = getAtom(atomIndex);
                atom.setSymbol(toSymbol(getValue(line)));
                atomIndex++;
            }
            line = input.readLine();
        }
    }

    private void processCharges() throws Exception {
        String line = input.readLine();
        int atomIndex = 0;
        int depth = 1;
        while (input.ready() && line != null) {
            if (line.indexOf('{') != -1) {
                ++depth;
            } else if (line.indexOf('}') != -1) {
                if (--depth == 0)
                    break;
            } else {
                String[] parts = line.trim().split(" ");
                if ("aid".equals(parts[0])) {
                    atomIndex = Integer.parseInt(getValue(parts[1]));
                } else if ("value".equals(parts[0])) {
                    int q = Integer.parseInt(getValue(parts[1]));
                    if (atomIndex >= 0)
                        molecule.getAtom(atomIndex-1).setFormalCharge(q);
                    atomIndex = -1;
                } else {
                    throw new IllegalStateException(line);
                }
            }
            line = input.readLine();
        }
    }

    private String toSymbol(String value) {
        if (value.length() == 1) return value.toUpperCase();
        return value.substring(0, 1).toUpperCase() + value.substring(1);
    }

    private void skipBlock() throws IOException {
        String line = input.readLine();
        int openBrackets = 0;
        while (line != null) {
            //    		logger.debug("SkipBlock: line=" + line);
            if (line.indexOf('{') != -1) {
                openBrackets++;
            }
            //    		logger.debug(" #open brackets: " + openBrackets);
            if (line.indexOf('}') != -1) {
                if (openBrackets == 0) return;
                openBrackets--;
            }
            line = input.readLine();
        }
    }

    private String getCommand(String line) {
        StringBuilder buffer = new StringBuilder();
        int i = 0;
        boolean foundBracket = false;
        while (i < line.length() && !foundBracket) {
            char currentChar = line.charAt(i);
            if (currentChar == '{') {
                foundBracket = true;
            } else {
                buffer.append(currentChar);
            }
            i++;
        }
        return foundBracket ? buffer.toString().trim() : null;
    }

    private String getValue(String line) {
        StringBuilder buffer = new StringBuilder();
        int i = 0;
        boolean foundComma = false;
        boolean preWS = true;
        while (i < line.length() && !foundComma) {
            char currentChar = line.charAt(i);
            if (Character.isWhitespace(currentChar)) {
                if (!preWS) buffer.append(currentChar);
            } else if (currentChar == ',') {
                foundComma = true;
            } else {
                buffer.append(currentChar);
                preWS = false;
            }
            i++;
        }
        return buffer.toString();
    }

    private String getQuotedValue(String line) throws Exception {
        StringBuilder buffer = new StringBuilder();
        int i = 0;
        //    	logger.debug("QV line: " + line);
        boolean startQuoteFound = false;
        while (line != null) {
            while (i < line.length()) {
                char currentChar = line.charAt(i);
                if (currentChar == '"') {
                    if (startQuoteFound) {
                        return buffer.toString();
                    } else {
                        startQuoteFound = true;
                    }
                } else if (startQuoteFound) {
                    buffer.append(currentChar);
                }
                i++;
            }
            line = input.readLine();
            i = 0;
        }
        return null;
    }

    class URN {

        String name  = null;
        String label = null;
    }
}
