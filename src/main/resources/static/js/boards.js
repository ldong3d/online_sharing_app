/*
 * Project boards list (static/views/boards.html): your boards, and the boards other
 * users shared with you, from /boards/list. A new board opens straight away.
 * The list follows live updates (/boards/events): boards shared with you, renamed or
 * deleted appear as it happens.
 */
(function (angular) {
	'use strict';

	angular.module('boardsApp', ['oldwebapp.common'])

		.controller('BoardsController', ['$http', '$window', '$scope', 'dialog', 'liveEvents', function ($http, $window, $scope, dialog, liveEvents) {
			var list = this;

			list.mine = [];
			list.shared = [];
			list.loading = true;
			list.error = null;
			list.newTitle = '';
			list.creating = false;

			function errorOf(response, fallback) {
				return (response.data && response.data.error) || fallback;
			}

			function load() {
				list.loading = true;
				$http.get('/kanban_project/boards/list').then(function (response) {
					list.mine = response.data.mine || [];
					list.shared = response.data.shared || [];
					list.error = null;
				}, function (response) {
					list.error = errorOf(response, 'Could not load the boards');
				}).finally(function () {
					list.loading = false;
				});
			}

			list.boardUrl = function (board) {
				return '/kanban_project/board.do?id=' + board.id;
			};

			list.create = function () {
				var title = (list.newTitle || '').trim();
				if (!title) {
					list.error = 'Please type in a name for the board';
					return;
				}
				list.creating = true;
				$http.post('/kanban_project/boards/board', { title: title }).then(function (response) {
					$window.location.href = list.boardUrl(response.data.board);
				}, function (response) {
					list.error = errorOf(response, 'Could not create the board');
				}).finally(function () {
					list.creating = false;
				});
			};

			list.remove = function (board) {
				dialog.confirm('Delete the board "' + board.title + '" and all its cards?\nThe people you shared it with lose it too.', 'Delete')
					.then(function (yes) {
						if (!yes) {
							return;
						}
						$http['delete']('/kanban_project/boards/board', { params: { id: board.id } }).then(load, function (response) {
							dialog.alert(errorOf(response, 'Could not delete the board'));
						});
					});
			};

			var live = liveEvents('/kanban_project/boards/events', {
				post: load,
				ready: function (firstTime) {
					if (!firstTime) {
						load(); // reconnected: catch up
					}
				}
			});
			$scope.$on('$destroy', live.close);

			load();
		}]);
})(window.angular);
