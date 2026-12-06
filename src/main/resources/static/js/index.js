/*
 * Home page / file manager (WEB-INF/views/index.jsp).
 * Lists ?folderpath= from /files/list and runs the file actions through the
 * /files/* JSON API. Opening folders stays on the page and updates the address
 * bar, so Back/Forward work.
 */
(function (angular) {
	'use strict';

	var TEXT = {
		en: {
			home: 'Home', upload: 'Upload Files', newFolder: 'New Folder', download: 'Download Files',
			rename: 'Rename / Edit', remove: 'Remove / Delete', viewPictures: 'View Pictures', myHome: 'My Home',
			name: 'Name', size: 'Size', modified: 'Modified', signedInAs: 'You Signed In As:',
			lastLogin: 'You Last Login On:', logout: 'Log Out', parent: 'Parent Folder', albums: 'Create Albums',
			friends: 'My Friends', shareFiles: 'Share Files', shareAlbums: 'Share Albums', blog: 'My Blog', boards: 'Project Boards', events: 'My Events',
			moveTo: 'Move To', copyTo: 'Copy To', nothingSelected: 'You Did Not Select Any Folder or File!',
			confirmDelete: 'Do You Want to Delete Selected?', selectToDownload: 'Please Select Files to Download',
			confirmRename: function (oldName, newName) {
				return 'Do You Want to Change\nOld Name: ' + oldName + '\nTo New Name: ' + newName + ' ?';
			},
			defaultFolderName: 'New Folder', create: 'Create', cancel: 'Cancel', deleteButton: 'Delete',
			justOne: 'Please Just Select One!', renameButton: 'Rename', move: 'Move',
			selectDestination: 'Please Select Destination Folder!', folder: 'Folder', file: 'File', copy: 'Copy',
			sharePublic: 'Share To Public', shareWithUser: 'Share With User...', shareCancel: 'Cancel Share',
			sharedWithMe: 'Shared With Me', selectOneFolder: 'Please select one folder to share.',
			shareFolderWith: function (name) { return 'Share "' + name + '" with'; },
			notSharedYet: 'Not shared with anyone yet.', username: 'Username', shareButton: 'Share',
			stopSharing: 'Stop Sharing', close: 'Close', typeUsername: 'Please type in a username',
			orGroup: 'Or a group of friends:', noGroups: 'To share with a whole group of friends at once, make one on', chooseGroup: 'Please choose a group',
			users: function (n) { return n === 1 ? '1 user' : n + ' users'; },
			shareLink: 'Get Share Link', shareTo: 'Share To', Public: 'Public', Friend: 'Friend', No: 'No',
			shareLinkIs: 'The Public Share Link is', manageAccount: 'Manage Account', root: 'Root Folder',
			listAlbums: 'List Albums', newAlbum: 'New Album', downloadAlbums: 'Download Albums',
			renameAlbum: 'Rename Album', deleteAlbum: 'Delete An Album',
			notAvailable: 'This feature is not available yet.', empty: 'This folder is empty.',
			loadFailed: 'Could not load this folder.', invalidName: 'Names cannot contain / or \\',
			results: {
				moved: function (kind, name) { return kind + ': ' + name + ' moved!'; },
				copied: function (kind, name) { return kind + ': ' + name + ' copied!'; },
				exists: function (kind, name) { return kind + ': ' + name + ' already exist in dest folder!'; },
				intoItselfMove: function (kind, name) { return kind + ': ' + name + ' can not be moved to subfolder!'; },
				intoItselfCopy: function (kind, name) { return kind + ': ' + name + ' can not be copied to subfolder!'; }
			}
		},
		ch: {
			home: '主页', upload: '上传文件', newFolder: '新建文件夹', download: '下载文件', rename: '修改文件名',
			remove: '删除文档', viewPictures: '浏览图片', myHome: '我的家', name: '文件名', size: '大小',
			modified: '修改日期', signedInAs: '欢迎你回来:', lastLogin: '你上次登陆是:', logout: '退出',
			parent: '上级目录', albums: '创建相册', friends: '我的好友', shareFiles: '共享文件', shareAlbums: '共享相册',
			blog: '我的博客', boards: '项目看板', events: '我的活动', moveTo: '移动到', copyTo: '复制到', nothingSelected: '请先选择文件夹和文件！',
			confirmDelete: '请确认你要删除这些文件夹和文件？', selectToDownload: '请选择你要下载的文件和文件夹！',
			confirmRename: function (oldName, newName) {
				return '请确认更改\n旧文件(夹): ' + oldName + '\n为新文件(夹): ' + newName;
			},
			defaultFolderName: '新建文件夹', create: '创建', cancel: '取消', deleteButton: '删除',
			justOne: '请只选择一个文件或文件夹！', renameButton: '更改', move: '移动', selectDestination: '请选择目标文件夹!',
			folder: '文件夹', file: '文件', copy: '复制', sharePublic: '共享给每个人', shareWithUser: '共享给用户...',
			sharedWithMe: '与我共享', selectOneFolder: '请选择一个要共享的文件夹。',
			shareFolderWith: function (name) { return '把 "' + name + '" 共享给'; },
			notSharedYet: '还没有共享给任何人。', username: '用户名', shareButton: '共享', stopSharing: '停止共享',
			close: '关闭', typeUsername: '请输入用户名', orGroup: '或者共享给好友组：', noGroups: '要一次共享给一组好友，请先建立好友组：',
			chooseGroup: '请选择一个好友组', users: function (n) { return n + ' 个用户'; },
			shareCancel: '取消共享', shareLink: '复制共享链接', shareTo: '共享给', Public: '每个人', Friend: '朋友',
			No: '无', shareLinkIs: '请复制下面的共享链接', manageAccount: '管理帐户', root: '根目录',
			listAlbums: '相册列表', newAlbum: '新建相册', downloadAlbums: '下载相册', renameAlbum: '修改相册名',
			deleteAlbum: '删除相册',
			notAvailable: '这个功能还没有开放。', empty: '这个文件夹是空的。', loadFailed: '无法读取这个文件夹。',
			invalidName: '名字里不能有 / 或 \\',
			results: {
				moved: function (kind, name) { return kind + ': ' + name + ' 移动成功!'; },
				copied: function (kind, name) { return kind + ': ' + name + ' 复制成功!'; },
				exists: function (kind, name) { return kind + ': ' + name + ' 已经存在于目标文件夹!'; },
				intoItselfMove: function (kind, name) { return kind + ': ' + name + ' 不能被移动到它的子文件夹!'; },
				intoItselfCopy: function (kind, name) { return kind + ': ' + name + ' 不能被复制到它的子文件夹!'; }
			}
		}
	};

	function crumbsOf(folderPath) {
		var parts = folderPath.split('/');
		var crumbs = [];
		for (var i = 1; i < parts.length; i++) {
			crumbs.push({ name: parts[i], path: parts.slice(0, i + 1).join('/') });
		}
		return crumbs;
	}

	function validName(name) {
		return !!name && !/[\/\\]/.test(name) && name !== '.' && name !== '..';
	}

	angular.module('indexApp', ['oldwebapp.common'])

		.controller('IndexController', ['$http', '$location', '$scope', '$window', 'dialog',
			function ($http, $location, $scope, $window, dialog) {
				var home = this;

				home.lang = 'en';
				home.text = TEXT.en;
				home.user = null;
				home.welcome = {};
				home.folderPath = null;
				home.crumbs = [];
				home.folders = [];
				home.files = [];
				home.loading = false;
				home.loadError = false;
				home.allChecked = false;
				home.creating = false;
				home.newFolderName = '';
				home.renaming = null; // {item, type}
				home.renameTo = '';
				home.picker = null; // {copy: bool, root, open: {}, selected}
				home.shareLink = null;

				function currentFolder() {
					var path = $location.search().folderpath;
					return (typeof path === 'string' && path) ? path : 'home';
				}

				function load(lang) {
					var params = { folderpath: currentFolder() };
					if (lang) {
						params.lang = lang;
					}
					home.loading = true;
					return $http.get('/kanban_project/files/list', { params: params }).then(function (response) {
						var data = response.data;
						setLanguage(data.lang);
						home.user = data.user;
						home.welcome = data.welcome || {};
						home.folderPath = data.folderPath;
						home.crumbs = crumbsOf(data.folderPath);
						home.folders = data.folders || [];
						home.files = data.files || [];
						home.loadError = false;
					}, function (response) {
						if (response.data && response.data.lang) {
							setLanguage(response.data.lang);
						}
						home.folderPath = params.folderpath;
						home.crumbs = crumbsOf(params.folderpath);
						home.folders = [];
						home.files = [];
						home.loadError = true;
					}).finally(function () {
						home.loading = false;
						home.allChecked = false;
						home.renaming = null;
						home.creating = false;
					});
				}

				function setLanguage(lang) {
					home.lang = lang === 'ch' ? 'ch' : 'en';
					home.text = TEXT[home.lang];
				}

				function errorOf(response, fallback) {
					return (response && response.data && response.data.error) || fallback;
				}

				function post(action, body) {
					body.folderPath = home.folderPath;
					return $http.post('/kanban_project/files/' + action, body);
				}

				home.setLanguage = function (lang) {
					load(lang);
				};

				// ---------- navigation ----------
				home.open = function (path) {
					$location.search('folderpath', path === 'home' ? null : path);
				};
				home.childPath = function (name) {
					return home.folderPath + '/' + name;
				};
				home.parentPath = function () {
					return home.folderPath.substring(0, home.folderPath.lastIndexOf('/'));
				};
				home.isPicture = function (file) {
					return /\.jpg$/i.test(file.name);
				};
				home.pictureUrl = function (file) {
					return '/kanban_project/viewpicture.do?folderpath=' + encodeURIComponent(home.folderPath) +
						'&pic=' + encodeURIComponent(file.name);
				};
				home.viewPictures = function () {
					$window.location.href = '/kanban_project/viewthumbnail.do?folderpath=' + encodeURIComponent(home.folderPath);
				};
				// POST, so another site cannot log you out; the page then goes to the login page
				home.logout = function () {
					function toLogin() {
						$window.location.href = '/kanban_project/login?logout';
					}
					$http.post('/kanban_project/logout').then(toLogin, toLogin);
				};
				home.notAvailable = function () {
					dialog.alert(home.text.notAvailable);
				};

				// ---------- display ----------
				home.sizeText = function (bytes) {
					if (bytes / (1024 * 1024 * 1000) > 1) {
						return (bytes / (1024 * 1024 * 1024)).toFixed(1) + ' GB';
					}
					if (bytes / (1024 * 1000) > 1) {
						return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
					}
					if (bytes / 1000 > 1) {
						return (bytes / 1024).toFixed(1) + ' KB';
					}
					return bytes + ' bytes';
				};
				home.shareText = function (share) {
					return home.text[share] || home.text.No;
				};
				// "Public", "2 users", or "Public + 2 users"
				home.folderShareText = function (folder) {
					var count = folder.sharedWith || 0;
					if (!count) {
						return home.shareText(folder.share);
					}
					var users = home.text.users(count);
					return folder.share === 'Public' ? home.shareText('Public') + ' + ' + users : users;
				};

				// ---------- selection ----------
				function selected() {
					return {
						folders: home.folders.filter(function (f) { return f.checked; }),
						files: home.files.filter(function (f) { return f.checked; })
					};
				}
				function names(items) {
					return items.map(function (item) { return item.name; });
				}
				home.checkAll = function () {
					home.folders.concat(home.files).forEach(function (item) {
						item.checked = home.allChecked;
					});
				};

				// ---------- new folder ----------
				home.startNewFolder = function () {
					home.creating = true;
					home.newFolderName = home.text.defaultFolderName;
				};
				home.cancelNewFolder = function () {
					home.creating = false;
				};
				home.createFolder = function () {
					var name = (home.newFolderName || '').trim();
					if (!validName(name)) {
						dialog.alert(home.text.invalidName);
						return;
					}
					post('folder', { name: name }).then(function () {
						load(null);
					}, function (response) {
						dialog.alert(errorOf(response, 'Could not create the folder'));
					});
				};

				// ---------- rename ----------
				home.startRename = function () {
					var s = selected();
					var count = s.folders.length + s.files.length;
					if (count === 0) {
						dialog.alert(home.text.nothingSelected);
					} else if (count > 1) {
						dialog.alert(home.text.justOne);
					} else {
						var isFolder = s.folders.length === 1;
						var item = isFolder ? s.folders[0] : s.files[0];
						item.checked = false;
						home.renaming = { item: item, type: isFolder ? 'folder' : 'file' };
						home.renameTo = item.name;
					}
				};
				home.cancelRename = function () {
					home.renaming = null;
				};
				home.confirmRename = function () {
					var renaming = home.renaming;
					var newName = (home.renameTo || '').trim();
					if (!validName(newName)) {
						dialog.alert(home.text.invalidName);
						return;
					}
					if (newName === renaming.item.name) {
						home.renaming = null;
						return;
					}
					dialog.confirm(home.text.confirmRename(renaming.item.name, newName), home.text.renameButton,
						home.text.cancel).then(function (yes) {
						if (!yes) {
							return;
						}
						post('rename', { type: renaming.type, oldName: renaming.item.name, newName: newName })
							.then(function () {
								load(null);
							}, function (response) {
								dialog.alert(errorOf(response, 'Could not rename'));
							});
					});
				};

				// ---------- remove ----------
				home.remove = function () {
					var s = selected();
					if (!s.folders.length && !s.files.length) {
						dialog.alert(home.text.nothingSelected);
						return;
					}
					var lines = [home.text.confirmDelete]
						.concat(s.folders.map(function (f) { return home.text.folder + ': ' + f.name; }))
						.concat(s.files.map(function (f) { return home.text.file + ': ' + f.name; }));
					dialog.confirm(lines.join('\n'), home.text.deleteButton, home.text.cancel).then(function (yes) {
						if (!yes) {
							return;
						}
						post('remove', { folders: names(s.folders), files: names(s.files) }).then(function () {
							load(null);
						}, function (response) {
							dialog.alert(errorOf(response, 'Could not delete'));
						});
					});
				};

				// ---------- download / upload ----------
				home.download = function () {
					var s = selected();
					if (!s.folders.length && !s.files.length) {
						dialog.alert(home.text.selectToDownload);
						return;
					}
					var url = '/kanban_project/download.do?folderpath=' + encodeURIComponent(home.folderPath);
					s.files.forEach(function (f) {
						url += '&file=' + encodeURIComponent(f.name);
					});
					s.folders.forEach(function (f) {
						url += '&folder=' + encodeURIComponent(f.name);
					});
					$window.location.href = url;
				};
				home.upload = function () {
					$window.open('/kanban_project/upload?folderpath=' + encodeURIComponent(home.folderPath), 'UploadFiles',
						'width=800,height=800,resizable=0,menubar=0,scrollbars=0,location=0,toolbar=0,status=0');
				};
				// coming back from the upload window: show the new files
				angular.element($window).on('focus', function () {
					if (home.folderPath && !home.loading && !home.renaming && !home.creating && !home.picker && !home.grantDialog) {
						$scope.$apply(function () {
							load(null);
						});
					}
				});

				// ---------- share ----------
				home.share = function (shareType) {
					var s = selected();
					if (!s.folders.length && !s.files.length) {
						dialog.alert(home.text.nothingSelected);
						return;
					}
					post('share', { shareType: shareType, folders: names(s.folders), files: names(s.files) })
						.then(function () {
							load(null);
						}, function (response) {
							dialog.alert(errorOf(response, 'Could not change sharing'));
						});
				};
				home.showShareLink = function () {
					home.shareLink = $window.location.protocol + '//' + $window.location.host +
						'/kanban_project/public/publicshare.do?p1=' + encodeURIComponent(home.folderPath) +
						'&p2=' + encodeURIComponent(home.user);
				};
				home.closeShareLink = function () {
					home.shareLink = null;
				};

				// ---------- share a folder with another user ----------
				home.grantDialog = null; // {folder, grants, user, error, loading}

				function loadGrants() {
					var d = home.grantDialog;
					d.loading = true;
					$http.get('/kanban_project/files/grants', { params: { folderpath: home.folderPath, name: d.folder.name } })
						.then(function (response) {
							d.grants = response.data.grants || [];
							d.groupGrants = response.data.groups || [];
						}, function (response) {
							d.error = errorOf(response, 'Could not load the sharing');
						}).finally(function () {
							d.loading = false;
						});
				}
				home.startShareWithUser = function () {
					var s = selected();
					if (s.files.length || s.folders.length !== 1) {
						dialog.alert(home.text.selectOneFolder);
						return;
					}
					home.grantDialog = { folder: s.folders[0], grants: [], groupGrants: [], user: '', group: null, myGroups: null,
						error: null, loading: true };
					loadGrants();
					var d = home.grantDialog;
					$http.get('/kanban_project/friends/groups').then(function (response) {
						d.myGroups = response.data.groups || [];
						d.group = d.myGroups.length ? d.myGroups[0].id : null;
					}, function () {
						d.myGroups = null; // no group part then: sharing with a user still works
					});
				};
				home.grantTo = function () {
					var d = home.grantDialog;
					var name = (d.user || '').trim();
					if (!name) {
						d.error = home.text.typeUsername;
						return;
					}
					d.error = null;
					post('grant', { name: d.folder.name, user: name }).then(function () {
						d.user = '';
						loadGrants();
					}, function (response) {
						d.error = errorOf(response, 'Could not share the folder');
					});
				};
				home.grantToGroup = function () {
					var d = home.grantDialog;
					if (!d.group) {
						d.error = home.text.chooseGroup;
						return;
					}
					d.error = null;
					post('grant', { name: d.folder.name, group: d.group }).then(loadGrants, function (response) {
						d.error = errorOf(response, 'Could not share the folder');
					});
				};
				home.revokeFromGroup = function (grant) {
					var d = home.grantDialog;
					post('revoke', { name: d.folder.name, group: grant.id }).then(loadGrants, function (response) {
						d.error = errorOf(response, 'Could not stop sharing');
					});
				};
				home.revokeFrom = function (user) {
					var d = home.grantDialog;
					post('revoke', { name: d.folder.name, user: user }).then(loadGrants, function (response) {
						d.error = errorOf(response, 'Could not stop sharing');
					});
				};
				home.closeGrantDialog = function () {
					home.grantDialog = null;
					load(null); // the Share column shows the new count
				};
				home.sharedWithMe = function () {
					$window.location.href = '/kanban_project/shared.do';
				};

				// ---------- move / copy ----------
				home.startMoveOrCopy = function (copy) {
					var s = selected();
					if (!s.folders.length && !s.files.length) {
						dialog.alert(home.text.nothingSelected);
						return;
					}
					home.picker = { copy: copy, root: null, open: { home: true }, selected: null, items: s };
					$http.get('/kanban_project/upload/folders').then(function (response) {
						if (home.picker) {
							home.picker.root = response.data.root;
						}
					}, function (response) {
						home.picker = null;
						dialog.alert(errorOf(response, 'Could not load your folders'));
					});
				};
				home.pickerToggle = function (folder) {
					home.picker.open[folder.path] = !home.picker.open[folder.path];
				};
				home.pickerSelect = function (folder) {
					home.picker.selected = folder.path;
				};
				home.cancelPicker = function () {
					home.picker = null;
				};
				home.confirmPicker = function () {
					var picker = home.picker;
					if (!picker.selected) {
						dialog.alert(home.text.selectDestination);
						return;
					}
					home.picker = null;
					post(picker.copy ? 'copy' : 'move', {
						destFolder: picker.selected,
						folders: names(picker.items.folders),
						files: names(picker.items.files)
					}).then(function (response) {
						showResults(response.data.results, picker.copy);
					}, function (response) {
						if (response.data && response.data.results) {
							showResults(response.data.results, picker.copy);
						}
						dialog.alert(errorOf(response, picker.copy ? 'Could not copy' : 'Could not move'));
					}).finally(function () {
						load(null);
					});
				};
				function showResults(results, copy) {
					var r = home.text.results;
					var lines = (results || []).map(function (item) {
						var kind = item.type === 'folder' ? home.text.folder : home.text.file;
						if (item.result === 'exists') {
							return r.exists(kind, item.name);
						}
						if (item.result === 'intoItself') {
							return copy ? r.intoItselfCopy(kind, item.name) : r.intoItselfMove(kind, item.name);
						}
						return copy ? r.copied(kind, item.name) : r.moved(kind, item.name);
					});
					if (lines.length) {
						dialog.alert(lines.join('\n'));
					}
				}

				// first load, and again whenever the folder in the address bar changes
				var shownFolder = null;
				$scope.$on('$locationChangeSuccess', function () {
					if (currentFolder() !== shownFolder) {
						shownFolder = currentFolder();
						load(null);
					}
				});
			}]);
})(window.angular);
