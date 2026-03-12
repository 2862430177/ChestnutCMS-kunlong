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
package com.chestnut.article.controller.front;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chestnut.article.domain.CmsArticleDetail;
import com.chestnut.article.domain.vo.ArticleApiVO;
import com.chestnut.article.domain.vo.ArticleVO;
import com.chestnut.article.service.IArticleService;
import com.chestnut.common.domain.R;
import com.chestnut.common.security.web.BaseRestController;
import com.chestnut.common.utils.IdUtils;
import com.chestnut.common.utils.StringUtils;
import com.chestnut.contentcore.core.IContentType;
import com.chestnut.contentcore.domain.CmsCatalog;
import com.chestnut.contentcore.domain.CmsContent;
import com.chestnut.contentcore.domain.CmsSite;
import com.chestnut.contentcore.domain.vo.ContentVO;
import com.chestnut.contentcore.fixed.dict.ContentAttribute;
import com.chestnut.contentcore.fixed.dict.ContentStatus;
import com.chestnut.contentcore.listener.event.AfterContentEditorInitEvent;
import com.chestnut.contentcore.properties.ShortTitleLabelProperty;
import com.chestnut.contentcore.properties.SubTitleLabelProperty;
import com.chestnut.contentcore.service.ICatalogService;
import com.chestnut.contentcore.service.IContentService;
import com.chestnut.contentcore.service.ISiteService;
import com.chestnut.contentcore.template.tag.CmsCatalogTag;
import com.chestnut.contentcore.template.tag.CmsContentTag;
import com.chestnut.contentcore.user.preference.ShowContentSubTitlePreference;
import com.chestnut.contentcore.util.CatalogUtils;
import com.chestnut.contentcore.util.ContentCoreUtils;
import com.chestnut.contentcore.util.InternalUrlUtils;
import com.chestnut.system.security.StpAdminUtil;
import com.chestnut.system.validator.LongId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 内容数据API接口
 *
 * @author 兮玥
 * @email 190785909@qq.com
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/cms/article")
public class ArticleApiController extends BaseRestController {

    private final ISiteService siteService;

    private final ICatalogService catalogService;

    private final IContentService contentService;

    private final IArticleService articleService;

    private final ApplicationContext applicationContext;

