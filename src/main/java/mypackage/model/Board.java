package mypackage.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A project board as the board page gets it (/boards/board): Kanban columns, the board's
 * own properties (each "text" or "number"), and the cards with their property values.
 */
public class Board {

	/** What the user reading the board may do with it. */
	public enum Role {
		/** made the board: everything, including its columns, properties, sharing and deleting it */
		OWNER,
		/** shared "can edit": add, change, move and delete cards */
		EDITOR,
		/** shared "can view" */
		VIEWER;

		public boolean canEditCards() {
			return this != VIEWER;
		}
	}

	public static final String TEXT = "text";
	public static final String NUMBER = "number";

	private long id;
	private String title;
	private String owner;
	private String ownerName;
	private String role;
	private String modifyDate;
	private List<Column> columns = new ArrayList<Column>();
	private List<Property> properties = new ArrayList<Property>();
	private List<Card> cards = new ArrayList<Card>();

	public static class Column {
		private long id;
		private String name;

		public Column(long id, String name) {
			this.id = id;
			this.name = name;
		}

		public long getId() {
			return id;
		}

		public String getName() {
			return name;
		}
	}

	public static class Property {
		private long id;
		private String name;
		private String kind;

		public Property(long id, String name, String kind) {
			this.id = id;
			this.name = name;
			this.kind = kind;
		}

		public long getId() {
			return id;
		}

		public String getName() {
			return name;
		}

		public String getKind() {
			return kind;
		}

		public boolean isNumber() {
			return NUMBER.equals(kind);
		}
	}

	public static class Card {
		private long id;
		private long columnId;
		private String title;
		private String modifyDate;
		/** property id -> a String (text property) or a BigDecimal (number property) */
		private Map<String, Object> values = new LinkedHashMap<String, Object>();

		public Card(long id, long columnId, String title, String modifyDate) {
			this.id = id;
			this.columnId = columnId;
			this.title = title;
			this.modifyDate = modifyDate;
		}

		public long getId() {
			return id;
		}

		public long getColumnId() {
			return columnId;
		}

		public String getTitle() {
			return title;
		}

		public String getModifyDate() {
			return modifyDate;
		}

		public Map<String, Object> getValues() {
			return values;
		}

		public Object value(long propertyId) {
			return values.get(String.valueOf(propertyId));
		}

		public void putValue(long propertyId, String text, BigDecimal number) {
			values.put(String.valueOf(propertyId), number != null ? number : text);
		}
	}

	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getOwner() {
		return owner;
	}

	public void setOwner(String owner) {
		this.owner = owner;
	}

	public String getOwnerName() {
		return ownerName;
	}

	public void setOwnerName(String ownerName) {
		this.ownerName = ownerName;
	}

	/** "owner", "editor" or "viewer", for the page. */
	public String getRole() {
		return role;
	}

	public void setRole(Role role) {
		this.role = role.name().toLowerCase();
	}

	public String getModifyDate() {
		return modifyDate;
	}

	public void setModifyDate(String modifyDate) {
		this.modifyDate = modifyDate;
	}

	public List<Column> getColumns() {
		return columns;
	}

	public List<Property> getProperties() {
		return properties;
	}

	public List<Card> getCards() {
		return cards;
	}

	public Property property(long propertyId) {
		for (Property property : properties) {
			if (property.getId() == propertyId) {
				return property;
			}
		}
		return null;
	}

	public Column column(long columnId) {
		for (Column column : columns) {
			if (column.getId() == columnId) {
				return column;
			}
		}
		return null;
	}

	public Card card(long cardId) {
		for (Card card : cards) {
			if (card.getId() == cardId) {
				return card;
			}
		}
		return null;
	}
}
