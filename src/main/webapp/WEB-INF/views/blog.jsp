<%@ page session="false" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<!DOCTYPE html>
<html ng-app="blogApp">
<head>
<meta charset="UTF-8">
<title>My Blog</title>
<link rel="stylesheet" href="/oldwebapp/css/common.css" type="text/css"/>
<link rel="stylesheet" href="/oldwebapp/css/blog.css" type="text/css"/>
<script type="text/javascript" src="/oldwebapp/js/angular.1.8.2.min.js"></script>
<script type="text/javascript" src="/oldwebapp/js/common.js"></script>
<script type="text/javascript" src="/oldwebapp/js/blog.js"></script>
</head>
<body ng-controller="BlogController as blog" ng-cloak>
<app-dialog></app-dialog>
<div id="page">
	<div id="header"><p>&nbsp;</p></div>

	<div class="menu">
		<ul class="menu1list">
			<li class="menu1"><a href="/oldwebapp/index"><strong>Home</strong></a></li>
			<li class="menu1"><a href="" ng-click="blog.listToday()"><strong>List Topics</strong></a></li>
			<li class="menu1"><a href="/oldwebapp/blogpost.do?new=true"><strong>New Topic</strong></a></li>
			<li class="menu1"><a href="" ng-click="blog.startRename()"><strong>Edit / Rename</strong></a></li>
			<li class="menu1"><a href="" ng-click="blog.deleteSelected()"><strong>Remove / Delete</strong></a></li>
			<li class="menu1"><a href="" ng-click="blog.openPanel('search')"><strong>Search Topics</strong></a></li>
			<li class="menu1"><a href="" ng-click="blog.openPanel('date')"><strong>Search By Date</strong></a></li>
		</ul>
	</div>

	<form class="searchpanel" ng-if="blog.panel === 'search'" ng-submit="blog.searchTopics()">
		<label>Search topics for (you can use % for any words):
			<input type="text" ng-model="blog.searchInput" class="searchkey"></label>
		<input type="submit" value="Search"> <input type="button" value="Cancel" ng-click="blog.panel = null">
	</form>
	<form class="searchpanel" ng-if="blog.panel === 'date'" ng-submit="blog.searchDates()">
		<label>From <input type="date" ng-model="blog.fromInput"></label>
		<label>to <input type="date" ng-model="blog.toInput"></label>
		<input type="submit" value="Search"> <input type="button" value="Cancel" ng-click="blog.panel = null">
	</form>

	<div id="blog">
		<p class="listtitle">
			<span ng-if="blog.mode === 'day'">Posts on {{blog.selectedDay | date:'yyyy/MM/dd'}}</span>
			<span ng-if="blog.mode === 'range'">Posts from {{blog.rangeFrom | date:'yyyy/MM/dd'}} to {{blog.rangeTo | date:'yyyy/MM/dd'}}</span>
			<span ng-if="blog.mode === 'search'">Topics matching "{{blog.searchText}}"</span>
			<span class="error" ng-if="blog.loadError">{{blog.loadError}}</span>
		</p>
		<table id="blogtable" cellpadding="0" cellspacing="0" border="0">
			<tr id="blogtablehead">
				<td class="label0"><input class="checkbox" type="checkbox" ng-model="blog.allChecked" ng-change="blog.checkAll()"></td>
				<td class="label1"><strong>&nbsp;#</strong></td>
				<td class="label2"><strong>Topic</strong></td>
				<td class="label3"><strong>Author</strong></td>
				<td class="label4"><strong>Post Date</strong></td>
				<td class="label5"><strong>Last Edit</strong></td>
			</tr>
			<tr ng-repeat="post in blog.posts" class="blogrow_{{($index + 1) % 2}}">
				<td class="label0"><input class="checkbox" type="checkbox" ng-model="post.checked" ng-disabled="blog.renaming === post"></td>
				<td class="label1">&nbsp;{{$index + 1}}.</td>
				<td class="label2" ng-if="blog.renaming !== post"><a ng-href="{{blog.postUrl(post)}}">&bull;&nbsp;{{post.topic}}</a></td>
				<td class="label2" ng-if="blog.renaming === post">&bull;&nbsp;<input class="inputrename" type="text" ng-model="blog.newTopic"
					ng-keyup="$event.keyCode === 13 && blog.confirmRename()"><input type="button" value="Rename" ng-click="blog.confirmRename()"><input type="button" value="Cancel" ng-click="blog.cancelRename()"></td>
				<td class="label3">{{post.author}}</td>
				<td class="label4">{{post.postDate | date:'yyyy/MM/dd HH:mm a'}}</td>
				<td class="label5">{{post.modifyDate | date:'yyyy/MM/dd HH:mm a'}}</td>
			</tr>
			<tr ng-if="!blog.loading && !blog.loadError && !blog.posts.length" class="blogrow_1">
				<td colspan="6" class="noposts">No posts.</td>
			</tr>
		</table>
	</div>

	<div id="calendar">
		<table id="calendar_table" cellpadding="0" cellspacing="0" border="1">
			<tr>
				<td class="calendar_nav"><a href="" ng-click="blog.moveMonths(-12)" title="Previous year"><strong>&lt;&lt;</strong></a></td>
				<td class="calendar_nav"><a href="" ng-click="blog.moveMonths(-1)" title="Previous month"><strong>&lt;</strong></a></td>
				<td colspan="3" align="center" id="calendar_head"><strong>{{blog.selectedDay | date:'yyyy / MM'}}</strong></td>
				<td class="calendar_nav"><a href="" ng-click="blog.moveMonths(1)" title="Next month"><strong>&gt;</strong></a></td>
				<td class="calendar_nav"><a href="" ng-click="blog.moveMonths(12)" title="Next year"><strong>&gt;&gt;</strong></a></td>
			</tr>
			<tr class="calendar_days">
				<th>Sun</th><th>Mon</th><th>Tue</th><th>Wed</th><th>Thu</th><th>Fri</th><th>Sat</th>
			</tr>
			<tr class="calendar_days" ng-repeat="week in blog.weeks">
				<td align="center" ng-repeat="cell in week track by $index"
					ng-class="{empty_day: !cell, day_today: cell && blog.mode === 'day' && cell.iso === blog.selectedIso()}">
					<a href="" ng-if="cell" ng-click="blog.pickDay(cell.iso)">{{cell.day}}</a><span ng-if="!cell">&nbsp;</span>
				</td>
			</tr>
		</table>
	</div>
</div>
</body>
</html>
