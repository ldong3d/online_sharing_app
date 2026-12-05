/*
 * Registration page (WEB-INF/views/register.jsp).
 * Checks the form in the browser, posts it as JSON to /register, and shows the
 * server's errors without a page reload. The server repeats every check.
 */
(function (angular) {
	'use strict';

	angular.module('registerApp', [])

		// <input same-as="reg.form.password1">: valid only when it equals the other value
		.directive('sameAs', ['$parse', function ($parse) {
			return {
				require: 'ngModel',
				link: function (scope, element, attrs, ngModel) {
					var other = $parse(attrs.sameAs);
					ngModel.$validators.sameAs = function (modelValue, viewValue) {
						return (viewValue || '') === (other(scope) || '');
					};
					scope.$watch(other, function () {
						ngModel.$validate();
					});
				}
			};
		}])

		.controller('RegisterController', ['$http', function ($http) {
			var reg = this;
			var FAILED = 'Registration Failed, Please Try Later!';

			reg.form = {};
			reg.serverErrors = [];
			reg.submitted = false;
			reg.submitting = false;
			reg.registered = false;

			// show a field's error after the user leaves it, or after they press submit
			reg.showError = function (field) {
				return !!field && field.$invalid && (field.$touched || reg.submitted);
			};

			reg.submit = function (form) {
				reg.submitted = true;
				reg.serverErrors = [];
				if (form.$invalid || reg.submitting) {
					return;
				}
				reg.submitting = true;
				$http.post('register', reg.form).then(function (response) {
					if (response.data && response.data.success) {
						reg.registered = true;
					} else {
						reg.serverErrors = [FAILED];
					}
				}, function (response) {
					var errors = response.data && response.data.errors;
					reg.serverErrors = (errors && errors.length) ? errors : [FAILED];
				}).finally(function () {
					reg.submitting = false;
				});
			};
		}]);
})(window.angular);
