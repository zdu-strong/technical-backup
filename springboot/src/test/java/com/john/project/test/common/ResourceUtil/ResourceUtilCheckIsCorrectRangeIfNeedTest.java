package com.john.project.test.common.ResourceUtil;

import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import com.google.common.net.HttpHeaders;
import com.john.project.test.common.BaseTest.BaseTest;

public class ResourceUtilCheckIsCorrectRangeIfNeedTest extends BaseTest {

    @Test
    @SneakyThrows
    public void test() {
        this.resourceHttpHeadersUtil.checkIsCorrectRangeIfNeed(request);
    }

    @BeforeEach
    public void beforeEach() {
        var resource = new ClassPathResource("image/default.jpg");
        var storageFileModel = this.storage.storageResource(resource);
        this.request.setRequestURI(storageFileModel.getRelativeUrl());
        this.request.addHeader(HttpHeaders.RANGE, "bytes= 0-99,700-799,2000-2099");
    }
}
