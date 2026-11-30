package tests;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import entityClasses.LessonsLearned.Experience;
import entityClasses.TimeEffortMerger;

/*******
 * <p> Title: TimeEffortMergerTest Class </p>
 *
 * <p> Description: JUnit tests for the TimeEffortMerger class (CU-5), tests M1 to M10.  The
 * experiences are made in memory, so the tests never touch the real database. </p>
 *
 * <p> How to read the results: JUnit shows a green check for each test that passed. </p>
 *
 * <p> Copyright: Lessons Learned Team © 2026 </p>
 *
 * @author Rohan Arora
 *
 * @author Elijah Batchelor
 *
 * @version 1.00	2026-11-29 TP3
 */
class TimeEffortMergerTest {

	/*****
	 * <p> Method: Experience exp(String time, String effort) </p>
	 *
	 * <p> Description: Makes an experience with only the fields the merger reads. </p>
	 *
	 * @param time is the time taken
	 *
	 * @param effort is the team effort
	 *
	 * @return the experience
	 */
	static Experience exp(String time, String effort) {
		return new Experience("ron", "Fixed it", "By hand", time, effort);
	}

	/*****
	 * <p> Test: M1 (positive) - merge </p>
	 *
	 * <p> Input: the Manual Tests data: 2 hours, 45 minutes and "a while" from 2 lessons.
	 * Expected: 2 used, average 1.38, lowest 0.75, highest 2, "a while" skipped. </p>
	 */
	@Test
	void M1_mergeManualTestData() {
		TimeEffortMerger m = new TimeEffortMerger();
		String s = m.merge(2, Arrays.asList(exp("2 hours", "Ron 1.5 h, Elijah 0.5 h"),
				exp("45 minutes", "Ron 45 min"), exp("a while", "")));
		assertTrue(s.contains("Experiences used: 2"));
		assertTrue(s.contains("Average time: 1.38 hours"));
		assertTrue(s.contains("Lowest: 0.75 hours, Highest: 2 hours"));
		assertTrue(s.contains("Effort by team member: Ron 2.25 h, Elijah 0.5 h"));
		assertTrue(s.contains("Skipped: a while"));
		assertEquals(Arrays.asList("a while"), m.getSkipped());
	}

	/*****
	 * <p> Test: M2 (boundary) - merge </p>
	 *
	 * <p> Input: 1 lesson.  Expected: error, at least 2 are needed. </p>
	 */
	@Test
	void M2_oneLessonRefused() {
		assertTrue(new TimeEffortMerger().merge(1, Arrays.asList(exp("1 h", ""))).startsWith("Error: Pick 2 to 10"));
	}

	/*****
	 * <p> Test: M3 (boundary) - merge </p>
	 *
	 * <p> Input: 10 lessons, the most allowed.  Expected: merged. </p>
	 */
	@Test
	void M3_tenLessonsAllowed() {
		assertTrue(new TimeEffortMerger().merge(10, Arrays.asList(exp("1 h", ""))).startsWith("Lessons merged: 10"));
	}

	/*****
	 * <p> Test: M4 (boundary, Aspect #2) - merge </p>
	 *
	 * <p> Input: 11 lessons.  Expected: error, the limit is 10. </p>
	 */
	@Test
	void M4_elevenLessonsRefused() {
		assertEquals("Error: Pick 2 to 10 lessons to merge. Picked: 11",
				new TimeEffortMerger().merge(11, Arrays.asList(exp("1 h", ""))));
	}

	/*****
	 * <p> Test: M5 (negative) - merge </p>
	 *
	 * <p> Input: no experiences.  Expected: a "no usable time data" error, not a crash. </p>
	 */
	@Test
	void M5_noExperiences() {
		assertTrue(new TimeEffortMerger().merge(2, new ArrayList<Experience>()).startsWith("Error: No usable time data"));
		assertTrue(new TimeEffortMerger().merge(2, null).startsWith("Error: No usable time data"));
	}

	/*****
	 * <p> Test: M6 (negative) - merge </p>
	 *
	 * <p> Input: only unreadable times.  Expected: error that lists what was skipped. </p>
	 */
	@Test
	void M6_allSkipped() {
		assertEquals("Error: No usable time data. Skipped: a while, soon",
				new TimeEffortMerger().merge(2, Arrays.asList(exp("a while", ""), exp("soon", ""))));
	}

	/*****
	 * <p> Test: M7 (positive) - toHours </p>
	 *
	 * <p> Input: the different ways people type time.  Expected: the right number of hours. </p>
	 */
	@Test
	void M7_toHoursFormats() {
		assertEquals(2.0, TimeEffortMerger.toHours("2 hours"), 0.001);
		assertEquals(0.75, TimeEffortMerger.toHours("45 min"), 0.001);
		assertEquals(1.5, TimeEffortMerger.toHours("1.5h"), 0.001);
		assertEquals(1.5, TimeEffortMerger.toHours("1 h 30 min"), 0.001);
	}

	/*****
	 * <p> Test: M8 (negative) - toHours </p>
	 *
	 * <p> Input: null, text with no number, and a number with no unit.  Expected: -1. </p>
	 */
	@Test
	void M8_toHoursUnreadable() {
		assertEquals(-1, TimeEffortMerger.toHours(null), 0.001);
		assertEquals(-1, TimeEffortMerger.toHours("a while"), 0.001);
		assertEquals(-1, TimeEffortMerger.toHours("3"), 0.001);
	}

	/*****
	 * <p> Test: M9 (positive) - merge </p>
	 *
	 * <p> Input: experiences with no effort text.  Expected: no "Effort by team member" line. </p>
	 */
	@Test
	void M9_noEffortLine() {
		String s = new TimeEffortMerger().merge(2, Arrays.asList(exp("1 h", ""), exp("3 h", "")));
		assertFalse(s.contains("Effort by team member"));
		assertTrue(s.contains("Average time: 2 hours"));
	}

	/*****
	 * <p> Test: M10 (positive) - getSkipped </p>
	 *
	 * <p> Input: a merge with a skipped entry, then a clean merge.  Expected: the skipped list
	 * is cleared each time, so old entries don't carry over. </p>
	 */
	@Test
	void M10_skippedResetsEachMerge() {
		TimeEffortMerger m = new TimeEffortMerger();
		m.merge(2, Arrays.asList(exp("a while", ""), exp("1 h", "")));
		assertEquals(1, m.getSkipped().size());
		m.merge(2, Arrays.asList(exp("1 h", ""), exp("2 h", "")));
		assertTrue(m.getSkipped().isEmpty());
	}
}
