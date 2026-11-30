package ai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import entityClasses.SearchTermValidator;
import limits.AIRequestLimiter;

/*******
 * <p> Title: AIAssistant Class </p>
 *
 * <p> Description: The one place the app goes for AI help.  The curator page uses it for AI
 * search terms (CU-3) and AI refine (CU-4), and the contributor page uses it for AI writing
 * help (CO-1) and finding examples (CO-2).  For TP3 the "AI" is simple rule-based code (a
 * stub), so it costs nothing, needs no API key, and always gives the same answer for the same
 * input, which makes it easy to test.  Because every page only calls this class, a real AI
 * service can be plugged in later by changing this class alone (Architecture.pdf, section 3). </p>
 *
 * <p> The methods here do not count AI requests themselves.  The controllers call
 * LIMITER.tryRequest first, so a refused request never reaches the AI (ST-1). </p>
 *
 * <p> Tested by: AIAssistantTest I1 to I10 (JUnit), and MT-5, MT-8 and MT-10 in
 * Manual Tests.pdf. </p>
 *
 * <p> Copyright: Lessons Learned Team © 2026 </p>
 *
 * @author Elijah Batchelor
 *
 * @author Ronald Yalung
 *
 * @version 1.00	2026-11-29 TP3
 */
public class AIAssistant {

	/** The one AI request limiter shared by every page (ST-1, Aspect #2).  It is shared so a
	 *  user can't get 20 requests on the curator page and another 20 on the contributor page. */
	public static final AIRequestLimiter LIMITER = new AIRequestLimiter();

	/** The most search terms suggested at once (CU-3). */
	public static final int MAX_TERMS = 10;

	/** Shorter words are skipped when suggesting terms. */
	public static final int MIN_WORD_LENGTH = 4;

	/** Shown by writingTips when it has nothing to suggest (CO-1). */
	public static final String NO_TIPS = "Looks good! No suggestions.";

	/** Common words that make bad search terms, so they are never suggested. */
	private static final Set<String> STOP_WORDS = new HashSet<String>(Arrays.asList(
			"that", "this", "with", "from", "have", "were", "they", "them", "when", "what", "then",
			"than", "into", "about", "there", "their", "which", "would", "could", "should",
			"after", "before", "because", "next", "time", "some", "more", "also", "just", "very"));


	/*****
	 * <p> Method: List&lt;String&gt; suggestSearchTerms(String title, String description) </p>
	 *
	 * <p> Description: Suggests up to MAX_TERMS search terms for a lesson (CU-3).  It takes the
	 * words from the title first, then the description, skips short and common words and
	 * repeats, and only keeps words that pass SearchTermValidator.checkTerm. </p>
	 *
	 * @param title is the lesson title; may be null
	 *
	 * @param description is the lesson description; may be null
	 *
	 * @return the suggested terms in lower case, title words first; empty if none were found
	 */
	public static List<String> suggestSearchTerms(String title, String description) {
		// WHY: a LinkedHashSet removes repeats but keeps the order, so title words (the most
		// important ones) stay at the front of the list.
		Set<String> terms = new LinkedHashSet<String>();
		String text = (title == null ? "" : title) + " " + (description == null ? "" : description);
		for (String word : text.toLowerCase(Locale.ROOT).split("[^a-z0-9'-]+")) {
			if (terms.size() >= MAX_TERMS) break;
			if (word.length() < MIN_WORD_LENGTH || STOP_WORDS.contains(word)) continue;
			// WHY: each word is checked on its own, not the whole title.  Checking the whole
			// title as one term was backlog bug B25: titles with ":" or over 40 characters
			// were refused even though their words are fine.
			if (SearchTermValidator.checkTerm(word).isEmpty()) terms.add(word);
		}
		return new ArrayList<String>(terms);
	}


