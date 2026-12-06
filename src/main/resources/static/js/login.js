/*
 * Login page (WEB-INF/views/login.jsp).
 * Shows today's weather from /weather/current, a slideshow of family pictures,
 * and a notice when a menu item is clicked before logging in. The login form
 * itself is a normal form post to /j_security_check (Spring Security), carrying the
 * CSRF token from the XSRF-TOKEN cookie; ?error and ?logout show a message.
 */
(function (angular) {
	'use strict';

	angular.module('loginApp', [])

		.constant('SLIDES', [1, 2, 3, 4, 5, 6].map(function (n) {
			return '/kanban_project/images/family/' + n + '.jpg';
		}))

		// <div fade-slideshow="images" delay="5000">: cross-fades through the images in random order
		.directive('fadeSlideshow', ['$interval', function ($interval) {
			return {
				restrict: 'A',
				scope: { images: '<fadeSlideshow', delay: '@' },
				template:
					'<img ng-repeat="src in shuffled" ng-src="{{src}}" alt="" class="slide"' +
					' ng-class="{visible: $index === current}">',
				link: function (scope) {
					scope.shuffled = (scope.images || []).slice().sort(function () {
						return 0.5 - Math.random();
					});
					scope.current = 0;
					var timer = $interval(function () {
						scope.current = (scope.current + 1) % scope.shuffled.length;
					}, parseInt(scope.delay, 10) || 5000);
					scope.$on('$destroy', function () {
						$interval.cancel(timer);
					});
				}
			};
		}])

		.controller('LoginController', ['$http', '$window', 'SLIDES', function ($http, $window, SLIDES) {
			var login = this;
			var query = $window.location.search;

			login.failed = /[?&]error(=|&|$)/.test(query);
			login.loggedOut = /[?&]logout(=|&|$)/.test(query);
			login.csrfToken = '';

			// the server sets XSRF-TOKEN on every response; the form sends it as _csrf
			login.beforeSubmit = function () {
				var match = /(?:^|;\s*)XSRF-TOKEN=([^;]*)/.exec($window.document.cookie);
				login.csrfToken = match ? decodeURIComponent(match[1]) : '';
			};

			login.today = new Date();
			login.slides = SLIDES;
			login.weather = null;
			login.notice = null;

			$http.get('/kanban_project/weather/current').then(function (response) {
				if (response.data && response.data.temp) {
					login.weather = response.data;
				}
			}, function () {
				login.weather = null; // the page shows "Weather unavailable"
			});

			login.needLogin = function () {
				login.notice = 'Please Log Into Your Account First !';
			};

			login.closeNotice = function () {
				login.notice = null;
			};
		}]);
})(window.angular);
