/*
 * Shared by the AngularJS pages. Load it after angular.js and before the page's own script.
 *
 * - Pages read and change their query string (?folderpath=..., ?pic=...) through
 *   AngularJS's $location in HTML5 mode, so the address bar stays shareable and
 *   Back/Forward work. (Links built with JSP <c:param> write spaces as "+";
 *   $location reads those as spaces.)
 * - dialog.alert(message) / dialog.confirm(message, okLabel) show a small modal
 *   (put <app-dialog></app-dialog> on the page and load css/common.css). Both return
 *   a promise; confirm resolves to true or false. "\n" in a message starts a new line.
 * - Every change request carries X-Client-Id (a random id per page), so a page can
 *   recognise live updates caused by its own saves.
 * - liveEvents(url, handlers) opens a Server-Sent Events stream (see LiveEvents.java):
 *   handlers.post(data) for each "post" event, handlers.ready(firstTime) when (re)connected.
 *   It returns {state: {connected}, close()}.
 */
(function (angular) {
	'use strict';

	angular.module('oldwebapp.common', [])
		.config(['$locationProvider', function ($locationProvider) {
			// real query strings rather than #! URLs; leave ordinary links to the browser
			$locationProvider.html5Mode({ enabled: true, requireBase: false, rewriteLinks: false });
		}])

		.factory('clientId', function () {
			return Math.random().toString(36).slice(2) + Date.now().toString(36);
		})

		.factory('clientIdInterceptor', ['clientId', function (clientId) {
			return {
				request: function (config) {
					if (config.method !== 'GET') {
						config.headers = config.headers || {};
						config.headers['X-Client-Id'] = clientId;
					}
					return config;
				}
			};
		}])

		.config(['$httpProvider', function ($httpProvider) {
			$httpProvider.interceptors.push('clientIdInterceptor');
		}])

		.factory('liveEvents', ['$window', '$rootScope', function ($window, $rootScope) {
			return function (url, handlers) {
				var state = { connected: false };
				if (!$window.EventSource) {
					return { state: state, close: angular.noop }; // very old browsers: no live updates
				}
				var source = new $window.EventSource(url);
				var opened = false;
				source.addEventListener('ready', function () {
					$rootScope.$applyAsync(function () {
						state.connected = true;
						if (handlers.ready) {
							handlers.ready(!opened);
						}
						opened = true;
					});
				});
				source.addEventListener('post', function (event) {
					var data;
					try {
						data = JSON.parse(event.data);
					} catch (e) {
						return;
					}
					$rootScope.$applyAsync(function () {
						handlers.post(data);
					});
				});
				source.onerror = function () {
					// the browser reconnects by itself; "ready" arrives again when it does
					$rootScope.$applyAsync(function () {
						state.connected = false;
					});
				};
				return {
					state: state,
					close: function () {
						source.close();
					}
				};
			};
		}])

		.factory('dialog', ['$q', function ($q) {
			var state = { current: null };

			function open(message, buttons) {
				if (state.current) {
					state.current.deferred.resolve(false); // only one dialog at a time
				}
				var deferred = $q.defer();
				state.current = { lines: String(message).split('\n'), buttons: buttons, deferred: deferred };
				return deferred.promise;
			}

			return {
				state: state,
				alert: function (message) {
					return open(message, [{ label: 'OK', value: true }]);
				},
				confirm: function (message, okLabel, cancelLabel) {
					return open(message, [{ label: okLabel || 'OK', value: true },
						{ label: cancelLabel || 'Cancel', value: false }]);
				},
				close: function (value) {
					var current = state.current;
					state.current = null;
					if (current) {
						current.deferred.resolve(value);
					}
				}
			};
		}])

		.directive('appDialog', ['dialog', function (dialog) {
			return {
				restrict: 'E',
				scope: {},
				template:
					'<div class="dialog-overlay" ng-if="dialog.state.current">' +
					'<div class="dialog" role="dialog">' +
					'<p ng-repeat="line in dialog.state.current.lines track by $index">{{line}}</p>' +
					'<div class="dialog-buttons">' +
					'<button type="button" ng-repeat="button in dialog.state.current.buttons"' +
					' ng-click="dialog.close(button.value)">{{button.label}}</button>' +
					'</div></div></div>',
				link: function (scope) {
					scope.dialog = dialog;
				}
			};
		}]);
})(window.angular);
