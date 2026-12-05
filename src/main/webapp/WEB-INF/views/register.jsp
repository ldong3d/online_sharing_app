<%@ page session="false" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<!DOCTYPE html>
<html ng-app="registerApp">
<head>
<meta charset="UTF-8">
<title>REGISTER</title>
<link rel="stylesheet" href="/oldwebapp/css/register.css" type="text/css"/>
<script type="text/javascript" src="/oldwebapp/js/angular.1.8.2.min.js"></script>
<script type="text/javascript" src="/oldwebapp/js/register.js"></script>
</head>
<body ng-controller="RegisterController as reg" ng-cloak>
	<div class="page">

		<div ng-if="!reg.registered">
			<p>Please fill out registration form below</p>

			<p class="errors" ng-if="reg.serverErrors.length">
				<label class="error" ng-repeat="error in reg.serverErrors">Error: {{error}}<br/></label>
			</p>

			<form name="registerForm" class="registerform" novalidate ng-submit="reg.submit(registerForm)">
				<ul class="registerlist"><!-- list keeps labels and inputs lined up -->
					<li>
						<label for="firstname">Your First Name:</label>
						<input id="firstname" name="firstname" size="20" type="text" maxlength="255"
							ng-model="reg.form.firstname" required>
						<span class="fielderror" ng-if="reg.showError(registerForm.firstname)">Please type in your first name</span>
					</li>
					<li>
						<label for="lastname">Your Last Name:</label>
						<input id="lastname" name="lastname" size="20" type="text" maxlength="255"
							ng-model="reg.form.lastname" required>
						<span class="fielderror" ng-if="reg.showError(registerForm.lastname)">Please type in your last name</span>
					</li>
					<li>
						<label for="email">Your Email Address:</label>
						<input id="email" name="email" size="20" type="email" maxlength="255"
							ng-model="reg.form.email" required>
						<span class="fielderror" ng-if="reg.showError(registerForm.email)">
							<span ng-if="registerForm.email.$error.required">Please type in your email</span>
							<span ng-if="registerForm.email.$error.email">Please type in a valid email</span>
						</span>
					</li>
					<li>
						<label for="username">Username For Login:</label>
						<input id="username" name="username" size="20" type="text" maxlength="255"
							autocomplete="username" ng-model="reg.form.username" required>
						<span class="fielderror" ng-if="reg.showError(registerForm.username)">Please choose a username</span>
					</li>
					<li>
						<label for="password1">Password For Login:</label>
						<input id="password1" name="password1" size="20" type="password" maxlength="255"
							autocomplete="new-password" ng-model="reg.form.password1" ng-trim="false" required>
						<span class="fielderror" ng-if="reg.showError(registerForm.password1)">Please set your password</span>
					</li>
					<li>
						<label for="password2">Verify Your password:</label>
						<input id="password2" name="password2" size="20" type="password" maxlength="255"
							autocomplete="new-password" ng-model="reg.form.password2" ng-trim="false"
							same-as="reg.form.password1">
						<span class="fielderror" ng-if="reg.showError(registerForm.password2)">Your passwords don't match</span>
					</li>
					<li>
						<label>&nbsp;</label>
						<input type="submit" value="{{reg.submitting ? 'PLEASE WAIT...' : 'SUBMIT'}}" ng-disabled="reg.submitting">
					</li>
					<li>
						<label>&nbsp;</label>
						<input type="button" onclick="window.location='index'" value="BACK TO HOME">
					</li>
				</ul>
			</form>
		</div>

		<p class="succeed" ng-if="reg.registered">
			Registered Successfully! Please Click <input type="button" onclick="window.location='index'" value="HOME"> to Login
		</p>
	</div>
</body>
</html>
