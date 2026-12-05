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
 */
(function (angular) {
	'use strict';

	angular.module('oldwebapp.common', [])
		.config(['$locationProvider', function ($locationProvider) {
			// real query strings rather than #! URLs; leave ordinary links to the browser
			$locationProvider.html5Mode({ enabled: true, requireBase: false, rewriteLinks: false });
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
