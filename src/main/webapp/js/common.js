/*
 * Shared by the AngularJS pages. Load it after angular.js and before the page's own script.
 *
 * Pages read and change their query string (?folderpath=..., ?pic=...) through
 * AngularJS's $location in HTML5 mode, so the address bar stays shareable and
 * Back/Forward work. (Links built with JSP <c:param> write spaces as "+";
 * $location reads those as spaces.)
 */
(function (angular) {
	'use strict';

	angular.module('oldwebapp.common', [])
		.config(['$locationProvider', function ($locationProvider) {
			// real query strings rather than #! URLs; leave ordinary links to the browser
			$locationProvider.html5Mode({ enabled: true, requireBase: false, rewriteLinks: false });
		}]);
})(window.angular);
