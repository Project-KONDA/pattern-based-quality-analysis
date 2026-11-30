package qualitypatternmodel.newservlets.patterns.mand;

import qualitypatternmodel.exceptions.InvalidityException;
import qualitypatternmodel.exceptions.MissingPatternContainerException;
import qualitypatternmodel.exceptions.OperatorCycleException;
import qualitypatternmodel.graphstructure.ComplexNode;
import qualitypatternmodel.graphstructure.PrimitiveNode;
import qualitypatternmodel.newservlets.initialisation.PatternConstants;
import qualitypatternmodel.newservlets.patterns.PatternClass;
import qualitypatternmodel.patternstructure.CompletePattern;
import qualitypatternmodel.patternstructure.Formula;
import qualitypatternmodel.patternstructure.LogicalOperator;
import qualitypatternmodel.patternstructure.NotCondition;
import qualitypatternmodel.patternstructure.PatternstructureFactory;
import qualitypatternmodel.patternstructure.QuantifiedCondition;

public class Mand2PropOrTextPattern extends PatternClass {

	
	public static void main(String[] args) {
		new Mand2PropOrTextPattern().testXmlPattern();
	}
	
	public Mand2PropOrTextPattern() {
		super(PatternConstants.MAND2PROPORTEXT_ID,
				PatternConstants.MAND2PROPORTEXT_NAME, 
				PatternConstants.MAND2PROPORTEXT_DESCR, 
				true, true, true, true);
	}

	@Override
	public CompletePattern getPattern() throws InvalidityException, OperatorCycleException, MissingPatternContainerException {
		PatternstructureFactory factory = PatternstructureFactory.eINSTANCE;
		CompletePattern pattern = factory.createCompletePattern();
		ComplexNode main = pattern.getGraph().getReturnNodes().get(0).makeComplex();
		main.setName("element");

		NotCondition not = factory.createNotCondition();
		pattern.setCondition(not);
		// Each <date> has either <not Before> and <not After> or text.
		// <=> Search for date - NOT ((A and B)) or (text))

		Formula formula = factory.createFormula();
		formula.setOperator(LogicalOperator.OR);
		not.setCondition(formula);

		QuantifiedCondition qc1 = factory.createQuantifiedCondition();
		formula.setCondition1(qc1);
		QuantifiedCondition qc2 = factory.createQuantifiedCondition();
		formula.setCondition2(qc2);

		PrimitiveNode n1a = main.addOutgoing(qc1.getGraph()).getTarget().makePrimitive();
		PrimitiveNode n1b = main.addOutgoing(qc1.getGraph()).getTarget().makePrimitive();
		PrimitiveNode n2 = main.addOutgoing(qc2.getGraph()).getTarget().makePrimitive();

		n1a.setName("property A");
		n1b.setName("property B");
		n2.setName("property C");

		return pattern;
	}

	// _____ LANGUAGE SPECIFIC OPTIONS _____

}
