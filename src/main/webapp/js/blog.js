/*
 * Blog list page (WEB-INF/views/blog.jsp).
 * Lists posts for a day (?day=yyyy-MM-dd, default today, picked on the calendar),
 * a date range (?from=&to=) or a title search (?search=), from /blog/posts.
 * Selected posts can be renamed in place or deleted.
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

	angular.module('blogApp', ['oldwebapp.common'])

		.controller('BlogController', ['$http', '$location', '$scope', '$q', 'dialog',
			function ($http, $location, $scope, $q, dialog) {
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

				function load(params) {
					blog.loading = true;
					blog.loadError = null;
					$http.get('/oldwebapp/blog/posts', { params: params }).then(function (response) {
						blog.posts = response.data.posts || [];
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

				blog.selectedIso = function () {
					return isoDay(blog.selectedDay);
				};

				// ---- calendar ----
				blog.pickDay = function (iso) {
					$location.search({ day: iso });
				};
				blog.moveMonths = function (months) {
					blog.pickDay(isoDay(shiftMonths(blog.selectedDay, months)));
				};
				blog.listToday = function () {
					blog.panel = null;
					$location.search({});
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
					$location.search({ search: text });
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
					$location.search({ from: isoDay(blog.fromInput), to: isoDay(blog.toInput) });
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
							$http.put('/oldwebapp/blog/post', { topic: newTopic }, { params: { topic: post.topic } })
								.then(reload, function (response) {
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
						$q.all(names.map(function (topic) {
							return $http.delete('/oldwebapp/blog/post', { params: { topic: topic } })
								.then(function () {
									return null;
								}, function () {
									return topic;
								});
						})).then(function (failed) {
							failed = failed.filter(Boolean);
							blog.allChecked = false;
							reload();
							if (failed.length) {
								dialog.alert('Could not delete:\n' + failed.join('\n'));
							}
						});
					});
				};

				blog.postUrl = function (post) {
					return '/oldwebapp/blogpost.do?topic=' + encodeURIComponent(post.topic);
				};

				$scope.$on('$locationChangeSuccess', readUrl);
			}]);
})(window.angular);
