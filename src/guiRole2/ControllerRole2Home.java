package guiRole2;

import java.sql.SQLException;
import java.util.*;
import ai.AIAssistant;
import database.Database;
import entityClasses.LessonsLearned;
import entityClasses.LessonsLearned.Experience;
import entityClasses.LessonsLearnedList;
import entityClasses.SearchTermValidator;
import entityClasses.TimeEffortMerger;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import limits.AIRequestLimiter;

/*******
 * <p> Title: ControllerRole2Home Class. </p>
 * 
 * <p> Description: The Java/FX-based Role 2 Home Page.  This class provides the controller
 * actions basic on the user's use of the JavaFX GUI widgets defined by the View class.
 * 
 * This page is a stub for establish future roles for the application.
 * 
 * The class has been written assuming that the View or the Model are the only class methods that
 * can invoke these methods.  This is why each has been declared at "protected".  Do not change any
 * of these methods to public.</p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * @author Lynn Robert Carter
 * 
 * @version 1.00		2025-08-17 Initial version
 * @version 1.01		2025-09-16 Update Javadoc documentation *  
 */

public class ControllerRole2Home {
	
	/**
	 * Default constructor is not used.
	 */
	public ControllerRole2Home() {
	}
	
	/*-*******************************************************************************************

	User Interface Actions for this page
	
	This controller is not a class that gets instantiated.  Rather, it is a collection of protected
	static methods that can be called by the View (which is a singleton instantiated object) and 
	the Model is often just a stub, or will be a singleton instantiated object.
	
	 */
	
	/** A variable to allow the code to access the database **/
	private static Database theDatabase = applicationMain.FoundationsMain.database;

	/** Rate-limits AI requests per hour (ST-1, Aspect #2).  WHY: this is the limiter shared
	 *  with the contributor page, not a new one, so a user can't get 20 requests on each page. */
	private static final AIRequestLimiter aiLimiter = AIAssistant.LIMITER;

	/** Prefix of the AI search terms shown in the output box.  Save Terms reads the terms back
	 *  after it, so the two must match. */
	private static final String TERMS_PREFIX = "Suggested Search Terms: ";

	/** The last refined description from AI Refine, waiting for Apply Refinement (CU-4). */
	private static String pendingRefinement = "";

	/** Lesson data that the TP2 Database class doesn't have (notes, terms, statistics).
	 *  Made the first time it is needed, after the database is connected. */
	private static LessonsLearnedList lessonList = null;
	
	/** The id of the lesson selected in the combo box, or -1 when no lesson is selected **/
	private static int selectedLessonId = -1;
	
	/**********
	 * <p> Method: refreshLessonList() </p>
	 * 
	 * <p> Description: This method reloads the combo box with every lesson in the system and
	 * selects "&lt;Select a Lesson&gt;". </p>
	 * 
	 */
	protected static void refreshLessonList() {
		List<String> lessons = theDatabase.getAllLessonList();
		ViewRole2Home.combobox_SelectLesson.getItems().setAll(lessons);
		ViewRole2Home.combobox_SelectLesson.getSelectionModel().select(0);
	}
	