    @GetMapping("/list")
    public R<List<ArticleApiVO>> getContentList(
            @RequestParam("sid") Long siteId,
            @RequestParam(value = "cid", required = false, defaultValue = "0") Long catalogId,
            @RequestParam(value = "lv", required = false, defaultValue = "Root") String level,
            @RequestParam(value = "attrs", required = false) String hasAttributes,
            @RequestParam(value = "no_attrs", required = false) String noAttributes,
            @RequestParam(value = "st", required = false, defaultValue = "Recent") String sortType,
            @RequestParam(value = "ps", required = false, defaultValue = "16") Integer pageSize,
            @RequestParam(value = "pn", required = false, defaultValue = "1") Long pageNumber,
            @RequestParam(value = "pp") String publishPipeCode,
            @RequestParam(value = "preview", required = false, defaultValue = "false") Boolean preview,
            @RequestParam(value = "text", required = false, defaultValue = "false") Boolean text
    ) {
        if (!CmsCatalogTag.CatalogTagLevel.isRoot(level) && !IdUtils.validate(catalogId)) {
            return R.fail("The parameter cid is required where lv is `Root`.");
        }
        LambdaQueryWrapper<CmsContent> q = new LambdaQueryWrapper<>();
        q.eq(CmsContent::getSiteId, siteId).eq(CmsContent::getStatus, ContentStatus.PUBLISHED);
        if (!CmsCatalogTag.CatalogTagLevel.isRoot(level)) {
            CmsCatalog catalog = this.catalogService.getCatalog(catalogId);
            if (Objects.isNull(catalog)) {
                return R.fail("Catalog not found: " + catalogId);
            }
            if (CmsCatalogTag.CatalogTagLevel.isCurrent(level)) {
                q.eq(CmsContent::getCatalogId, catalog.getCatalogId());
            } else if (CmsCatalogTag.CatalogTagLevel.isChild(level)) {
                q.likeRight(CmsContent::getCatalogAncestors, catalog.getAncestors() + CatalogUtils.ANCESTORS_SPLITER);
            } else if (CmsCatalogTag.CatalogTagLevel.isCurrentAndChild(level)) {
                q.likeRight(CmsContent::getCatalogAncestors, catalog.getAncestors());
            }
        }
        if (StringUtils.isNotEmpty(hasAttributes)) {
            int attrTotal = ContentAttribute.convertInt(hasAttributes.split(","));
            q.apply(attrTotal > 0, "attributes&{0}={1}", attrTotal, attrTotal);
        }
        if (StringUtils.isNotEmpty(noAttributes)) {
            String[] contentAttrs = noAttributes.split(",");
            int attrTotal = ContentAttribute.convertInt(contentAttrs);
            for (String attr : contentAttrs) {
                int bit = ContentAttribute.bit(attr);
                q.apply(bit > 0, "attributes&{0}<>{1}", attrTotal, bit);
            }
        }
        if (CmsContentTag.SortTagAttr.isRecent(sortType)) {
            q.orderByDesc(CmsContent::getPublishDate);
        } else {
            q.orderByDesc(Arrays.asList(CmsContent::getTopFlag, CmsContent::getSortFlag));
        }

        Page<CmsContent> pageResult = this.contentService.dao().page(new Page<>(pageNumber, pageSize, false), q);
        if (pageResult.getRecords().isEmpty()) {
            return R.ok(List.of());
        }
        List<Long> contentIds = pageResult.getRecords().stream().map(CmsContent::getContentId).toList();
        Map<Long, CmsArticleDetail> articleDetails = new HashMap<>();
        if (text) {
            articleDetails.putAll(this.articleService.dao().listByIds(contentIds)
                    .stream().collect(Collectors.toMap(CmsArticleDetail::getContentId, c -> c)));
        }

        List<ArticleApiVO> list = new ArrayList<>();
        pageResult.getRecords().forEach(c -> {
            ArticleApiVO vo = ArticleApiVO.newInstance(c, null,preview);
            CmsCatalog catalog = this.catalogService.getCatalog(c.getCatalogId());
            vo.setCatalogName(catalog.getName());
            vo.setCatalogLink(catalogService.getCatalogLink(catalog, 1, publishPipeCode, preview));
            vo.setLink(this.contentService.getContentLink(c, 1, publishPipeCode, preview));
            vo.setLogoSrc(InternalUrlUtils.getActualUrl(c.getLogo(), publishPipeCode, preview));
            if (text && articleDetails.containsKey(c.getContentId())) {
                vo.setContentHtml(articleDetails.get(c.getContentId()).getContentHtml());
            }
            list.add(vo);
        });
        return R.ok(list);
    }

