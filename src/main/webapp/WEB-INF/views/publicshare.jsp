<%@ page session="false" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<!DOCTYPE html>
<html ng-app="publicShareApp">
<head>
<meta charset="UTF-8">
<title>Share Files</title>
<link rel="stylesheet" href="/oldwebapp/css/icons.css" type="text/css"/>
<link rel="stylesheet" href="/oldwebapp/css/common.css" type="text/css"/>
<link rel="stylesheet" href="/oldwebapp/css/index.css" type="text/css"/>
<script type="text/javascript" src="/oldwebapp/js/angular.1.8.2.min.js"></script>
<script type="text/javascript" src="/oldwebapp/js/common.js"></script>
<script type="text/javascript" src="/oldwebapp/js/picturesource.js"></script>
<script type="text/javascript" src="/oldwebapp/js/publicshare.js"></script>
</head>
<body ng-controller="PublicShareController as share" ng-cloak>
<app-dialog></app-dialog>
<div id="page" class="publicshare">
	<div class="header">
		<div id="lang">
			<a href="" ng-click="share.setLanguage('en')"><strong>English</strong></a><strong> / </strong>
			<a href="" ng-click="share.setLanguage('ch')"><strong>中文</strong></a>
		</div>
		<p class="owner">{{share.ownerName()}}{{share.text.shareFiles}}</p>
	</div>

	<div class="menu">
		<ul class="menu1list">
			<li class="menu1"><a href="" ng-click="share.download()"><strong>{{share.text.download}}</strong></a></li>
			<li class="menu1"><a href="" ng-click="share.viewPictures()"><strong>{{share.text.viewPictures}}</strong></a></li>
			<li class="menu1"><a href="" ng-click="share.setAll(true)"><strong>{{share.text.selectAll}}</strong></a></li>
			<li class="menu1"><a href="" ng-click="share.setAll(false)"><strong>{{share.text.unselectAll}}</strong></a></li>
			<li class="menu1"><a href="" ng-click="share.showShareLink()"><strong>{{share.text.shareLink}}</strong></a></li>
			<li class="menu1"><a href="" ng-click="share.bookmark()"><strong>{{share.text.bookmark}}</strong></a></li>
		</ul>
	</div>

	<div id="middlebar">
		<table cellpadding="0" cellspacing="0">
			<tr><td class="nav"><a href="" ng-click="share.open(share.root())"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_star" />{{share.text.root}}</a><span ng-repeat="crumb in share.crumbs"> &gt;&gt;<a href="" ng-click="share.open(crumb.path)">{{crumb.name}}</a></span></td></tr>
		</table>
		<ul class="filelist">
			<li class="desc"><input class="checkbox" type="checkbox" ng-model="share.allChecked" ng-change="share.setAll(share.allChecked)"><strong class="label1">{{share.text.name}}</strong><strong class="label2">{{share.text.size}}</strong><strong class="label3">{{share.text.modified}}</strong></li>
			<li class="parentfolder" ng-if="share.folderPath && !share.isRoot()"><a href="" ng-click="share.open(share.parentPath())"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_arrow_turn_up" /> {{share.text.parent}}</a></li>
		</ul>
		<div id="navdetail">
			<ul class="filelist">
				<li class="message" ng-if="share.loadError">{{share.text.loadFailed}}</li>
				<li class="message" ng-if="!share.loading && !share.loadError && !share.folders.length && !share.files.length">{{share.text.empty}}</li>
				<li class="detaillist" ng-repeat="folder in share.folders">
					<input class="checkbox" type="checkbox" ng-model="folder.checked">
					<a href="" ng-click="share.open(share.childPath(folder.name))"><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder" />{{folder.name}}</strong><strong class="label2">&nbsp;</strong><strong class="label3">{{folder.modified | date:'yyyy/MM/dd HH:mm a'}}</strong></a>
				</li>
				<li class="detaillist" ng-repeat="file in share.files">
					<input class="checkbox" type="checkbox" ng-model="file.checked">
					<a ng-if="share.isPicture(file)" ng-href="{{share.pictureUrl(file)}}"><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_blue" />{{file.name}}</strong></a>
					<strong class="label1" ng-if="!share.isPicture(file)"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_blue" />{{file.name}}</strong><strong class="label2">{{share.sizeText(file.size)}}</strong><strong class="label3">{{file.modified | date:'yyyy/MM/dd HH:mm a'}}</strong>
				</li>
			</ul>
		</div>
	</div>

	<div class="leftbar">
		<ul class="fileactionlist">
			<li><a href="" ng-click="share.download()"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_put_blue" /> {{share.text.download}}</strong></a></li>
			<li><a href="" ng-click="share.viewPictures()"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_camera_blue" /> {{share.text.viewPictures}}</strong></a></li>
		</ul>
	</div>
</div>

<div class="dialog-overlay" ng-if="share.shareLinkUrl">
	<div class="dialog" role="dialog">
		<p>{{share.text.shareLinkIs}}:</p>
		<textarea class="sharelink" readonly ng-model="share.shareLinkUrl" onfocus="this.select()"></textarea>
		<div class="dialog-buttons"><button type="button" ng-click="share.closeShareLink()">OK</button></div>
	</div>
</div>
</body>
</html>