	/**********
	 * <p> Method: selectLesson() </p>
	 * 
	 * <p> Description: This method is called when the combo box selection changes.  It shows the
	 * selected lesson's core information and sets the check boxes to its current locks. </p>
	 * 
	 */
	protected static void selectLesson() {
		String selected = ViewRole2Home.combobox_SelectLesson.getValue();
		
		// No lesson selected, so clear the fields and disable the check boxes
		if (selected == null || selected.startsWith("<")) {
			selectedLessonId = -1;
			ViewRole2Home.text_Title.setText("");
			ViewRole2Home.text_Description.setText("");
			ViewRole2Home.checkbox_LockLesson.setSelected(false);
			ViewRole2Home.checkbox_LockTitle.setSelected(false);
			ViewRole2Home.checkbox_LockDescription.setSelected(false);
			ViewRole2Home.checkbox_LockLesson.setDisable(true);
			ViewRole2Home.checkbox_LockTitle.setDisable(true);
			ViewRole2Home.checkbox_LockDescription.setDisable(true);
			ViewRole2Home.checkbox_TimeEffortVisible.setSelected(true);
			ViewRole2Home.checkbox_TimeEffortVisible.setDisable(true);
			ViewRole2Home.button_AISearchTerms.setDisable(true);
			ViewRole2Home.button_AIRefineLesson.setDisable(true);
			ViewRole2Home.text_AIOutput.setText("");
			updateAIStatusLabel();
			return;
		}
		
		// The entries have the form "id: title (contributor)", so the id is before the first ':'
		selectedLessonId = Integer.parseInt(selected.substring(0, selected.indexOf(':')));
		if (!theDatabase.getLessonDetailsForCurator(selectedLessonId)) return;
		
		ViewRole2Home.text_Title.setText(theDatabase.getCurrentLessonTitle());
		ViewRole2Home.text_Description.setText(theDatabase.getCurrentLessonDescription());
		
		// Setting a check box from code does not trigger its action, so this does not cause
		// any lock changes
		ViewRole2Home.checkbox_LockLesson.setSelected(theDatabase.getCurrentLessonLocked());
		ViewRole2Home.checkbox_LockTitle.setSelected(theDatabase.getCurrentTitleLocked());
		ViewRole2Home.checkbox_LockDescription.setSelected(
				theDatabase.getCurrentDescriptionLocked());
		ViewRole2Home.checkbox_LockLesson.setDisable(false);
		ViewRole2Home.checkbox_LockTitle.setDisable(false);
		ViewRole2Home.checkbox_LockDescription.setDisable(false);
		ViewRole2Home.checkbox_TimeEffortVisible.setSelected(
				theDatabase.isTimeEffortVisible(selectedLessonId));
		ViewRole2Home.checkbox_TimeEffortVisible.setDisable(false);
		ViewRole2Home.button_AISearchTerms.setDisable(false);
		ViewRole2Home.button_AIRefineLesson.setDisable(false);
		pendingRefinement = "";
		ViewRole2Home.button_ApplyRefinement.setDisable(true);
		LessonsLearned lesson = lessons() == null ? null : lessons().read(selectedLessonId);
		ViewRole2Home.text_CuratorNotes.setText(lesson == null ? "" : lesson.getCuratorNotes());
		updateAIStatusLabel();
	}
	
	/**********
	 * <p> Method: performLockChange(String field, boolean locked) </p>
	 * 
	 * <p> Description: This method locks or unlocks the entire selected lesson or one of its
	 * fields, then reloads the lesson so the check boxes show what is in the database. </p>
	 * 
	 * @param field		"Lesson", "Title", or "Description"
	 * @param locked	true to lock, false to unlock
	 */
	protected static void performLockChange(String field, boolean locked) {
		if (selectedLessonId < 0) return;
		theDatabase.updateLessonLock(selectedLessonId, field, locked);
		selectLesson();
	}

	/**
	 * Updates whether time and effort stats are visible to the contributor (Elijah's Epic / Aspect 4).
	 */
	protected static void performTimeEffortVisibilityChange(boolean visible) {
		if (selectedLessonId < 0) return;
		theDatabase.updateTimeEffortVisible(selectedLessonId, visible);
		selectLesson();
	}

	/**********
	 * <p> Method: performGenerateAISearchTerms() </p>
	 *
	 * <p> Description: CU-3.  Checks the AI limit, then asks AIAssistant for up to 10 search
	 * terms and shows them in the output box, where the curator can edit them before Save
	 * Terms. </p>
	 *
	 * <p> Tested by: AIAssistantTest I1 to I4, AIRequestLimiterTest A1 to A11, MT-5 and MT-7. </p>
	 */
	protected static void performGenerateAISearchTerms() {
		if (selectedLessonId < 0) return;
		String userName = ViewRole2Home.theUser.getUserName();
		String title = ViewRole2Home.text_Title.getText().trim();
		String desc = ViewRole2Home.text_Description.getText().trim();

		// WHY: only empty input is refused here.  Each suggested word is checked by
		// SearchTermValidator inside AIAssistant.  Checking the whole title was bug B21.
		if (title.isEmpty() && desc.isEmpty()) {
			showAlert("Invalid Lesson Input", "The lesson has no title or description to use.");
			return;
		}

		// WHY: the limit is checked before calling the AI, so a refused request costs nothing.
		String limitMsg = aiLimiter.tryRequest(userName, System.currentTimeMillis());
		if (!limitMsg.isEmpty()) {
			showAlert("AI Request Limit Reached", limitMsg);
			updateAIStatusLabel();
			return;
		}

		List<String> terms = AIAssistant.suggestSearchTerms(title, desc);
		ViewRole2Home.text_AIOutput.setText(TERMS_PREFIX + String.join(", ", terms));
		updateAIStatusLabel();
	}