    /**
     * 根据站点id+栏目id获取文章列表
     * @param siteId
     * @param catalogId
     * @param level
     * @param sortType
     * @param pageSize
     * @param pageNumber
     * @param publishPipeCode 发布通道编码
     * @param preview
     * @param text
     * @return
     */
    @GetMapping("/getContentPageByCatalogId")
    public R<Page<ArticleApiVO>> getContgetContentPageByCatalogIdentList(
            @RequestParam("sid") Long siteId,
            @RequestParam(value = "level", required = false, defaultValue = "Root") String level,
            @RequestParam(value = "cid", required = false, defaultValue = "0") Long catalogId,
            @RequestParam(value = "st", required = false, defaultValue = "Recent") String sortType,
            @RequestParam(value = "pageNum", required = false, defaultValue = "1") Long pageNumber,
            @RequestParam(value = "pageSize", required = false, defaultValue = "16") Integer pageSize,
            @RequestParam(value = "pp") String publishPipeCode,
            @RequestParam(value = "preview", required = false, defaultValue = "true") Boolean preview,
            @RequestParam(value = "text", required = false, defaultValue = "false") Boolean text
    ) {
        // 如果不是根节点，则cid必传
        if (!CmsCatalogTag.CatalogTagLevel.isRoot(level) && !IdUtils.validate(catalogId)) {
            return R.fail("The parameter cid is required where lv is `Root`.");
        }
        LambdaQueryWrapper<CmsContent> q = new LambdaQueryWrapper<>();
        q.eq(CmsContent::getSiteId, siteId).eq(CmsContent::getStatus, ContentStatus.PUBLISHED);
        if (!CmsCatalogTag.CatalogTagLevel.isRoot(level)) {
            CmsCatalog catalog = this.catalogService.getCatalog(catalogId);
            if (Objects.isNull(catalog)) {
                return R.fail("Catalog not found: " + catalogId);
            }
            if (CmsCatalogTag.CatalogTagLevel.isCurrent(level)) {
                q.eq(CmsContent::getCatalogId, catalog.getCatalogId());
            } else if (CmsCatalogTag.CatalogTagLevel.isChild(level)) {
                q.likeRight(CmsContent::getCatalogAncestors, catalog.getAncestors() + CatalogUtils.ANCESTORS_SPLITER);
            } else if (CmsCatalogTag.CatalogTagLevel.isCurrentAndChild(level)) {
                q.likeRight(CmsContent::getCatalogAncestors, catalog.getAncestors());
            }
        }
        if (CmsContentTag.SortTagAttr.isRecent(sortType)) {
            q.orderByDesc(CmsContent::getPublishDate);
        } else {
            q.orderByDesc(Arrays.asList(CmsContent::getTopFlag, CmsContent::getSortFlag));
        }

        Page<CmsContent> pageResult = this.contentService.dao().page(new Page<>(pageNumber, pageSize, true), q);
        if (pageResult.getRecords().isEmpty()) {
            return R.ok(new Page<>(pageNumber,pageSize));
        }
        List<Long> contentIds = pageResult.getRecords().stream().map(CmsContent::getContentId).toList();
        Map<Long, CmsArticleDetail> articleDetails = new HashMap<>();
        if (text) {
            articleDetails.putAll(this.articleService.dao().listByIds(contentIds)
                    .stream().collect(Collectors.toMap(CmsArticleDetail::getContentId, c -> c)));
        }

        List<ArticleApiVO> list = new ArrayList<>();
        pageResult.getRecords().forEach(c -> {
            ArticleApiVO vo = ArticleApiVO.newInstance(c, null,preview);
            CmsCatalog catalog = this.catalogService.getCatalog(c.getCatalogId());
            vo.setCatalogName(catalog.getName());
            vo.setCatalogLink(catalogService.getCatalogLink(catalog, 1, publishPipeCode, preview));
            vo.setLink(this.contentService.getContentLink(c, 1, publishPipeCode, preview));
            if(StringUtils.isNotEmpty(c.getLogo())){
                String actualUrl = InternalUrlUtils.getActualUrl(c.getLogo(), publishPipeCode, preview);
                vo.setLogoSrc(actualUrl);
            }else if(!CollectionUtils.isEmpty(c.getImages())){
                String image = c.getImages().get(0);
                String actualUrl = InternalUrlUtils.getActualUrl(image, publishPipeCode, preview);
                vo.setLogoSrc(actualUrl);
            }
            if (text && articleDetails.containsKey(c.getContentId())) {
                vo.setContentHtml(articleDetails.get(c.getContentId()).getContentHtml());
            }
            list.add(vo);
        });
        Page<ArticleApiVO> page = new Page<>(pageNumber, pageSize, pageResult.getTotal());
        page.setRecords(list);
        return R.ok(page);
    }

    /**
     * 获取产品详情，带扩展信息
     * @param catalogId
     * @param contentType
     * @param contentId
     */
    @GetMapping("/getProductDetail")
    public R<ContentVO> getProductDetail(@RequestParam("catalogId") @LongId Long catalogId,
                                          @RequestParam("contentType") String contentType,
                                          @RequestParam("contentId") Long contentId) {
        IContentType ct = ContentCoreUtils.getContentType(contentType);
        // 获取初始化数据
        ContentVO vo = ct.initEditor(catalogId, contentId);
        vo.setShowSubTitle(ShowContentSubTitlePreference.getValue(StpAdminUtil.getLoginUser()));
        CmsCatalog catalog = catalogService.getCatalog(catalogId);
        CmsSite site = siteService.getSite(catalog.getSiteId());
        String shortTitleLabel = ShortTitleLabelProperty.getValue(catalog.getConfigProps(), site.getConfigProps());
        String subTitleLabel = SubTitleLabelProperty.getValue(catalog.getConfigProps(), site.getConfigProps());
        vo.setShortTitleLabel(shortTitleLabel);
        vo.setSubTitleLabel(subTitleLabel);
        // 事件扩展
        this.applicationContext.publishEvent(new AfterContentEditorInitEvent(this, vo));
        return R.ok(vo);
    }

