<%@ page session="false" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<!DOCTYPE html>
<html ng-app="uploadApp">
<head>
<meta charset="UTF-8">
<title>Upload Files</title>
<link rel="stylesheet" href="/oldwebapp/css/icons.css" type="text/css" />
<link rel="stylesheet" href="/oldwebapp/css/upload.css" type="text/css" />
<script type="text/javascript" src="/oldwebapp/js/angular.1.8.2.min.js"></script>
<script type="text/javascript" src="/oldwebapp/js/common.js"></script>
<script type="text/javascript" src="/oldwebapp/js/upload.js"></script>
</head>
<body ng-controller="UploadController as up" ng-cloak>
	<div id="head">
		<table>
			<tr>
				<td id="headleft"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_get_blue" /><strong> {{up.text.title}}</strong></td>
				<td id="lang">
					<a href="" ng-click="up.setLanguage('en')"><strong>English</strong></a><strong>&nbsp;&nbsp;/&nbsp;&nbsp;</strong>
					<a href="" ng-click="up.setLanguage('ch')"><strong>中文</strong></a>
				</td>
			</tr>
			<tr><td id="headmiddle" colspan="2"><strong>{{up.text.uploadTo}}:</strong> {{up.displayPath()}}</td></tr>
			<tr><td colspan="2"><strong>{{up.text.selectFolder}}</strong></td></tr>
		</table>
	</div>

	<script type="text/ng-template" id="folder.html">
		<span class="folder" ng-class="{open: up.open[folder.path], leaf: !folder.children.length}">
			<a href="" class="toggle" ng-if="folder.children.length" ng-click="up.toggle(folder)">{{up.open[folder.path] ? '-' : '+'}}</a>
			<a href="" class="name" ng-class="{selected: folder.path === up.folderPath}"
				ng-click="up.select(folder)">{{folder.path === 'home' ? up.text.root : folder.name}}</a>
		</span>
		<ul ng-if="folder.children.length && up.open[folder.path]">
			<li ng-repeat="folder in folder.children" ng-include="'folder.html'"></li>
		</ul>
	</script>

	<div id="folderlist">
		<p class="error" ng-if="up.loadError">{{up.text.loadFailed}}</p>
		<ul class="foldertree" ng-if="up.root">
			<li ng-repeat="folder in [up.root]" ng-include="'folder.html'"></li>
		</ul>
	</div>

	<div id="uploadfiles" file-drop="up.addFiles(files)">
		<label class="choose">
			<input type="file" multiple file-select="up.addFiles(files)">
			{{up.text.choose}}
		</label>
		<span class="drophint">{{up.text.drop}}</span>

		<ul class="uploadlist" ng-if="up.uploads.length">
			<li ng-repeat="item in up.uploads" ng-class="item.status">
				<span class="filename">{{item.name}}</span>
				<span class="filesize">{{up.sizeText(item.size)}}</span>
				<span class="progress" ng-if="item.status === 'uploading'"><span class="bar" ng-style="{width: item.progress + '%'}"></span></span>
				<span class="status" ng-if="item.status === 'waiting'">{{up.text.waiting}}</span>
				<span class="status" ng-if="item.status === 'done'">{{up.text.done}}</span>
				<span class="status" ng-if="item.status === 'failed'">{{up.text.failed}}<span ng-if="item.error">: {{item.error}}</span></span>
			</li>
		</ul>
	</div>
</body>
</html>
