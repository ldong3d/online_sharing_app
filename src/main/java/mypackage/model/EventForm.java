package mypackage.model;

import java.util.ArrayList;
import java.util.List;

/**
 * JSON body of the event requests. Booking uses title, place, notes, start and end
 * ("yyyy-MM-ddTHH:mm"), invitees (login names) and groups (ids of your groups of
 * friends: everyone in them is invited); replying uses answer ("confirmed" or "declined").
 */
public class EventForm {

	private String title;
	private String place;
	private String notes;
	private String start;
	private String end;
	private List<String> invitees = new ArrayList<String>();
	private List<Long> groups = new ArrayList<Long>();
	private String answer;

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getPlace() {
		return place;
	}

	public void setPlace(String place) {
		this.place = place;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public String getStart() {
		return start;
	}

	public void setStart(String start) {
		this.start = start;
	}

	public String getEnd() {
		return end;
	}

	public void setEnd(String end) {
		this.end = end;
	}

	public List<String> getInvitees() {
		return invitees == null ? new ArrayList<String>() : invitees;
	}

	public void setInvitees(List<String> invitees) {
		this.invitees = invitees;
	}

	public List<Long> getGroups() {
		return groups == null ? new ArrayList<Long>() : groups;
	}

	public void setGroups(List<Long> groups) {
		this.groups = groups;
	}

	public String getAnswer() {
		return answer;
	}

	public void setAnswer(String answer) {
		this.answer = answer;
	}
}
