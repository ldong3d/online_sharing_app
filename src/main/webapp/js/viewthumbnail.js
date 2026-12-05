/*
 * Thumbnail page (WEB-INF/views/viewthumbnail.jsp).
 * Shows the subfolders and .jpg pictures of ?folderpath= from /pictures.
 * Opening a subfolder stays on the page and updates the address bar, so
 * Back/Forward move between folders.
 */
(function (angular) {
	'use strict';

	var TEXT = {
		en: { root: 'Root Folder', parent: 'Parent Folder', backHome: 'Back To Main Menu',
			empty: 'No folders or pictures here.', loadFailed: 'Could not load this folder.' },
		ch: { root: '根目录', parent: '上级目录', backHome: '回到主菜单',
			empty: '这里没有文件夹或照片。', loadFailed: '无法读取这个文件夹。' }
	};

	// "home/docs/2024" -> [{name: 'docs', path: 'home/docs'}, {name: '2024', path: 'home/docs/2024'}]
	function crumbsOf(folderPath) {
		var parts = folderPath.split('/');
		var crumbs = [];
		for (var i = 1; i < parts.length; i++) {
			crumbs.push({ name: parts[i], path: parts.slice(0, i + 1).join('/') });
		}
		return crumbs;
	}

	angular.module('thumbnailApp', ['oldwebapp.common'])

		.controller('ThumbnailController', ['$http', '$location', '$scope', function ($http, $location, $scope) {
			var view = this;

			view.lang = 'en';
			view.text = TEXT.en;
			view.folderPath = null;
			view.crumbs = [];
			view.folders = [];
			view.pictures = [];
			view.loading = false;
			view.loadError = false;

			function currentFolder() {
				var path = $location.search().folderpath;
				return (typeof path === 'string' && path) ? path : 'home';
			}

			function load(lang) {
				var path = currentFolder();
				var params = { folderpath: path };
				if (lang) {
					params.lang = lang;
				}
				view.loading = true;
				$http.get('/oldwebapp/pictures', { params: params }).then(function (response) {
					view.lang = response.data.lang === 'ch' ? 'ch' : 'en';
					view.text = TEXT[view.lang];
					view.folderPath = response.data.folderPath;
					view.crumbs = crumbsOf(view.folderPath);
					view.folders = response.data.folders || [];
					view.pictures = response.data.pictures || [];
					view.loadError = false;
				}, function (response) {
					if (response.data && response.data.lang) {
						view.lang = response.data.lang === 'ch' ? 'ch' : 'en';
						view.text = TEXT[view.lang];
					}
					view.folderPath = path;
					view.crumbs = crumbsOf(path);
					view.folders = [];
					view.pictures = [];
					view.loadError = true;
				}).finally(function () {
					view.loading = false;
				});
			}


			view.parentPath = function () {
				return view.folderPath.substring(0, view.folderPath.lastIndexOf('/'));
			};

			view.open = function (path) {
				$location.search('folderpath', path === 'home' ? null : path);
			};

			view.childPath = function (name) {
				return view.folderPath + '/' + name;
			};

			view.setLanguage = function (lang) {
				load(lang);
			};

			// links that leave this page
			view.homeUrl = function () {
				return '/oldwebapp/index?folderpath=' + encodeURIComponent(view.folderPath || 'home');
			};
			view.pictureUrl = function (name) {
				return '/oldwebapp/viewpicture.do?folderpath=' + encodeURIComponent(view.folderPath) +
					'&pic=' + encodeURIComponent(name);
			};
			view.thumbnailUrl = function (name) {
				return '/oldwebapp/getpicture.do?folderpath=' + encodeURIComponent(view.folderPath) +
					'&pic=' + encodeURIComponent(name) + '&size=small';
			};

			// first load, and again whenever the folder in the address bar changes (links, Back, Forward)
			var shownFolder = null;
			$scope.$on('$locationChangeSuccess', function () {
				if (currentFolder() !== shownFolder) {
					shownFolder = currentFolder();
					load(null);
				}
			});
		}]);
})(window.angular);
