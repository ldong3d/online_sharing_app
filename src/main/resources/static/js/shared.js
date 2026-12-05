/*
 * "Shared With Me" page (static/views/shared.html): the folders other users shared
 * with you (from /shared/list). Each opens in the share page under /shared/browse.do.
 */
(function (angular) {
	'use strict';

	var TEXT = {
		en: {
			title: 'Shared With Me', home: 'Home', folder: 'Folder', owner: 'Shared By', date: 'Shared On',
			empty: 'Nobody has shared a folder with you yet.', loadFailed: 'Could not load the shared folders.'
		},
		ch: {
			title: '与我共享', home: '主页', folder: '文件夹', owner: '共享人', date: '共享日期',
			empty: '还没有人和你共享文件夹。', loadFailed: '无法读取共享的文件夹。'
		}
	};

	angular.module('sharedApp', ['oldwebapp.common'])

		.controller('SharedController', ['$http', function ($http) {
			var view = this;

			view.lang = 'en';
			view.text = TEXT.en;
			view.shares = [];
			view.loading = true;
			view.loadError = false;

			function load(lang) {
				view.loading = true;
				$http.get('/oldwebapp/shared/list', { params: lang ? { lang: lang } : {} }).then(function (response) {
					view.lang = response.data.lang === 'ch' ? 'ch' : 'en';
					view.text = TEXT[view.lang];
					view.shares = response.data.shares || [];
					view.loadError = false;
				}, function () {
					view.loadError = true;
				}).finally(function () {
					view.loading = false;
				});
			}

			view.setLanguage = function (lang) {
				load(lang);
			};

			view.browseUrl = function (share) {
				return '/oldwebapp/shared/browse.do?p1=' + encodeURIComponent(share.folderPath) +
					'&p2=' + encodeURIComponent(share.owner);
			};

			view.pathText = function (share) {
				return share.folderPath.replace(/^home\//, '').split('/').join(' / ');
			};

			load(null);
		}]);
})(window.angular);
