package mypackage.model;

import java.util.Map;

/**
 * JSON body of the board requests. Each request uses only some of the fields:
 * <ul>
 * <li>a board: title</li>
 * <li>a column: name, position (moving it)</li>
 * <li>a property: name, kind ("text" or "number", when adding)</li>
 * <li>a card: title, columnId, position (in the column), values (property id -> value;
 * an empty value or null clears it; numbers may come as JSON numbers or strings)</li>
 * <li>sharing: user, canEdit</li>
 * </ul>
 */
public class BoardForm {

	private String title;
	private String name;
	private String kind;
	private Long columnId;
	private Integer position;
	private Map<String, String> values;
	private String user;
	private Boolean canEdit;

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getKind() {
		return kind;
	}

	public void setKind(String kind) {
		this.kind = kind;
	}

	public Long getColumnId() {
		return columnId;
	}

	public void setColumnId(Long columnId) {
		this.columnId = columnId;
	}

	public Integer getPosition() {
		return position;
	}

	public void setPosition(Integer position) {
		this.position = position;
	}

	public Map<String, String> getValues() {
		return values;
	}

	public void setValues(Map<String, String> values) {
		this.values = values;
	}

	public String getUser() {
		return user;
	}

	public void setUser(String user) {
		this.user = user;
	}

	public Boolean getCanEdit() {
		return canEdit;
	}

	public void setCanEdit(Boolean canEdit) {
		this.canEdit = canEdit;
	}
}
