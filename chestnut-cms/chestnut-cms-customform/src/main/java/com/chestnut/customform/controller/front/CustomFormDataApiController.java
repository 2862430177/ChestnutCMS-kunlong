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
package com.chestnut.customform.controller.front;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chestnut.common.domain.R;
import com.chestnut.common.security.anno.Priv;
import com.chestnut.common.security.web.PageRequest;
import com.chestnut.common.utils.Assert;
import com.chestnut.common.utils.DateUtils;
import com.chestnut.common.utils.IdUtils;
import com.chestnut.common.utils.StringUtils;
import com.chestnut.contentcore.domain.CmsSite;
import com.chestnut.contentcore.exception.ContentCoreErrorCode;
import com.chestnut.contentcore.util.CmsRestController;
import com.chestnut.contentcore.util.InternalUrlUtils;
import com.chestnut.customform.CmsCustomFormMetaModelType;
import com.chestnut.customform.domain.CmsCustomForm;
import com.chestnut.customform.exception.CustomFormErrorCode;
import com.chestnut.customform.permission.CustomFormPriv;
import com.chestnut.customform.service.ICustomFormService;
import com.chestnut.system.security.AdminUserType;
import com.chestnut.system.validator.LongId;
import com.chestnut.xmodel.service.IModelDataService;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 自定义表单数据控制器
 * </p>
 *
 * @author hewei
 * @email 2862430177@qq.com
 */
@RestController
@RequestMapping("/api/customform/data")
@RequiredArgsConstructor
public class CustomFormDataApiController extends CmsRestController {

    private final ICustomFormService customFormService;
    private final IModelDataService modelDataService;

    /**
     * 添加自定义表单数据
     * @param formCode 自定义表单编码
     * @param data 自定义表单数据
     * @return
     */
    @PostMapping("/add")
    public R<?> addCustomFormData(@RequestParam String formCode, @RequestBody Map<String, Object> data) {
        CmsSite site = this.getCurrentSite();
        Long siteId = site.getSiteId();
        if (!IdUtils.validate(siteId)) {
            throw ContentCoreErrorCode.MISSING_CURRENT_SITE_ID.exception();
        }
        CmsCustomForm form = this.customFormService.getByCode(siteId,formCode);
        Assert.notNull(form, CustomFormErrorCode.FORM_NOT_FOUND::exception);
        Long formId = form.getFormId();
        data.put(CmsCustomFormMetaModelType.FIELD_DATA_ID.getCode(), IdUtils.getSnowflakeId());
        data.put(CmsCustomFormMetaModelType.FIELD_MODEL_ID.getCode(), formId);
        data.put(CmsCustomFormMetaModelType.FIELD_SITE_ID.getCode(), siteId);
        data.put(CmsCustomFormMetaModelType.FIELD_UUID.getCode(), StringUtils.EMPTY);
        data.put(CmsCustomFormMetaModelType.FIELD_CLIENT_IP.getCode(), "127.0.0.1");
        data.put(CmsCustomFormMetaModelType.FIELD_CREATE_TIME.getCode(), DateUtils.getDateTime());
        this.modelDataService.addModelData(formId, data);
        return R.ok();
    }
}
