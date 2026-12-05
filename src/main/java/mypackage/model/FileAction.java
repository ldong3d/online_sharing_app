package mypackage.model;

import java.util.ArrayList;
import java.util.List;

/**
 * JSON body for the home page's file actions. Each action uses the fields it needs:
 * new folder (folderPath, name), rename (folderPath, type, oldName, newName),
 * remove/share/move/copy (folderPath, folders, files; plus shareType or destFolder),
 * share with user (folderPath, name, user).
 */
public class FileAction {

	private String folderPath;
	private String destFolder;
	private String name;
	private String type;
	private String oldName;
	private String newName;
	private String shareType;
	private String user;
	/** one of the user's groups of friends, for sharing a folder with everyone in it */
	private Long group;
	private List<String> folders = new ArrayList<String>();
	private List<String> files = new ArrayList<String>();

	public String getFolderPath() {
		return folderPath;
	}

	public void setFolderPath(String folderPath) {
		this.folderPath = folderPath;
	}

	public String getDestFolder() {
		return destFolder;
	}

	public void setDestFolder(String destFolder) {
		this.destFolder = destFolder;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getOldName() {
		return oldName;
	}

	public void setOldName(String oldName) {
		this.oldName = oldName;
	}

	public String getNewName() {
		return newName;
	}

	public void setNewName(String newName) {
		this.newName = newName;
	}

	public String getShareType() {
		return shareType;
	}

	public void setShareType(String shareType) {
		this.shareType = shareType;
	}

	/** Share With User: the other user's login name. */
	public String getUser() {
		return user;
	}

	public Long getGroup() {
		return group;
	}

	public void setGroup(Long group) {
		this.group = group;
	}

	public void setUser(String user) {
		this.user = user;
	}

	public List<String> getFolders() {
		return folders == null ? new ArrayList<String>() : folders;
	}

	public void setFolders(List<String> folders) {
		this.folders = folders;
	}

	public List<String> getFiles() {
		return files == null ? new ArrayList<String>() : files;
	}

	public void setFiles(List<String> files) {
		this.files = files;
	}
}
