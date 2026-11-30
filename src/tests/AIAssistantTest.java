package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import ai.AIAssistant;

/*******
 * <p> Title: AIAssistantTest Class </p>
 *
 * <p> Description: JUnit tests for the AIAssistant class, tests I1 to I10.  They check the
 * four AI features: search terms (CU-3), refine (CU-4), writing tips (CO-1) and find examples
 * (CO-2).  Because the TP3 AI is rule-based, the same input always gives the same output, so
 * the tests can compare exact results. </p>
 *
 * <p> How to read the results: JUnit shows a green check for each test that passed. </p>
 *
 * <p> Copyright: Lessons Learned Team © 2026 </p>
 *
 * @author Ronald Yalung
 *
 * @author Rohan Arora
 *
 * @version 1.00	2026-11-26 TP3
 */
class AIAssistantTest {

	/*****
	 * <p> Test: I1 (positive) - suggestSearchTerms </p>
	 *
	 * <p> Input: title "Missing JUnit library in Eclipse".  Expected: the 4 useful words, title
	 * order, no short words like "in". </p>
	 */
	@Test
	void I1_termsFromTitle() {
		assertEquals(Arrays.asList("missing", "junit", "library", "eclipse"),
				AIAssistant.suggestSearchTerms("Missing JUnit library in Eclipse", ""));
	}

	/*****
	 * <p> Test: I2 (regression for bug B21) - suggestSearchTerms </p>
	 *
	 * <p> Input: title "Fix: login bug after the merge".  Expected: terms are still suggested,
	 * because each word is checked on its own, not the whole title with its ":". </p>
	 */
	@Test
	void I2_titleWithColonStillWorks() {
		assertEquals(Arrays.asList("login", "merge"),
				AIAssistant.suggestSearchTerms("Fix: login bug after the merge", null));
	}

	/*****
	 * <p> Test: I3 (boundary) - suggestSearchTerms </p>
	 *
	 * <p> Input: 15 different long words.  Expected: only MAX_TERMS (10) are suggested. </p>
	 */
	@Test
	void I3_atMostTenTerms() {
		String text = "alpha bravo charlie delta echo foxtrot golf hotel india juliet kilo lima "
				+ "mike november oscar";
		assertEquals(AIAssistant.MAX_TERMS, AIAssistant.suggestSearchTerms(text, "").size());
	}

	/*****
	 * <p> Test: I4 (negative) - suggestSearchTerms </p>
	 *
	 * <p> Input: repeated words and common words only.  Expected: no repeats, no stop words. </p>
	 */
	@Test
	void I4_noRepeatsOrCommonWords() {
		assertEquals(Arrays.asList("merge"),
				AIAssistant.suggestSearchTerms("merge Merge MERGE", "that this with from"));
	}

	/*****
	 * <p> Test: I5 (positive) - refineLesson </p>
	 *
	 * <p> Input: messy text with extra spaces, lower-case sentences and "i".  Expected: cleaned
	 * up text that ends with a period. </p>
	 */
	@Test
	void I5_refineCleansText() {
		assertEquals("We pulled late. I fixed it by hand.",
				AIAssistant.refineLesson("  we   pulled late.  i fixed it by hand "));
	}

	/*****
	 * <p> Test: I6 (boundary) - refineLesson </p>
	 *
	 * <p> Input: null and blank text.  Expected: "" instead of a crash. </p>
	 */
	@Test
	void I6_refineEmpty() {
		assertEquals("", AIAssistant.refineLesson(null));
		assertEquals("", AIAssistant.refineLesson("   "));
	}

	/*****
	 * <p> Test: I7 (negative) - writingTips </p>
	 *
	 * <p> Input: a 1-word title and a short description.  Expected: all 4 tips. </p>
	 */
	@Test
	void I7_tipsForWeakLesson() {
		List<String> tips = AIAssistant.writingTips("Git", "It broke.");
		assertEquals(4, tips.size());
	}

	/*****
	 * <p> Test: I8 (positive) - writingTips </p>
	 *
	 * <p> Input: a full lesson with detail, a number and "next time".  Expected: only NO_TIPS. </p>
	 */
	@Test
	void I8_noTipsForGoodLesson() {
		List<String> tips = AIAssistant.writingTips("Merge conflicts before demo",
				"Two of us edited Database.java and the build broke 1 hour before the demo. "
				+ "Next time we pull before starting work.");
		assertEquals(Arrays.asList(AIAssistant.NO_TIPS), tips);
	}

	/*****
	 * <p> Test: I9 (positive) - findExamples </p>
	 *
	 * <p> Input: "junit" and the contributor's own 2 lessons.  Expected: only the JUnit lesson,
	 * and "&lt;Select a Lesson&gt;" is never returned. </p>
	 */
	@Test
	void I9_findsOwnMatchingLesson() {
		List<String> mine = Arrays.asList("<Select a Lesson>", "1: Merge conflicts before demo",
				"2: Missing JUnit library in Eclipse");
		assertEquals(Arrays.asList("2: Missing JUnit library in Eclipse"),
				AIAssistant.findExamples("junit", mine));
	}

	/*****
	 * <p> Test: I10 (negative, privacy) - findExamples </p>
	 *
	 * <p> Input: a word that only appears in another contributor's lesson, which is not in the
	 * list passed in.  Expected: nothing, because only the given list is searched (CO-2). </p>
	 */
	@Test
	void I10_neverLooksOutsideGivenList() {
		List<String> mine = Arrays.asList("1: Merge conflicts before demo");
		assertTrue(AIAssistant.findExamples("database", mine).isEmpty());
		assertTrue(AIAssistant.findExamples(null, mine).isEmpty());
	}
}