    /**
     * 获取内容详情，不带扩展信息
     * @param catalogId
     * @param contentType
     * @param contentId
     */
    @GetMapping("/getContentDetail")
    public R<ContentVO> getContentDetail(@RequestParam("catalogId") @LongId Long catalogId,
                                         @RequestParam("contentType") String contentType,
                                         @RequestParam("contentId") Long contentId) {
        IContentType ct = ContentCoreUtils.getContentType(contentType);
        // 获取初始化数据
        ContentVO vo = ct.initEditor(catalogId, contentId);
        vo.setShowSubTitle(ShowContentSubTitlePreference.getValue(StpAdminUtil.getLoginUser()));
        CmsCatalog catalog = catalogService.getCatalog(catalogId);
        CmsSite site = siteService.getSite(catalog.getSiteId());
        String shortTitleLabel = ShortTitleLabelProperty.getValue(catalog.getConfigProps(), site.getConfigProps());
        String subTitleLabel = SubTitleLabelProperty.getValue(catalog.getConfigProps(), site.getConfigProps());
        vo.setShortTitleLabel(shortTitleLabel);
        vo.setSubTitleLabel(subTitleLabel);
        // 获取当前文章的发布时间
        CmsContent currentContent = this.contentService.dao().getById(contentId);
        if (Objects.isNull(currentContent)) {
            return R.fail("Content not found: " + contentId);
        }

        //获取上一篇文章,比当前文章发布时间早的,已发布的第一篇文章,不包含当前文章
        LambdaQueryWrapper<CmsContent> q = new LambdaQueryWrapper<>();
        q.eq(CmsContent::getCatalogId, catalogId).eq(CmsContent::getStatus, ContentStatus.PUBLISHED)
                .ne(CmsContent::getContentId, contentId)
                .lt(CmsContent::getPublishDate, currentContent.getPublishDate())
                .orderByDesc(CmsContent::getPublishDate).last("limit 1");
        CmsContent lastContent = this.contentService.dao().getOne(q);
        if(Objects.nonNull(lastContent)){
            vo.setPrevContent(ArticleVO.newInstance(lastContent, null));
        }
        // 获取下一篇文章,比当前文章发布时间晚的文章,已发布的第一篇文章,不包含当前文章
        q.clear();
        q.eq(CmsContent::getCatalogId, catalogId).eq(CmsContent::getStatus, ContentStatus.PUBLISHED)
                .ne(CmsContent::getContentId, contentId)
                .gt(CmsContent::getPublishDate, currentContent.getPublishDate())
                .orderByAsc(CmsContent::getPublishDate).last("limit 1");
        CmsContent nextContent = this.contentService.dao().getOne(q);
        if(Objects.nonNull(nextContent)){
            vo.setNextContent(ArticleVO.newInstance(nextContent, null));
        }
        return R.ok(vo);
    }

