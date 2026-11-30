package entityClasses;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import entityClasses.LessonsLearned.Experience;

/*******
 * <p> Title: TimeEffortMerger Class </p>
 *
 * <p> Description: Merges the time and effort data from two or more lessons into one short
 * summary a curator can read at a glance (CU-5).  The summary has the number of experiences
 * merged, the average, lowest and highest time in hours, and the total effort for each team
 * member.  This is the same idea as the per-person counts discussion tools show. </p>
 *
 * <p> Contributors type time and effort as free text ("2 hours", "45 min", "Ron 1.5 h"), so
 * each entry is turned into hours first.  Entries that can't be read, like "a while", are
 * skipped and listed instead of stopping the whole merge (Aspect #1). </p>
 *
 * <p> Tested by: TimeEffortMergerTest M1 to M10 (JUnit), and MT-9 in Manual Tests.pdf. </p>
 *
 * <p> Copyright: Lessons Learned Team © 2026 </p>
 *
 * @author Elijah Batchelor
 *
 * @author Ronald Yalung
 *
 * @version 1.00	2026-11-29 TP3
 */
public class TimeEffortMerger {

	/** The most lessons that can be merged at once (Aspect #2, CWE-770). */
	public static final int MAX_LESSONS = 10;

	/** The fewest lessons that can be merged; merging one lesson with itself means nothing. */
	public static final int MIN_LESSONS = 2;

	/** Matches a number and a time unit, like "2 hours", "45 min", "1.5h". */
	private static final Pattern TIME = Pattern.compile(
			"(\\d+(?:\\.\\d+)?)\\s*(hours|hour|hrs|hr|h|minutes|minute|mins|min|m)\\b");

	/** Matches one person's effort, like "Ron 1.5 h" or "Elijah 30 min". */
	private static final Pattern EFFORT = Pattern.compile(
			"([A-Za-z][A-Za-z'-]*)\\s+(\\d+(?:\\.\\d+)?)\\s*(hours|hour|hrs|hr|h|minutes|minute|mins|min|m)\\b");

	/** The time entries that could not be read in the last merge. */
	private final List<String> skipped = new ArrayList<String>();


	/*****
	 * <p> Method: String merge(int lessonCount, List&lt;Experience&gt; experiences) </p>
	 *
	 * <p> Description: Merges the experiences from lessonCount lessons into a summary. </p>
	 *
	 * @param lessonCount is how many lessons the experiences came from
	 *
	 * @param experiences are all the experience entries of those lessons
	 *
	 * @return the summary, or an error message that starts with "Error:"
	 */
	public String merge(int lessonCount, List<Experience> experiences) {
		skipped.clear();
		if (lessonCount < MIN_LESSONS || lessonCount > MAX_LESSONS)
			return "Error: Pick " + MIN_LESSONS + " to " + MAX_LESSONS + " lessons to merge. Picked: "
					+ lessonCount;
		if (experiences == null || experiences.isEmpty())
			return "Error: No usable time data. These lessons have no experience entries.";

		List<Double> hours = new ArrayList<Double>();
		// WHY: LinkedHashMap keeps people in the order they first appear, so the summary is
		// the same every time and easy to compare with the experience list.
		Map<String, Double> effort = new LinkedHashMap<String, Double>();
		for (Experience e : experiences) {
			double h = toHours(e.getTimeTaken());
			if (h < 0) skipped.add(e.getTimeTaken());
			else hours.add(h);
			Matcher m = EFFORT.matcher(e.getTeamEffort() == null ? "" : e.getTeamEffort());
			while (m.find()) {
				double personHours = unitToHours(Double.parseDouble(m.group(2)), m.group(3));
				effort.merge(m.group(1), personHours, Double::sum);
			}
		}
		if (hours.isEmpty())
			return "Error: No usable time data. Skipped: " + String.join(", ", skipped);

		double total = 0, low = hours.get(0), high = hours.get(0);
		for (double h : hours) { total += h; low = Math.min(low, h); high = Math.max(high, h); }

		StringBuilder sb = new StringBuilder();
		sb.append("Lessons merged: ").append(lessonCount).append("\n");
		sb.append("Experiences used: ").append(hours.size()).append("\n");
		sb.append("Average time: ").append(fmt(total / hours.size())).append(" hours\n");
		sb.append("Lowest: ").append(fmt(low)).append(" hours, Highest: ").append(fmt(high)).append(" hours\n");
		if (!effort.isEmpty()) {
			List<String> parts = new ArrayList<String>();
			for (Map.Entry<String, Double> p : effort.entrySet())
				parts.add(p.getKey() + " " + fmt(p.getValue()) + " h");
			sb.append("Effort by team member: ").append(String.join(", ", parts)).append("\n");
		}
		if (!skipped.isEmpty()) sb.append("Skipped: ").append(String.join(", ", skipped));
		return sb.toString().trim();
	}


	/*****
	 * <p> Method: List&lt;String&gt; getSkipped() </p>
	 *
	 * <p> Description: Returns the time entries that could not be read in the last merge. </p>
	 *
	 * @return a copy of the skipped entries
	 */
	public List<String> getSkipped() { return new ArrayList<String>(skipped); }


	/*****
	 * <p> Method: double toHours(String timeTaken) </p>
	 *
	 * <p> Description: Turns a time like "2 hours", "45 min" or "1 h 30 min" into hours. </p>
	 *
	 * @param timeTaken is the text the contributor typed
	 *
	 * @return the time in hours, or -1 if no number with a unit was found
	 */
	public static double toHours(String timeTaken) {
		if (timeTaken == null) return -1;
		Matcher m = TIME.matcher(timeTaken.toLowerCase(Locale.ROOT));
		double total = 0;
		boolean found = false;
		// WHY: find() in a loop adds up every part, so "1 h 30 min" is 1.5 hours and not 1.
		while (m.find()) {
			total += unitToHours(Double.parseDouble(m.group(1)), m.group(2));
			found = true;
		}
		return found ? total : -1;
	}


	/*****
	 * <p> Method: double unitToHours(double value, String unit) </p>
	 *
	 * <p> Description: Changes a value in hours or minutes into hours. </p>
	 *
	 * @param value is the number
	 *
	 * @param unit is the unit, starting with "h" for hours or "m" for minutes
	 *
	 * @return the value in hours
	 */
	private static double unitToHours(double value, String unit) {
		return unit.startsWith("m") ? value / 60.0 : value;
	}


	/*****
	 * <p> Method: String fmt(double hours) </p>
	 *
	 * <p> Description: Writes hours with at most 2 decimals and no extra zeros, like 2, 0.75
	 * or 1.38. </p>
	 *
	 * @param hours is the number of hours
	 *
	 * @return the formatted number
	 */
	private static String fmt(double hours) {
		String s = String.format(Locale.ROOT, "%.2f", hours);
		// WHY: "2.00" and "1.50" look odd in a summary, so trailing zeros are removed.
		s = s.replaceAll("0+$", "");
		return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
	}
}
