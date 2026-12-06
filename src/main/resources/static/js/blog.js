/*
 * Blog list page (WEB-INF/views/blog.jsp).
 * Lists posts for a day (?day=yyyy-MM-dd, default today, picked on the calendar),
 * a date range (?from=&to=) or a title search (?search=), from /blog/posts.
 * Selected posts can be renamed in place or deleted.
 * With ?owner=name it shows another user's blog that they shared with you, read-only.
 * The list follows live updates (/blog/events): posts appear, change title and go
 * away as the owner saves them, without reloading the page.
 * Undo / Redo (menu, or Ctrl+Z / Ctrl+Y) step through every change made since you
 * opened the blog, here and on the post pages (js/bloghistory.js).
 */
(function (angular) {
	'use strict';

	function pad(n) {
		return (n < 10 ? '0' : '') + n;
	}
	// Date -> "yyyy-MM-dd" in local time
	function isoDay(date) {
		return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate());
	}
	// "yyyy-MM-dd" -> local Date, or null
	function parseDay(text) {
		var m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(text || '');
		if (!m) {
			return null;
		}
		var date = new Date(+m[1], +m[2] - 1, +m[3]);
		return date.getMonth() === +m[2] - 1 ? date : null;
	}
	// same day number in another month, clamped to that month's length
	function shiftMonths(date, months) {
		var first = new Date(date.getFullYear(), date.getMonth() + months, 1);
		var last = new Date(first.getFullYear(), first.getMonth() + 1, 0).getDate();
		return new Date(first.getFullYear(), first.getMonth(), Math.min(date.getDate(), last));
	}
	// weeks of the month as rows of 7 cells: null or {day: 5, iso: '2024-05-05'}
	function monthWeeks(date) {
		var year = date.getFullYear();
		var month = date.getMonth();
		var startWeekday = new Date(year, month, 1).getDay();
		var days = new Date(year, month + 1, 0).getDate();
		var weeks = [];
		var week = [];
		for (var i = 0; i < startWeekday; i++) {
			week.push(null);
		}
		for (var d = 1; d <= days; d++) {
			week.push({ day: d, iso: isoDay(new Date(year, month, d)) });
			if (week.length === 7) {
				weeks.push(week);
				week = [];
			}
		}
		if (week.length) {
			while (week.length < 7) {
				week.push(null);
			}
			weeks.push(week);
		}
		return weeks;
	}

	angular.module('blogApp', ['oldwebapp.common', 'oldwebapp.blogHistory'])

		.controller('BlogController', ['$http', '$location', '$scope', '$q', '$timeout', 'dialog', 'liveEvents', 'clientId', 'blogHistory',
			function ($http, $location, $scope, $q, $timeout, dialog, liveEvents, clientId, blogHistory) {
				var blog = this;

				blog.posts = [];
				blog.loading = false;
				blog.loadError = null;
				blog.selectedDay = new Date();
				blog.weeks = monthWeeks(blog.selectedDay);
				blog.mode = 'day';
				blog.searchText = '';
				blog.rangeFrom = null;
				blog.rangeTo = null;
				blog.panel = null; // 'search' or 'date' while one is open
				blog.searchInput = '%';
				blog.fromInput = null;
				blog.toInput = null;
				blog.renaming = null; // the post being renamed
				blog.newTopic = '';

				// someone else's blog that they shared with you: ?owner=name, read-only
				var ownerParam = $location.search().owner;
				blog.owner = (typeof ownerParam === 'string' && ownerParam) ? ownerParam : null;
				blog.readOnly = !!blog.owner;
				blog.ownerName = null;

				// change the address, keeping ?owner= when reading someone else's blog
				function go(params) {
					if (blog.owner) {
						params.owner = blog.owner;
					}
					$location.search(params);
				}

				function readUrl() {
					var params = $location.search();
					blog.renaming = null;
					if (params.panel === 'search' || params.panel === 'date') {
						blog.panel = null;
						blog.openPanel(params.panel); // links from the post page's search menu
					}
					if (typeof params.search === 'string' && params.search) {
						blog.mode = 'search';
						blog.searchText = params.search;
						load({ search: params.search });
						return;
					}
					var from = parseDay(params.from);
					var to = parseDay(params.to);
					if (from && to) {
						blog.mode = 'range';
						blog.rangeFrom = from;
						blog.rangeTo = to;
						load({ from: params.from, to: params.to });
						return;
					}
					blog.mode = 'day';
					blog.selectedDay = parseDay(params.day) || new Date();
					blog.weeks = monthWeeks(blog.selectedDay);
					var day = isoDay(blog.selectedDay);
					load({ from: day, to: day });
				}

				var lastParams = null; // what the list shows, for live refreshes

				function load(params) {
					blog.loading = true;
					blog.loadError = null;
					if (blog.owner) {
						params.owner = blog.owner;
					}
					lastParams = params;
					$http.get('/kanban_project/blog/posts', { params: params }).then(function (response) {
						blog.posts = response.data.posts || [];
						blog.ownerName = response.data.ownerName || blog.owner;
					}, function (response) {
						blog.posts = [];
						blog.loadError = (response.data && response.data.error) || 'Could not load posts';
					}).finally(function () {
						blog.loading = false;
					});
				}

				function reload() {
					readUrl();
				}

				// ---- live updates ----

				/** Fetches the same list again quietly, keeping the ticks on posts still there. */
				function refresh() {
					if (!lastParams || blog.loading) {
						return;
					}
					var params = lastParams;
					$http.get('/kanban_project/blog/posts', { params: params }).then(function (response) {
						if (params !== lastParams) {
							return; // the list changed meanwhile
						}
						var checked = {};
						angular.forEach(blog.posts, function (post) {
							if (post.checked) {
								checked[post.topic] = true;
							}
						});
						blog.posts = (response.data.posts || []).map(function (post) {
							post.checked = !!checked[post.topic];
							return post;
						});
						blog.loadError = null;
					});
				}

				function onLiveChange(event) {
					if (event.client === clientId || blog.renaming) {
						return; // our own change (already shown), or the user is renaming here
					}
					var topic = event.oldTopic || event.topic;
					var shown = blog.posts.filter(function (post) {
						return post.topic === topic;
					})[0];
					if (event.type === 'deleted') {
						blog.posts = blog.posts.filter(function (post) {
							return post.topic !== event.topic;
						});
					} else if (event.type === 'updated' && shown && event.post) {
						shown.topic = event.post.topic;
						shown.modifyDate = event.post.modifyDate;
						if (blog.mode === 'search') {
							refresh(); // the new title may no longer match
						}
					} else {
						refresh(); // a new post, or one that may now belong in this list
					}
				}

				var live = liveEvents('/kanban_project/blog/events' + (blog.owner ? '?owner=' + encodeURIComponent(blog.owner) : ''), {
					post: onLiveChange,
					ready: function (firstTime) {
						if (!firstTime) {
							refresh(); // reconnected: catch up on anything missed
						}
					}
				});
				blog.live = live.state;
				$scope.$on('$destroy', live.close);

				blog.selectedIso = function () {
					return isoDay(blog.selectedDay);
				};

				// ---- calendar ----
				blog.pickDay = function (iso) {
					go({ day: iso });
				};
				blog.moveMonths = function (months) {
					blog.pickDay(isoDay(shiftMonths(blog.selectedDay, months)));
				};
				blog.listToday = function () {
					blog.panel = null;
					go({});
				};

				// ---- search panels ----
				blog.openPanel = function (name) {
					blog.panel = blog.panel === name ? null : name;
					if (name === 'date' && !blog.fromInput) {
						blog.fromInput = new Date(blog.selectedDay.getTime());
						blog.toInput = new Date(blog.selectedDay.getTime());
					}
				};
				blog.searchTopics = function () {
					var text = (blog.searchInput || '').trim();
					if (!text) {
						dialog.alert('Please Type in Search Key Words');
						return;
					}
					blog.panel = null;
					go({ search: text });
				};
				blog.searchDates = function () {
					if (!blog.fromInput || !blog.toInput) {
						dialog.alert('Please Type in Search Begin and End Dates');
						return;
					}
					if (blog.toInput < blog.fromInput) {
						dialog.alert('The end date is before the begin date');
						return;
					}
					blog.panel = null;
					go({ from: isoDay(blog.fromInput), to: isoDay(blog.toInput) });
				};

				// ---- selection ----
				blog.selected = function () {
					return blog.posts.filter(function (post) {
						return post.checked;
					});
				};
				blog.allChecked = false;
				blog.checkAll = function () {
					blog.posts.forEach(function (post) {
						post.checked = blog.allChecked;
					});
				};

				// ---- rename ----
				blog.startRename = function () {
					var selected = blog.selected();
					if (selected.length === 0) {
						dialog.alert('You Did Not Select Any Topic!');
					} else if (selected.length > 1) {
						dialog.alert('Please Just Select One Topic!');
					} else {
						blog.renaming = selected[0];
						blog.newTopic = selected[0].topic;
						selected[0].checked = false;
					}
				};
				blog.cancelRename = function () {
					blog.renaming = null;
				};
				blog.confirmRename = function () {
					var post = blog.renaming;
					var newTopic = (blog.newTopic || '').trim();
					if (!newTopic) {
						dialog.alert('Please type in a title');
						return;
					}
					if (newTopic === post.topic) {
						blog.renaming = null;
						return;
					}
					dialog.confirm('Change old topic: ' + post.topic + '\nto new topic: ' + newTopic + ' ?', 'Yes', 'No')
						.then(function (yes) {
							if (!yes) {
								return;
							}
							$http.put('/kanban_project/blog/post', { topic: newTopic }, { params: { topic: post.topic } })
								.then(function () {
									blogHistory.record({ type: 'edit', before: { topic: post.topic, text: null }, after: { topic: newTopic, text: null } });
									reload();
								}, function (response) {
									dialog.alert((response.data && response.data.error) || 'Could not rename the post');
								});
						});
				};

				// ---- delete ----
				blog.deleteSelected = function () {
					var selected = blog.selected();
					if (selected.length === 0) {
						dialog.alert('You Did Not Select Any Topic!');
						return;
					}
					var names = selected.map(function (post) {
						return post.topic;
					});
					dialog.confirm('Do You Want to Delete:\n' + names.join('\n'), 'Delete').then(function (yes) {
						if (!yes) {
							return;
						}
						var removed = [];
						$q.all(names.map(function (topic) {
							// keep the text first, so Undo can put the post back
							return $http.get('/kanban_project/blog/post', { params: { topic: topic } }).then(function (response) {
								return response.data;
							}, function () {
								return null;
							}).then(function (post) {
								return $http.delete('/kanban_project/blog/post', { params: { topic: topic } }).then(function () {
									if (post) {
										removed.push({ topic: post.topic, text: post.text, postDate: post.postDate });
									}
									return null;
								}, function () {
									return topic;
								});
							});
						})).then(function (failed) {
							failed = failed.filter(Boolean);
							if (removed.length) {
								blogHistory.record({ type: 'delete', posts: removed });
							}
							blog.allChecked = false;
							reload();
							if (failed.length) {
								dialog.alert('Could not delete:\n' + failed.join('\n'));
							}
						});
					});
				};

				blog.postUrl = function (post) {
					return '/kanban_project/blogpost.do?topic=' + encodeURIComponent(post.topic) +
						(blog.owner ? '&owner=' + encodeURIComponent(blog.owner) : '');
				};

				// ---- undo / redo ----
				blog.history = blogHistory;
				blog.notice = null;
				var noticeTimer = null;

				function historyStep(which) {
					if (blog.readOnly) {
						return;
					}
					blog.renaming = null;
					blogHistory[which]().then(function (result) {
						return (which === 'undo' ? 'Undone: ' : 'Redone: ') + result.description;
					}, function (problem) {
						return problem === 'busy' || problem === 'nothing' ? null : 'Could not ' + which + ': ' + problem;
					}).then(function (text) {
						if (!text) {
							return;
						}
						blog.notice = text;
						$timeout.cancel(noticeTimer);
						noticeTimer = $timeout(function () {
							blog.notice = null;
						}, 4000);
						refresh();
					});
				}
				blog.undo = function () {
					historyStep('undo');
				};
				blog.redo = function () {
					historyStep('redo');
				};
				if (!blog.readOnly) {
					blogHistory.bindKeys($scope, { undo: blog.undo, redo: blog.redo });
				}

				// ---- share my blog with other users ----
				blog.shareDialog = null; // {grants, user, error, loading}

				function loadGrants() {
					var d = blog.shareDialog;
					d.loading = true;
					$http.get('/kanban_project/blog/grants').then(function (response) {
						d.grants = response.data.grants || [];
						d.groupGrants = response.data.groups || [];
					}, function (response) {
						d.error = (response.data && response.data.error) || 'Could not load the sharing';
					}).finally(function () {
						d.loading = false;
					});
				}
				blog.openShareDialog = function () {
					blog.shareDialog = { grants: [], groupGrants: [], user: '', group: null, myGroups: null, error: null, loading: true };
					loadGrants();
					var d = blog.shareDialog;
					$http.get('/kanban_project/friends/groups').then(function (response) {
						d.myGroups = response.data.groups || [];
						d.group = d.myGroups.length ? d.myGroups[0].id : null;
					}, function () {
						d.myGroups = null; // no group part then: sharing with a user still works
					});
				};
				blog.shareWith = function () {
					var d = blog.shareDialog;
					var name = (d.user || '').trim();
					if (!name) {
						d.error = 'Please type in a username';
						return;
					}
					d.error = null;
					$http.post('/kanban_project/blog/grant', { user: name }).then(function () {
						d.user = '';
						loadGrants();
					}, function (response) {
						d.error = (response.data && response.data.error) || 'Could not share the blog';
					});
				};
				/** Shares the blog with everyone in one of your groups of friends. */
				blog.shareWithGroup = function () {
					var d = blog.shareDialog;
					if (!d.group) {
						d.error = 'Please choose a group';
						return;
					}
					d.error = null;
					$http.post('/kanban_project/blog/grant', { group: String(d.group) }).then(loadGrants, function (response) {
						d.error = (response.data && response.data.error) || 'Could not share the blog';
					});
				};
				blog.stopSharingWithGroup = function (grant) {
					var d = blog.shareDialog;
					$http.post('/kanban_project/blog/revoke', { group: String(grant.id) }).then(loadGrants, function (response) {
						d.error = (response.data && response.data.error) || 'Could not stop sharing';
					});
				};
				blog.stopSharing = function (user) {
					var d = blog.shareDialog;
					$http.post('/kanban_project/blog/revoke', { user: user }).then(loadGrants, function (response) {
						d.error = (response.data && response.data.error) || 'Could not stop sharing';
					});
				};
				blog.closeShareDialog = function () {
					blog.shareDialog = null;
				};

				$scope.$on('$locationChangeSuccess', readUrl);
			}]);
})(window.angular);