    /**
     * 获取推荐文章
     * @param siteId
     * @param catalogId 栏目id，如果指定栏目，只查询栏目下相关内容
     * @param contentId 内容id，只查询内容相关内容
     * @param level
     * @param pageSize 推荐数量
     * @param publishPipeCode
     * @param preview
     * @param text
     * @return
     */
    @GetMapping("/getRecommendContentList")
    public R<List<ArticleApiVO>> getRecommendContentList(
            @RequestParam("sid") Long siteId,
            @RequestParam(value = "cid", required = false, defaultValue = "0") Long catalogId,
            @RequestParam(value = "contentId") Long contentId,
            @RequestParam(value = "level", required = false, defaultValue = "Root") String level,
            @RequestParam(value = "st", required = false, defaultValue = "Recent") String sortType,
            @RequestParam(value = "ps", required = false, defaultValue = "16") Integer pageSize,
            @RequestParam(value = "pp") String publishPipeCode,
            @RequestParam(value = "preview", required = false, defaultValue = "true") Boolean preview,
            @RequestParam(value = "text", required = false, defaultValue = "false") Boolean text
    ) {
        if (!IdUtils.validate(contentId)) {
            return R.fail("The parameter contentId is required.");
        }
        LambdaQueryWrapper<CmsContent> q = new LambdaQueryWrapper<>();
        q.eq(CmsContent::getSiteId, siteId).eq(CmsContent::getStatus, ContentStatus.PUBLISHED);
        //如果指定栏目id，以指定为准
        if (IdUtils.validate(catalogId)) {
            CmsCatalog catalog = this.catalogService.getCatalog(catalogId);
            if (Objects.isNull(catalog)) {
                return R.fail("Catalog not found: " + catalogId);
            }
            if (CmsCatalogTag.CatalogTagLevel.isCurrent(level)) {
                q.eq(CmsContent::getCatalogId, catalog.getCatalogId());
            } else if (CmsCatalogTag.CatalogTagLevel.isChild(level)) {
                q.likeRight(CmsContent::getCatalogAncestors, catalog.getAncestors() + CatalogUtils.ANCESTORS_SPLITER);
            } else if (CmsCatalogTag.CatalogTagLevel.isCurrentAndChild(level)) {
                q.likeRight(CmsContent::getCatalogAncestors, catalog.getAncestors());
            }
        }else{
            //如果没有指定栏目id，则查询内容所属顶级栏目
            CmsContent content = contentService.dao().getById(contentId);
            if (Objects.isNull(content)) {
                return R.fail("Content not found: " + contentId);
            }
            CmsCatalog catalog = this.catalogService.getCatalog(content.getTopCatalog());
            if (Objects.isNull(catalog)) {
                return R.fail("Catalog not found: " + content.getCatalogId());
            }
            if (CmsCatalogTag.CatalogTagLevel.isCurrent(level)) {
                q.eq(CmsContent::getCatalogId, catalog.getCatalogId());
            } else if (CmsCatalogTag.CatalogTagLevel.isChild(level)) {
                q.likeRight(CmsContent::getCatalogAncestors, catalog.getAncestors() + CatalogUtils.ANCESTORS_SPLITER);
            } else if (CmsCatalogTag.CatalogTagLevel.isCurrentAndChild(level)) {
                q.likeRight(CmsContent::getCatalogAncestors, catalog.getAncestors());
            }
        }
        if (CmsContentTag.SortTagAttr.isRecent(sortType)) {
            q.orderByDesc(CmsContent::getPublishDate);
        } else {
            q.orderByDesc(Arrays.asList(CmsContent::getTopFlag, CmsContent::getSortFlag));
        }
        log.info("获取推荐文章列表，q: {}", q.getSqlSegment());
        List<CmsContent> recommendContentList = this.contentService.getRecommendContentList(contentId,pageSize,q);
        if (recommendContentList.isEmpty()) {
            return R.ok(List.of());
        }
        List<Long> contentIds = recommendContentList.stream().map(CmsContent::getContentId).toList();
        Map<Long, CmsArticleDetail> articleDetails = new HashMap<>();
        if (text) {
            articleDetails.putAll(this.articleService.dao().listByIds(contentIds)
                    .stream().collect(Collectors.toMap(CmsArticleDetail::getContentId, c -> c)));
        }

        List<ArticleApiVO> list = new ArrayList<>();
        recommendContentList.forEach(c -> {
            ArticleApiVO vo = ArticleApiVO.newInstance(c, null,preview);
            CmsCatalog catalog = this.catalogService.getCatalog(c.getCatalogId());
            vo.setCatalogName(catalog.getName());
            vo.setCatalogLink(catalogService.getCatalogLink(catalog, 1, publishPipeCode, preview));
            vo.setLink(this.contentService.getContentLink(c, 1, publishPipeCode, preview));
            if (text && articleDetails.containsKey(c.getContentId())) {
                vo.setContentHtml(articleDetails.get(c.getContentId()).getContentHtml());
            }
            list.add(vo);
        });
        return R.ok(list);
    }

}