	/**********
	 * <p> Method: performSaveSearchTerms() </p>
	 *
	 * <p> Description: CU-3.  Saves the terms in the output box after the curator edited
	 * them.  The whole list is checked by SearchTermValidator.checkTermList first, so a bad
	 * term is never saved. </p>
	 *
	 * <p> Tested by: SearchTermValidatorTestingAutomation, MT-5 and MT-6. </p>
	 */
	protected static void performSaveSearchTerms() {
		if (selectedLessonId < 0 || lessons() == null) return;
		String text = ViewRole2Home.text_AIOutput.getText().trim();
		if (text.startsWith(TERMS_PREFIX)) text = text.substring(TERMS_PREFIX.length());
		List<String> terms = new ArrayList<String>();
		for (String s : text.split(",")) if (!s.trim().isEmpty()) terms.add(s.trim());

		String error = SearchTermValidator.checkTermList(terms);
		if (error.isEmpty()) error = lessons().setSearchTerms(selectedLessonId, terms);
		if (!error.isEmpty()) showAlert("Search Terms Not Saved", error);
		else showAlert("Search Terms Saved", terms.size() + " search terms were saved.");
	}

	/**********
	 * <p> Method: performAIRefineLesson() </p>
	 *
	 * <p> Description: CU-4.  Checks the AI limit, then shows AIAssistant's cleaner version of
	 * the description.  Nothing is changed until the curator clicks Apply Refinement. </p>
	 *
	 * <p> Tested by: AIAssistantTest I5 and I6, MT-8. </p>
	 */
	protected static void performAIRefineLesson() {
		if (selectedLessonId < 0) return;
		String userName = ViewRole2Home.theUser.getUserName();
		String title = ViewRole2Home.text_Title.getText().trim();
		String desc = ViewRole2Home.text_Description.getText().trim();

		if (title.isEmpty() || desc.isEmpty()) {
			showAlert("Invalid Lesson Input", "Lesson title and description must not be empty.");
			return;
		}

		String limitMsg = aiLimiter.tryRequest(userName, System.currentTimeMillis());
		if (!limitMsg.isEmpty()) {
			showAlert("AI Request Limit Reached", limitMsg);
			updateAIStatusLabel();
			return;
		}

		pendingRefinement = AIAssistant.refineLesson(desc);
		ViewRole2Home.text_AIOutput.setText("Refined Description:\n" + pendingRefinement);
		ViewRole2Home.button_ApplyRefinement.setDisable(false);
		updateAIStatusLabel();
	}

	/**********
	 * <p> Method: performApplyRefinement() </p>
	 *
	 * <p> Description: CU-4.  Saves the refined description from the last AI Refine through
	 * LessonsLearnedList.curatorUpdateDescription, so it must pass the same description rules
	 * as a new lesson and the contributor stays the owner. </p>
	 *
	 * <p> Tested by: AIAssistantTest I5 and I6 (the refined text), MT-8. </p>
	 */
	protected static void performApplyRefinement() {
		if (selectedLessonId < 0 || pendingRefinement.isEmpty() || lessons() == null) return;
		String error = lessons().curatorUpdateDescription(selectedLessonId, pendingRefinement,
				ViewRole2Home.theUser.getUserName());
		if (!error.isEmpty()) { showAlert("Refinement Not Applied", error); return; }
		pendingRefinement = "";
		selectLesson();				// reload so the page shows what is in the database
		showAlert("Refinement Applied", "The refined description was saved.");
	}

	/**********
	 * <p> Method: performSaveNotes() </p>
	 *
	 * <p> Description: CU-7.  Saves the curator notes.  Contributors never see them, because
	 * the contributor page never reads the curatorNotes column. </p>
	 *
	 * <p> Tested by: LessonsLearnedTestingAutomation (setCuratorNotes), MT-4. </p>
	 */
	protected static void performSaveNotes() {
		if (selectedLessonId < 0 || lessons() == null) return;
		String error = lessons().setCuratorNotes(selectedLessonId,
				ViewRole2Home.text_CuratorNotes.getText());
		if (!error.isEmpty()) showAlert("Notes Not Saved", error);
		else showAlert("Notes Saved", "Your curator notes were saved.");
	}

