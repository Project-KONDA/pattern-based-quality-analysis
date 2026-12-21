package constrainttests;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import java.util.Arrays;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import qualitypatternmodel.patternstructure.Language;
import qualitypatternmodel.utility.RegExValidator;

public class RegExValidatorTest {
	
	static Stream<Arguments> validRegexes() {
		return Arrays.stream(VALID_REGEXES).map(Arguments::of);
	}

	static Stream<Arguments> invalidRegexes() {
		return Arrays.stream(INVALID_REGEXES).map(Arguments::of);
	}

	@ParameterizedTest
	@MethodSource("validRegexes")
	void acceptsValid(String regex) {
		test(regex);
//		String res = RegExValidator.findInvalidRegexReason(regex);
//		Boolean valid = RegExValidator.isValidRegex(regex, Language.XML);
//		assertEquals(ConstantsError.REGEX_UNKNOWN, res);
	}

	@ParameterizedTest
	@MethodSource("invalidRegexes")
	void rejectsInvalid(String regex) {
		test(regex);
//		String res = RegExValidator.findInvalidRegexReason(regex);
//		assert(!RegExValidator.isValidRegex(regex, Language.XML));
//		assertNotEquals(ConstantsError.REGEX_UNKNOWN, res);
	}
	
	
	void test (String regex) {
		Boolean valid = RegExValidator.isValidRegex(regex, Language.XML);
		String res = RegExValidator.findInvalidRegexReason(regex);
		if (valid)
			assertNull(res);
		else {
			assertNotNull(res);
//			assertNotEquals(ConstantsError.REGEX_UNKNOWN, res);
		}
	}
    
    
    
    
    // INPUT VALUES
	
	static final String[] VALID_REGEXES = {
			// quantifier after a character or group
			"a*", "a+", "a?", "(ab)*", "(?:ab)+", "(,)?",
			// well-formed bounds
			"a{3}", "a{3,}", "a{2,5}", "a{2,2}", "a{02,10}", "a{1,99999999999999999999}",
			// reluctant quantifiers
			"a*?", "a+?", "a??", "a{2,5}?",
			// quantifier characters that are escaped or inside a class
			"\\*", "\\{", "\\++", "[a-z]{2}",
//			"[*+?{]", 
			// quantifier after an escape
			"\\d+", "\\p{L}*"
		};

		static final String[] INVALID_REGEXES = {
			// nothing to repeat at the start
			"*a", "+", "?a", "{2}",
			// nothing to repeat after '(' or '|'
			"(*a)", "(?:+a)", "a|?",
			// stacked quantifiers
			"a**", "a*+", "a{2}+", "a{2}{3}", "a*??",
			// missing '}'
			"a{", "a{2",
			// malformed bounds
			"a{}", "a{,3}", "a{x}", "a{2,x}", "a{1,2,3}", "a{ 2}",
			// minimum greater than maximum
			"a{3,2}", "a{10,9}", "a{100000000000000000000,1}"
		};
//    static String[] VALID_REGEXES = {
//    		// quantifier after a character or group
//    		"a*", "a+", "a?", "(ab)*", "(,)?",
//    		// well-formed bounds
//    		"a{3}", "a{3,}", "a{2,5}", "a{2,2}", "a{02,10}", "a{1,99999999999999999999}",
//    		// reluctant quantifiers
//    		"a*?", "a+?", "a??", "a{2,5}?",
//    		// quantifier characters that are escaped or inside a class
//    		"\\*", "\\{", "\\++", "[*+?{]", "[a-z]{2}",
//    		// quantifier after an escape
//    		"\\d+", "\\p{L}*"
//    	};
//
//    static String[] VALID_REGEXES2 = {
//    		"(?:ab)+", 
//    };
//
//    	static String[] INVALID_REGEXES = {
//    		// nothing to repeat at the start
//    		"*a", "+", "?a",
//    		// nothing to repeat after '(' or '|'
//    		"(*a)", "(?:+a)", "a|?",
//    		// stacked quantifiers
//    		"a**", "a*+", "a*??",
//    		// missing '}'
//    		"a{", "a{2",
//    	};
//
//        static String[] INVALID_REGEXES2 = {
//    		// nothing to repeat at the start
//    		"{2}","a{2}+", "a{2}{3}", 
//    		// malformed bounds
//    		"a{}", "a{,3}", "a{x}", "a{2,x}", "a{1,2,3}", "a{ 2}",
//    		// minimum greater than maximum
//    		"a{3,2}", "a{10,9}", "a{100000000000000000000,1}"
//        };
    
}
