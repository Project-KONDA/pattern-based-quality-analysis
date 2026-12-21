package qualitypatternmodel.utility;

import java.util.List;
import java.util.Stack;

import qualitypatternmodel.exceptions.InvalidityException;
import qualitypatternmodel.patternstructure.Language;
import qualitypatternmodel.utility.xmlprocessors.XmlServletUtility;

public class RegExValidator {

	public static Boolean isValidRegex(String regex, Language lang) {
		try {
			matches( "", regex, lang);
			return true;
		} catch (InvalidityException e) {
			return false;
		}
	}

	public static String matches (String teststring, String regex, Language lang) throws InvalidityException {
		switch (lang) {
		case XML:
			String query = "matches(\'" + teststring + "\', \'" + regex + "\')";
			return XmlServletUtility.executeQuery(query).getJSONObject(0).getString(ConstantsJSON.RESULT_SNIPPET);
		case RDF:
		case NEO4J:
		default:
			System.err.println("RegEx-Validation not implemented for " + lang);
			return "";
		}
	}

	public static String findInvalidRegexReason(String regex) {
		String brackets = bracketsInvalid(regex);
		if (brackets != null)
			return brackets;
		String escape = escapeInvalid(regex);
		if (escape != null)
			return escape;
		String quantifier = quantifierInvalid(regex);
		if (quantifier != null)
			return quantifier;
//		String charclass = charclassInvalid(regex);
//		if (charclass != null)
//			return charclass;
		if(isValidRegex(regex, Language.XML))
			return null;
		return ConstantsError.REGEX_UNKNOWN;
	}

	static List<Character> open = List.of('(', '[', '{');
	static List<Character> close = List.of(')', ']', '}'); 
	private static String bracketsInvalid(String regex) {
		Stack<Character> bracketstack = new Stack<Character>();
		for (int i = 0; i<regex.length(); i++) {
			Character c = regex.charAt(i);
			// escaped
			if (c.equals('\\'))
				i++;			
			// open
			if (open.contains(c)) {
				bracketstack.push(close.get(open.indexOf(c)));
				continue;
			}
			int closeindex = close.indexOf(c);
			if (closeindex>-1) {
				if (!bracketstack.isEmpty() && c.equals(bracketstack.lastElement()))
					bracketstack.pop();
				else
					return ConstantsError.REGEX_BRACKETCLOSE + i;
			}
		}
		if (!bracketstack.isEmpty()) {
			String missing = " " + bracketstack.pop();
			while (!bracketstack.isEmpty())
				missing = missing + ", " + bracketstack.pop();
			return ConstantsError.REGEX_BRACKETMISSING + missing;
		}	
		return null;
	}

	private static final String ESCAPABLE = "nrt\\|.?*+(){}[]-^$sSdDwWiIcCpP";
	private static String escapeInvalid(String regex) {
		for (int i = 0; i<regex.length(); i++) {
			if (regex.charAt(i) == '\\') {
				if (i == regex.length() - 1) {
					return ConstantsError.REGEX_ESCAPELAST;
				}
				char next = regex.charAt(i + 1);
				boolean backReference = next >= '1' && next <= '9';
				if (!backReference && ESCAPABLE.indexOf(next) < 0) {
					return ConstantsError.REGEX_ESCAPE + i + " \\" + next;
				}
				i++; // skip the escaped character
			}
		}
		return null;
	}

	static List<String> quantifier = List.of("*", "+", "?");
	static List<String> invalidQuantifierAfter = List.of("(", "(?:","|");

	private static String quantifierInvalid(String regex) {
		for (String q: quantifier) {
			if (regex.startsWith(q))
				return ConstantsError.REGEX_QUANTIFIERSTART;
			for (String inv: invalidQuantifierAfter) {
				String part = inv + q;
				if (regex.contains(part)) {
					if (!("(?".equals(part) && regex.indexOf(part) == regex.indexOf("(?:")))
						return ConstantsError.REGEX_QUANTIFIERAFTER + "'" + part + "'";
				}
			}
					
			for (String q2 : quantifier) {
				// "?" directly after a quantifier makes it reluctant
				if (!q2.equals("?") && regex.contains(q + q2)) {
					int index = regex.indexOf(q+q2); 
					if (index > 0 && regex.charAt(index-1) != '\\')
						return ConstantsError.REGEX_QUANTIFIERDOUBLE + q + q2;
				}	
			}
			// nothing may repeat a reluctant quantifier
			if (regex.contains(q + "??")) {
				return ConstantsError.REGEX_QUANTIFIERDOUBLE + q + "??";
			}
		}
		return null;
	}

}
