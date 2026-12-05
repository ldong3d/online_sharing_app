<%@ page session="false" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<!DOCTYPE html>
<html ng-app="loginApp">
<head>
<meta charset="UTF-8">
<link rel="SHORTCUT ICON" href="/favicon.ico" />
<title>Alice's Home Page</title>
<link rel="stylesheet" href="/oldwebapp/css/login.css" type="text/css"/>
<script type="text/javascript" src="/oldwebapp/js/angular.1.8.2.min.js"></script>
<script type="text/javascript" src="/oldwebapp/js/login.js"></script>
</head>
<body ng-controller="LoginController as login" ng-cloak>
	<div id="page">
		<div id="header">
			<h3>Welcome to Carol Smith's Web Site!</h3>
			<h4>You can backup files, create photo albums,
				share them with friends, and write your blog here.
				Its fun and its free!</h4>
		</div>

		<div class="menu">
			<ul class="menu1list">
				<li class="menu1"><a href="" ng-click="login.needLogin()"><strong>Home</strong></a></li>
				<li class="menu1"><a href="" ng-click="login.needLogin()"><strong>Upload Files</strong></a></li>
				<li class="menu1"><a href="" ng-click="login.needLogin()"><strong>Create Albums</strong></a></li>
				<li class="menu1"><a href="" ng-click="login.needLogin()"><strong>My Friends</strong></a></li>
				<li class="menu1"><a href="" ng-click="login.needLogin()"><strong>Share Files</strong></a></li>
				<li class="menu1"><a href="" ng-click="login.needLogin()"><strong>Share Albums</strong></a></li>
				<li class="menu1"><a href="" ng-click="login.needLogin()"><strong>Manage Account</strong></a></li>
				<li class="menu1"><a href="" ng-click="login.needLogin()"><strong>My Blog</strong></a></li>
			</ul>
		</div>

		<div class="notice-overlay" ng-if="login.notice" ng-click="login.closeNotice()">
			<div class="notice" ng-click="$event.stopPropagation()">
				<p>{{login.notice}}</p>
				<button type="button" ng-click="login.closeNotice()">OK</button>
			</div>
		</div>

		<div id="rightbar">
			<a class="weathera" href="http://www.weather.com/weather/today/Raleigh+NC+27603" target="_blank">
				<table id="weathertable" style="background-color:#FFFFFF;">
					<tr><th>{{login.today | date:'mediumDate'}} Raleigh, NC</th></tr>
					<tr ng-if="login.weather">
						<th>Temperature {{login.weather.temp}}&deg;F</th>
						<th rowspan="3"><img ng-if="login.weather.image" ng-src="{{login.weather.image}}" width="30" height="30" align="left" alt=""></th>
					</tr>
					<tr ng-if="login.weather"><th>Weather {{login.weather.description}}</th></tr>
					<tr ng-if="!login.weather"><th>Weather unavailable</th></tr>
				</table>
			</a>
		</div>

		<div id="slideshow" fade-slideshow="login.slides" delay="5000"></div>

		<div id="leftbar">
			<form name="loginForm" class="loginform" method="POST" action="j_security_check">
				<ul class="loginlist"><!-- list keeps labels and inputs lined up -->
					<li>
						<label for="j_username">USERNAME:</label><br />
						<input id="j_username" size="18" type="text" name="j_username" autocomplete="username" required><br />
					</li>
					<li>
						<label for="j_password">PASSWORD:</label><br />
						<input id="j_password" size="18" type="password" name="j_password" autocomplete="current-password" required><br />
						<input type="submit" value="LOGIN"><br />
					</li>
				</ul>
			</form>
			<ul class="register" style="background-color:#FFFFFF;">
				<li>NOT A MEMBER?</li>
				<li>PLEASE REGISTER <a href="/oldwebapp/register">HERE</a></li>
			</ul>
		</div>
	</div>
</body>
</html>
