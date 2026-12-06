/*
 * My Friends (static/views/friends.html): your groups of friends, from /friends/groups.
 * Make, rename and delete groups; add and remove friends. A folder or your blog shared
 * with a group is shared with whoever is in it (see FriendsController.java).
 */
(function (angular) {
	'use strict';

	angular.module('friendsApp', ['oldwebapp.common'])

		.controller('FriendsController', ['$http', 'dialog', function ($http, dialog) {
			var view = this;

			view.groups = [];
			view.loading = true;
			view.error = null;
			view.newName = '';
			var state = {}; // group id -> {user, error, renaming, name}: kept when the list reloads

			function errorOf(response, fallback) {
				return (response.data && response.data.error) || fallback;
			}

			/** Every answer is the whole list of groups. */
			function show(response) {
				view.groups = response.data.groups || [];
				return response;
			}

			function load() {
				view.loading = true;
				$http.get('/kanban_project/friends/groups').then(show, function (response) {
					view.error = errorOf(response, 'Could not load your groups');
				}).finally(function () {
					view.loading = false;
				});
			}

			view.ui = function (group) {
				return state[group.id] || (state[group.id] = { user: '', error: null, renaming: false, name: '' });
			};

			view.create = function () {
				var name = (view.newName || '').trim();
				if (!name) {
					view.error = 'Please type in a name for the group';
					return;
				}
				$http.post('/kanban_project/friends/group', { name: name }).then(function (response) {
					show(response);
					view.newName = '';
					view.error = null;
				}, function (response) {
					view.error = errorOf(response, 'Could not create the group');
				});
			};

			view.startRename = function (group) {
				var ui = view.ui(group);
				ui.renaming = true;
				ui.name = group.name;
				ui.error = null;
			};
			view.rename = function (group) {
				var ui = view.ui(group);
				$http.put('/kanban_project/friends/group', { name: ui.name }, { params: { id: group.id } }).then(function (response) {
					show(response);
					ui.renaming = false;
					ui.error = null;
				}, function (response) {
					ui.error = errorOf(response, 'Could not rename the group');
				});
			};

			view.remove = function (group) {
				dialog.confirm('Delete the group "' + group.name + '"?\nFolders and your blog shared with it will no longer be shared with its friends.',
					'Delete').then(function (yes) {
					if (yes) {
						$http['delete']('/kanban_project/friends/group', { params: { id: group.id } }).then(show, function (response) {
							dialog.alert(errorOf(response, 'Could not delete the group'));
						});
					}
				});
			};

			view.addFriend = function (group) {
				var ui = view.ui(group);
				var user = (ui.user || '').trim();
				if (!user) {
					ui.error = 'Please type in a username';
					return;
				}
				$http.post('/kanban_project/friends/member', { user: user }, { params: { group: group.id } }).then(function (response) {
					show(response);
					ui.user = '';
					ui.error = null;
				}, function (response) {
					ui.error = errorOf(response, 'Could not add the friend');
				});
			};

			view.removeFriend = function (group, member) {
				dialog.confirm('Remove ' + member.name + ' from "' + group.name + '"?\nThey will no longer see what is shared with the group.',
					'Remove').then(function (yes) {
					if (yes) {
						$http['delete']('/kanban_project/friends/member', { params: { group: group.id, user: member.user } }).then(show,
							function (response) {
								view.ui(group).error = errorOf(response, 'Could not remove the friend');
							});
					}
				});
			};

			load();
		}]);
})(window.angular);
