/*
 * Share page (static/views/publicshare.html), used two ways:
 *   /public/publicshare.do?p1=folder&p2=owner[&root=..]  open to anyone; only files marked Public
 *   /shared/browse.do?p1=folder&p2=owner[&root=..]       a folder the owner shared with you (login needed)
 * Visitors can open folders, download, and view the pictures; js/picturesource.js
 * knows which addresses to use.
 */
(function (angular) {
	'use strict';

	var TEXT = {
		en: {
			download: 'Download Files', viewPictures: 'View Pictures', selectAll: 'Select All',
			unselectAll: 'Unselect All', shareLink: 'Get Share Link', bookmark: 'Add To Bookmark',
			root: 'Root Folder', name: 'Name', size: 'Size', modified: 'Modified', parent: 'Parent Folder',
			shareLinkIs: 'The Public Share Link is', shareFiles: "'s Share Files",
			selectToDownload: 'Please Select Files to Download',
			bookmarkHow: 'Press Ctrl+D (Cmd+D on a Mac) to bookmark this page.',
			empty: 'Nothing is shared in this folder.', loadFailed: 'This share link does not work.',
			sharedWithMe: 'Shared With Me', home: 'Home', emptyFolder: 'This folder is empty.',
			notShared: 'This folder is not shared with you.'
		},
		ch: {
			download: '下载文件', viewPictures: '浏览图片', selectAll: '全部选中', unselectAll: '取消选中',
			shareLink: '复制共享链接', bookmark: '加入收藏夹', root: '根目录', name: '文件名', size: '大小',
			modified: '修改日期', parent: '上级目录', shareLinkIs: '请复制下面的共享链接', shareFiles: '的共享文件',
			selectToDownload: '请选择你要下载的文件和文件夹！', bookmarkHow: '请按 Ctrl+D (苹果电脑按 Cmd+D) 收藏这个页面。',
			empty: '这个文件夹里没有共享的东西。', loadFailed: '这个共享链接无法打开。',
			sharedWithMe: '与我共享', home: '主页', emptyFolder: '这个文件夹是空的。', notShared: '这个文件夹没有和你共享。'
		}
	};

	angular.module('publicShareApp', ['oldwebapp.pictures'])

		.controller('PublicShareController', ['$http', '$scope', '$window', '$location', 'pictureSource', 'crumbsOf', 'dialog',
			function ($http, $scope, $window, $location, source, crumbsOf, dialog) {
				var share = this;

				share.lang = 'en';
				share.text = TEXT.en;
				share.owner = null;
				share.user = null;
				share.folderPath = null;
				share.crumbs = [];
				share.folders = [];
				share.files = [];
				share.loading = false;
				share.loadError = false;
				share.allChecked = false;
				share.shareLinkUrl = null;
				share.isShared = source.isShared;

				function setLanguage(lang) {
					share.lang = lang === 'ch' ? 'ch' : 'en';
					share.text = TEXT[share.lang];
				}

				function load(lang) {
					var path = source.folder();
					var params = { user: $location.search().p2 || '', folderpath: path };
					if (lang) {
						params.lang = lang;
					}
					share.loading = true;
					$http.get(source.filesUrl, { params: params }).then(function (response) {
						var data = response.data;
						setLanguage(data.lang);
						share.owner = data.owner;
						share.user = data.user;
						share.folderPath = data.folderPath;
						share.folders = data.folders || [];
						share.files = data.files || [];
						share.loadError = false;
					}, function (response) {
						if (response.data && response.data.lang) {
							setLanguage(response.data.lang);
						}
						share.folderPath = path;
						share.folders = [];
						share.files = [];
						share.loadError = true;
					}).finally(function () {
						share.crumbs = crumbsOf(share.folderPath, source.root());
						share.loading = false;
						share.allChecked = false;
						$window.document.title = share.ownerName() + share.text.shareFiles;
					});
				}

				share.setLanguage = function (lang) {
					load(lang);
				};

				share.ownerName = function () {
					var owner = share.owner || {};
					var name = [owner.lastName, owner.firstName].filter(Boolean).join('  ');
					return name || share.user || '';
				};

				// ---------- navigation ----------
				share.root = function () {
					return source.root();
				};
				share.isRoot = function () {
					return share.folderPath === source.root();
				};
				share.open = function (path) {
					source.setFolder(path);
				};
				share.childPath = function (name) {
					return share.folderPath + '/' + name;
				};
				share.parentPath = function () {
					return share.folderPath.substring(0, share.folderPath.lastIndexOf('/'));
				};
				share.isPicture = function (file) {
					return /\.jpg$/i.test(file.name);
				};
				share.pictureUrl = function (file) {
					return source.pictureUrl(share.folderPath, file.name);
				};
				share.viewPictures = function () {
					$window.location.href = source.thumbnailsUrl(share.folderPath);
				};

				// ---------- display ----------
				share.sizeText = function (bytes) {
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

				// ---------- selection and download ----------
				share.setAll = function (checked) {
					share.allChecked = checked;
					share.folders.concat(share.files).forEach(function (item) {
						item.checked = checked;
					});
				};
				share.download = function () {
					var folders = share.folders.filter(function (f) { return f.checked; });
					var files = share.files.filter(function (f) { return f.checked; });
					if (!folders.length && !files.length) {
						dialog.alert(share.text.selectToDownload);
						return;
					}
					var url = source.downloadUrl + '?user=' + encodeURIComponent(share.user) +
						'&folderpath=' + encodeURIComponent(share.folderPath);
					files.forEach(function (f) {
						url += '&file=' + encodeURIComponent(f.name);
					});
					folders.forEach(function (f) {
						url += '&folder=' + encodeURIComponent(f.name);
					});
					$window.location.href = url;
				};

				// ---------- link and bookmark ----------
				share.showShareLink = function () {
					share.shareLinkUrl = $window.location.protocol + '//' + $window.location.host +
						'/kanban_project/public/publicshare.do?p1=' + encodeURIComponent(source.root()) +
						'&p2=' + encodeURIComponent(share.user || '');
				};
				share.closeShareLink = function () {
					share.shareLinkUrl = null;
				};
				share.bookmark = function () {
					dialog.alert(share.text.bookmarkHow);
				};

				var shownFolder = null;
				$scope.$on('$locationChangeSuccess', function () {
					if (source.folder() !== shownFolder) {
						shownFolder = source.folder();
						load(null);
					}
				});
			}]);
})(window.angular);
