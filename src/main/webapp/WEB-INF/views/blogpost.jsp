<%@ page session="false" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<!DOCTYPE html>
<html ng-app="blogPostApp">
<head>
<meta charset="UTF-8">
<title>My Blog Post</title>
<link rel="stylesheet" href="/oldwebapp/css/common.css" type="text/css"/>
<link rel="stylesheet" href="/oldwebapp/css/blogpost.css" type="text/css"/>
<script type="text/javascript" src="/oldwebapp/js/angular.1.8.2.min.js"></script>
<script type="text/javascript" src="/oldwebapp/js/common.js"></script>
<script type="text/javascript" src="/oldwebapp/js/blogpost.js"></script>
</head>
<body ng-controller="BlogPostController as page" ng-cloak>
<app-dialog></app-dialog>
<div id="page">
	<div id="header"><p>&nbsp;</p></div>

	<div class="menu">
		<ul class="menu1list">
			<li class="menu1"><a href="/oldwebapp/index"><strong>Home</strong></a></li>
			<li class="menu1"><a href="/oldwebapp/blog.do"><strong>List Topics</strong></a></li>
			<li class="menu1"><a href="" ng-click="page.newPost()"><strong>New Topic</strong></a></li>
			<li class="menu1" ng-class="{disabled: page.mode !== 'view'}"><a href="" ng-click="page.edit()"><strong>Edit / Rename</strong></a></li>
			<li class="menu1" ng-class="{disabled: page.mode !== 'view'}"><a href="" ng-click="page.remove()"><strong>Remove / Delete</strong></a></li>
			<li class="menu1"><a href="/oldwebapp/blog.do?panel=search"><strong>Search Topics</strong></a></li>
			<li class="menu1"><a href="/oldwebapp/blog.do?panel=date"><strong>Search By Date</strong></a></li>
		</ul>
	</div>

	<div id="post">
		<p class="error" ng-if="page.error">{{page.error}}</p>

		<table id="posttable" cellpadding="0" cellspacing="0" ng-if="page.mode === 'view' && page.post">
			<tr><td class="postlabel1">Author:&nbsp;&nbsp;</td><td class="postlabel2">{{page.post.author}}</td></tr>
			<tr><td class="postlabel1">Title:&nbsp;&nbsp;</td><td class="postlabel2">{{page.post.topic}}</td></tr>
			<tr><td class="postlabel1">Post Date:&nbsp;&nbsp;</td><td class="postlabel2">{{page.post.postDate | date:'yyyy/MM/dd HH:mm a'}}</td></tr>
			<tr><td class="postlabel1">Last Modify Date:&nbsp;&nbsp;</td><td class="postlabel2">{{page.post.modifyDate | date:'yyyy/MM/dd HH:mm a'}}</td></tr>
			<tr><td colspan="2" class="posttext"><div class="posttextareareadonly">{{page.post.text}}</div></td></tr>
		</table>

		<form name="postForm" ng-submit="page.submit()" ng-if="page.mode === 'new' || (page.mode === 'edit' && page.post)">
			<table id="posttable" cellpadding="0" cellspacing="0">
				<tr ng-if="page.post"><td class="postlabel1">Author:&nbsp;&nbsp;</td><td class="postlabel2">{{page.post.author}}</td></tr>
				<tr><td class="postlabel1">Title:&nbsp;&nbsp;</td><td class="postlabel2"><input type="text" class="inputtitle" ng-model="page.form.topic" maxlength="255" required></td></tr>
				<tr ng-if="page.post"><td class="postlabel1">Post Date:&nbsp;&nbsp;</td><td class="postlabel2">{{page.post.postDate | date:'yyyy/MM/dd HH:mm a'}}</td></tr>
				<tr ng-if="page.post"><td class="postlabel1">Last Modify Date:&nbsp;&nbsp;</td><td class="postlabel2">{{page.post.modifyDate | date:'yyyy/MM/dd HH:mm a'}}</td></tr>
				<tr><td align="right" colspan="2" class="posttext"><textarea class="posttextarea" ng-model="page.form.text" ng-trim="false" spellcheck="true"></textarea></td></tr>
				<tr><td colspan="2">
					<input type="submit" value="SUBMIT" ng-disabled="page.saving"><input type="button" ng-click="page.cancel()" value="CANCEL">
				</td></tr>
			</table>
		</form>
	</div>
</div>
</body>
</html>
