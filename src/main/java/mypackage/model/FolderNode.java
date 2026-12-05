package mypackage.model;

import java.util.ArrayList;
import java.util.List;

/** One folder in a user's folder tree, sent as JSON to the AngularJS pages. */
public class FolderNode {

	private final String name;
	private final String path;
	private final List<FolderNode> children = new ArrayList<FolderNode>();

	public FolderNode(String name, String path) {
		this.name = name;
		this.path = path;
	}

	public String getName() {
		return name;
	}

	/** Full path from the root, e.g. "home/docs/2024". */
	public String getPath() {
		return path;
	}

	public List<FolderNode> getChildren() {
		return children;
	}
}
