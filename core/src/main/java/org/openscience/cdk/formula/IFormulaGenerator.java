package org.openscience.cdk.formula;

import org.openscience.cdk.api.IMolecularFormula;
import org.openscience.cdk.api.IMolecularFormulaSet;

interface IFormulaGenerator {
    IMolecularFormula getNextFormula();
    IMolecularFormulaSet getAllFormulas();
    double getFinishedPercentage();
    void cancel();
}