	/**********
	 * <p> Method: performMergeTimeEffort() </p>
	 *
	 * <p> Description: CU-5.  Reads the lesson ids typed in the merge box (for example
	 * "1, 2"), merges their experience entries with TimeEffortMerger, shows the summary, and
	 * saves it with the first lesson.  The visibility is copied from the Show Time &amp;
	 * Effort check box of that lesson, so CU-6 still decides who sees it. </p>
	 *
	 * <p> Tested by: TimeEffortMergerTest M1 to M10, MT-9. </p>
	 */
	protected static void performMergeTimeEffort() {
		if (lessons() == null) return;
		List<Integer> ids = new ArrayList<Integer>();
		for (String s : ViewRole2Home.text_MergeIds.getText().split("[,\\s]+")) {
			if (s.isEmpty()) continue;
			try {
				int id = Integer.parseInt(s);
				// WHY: an id that doesn't exist is reported now, instead of being merged as
				// a lesson with no data, which would make the count wrong.
				if (lessons().read(id) == null) {
					showAlert("Merge Not Done", LessonsLearnedList.notFoundMessage(id));
					return;
				}
				if (!ids.contains(id)) ids.add(id);
			} catch (NumberFormatException e) {
				showAlert("Merge Not Done", "Lesson ids must be numbers, like 1, 2. Entered: " + s);
				return;
			}
		}
		List<Experience> all = new ArrayList<Experience>();
		for (int id : ids) all.addAll(lessons().readExperiences(id));

		String summary = new TimeEffortMerger().merge(ids.size(), all);
		ViewRole2Home.text_AIOutput.setText(summary);
		if (summary.startsWith("Error:")) return;
		lessons().setCuratorStatistics(ids.get(0), summary, theDatabase.isTimeEffortVisible(ids.get(0)));
	}

	/**********
	 * <p> Method: lessons() </p>
	 *
	 * <p> Description: Returns the shared LessonsLearnedList, making it the first time. </p>
	 *
	 * @return the list, or null if the database could not be used
	 */
	private static LessonsLearnedList lessons() {
		// WHY: made on first use and not when the class loads, because the database is only
		// connected after FoundationsMain starts.
		if (lessonList == null) {
			try { lessonList = new LessonsLearnedList(theDatabase); }
			catch (SQLException e) { showAlert("Database Error", e.getMessage()); }
		}
		return lessonList;
	}

	private static void updateAIStatusLabel() {
		if (ViewRole2Home.theUser == null) return;
		int left = aiLimiter.getRemaining(ViewRole2Home.theUser.getUserName(), System.currentTimeMillis());
		ViewRole2Home.label_AIStatus.setText("AI requests left this hour: " + left);
	}

	private static void showAlert(String title, String message) {
		Alert alert = new Alert(AlertType.INFORMATION);
		alert.setTitle(title);
		alert.setHeaderText(null);
		alert.setContentText(message);
		alert.showAndWait();
	}

	/**********
	 * <p> Method: performUpdate() </p>
	 * 
	 * <p> Description: This method directs the user to the User Update Page so the user can change
	 * the user account attributes. </p>
	 * 
	 */
	protected static void performUpdate () {
		guiUserUpdate.ViewUserUpdate.displayUserUpdate(ViewRole2Home.theStage, ViewRole2Home.theUser);
	}	

	/**********
	 * <p> Method: performLogout() </p>
	 * 
	 * <p> Description: This method logs out the current user and proceeds to the normal login
	 * page where existing users can log in or potential new users with a invitation code can
	 * start the process of setting up an account. </p>
	 * 
	 */
	protected static void performLogout() {
		guiUserLogin.ViewUserLogin.displayUserLogin(ViewRole2Home.theStage);
	}
	
	/**********
	 * <p> Method: performQuit() </p>
	 * 
	 * <p> Description: This method terminates the execution of the program.  It leaves the
	 * database in a state where the normal login page will be displayed when the application is
	 * restarted.</p>
	 * 
	 */	
	protected static void performQuit() {
		System.exit(0);
	}
}
