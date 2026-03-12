/*
 * Copyright 2022-2025 兮玥(190785909@qq.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.chestnut.contentcore.controller.front;

import cn.dev33.satoken.annotation.SaMode;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.chestnut.common.async.AsyncTask;
import com.chestnut.common.async.AsyncTaskManager;
import com.chestnut.common.domain.R;
import com.chestnut.common.domain.TreeNode;
import com.chestnut.common.exception.CommonErrorCode;
import com.chestnut.common.extend.annotation.XssIgnore;
import com.chestnut.common.i18n.I18nUtils;
import com.chestnut.common.log.annotation.Log;
import com.chestnut.common.log.enums.BusinessType;
import com.chestnut.common.security.anno.Priv;
import com.chestnut.common.security.domain.LoginUser;
import com.chestnut.common.security.domain.Operator;
import com.chestnut.common.utils.Assert;
import com.chestnut.common.utils.ChineseSpelling;
import com.chestnut.common.utils.IdUtils;
import com.chestnut.common.utils.StringUtils;
import com.chestnut.contentcore.ContentCoreConsts;
import com.chestnut.contentcore.core.ICatalogType;
import com.chestnut.contentcore.core.IContentType;
import com.chestnut.contentcore.core.IProperty.UseType;
import com.chestnut.contentcore.core.IPublishPipeProp.PublishPipePropUseType;
import com.chestnut.contentcore.core.impl.CatalogType_Link;
import com.chestnut.contentcore.domain.CmsCatalog;
import com.chestnut.contentcore.domain.CmsSite;
import com.chestnut.contentcore.domain.dto.*;
import com.chestnut.contentcore.domain.pojo.PublishPipeProps;
import com.chestnut.contentcore.domain.vo.CatalogVO;
import com.chestnut.contentcore.enums.ContentTips;
import com.chestnut.contentcore.exception.ContentCoreErrorCode;
import com.chestnut.contentcore.perms.CatalogPermissionType.CatalogPrivItem;
import com.chestnut.contentcore.perms.ContentCorePriv;
import com.chestnut.contentcore.service.*;
import com.chestnut.contentcore.user.preference.CatalogTreeExpandModePreference;
import com.chestnut.contentcore.util.*;
import com.chestnut.system.security.AdminUserType;
import com.chestnut.system.security.StpAdminUtil;
import com.chestnut.system.validator.LongId;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 栏目管理
 * 
 * @author hewei
 * @date 2026-01-07 15:11:11
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/cms/catalog")
public class CatalogApiController extends CmsRestController {

	private final ISiteService siteService;

	private final ICatalogService catalogService;

	private final IPublishPipeService publishPipeService;

	private final IPublishService publishService;

	private final List<ICatalogType> catalogTypes;

	private final List<IContentType> contentTypes;

	private final AsyncTaskManager asyncTaskManager;

	private final IResourceService resourceService;

	/**
	 * 查询栏目数据列表
	 */
	@Priv(type = AdminUserType.TYPE, value = ContentCorePriv.CatalogView)
	@GetMapping("/list")
	public R<?> list() {
		LoginUser loginUser = StpAdminUtil.getLoginUser();
		List<CmsCatalog> list = catalogService.lambdaQuery().list().stream().filter(c ->
				loginUser.hasPermission(CatalogPrivItem.View.getPermissionKey(c.getCatalogId()))).toList();
		return this.bindDataTable(list);
	}

	/**
	 * 查询栏目详情数据
	 */
	@Priv(type = AdminUserType.TYPE, value = "Catalog:View:${#catalogId}")
	@GetMapping("/detail/{catalogId}")
	public R<?> catalogInfo(@PathVariable @LongId Long catalogId) {
		CmsCatalog catalog = catalogService.getById(catalogId);
		Assert.notNull(catalog, () -> CommonErrorCode.DATA_NOT_FOUND_BY_ID.exception("catalogId", catalogId));

		CatalogVO dto = CatalogVO.newInstance(catalog);
		CmsSite site = siteService.getById(dto.getSiteId());
		if (StringUtils.isNotEmpty(dto.getLogo())) {
			dto.setLogoSrc(InternalUrlUtils.getActualPreviewUrl(dto.getLogo()));
		}
		resourceService.dealDefaultThumbnail(site, dto.getLogo(), dto::setLogoSrc);
		// 发布通道数据
		List<PublishPipeProps> publishPipeProps = this.publishPipeService.getPublishPipeProps(site.getSiteId(),
				PublishPipePropUseType.Catalog, catalog.getPublishPipeProps());
		dto.setPublishPipeDatas(publishPipeProps);
		return R.ok(dto);
	}

	/**
	 * 根据栏目别名查询指定栏目下的子栏目
	 * @param siteId 站点ID
	 * @param alias 栏目别名
	 * @return 子栏目数据
	 */
	@GetMapping("/getSubCatalogsByAlias")
	public R<CatalogVO> getSubCatalogsByAlias(@RequestParam Long siteId,@RequestParam String alias) {

		CmsCatalog catalog = catalogService.getCatalogByAlias(siteId,alias);
		Assert.notNull(catalog, () -> CommonErrorCode.DATA_NOT_FOUND_BY_ID.exception("alias", alias));

		CatalogVO dto = CatalogVO.newInstance(catalog);
		CmsSite site = siteService.getById(dto.getSiteId());
		if (StringUtils.isNotEmpty(dto.getLogo())) {
			dto.setLogoSrc(InternalUrlUtils.getActualPreviewUrl(dto.getLogo()));
		}
		resourceService.dealDefaultThumbnail(site, dto.getLogo(), dto::setLogoSrc);
		// 发布通道数据
		List<PublishPipeProps> publishPipeProps = this.publishPipeService.getPublishPipeProps(site.getSiteId(),
				PublishPipePropUseType.Catalog, catalog.getPublishPipeProps());
		dto.setPublishPipeDatas(publishPipeProps);
		log.info("获取子栏目数据：catalogId={}",dto.getCatalogId());
		List<CatalogVO> subCatalogs = catalogService.getSubCatalogs(dto.getCatalogId()).stream().map(CatalogVO::newInstance).toList();
		if(CollectionUtils.isNotEmpty(subCatalogs)){
			for(CatalogVO subCatalog:subCatalogs){
				String logo = subCatalog.getLogo();
				if(StringUtils.isNotEmpty(logo)){
					subCatalog.setLogoSrc(InternalUrlUtils.getActualPreviewUrl(logo));
				}
			}
		}
		dto.setSubCatalogs(subCatalogs);
		return R.ok(dto);
	}

	/**
	 * 根据父栏目id查询子栏目数据
	 * @param siteId 站点ID
	 * @param parentCatalogId 父栏目ID
	 * @return 子栏目数据
	 */
	@GetMapping("/getSubCatalogsByParentCatalogId")
	public R<CatalogVO> getSubCatalogsByParentCatalogId(@RequestParam Long siteId,@RequestParam Long parentCatalogId) {

		CmsCatalog catalog = catalogService.getCatalogById(siteId,parentCatalogId);
		Assert.notNull(catalog, () -> CommonErrorCode.DATA_NOT_FOUND_BY_ID.exception("parentCatalogId", parentCatalogId));

		CatalogVO dto = CatalogVO.newInstance(catalog);
		CmsSite site = siteService.getById(dto.getSiteId());
		if (StringUtils.isNotEmpty(dto.getLogo())) {
			dto.setLogoSrc(InternalUrlUtils.getActualPreviewUrl(dto.getLogo()));
		}
		resourceService.dealDefaultThumbnail(site, dto.getLogo(), dto::setLogoSrc);
		// 发布通道数据
		List<PublishPipeProps> publishPipeProps = this.publishPipeService.getPublishPipeProps(site.getSiteId(),
				PublishPipePropUseType.Catalog, catalog.getPublishPipeProps());
		dto.setPublishPipeDatas(publishPipeProps);
		log.info("获取子栏目数据：catalogId={}",dto.getCatalogId());
		List<CatalogVO> subCatalogs = catalogService.getSubCatalogs(dto.getCatalogId()).stream().map(CatalogVO::newInstance).toList();
		dto.setSubCatalogs(subCatalogs);
		return R.ok(dto);
	}


	/**
	 * 栏目树结构数据
	 */
	@Priv(type = AdminUserType.TYPE, value = CmsPrivUtils.PRIV_SITE_VIEW_PLACEHOLDER)
	@GetMapping("/treeData")
	public R<?> treeData(@RequestParam(required = false, defaultValue = "false") Boolean disableLink) {
		CmsSite site = this.getCurrentSite();
		LoginUser loginUser = StpAdminUtil.getLoginUser();
		List<CmsCatalog> catalogs = this.catalogService.lambdaQuery().eq(CmsCatalog::getSiteId, site.getSiteId())
				.orderByAsc(CmsCatalog::getSortFlag).list().stream().filter(c -> loginUser
						.hasPermission(CatalogPrivItem.View.getPermissionKey(c.getCatalogId())))
				.toList();
		List<TreeNode<String>> treeData = catalogService.buildCatalogTreeData(catalogs, (catalog, node) -> {
			if (disableLink) {
				node.setDisabled(CatalogType_Link.ID.equals(catalog.getCatalogType()));
			}
		});
		return R.ok(Map.of(
				"rows", treeData,
				"siteName", site.getName(),
				"expandMode", CatalogTreeExpandModePreference.getValue(loginUser))
		);
	}

	/**
	 * 内容类型数据
	 */
	@GetMapping("/getContentTypes")
	public R<?> getContentTypes() {
		List<Map<String, String>> list = this.contentTypes.stream().sorted(Comparator.comparingInt(IContentType::getOrder))
				.map(ct -> Map.of("id", ct.getId(), "name", I18nUtils.get(ct.getName()))).toList();
		return R.ok(list);
	}

	/**
	 * 栏目类型数据
	 */
	@GetMapping("/getCatalogTypes")
	public R<?> getCatalogTypes() {
		List<Map<String, String>> list = this.catalogTypes.stream()
				.map(ct -> Map.of("id", ct.getId(), "name", I18nUtils.get(ct.getName()))).toList();
		return R.ok(list);
	}



	@Priv(type = AdminUserType.TYPE)
	@GetMapping("/tree")
	public R<String> getCatalogTree(@RequestParam Long catalogId, HttpServletRequest request) {
		CmsSite site = getCurrentSite();
		CmsCatalog parent = null;
		if (IdUtils.validate(catalogId)) {
			parent = catalogService.getCatalog(catalogId);
		}
		LambdaQueryChainWrapper<CmsCatalog> q = catalogService.lambdaQuery()
				.select(CmsCatalog::getName, CmsCatalog::getAncestors, CmsCatalog::getTreeLevel)
				.eq(CmsCatalog::getSiteId, site.getSiteId());
		if (Objects.nonNull(parent)) {
			q.likeRight(CmsCatalog::getAncestors, parent.getAncestors());
		}
		List<CmsCatalog> list = q.list();
		list.sort(Comparator.comparing(CmsCatalog::getAncestors));
		StringBuilder sb = new StringBuilder();
		list.forEach(catalog -> {
			String prefix = StringUtils.leftPad("", (catalog.getTreeLevel() -1) * 2);
			sb.append(prefix).append(catalog.getName()).append(StringUtils.LF);
		});
		return R.ok(sb.toString());
	}
}
