/*
 * "Shared With Me" page (static/views/shared.html): the folders and blogs other users
 * shared with you (from /shared/list). A folder opens in the share page under
 * /shared/browse.do, a blog in the blog page with ?owner= (both read-only), a project
 * board in the board page (to view or edit, as its owner chose).
 */
(function (angular) {
	'use strict';

	var TEXT = {
		en: {
			title: 'Shared With Me', home: 'Home', folder: 'Folder', owner: 'Shared By', date: 'Shared On',
			empty: 'Nobody has shared a folder with you yet.', loadFailed: 'Could not load the shared folders.',
			folders: 'Folders', blogs: 'Blogs', blog: 'Blog', blogOf: function (name) { return name + "'s Blog"; },
			noBlogs: 'Nobody has shared a blog with you yet.',
			boards: 'Project Boards', board: 'Board', access: 'You Can', canEdit: 'Edit', canView: 'View',
			noBoards: 'Nobody has shared a board with you yet.'
		},
		ch: {
			title: '与我共享', home: '主页', folder: '文件夹', owner: '共享人', date: '共享日期',
			empty: '还没有人和你共享文件夹。', loadFailed: '无法读取共享的文件夹。',
			folders: '文件夹', blogs: '博客', blog: '博客', blogOf: function (name) { return name + '的博客'; },
			noBlogs: '还没有人和你共享博客。',
			boards: '项目看板', board: '看板', access: '权限', canEdit: '编辑', canView: '查看',
			noBoards: '还没有人和你共享看板。'
		}
	};

	angular.module('sharedApp', ['oldwebapp.common'])

		.controller('SharedController', ['$http', function ($http) {
			var view = this;

			view.lang = 'en';
			view.text = TEXT.en;
			view.shares = [];
			view.blogs = [];
			view.boards = [];
			view.loading = true;
			view.loadError = false;

			function load(lang) {
				view.loading = true;
				$http.get('/kanban_project/shared/list', { params: lang ? { lang: lang } : {} }).then(function (response) {
					view.lang = response.data.lang === 'ch' ? 'ch' : 'en';
					view.text = TEXT[view.lang];
					view.shares = response.data.shares || [];
					view.blogs = response.data.blogs || [];
					view.boards = response.data.boards || [];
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
				return '/kanban_project/shared/browse.do?p1=' + encodeURIComponent(share.folderPath) +
					'&p2=' + encodeURIComponent(share.owner);
			};

			view.blogUrl = function (blog) {
				return '/kanban_project/blog.do?owner=' + encodeURIComponent(blog.owner);
			};

			view.boardUrl = function (board) {
				return '/kanban_project/board.do?id=' + board.id;
			};

			view.pathText = function (share) {
				return share.folderPath.replace(/^home\//, '').split('/').join(' / ');
			};

			load(null);
		}]);
})(window.angular);
