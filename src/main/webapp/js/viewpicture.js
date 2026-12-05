/*
 * Picture page (WEB-INF/views/viewpicture.jsp).
 * Shows ?pic= from ?folderpath= at the large size, with Previous/Next through the
 * folder's pictures (list from /pictures). Previous/Next stay on the page and
 * update the address bar, so Back/Forward work. Rotate turns the stored large
 * picture 90 degrees clockwise on the server.
 */
(function (angular) {
	'use strict';

	var TEXT = {
		en: { root: 'Root Folder', parent: 'Parent Folder', backHome: 'Back To Main Menu',
			counter: function (n, total) { return 'Pic ' + n + ', Of Total ' + total + ' Pics'; },
			previous: 'PREVIOUS', next: 'NEXT', rotate: 'Rotate',
			notFound: 'This picture is not in the folder any more.', loadFailed: 'Could not load this folder.' },
		ch: { root: '根目录', parent: '上级目录', backHome: '回到主菜单',
			counter: function (n, total) { return '第 ' + n + ' 张照片, 总共 ' + total + ' 张照片'; },
			previous: '上一张', next: '下一张', rotate: '旋转',
			notFound: '这张照片已经不在这个文件夹里了。', loadFailed: '无法读取这个文件夹。' }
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

	angular.module('pictureApp', ['oldwebapp.common'])

		.controller('PictureController', ['$http', '$location', '$scope', function ($http, $location, $scope) {
			var view = this;

			view.lang = 'en';
			view.text = TEXT.en;
			view.folderPath = null;
			view.crumbs = [];
			view.pictures = [];
			view.pic = null;
			view.loaded = false;
			view.loadError = false;
			var rotations = {}; // picture name -> times rotated on this visit, to refresh the image

			function param(name, fallback) {
				var value = $location.search()[name];
				return (typeof value === 'string' && value) ? value : fallback;
			}

			function load(lang) {
				var params = { folderpath: view.folderPath };
				if (lang) {
					params.lang = lang;
				}
				$http.get('/oldwebapp/pictures', { params: params }).then(function (response) {
					view.lang = response.data.lang === 'ch' ? 'ch' : 'en';
					view.text = TEXT[view.lang];
					view.pictures = response.data.pictures || [];
					view.loadError = false;
				}, function (response) {
					if (response.data && response.data.lang) {
						view.lang = response.data.lang === 'ch' ? 'ch' : 'en';
						view.text = TEXT[view.lang];
					}
					view.pictures = [];
					view.loadError = true;
				}).finally(function () {
					view.loaded = true;
				});
			}

			view.index = function () {
				return view.pictures.indexOf(view.pic);
			};
			view.hasPrevious = function () {
				return view.index() > 0;
			};
			view.hasNext = function () {
				var i = view.index();
				return i >= 0 && i < view.pictures.length - 1;
			};
			view.show = function (name) {
				$location.search('pic', name);
			};
			view.previous = function () {
				if (view.hasPrevious()) {
					view.show(view.pictures[view.index() - 1]);
				}
			};
			view.next = function () {
				if (view.hasNext()) {
					view.show(view.pictures[view.index() + 1]);
				}
			};
			view.counter = function () {
				return view.text.counter(view.index() + 1, view.pictures.length);
			};

			// each click asks the server to rotate once more; the counter makes the URL new so the browser reloads it
			view.rotate = function () {
				rotations[view.pic] = (rotations[view.pic] || 0) + 1;
			};
			view.imageUrl = function () {
				var url = '/oldwebapp/getpicture.do?folderpath=' + encodeURIComponent(view.folderPath) +
					'&pic=' + encodeURIComponent(view.pic) + '&size=big';
				var turns = rotations[view.pic];
				return turns ? url + '&rotate=true&turn=' + turns : url;
			};

			view.setLanguage = function (lang) {
				load(lang);
			};

			view.thumbnailsUrl = function (path) {
				return '/oldwebapp/viewthumbnail.do' + (path === 'home' ? '' : '?folderpath=' + encodeURIComponent(path));
			};
			view.homeUrl = function () {
				return '/oldwebapp/index?folderpath=' + encodeURIComponent(view.folderPath);
			};

			// keyboard: left/right arrows for previous/next
			view.onKey = function (event) {
				if (event.keyCode === 37) {
					view.previous();
				} else if (event.keyCode === 39) {
					view.next();
				}
			};

			$scope.$on('$locationChangeSuccess', function () {
				var folder = param('folderpath', 'home');
				view.pic = param('pic', null);
				if (folder !== view.folderPath) {
					view.folderPath = folder;
					view.crumbs = crumbsOf(folder);
					load(null);
				}
			});
		}]);
})(window.angular);
