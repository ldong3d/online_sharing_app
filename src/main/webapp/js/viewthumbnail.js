/*
 * Thumbnail page: viewthumbnail.jsp (your own pictures) and publicviewthumbnail.jsp
 * (pictures someone shared); js/picturesource.js says which, and where the data is.
 * Shows a folder's subfolders and .jpg pictures. Opening a subfolder stays on the
 * page and updates the address bar, so Back/Forward move between folders.
 */
(function (angular) {
	'use strict';

	var TEXT = {
		en: { root: 'Root Folder', parent: 'Parent Folder', backHome: 'Back To Main Menu',
			backShare: 'Back To Shared Files', empty: 'No folders or pictures here.',
			loadFailed: 'Could not load this folder.' },
		ch: { root: '根目录', parent: '上级目录', backHome: '回到主菜单', backShare: '回到共享文件',
			empty: '这里没有文件夹或照片。', loadFailed: '无法读取这个文件夹。' }
	};

	angular.module('thumbnailApp', ['oldwebapp.pictures'])

		.controller('ThumbnailController', ['$http', '$scope', 'pictureSource', 'crumbsOf',
			function ($http, $scope, source, crumbsOf) {
				var view = this;

				view.lang = 'en';
				view.text = TEXT.en;
				view.isPublic = source.isPublic;
				view.folderPath = null;
				view.crumbs = [];
				view.folders = [];
				view.pictures = [];
				view.loading = false;
				view.loadError = false;

				function setLanguage(lang) {
					view.lang = lang === 'ch' ? 'ch' : 'en';
					view.text = TEXT[view.lang];
				}

				function load(lang) {
					var path = source.folder();
					var params = source.listParams(path);
					if (lang) {
						params.lang = lang;
					}
					view.loading = true;
					$http.get(source.listUrl, { params: params }).then(function (response) {
						setLanguage(response.data.lang);
						view.folderPath = response.data.folderPath;
						view.folders = response.data.folders || [];
						view.pictures = response.data.pictures || [];
						view.loadError = false;
					}, function (response) {
						if (response.data && response.data.lang) {
							setLanguage(response.data.lang);
						}
						view.folderPath = path;
						view.folders = [];
						view.pictures = [];
						view.loadError = true;
					}).finally(function () {
						view.crumbs = crumbsOf(view.folderPath, source.root());
						view.loading = false;
					});
				}

				view.root = function () {
					return source.root();
				};
				view.isRoot = function () {
					return view.folderPath === source.root();
				};
				view.parentPath = function () {
					return view.folderPath.substring(0, view.folderPath.lastIndexOf('/'));
				};
				view.open = function (path) {
					source.setFolder(path);
				};
				view.childPath = function (name) {
					return view.folderPath + '/' + name;
				};
				view.setLanguage = function (lang) {
					load(lang);
				};

				// links that leave this page
				view.homeUrl = function () {
					return source.homeUrl(view.folderPath || source.root());
				};
				view.pictureUrl = function (name) {
					return source.pictureUrl(view.folderPath, name);
				};
				view.thumbnailUrl = function (name) {
					return source.thumbnailUrl(view.folderPath, name);
				};

				// first load, and again whenever the folder in the address bar changes (links, Back, Forward)
				var shownFolder = null;
				$scope.$on('$locationChangeSuccess', function () {
					if (source.folder() !== shownFolder) {
						shownFolder = source.folder();
						load(null);
					}
				});
			}]);
})(window.angular);