	/*****
	 * <p> Method: String refineLesson(String description) </p>
	 *
	 * <p> Description: Suggests a cleaner version of a lesson description (CU-4).  It removes
	 * extra spaces, starts each sentence with a capital letter, writes "i" as "I", and ends the
	 * text with a period.  It never changes the meaning, so the curator can safely apply it. </p>
	 *
	 * @param description is the current description; may be null
	 *
	 * @return the refined description, or "" if there was no text
	 */
	public static String refineLesson(String description) {
		if (description == null) return "";
		String text = description.trim().replaceAll("\\s+", " ");
		if (text.isEmpty()) return "";
		text = text.replaceAll("\\bi\\b", "I");

		// WHY: a loop over characters is used instead of one regex because Java regex can't
		// upper-case a match by itself, and we only want the first letter after ". ", "! " or "? ".
		StringBuilder sb = new StringBuilder(text);
		boolean startOfSentence = true;
		for (int i = 0; i < sb.length(); i++) {
			char c = sb.charAt(i);
			if (startOfSentence && Character.isLetter(c)) {
				sb.setCharAt(i, Character.toUpperCase(c));
				startOfSentence = false;
			} else if (c == '.' || c == '!' || c == '?') {
				startOfSentence = true;
			}
		}
		char last = sb.charAt(sb.length() - 1);
		if (last != '.' && last != '!' && last != '?') sb.append('.');
		return sb.toString();
	}


	/*****
	 * <p> Method: List&lt;String&gt; writingTips(String title, String description) </p>
	 *
	 * <p> Description: Gives the contributor writing tips for a lesson (CO-1).  It points out
	 * missing information a reader needs: enough detail, what to do differently next time, and
	 * numbers like how long it took. </p>
	 *
	 * @param title is the lesson title; may be null
	 *
	 * @param description is the lesson description; may be null
	 *
	 * @return the tips, or a list with only NO_TIPS if there is nothing to suggest
	 */
	public static List<String> writingTips(String title, String description) {
		String t = title == null ? "" : title.trim();
		String d = description == null ? "" : description.trim();
		String lower = d.toLowerCase(Locale.ROOT);
		List<String> tips = new ArrayList<String>();

		if (t.split("\\s+").length < 3)
			tips.add("Make the title more specific (at least 3 words).");
		if (d.length() < 60)
			tips.add("Add more detail: what happened and why it matters.");
		if (!lower.contains("next time") && !lower.contains("should") && !lower.contains("instead"))
			tips.add("Say what you would do differently next time.");
		if (!d.matches(".*\\d.*"))
			tips.add("Add numbers if you can, like how long it took or how many people helped.");

		if (tips.isEmpty()) tips.add(NO_TIPS);
		return tips;
	}


	/*****
	 * <p> Method: List&lt;String&gt; findExamples(String words, List&lt;String&gt; myLessons) </p>
	 *
	 * <p> Description: Finds lessons that match the given words (CO-2).  It only looks in the
	 * list it is given, and the contributor page only passes the contributor's own lessons
	 * (Database.getLessonList), so other contributors' lessons can never be shown (Phase 2
	 * story, Aspect #3). </p>
	 *
	 * @param words are the words to look for, separated by spaces
	 *
	 * @param myLessons are the lessons the user is allowed to see
	 *
	 * @return the lessons that contain at least one of the words (ignoring case)
	 */
	public static List<String> findExamples(String words, List<String> myLessons) {
		List<String> found = new ArrayList<String>();
		if (words == null || myLessons == null) return found;
		List<String> keys = new ArrayList<String>();
		for (String w : words.toLowerCase(Locale.ROOT).trim().split("\\s+"))
			if (w.length() >= 2) keys.add(w);			// WHY: 1-letter words match almost everything
		for (String lesson : myLessons) {
			if (lesson == null || lesson.startsWith("<")) continue;	// skip "<Select a Lesson>"
			String l = lesson.toLowerCase(Locale.ROOT);
			for (String k : keys) {
				if (l.contains(k)) { found.add(lesson); break; }
			}
		}
		return found;
	}
}
